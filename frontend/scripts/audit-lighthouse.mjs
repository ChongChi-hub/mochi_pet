import { execFileSync, spawn } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

const PREVIEW_PORT = Number(process.env.LH_PORT || 4173)
const BASE_URL = `http://localhost:${PREVIEW_PORT}`
const API_BASE_URL = process.env.LH_API_BASE_URL || 'http://localhost:8080/api/v1'
const CDP_PORT = Number(process.env.LH_CDP_PORT || 9229)

const STOREFRONT_MOBILE_ROUTES = ['/', '/products', '/services']
const PUBLIC_DESKTOP_ROUTES = [
  '/',
  '/products',
  '/services',
  '/login',
  '/register',
  '/forgot-password',
  '/reset-password',
  '/payment/payos-return',
]

function wait(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms))
}

async function waitForServer(url, timeoutMs = 15000) {
  const start = Date.now()
  while (Date.now() - start < timeoutMs) {
    try {
      const res = await fetch(url)
      if (res.ok) return
    } catch {
      // keep polling until preview server binds
    }
    await wait(300)
  }
  throw new Error(`Preview server did not start within ${timeoutMs}ms at ${url}`)
}

async function fetchJsonSafe(url, init) {
  try {
    const res = await fetch(url, init)
    if (!res.ok) return null
    return await res.json()
  } catch {
    return null
  }
}

async function discoverSampleProductSlug() {
  const payload = await fetchJsonSafe(`${API_BASE_URL}/products?size=1`)
  const first = payload?.data?.[0]
  return first?.slug || null
}

function findChromeBinary() {
  const candidates = [
    process.env.CHROME_PATH,
    '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
    '/usr/bin/google-chrome',
    '/usr/bin/chromium',
    '/usr/bin/chromium-browser',
  ].filter(Boolean)

  for (const candidate of candidates) {
    if (fs.existsSync(candidate)) {
      return candidate
    }
  }
  return null
}

function runLighthouse(url, preset, outPath, extraArgs = []) {
  const args = [
    '--yes',
    'lighthouse',
    url,
    '--output=json',
    `--output-path=${outPath}`,
    '--quiet',
    ...extraArgs,
  ]
  if (extraArgs.every((arg) => !arg.startsWith('--port='))) {
    args.push('--chrome-flags=--headless=new --no-sandbox')
  }
  if (preset === 'desktop') {
    args.push('--preset=desktop')
  }
  execFileSync('npx', args, { stdio: 'inherit' })
  const report = JSON.parse(fs.readFileSync(outPath, 'utf8'))
  return {
    performance: Math.round((report.categories.performance?.score ?? 0) * 100),
    accessibility: Math.round((report.categories.accessibility?.score ?? 0) * 100),
    bestPractices: Math.round((report.categories['best-practices']?.score ?? 0) * 100),
    seo: Math.round((report.categories.seo?.score ?? 0) * 100),
    agenticBrowsing: Math.round((report.categories['agentic-browsing']?.score ?? 0) * 100),
  }
}

function assertScoresPass(label, scores) {
  const passed =
    scores.performance >= 95 &&
    scores.accessibility === 100 &&
    scores.bestPractices === 100 &&
    scores.seo === 100 &&
    scores.agenticBrowsing === 100
  if (!passed) {
    console.error(`[FAIL   ] ${label} did not meet target thresholds`, scores)
  }
  return passed
}

async function loginRole(email, password) {
  if (!email || !password) return null
  const payload = await fetchJsonSafe(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
  return payload?.data ?? null
}

async function evaluateInCdpPage(port, targetUrl, expression) {
  const targets = await fetchJsonSafe(`http://127.0.0.1:${port}/json/list`)
  const pageTarget =
    targets?.find((t) => t.type === 'page' && t.url?.startsWith(targetUrl)) ??
    targets?.find((t) => t.type === 'page')
  if (!pageTarget?.webSocketDebuggerUrl) {
    throw new Error('Could not find CDP page WebSocket target')
  }

  return new Promise((resolve, reject) => {
    const ws = new WebSocket(pageTarget.webSocketDebuggerUrl)
    ws.addEventListener('open', () => {
      ws.send(
        JSON.stringify({
          id: 1,
          method: 'Runtime.evaluate',
          params: { expression, awaitPromise: true, returnByValue: true },
        }),
      )
    })
    ws.addEventListener('message', (event) => {
      const msg = JSON.parse(String(event.data))
      if (msg.id === 1) {
        ws.close()
        if (msg.error) {
          reject(new Error(msg.error.message))
        } else {
          resolve(msg.result?.result?.value)
        }
      }
    })
    ws.addEventListener('error', (err) => {
      reject(err)
    })
  })
}

async function resolveAuthenticatedRoutesForRole(roleKey, authData) {
  const headers = { Authorization: `Bearer ${authData.accessToken}` }

  if (roleKey === 'CUSTOMER') {
    const routes = ['/profile', '/pets', '/cart', '/checkout', '/orders', '/bookings/new', '/bookings']
    const pets = await fetchJsonSafe(`${API_BASE_URL}/pets`, { headers })
    if (pets?.data?.[0]?.id) routes.push(`/pets/${pets.data[0].id}`)
    const orders = await fetchJsonSafe(`${API_BASE_URL}/orders?size=1`, { headers })
    if (orders?.data?.[0]?.code) routes.push(`/orders/${orders.data[0].code}`)
    const bookings = await fetchJsonSafe(`${API_BASE_URL}/bookings?size=1`, { headers })
    if (bookings?.data?.[0]?.code) routes.push(`/bookings/${bookings.data[0].code}`)
    return routes
  }

  if (roleKey === 'ADMIN') {
    return [
      '/admin/dashboard',
      '/admin/users',
      '/admin/services',
      '/admin/branches',
      '/admin/vouchers',
      '/admin/support',
      '/admin/reviews',
      '/admin/theme',
      '/admin/catalog',
      '/admin/inventory',
      '/admin/orders',
      '/admin/bookings',
    ]
  }

  if (roleKey === 'SALES') return ['/admin/pos']
  if (roleKey === 'GROOMER') return ['/staff/bookings']
  if (roleKey === 'SHIPPER') return ['/shipper/orders']
  return []
}

async function runAuthenticatedRoleAudits(tmpDir) {
  const roleCredentials = [
    { role: 'CUSTOMER', email: process.env.LH_CUSTOMER_EMAIL, password: process.env.LH_CUSTOMER_PASSWORD },
    { role: 'ADMIN', email: process.env.LH_ADMIN_EMAIL, password: process.env.LH_ADMIN_PASSWORD },
    { role: 'SALES', email: process.env.LH_SALES_EMAIL, password: process.env.LH_SALES_PASSWORD },
    { role: 'GROOMER', email: process.env.LH_GROOMER_EMAIL, password: process.env.LH_GROOMER_PASSWORD },
    { role: 'SHIPPER', email: process.env.LH_SHIPPER_EMAIL, password: process.env.LH_SHIPPER_PASSWORD },
  ].filter((entry) => entry.email && entry.password)

  if (roleCredentials.length === 0) {
    console.log('[INFO   ] Skipping authenticated role Lighthouse audits (no LH_<ROLE>_EMAIL/PASSWORD env set).')
    return false
  }

  const chromeBin = findChromeBinary()
  if (!chromeBin) {
    console.warn('[WARN   ] Chrome binary not found for authenticated CDP Lighthouse session.')
    return true
  }

  let hasFailure = false
  for (const entry of roleCredentials) {
    const authData = await loginRole(entry.email, entry.password)
    if (!authData?.accessToken) {
      console.error(`[FAIL   ] Login failed for ${entry.role} (${entry.email})`)
      hasFailure = true
      continue
    }

    const routes = await resolveAuthenticatedRoutesForRole(entry.role, authData)
    const userDataDir = fs.mkdtempSync(path.join(tmpDir, `chrome-${entry.role.toLowerCase()}-`))
    const chrome = spawn(
      chromeBin,
      [
        '--headless=new',
        '--no-sandbox',
        `--remote-debugging-port=${CDP_PORT}`,
        `--user-data-dir=${userDataDir}`,
        `${BASE_URL}/login`,
      ],
      { stdio: 'ignore' },
    )

    try {
      await waitForServer(`http://127.0.0.1:${CDP_PORT}/json/version`)
      await wait(600)
      const persistedAuth = JSON.stringify({
        state: {
          accessToken: authData.accessToken,
          refreshToken: authData.refreshToken,
          user: authData.user,
        },
        version: 0,
      })
      await evaluateInCdpPage(
        CDP_PORT,
        BASE_URL,
        `window.localStorage.setItem('petcare-auth', ${JSON.stringify(persistedAuth)}); 'ok'`,
      )

      for (const route of routes) {
        const safeName = `${entry.role.toLowerCase()}${route.replaceAll('/', '_')}`
        const scores = runLighthouse(
          `${BASE_URL}${route}`,
          'desktop',
          path.join(tmpDir, `${safeName}.json`),
          [`--port=${CDP_PORT}`, '--disable-storage-reset'],
        )
        console.log(`[${entry.role.padEnd(7)}] ${route}`, JSON.stringify(scores))
        if (!assertScoresPass(`${entry.role} ${route}`, scores)) {
          hasFailure = true
        }
      }
    } finally {
      chrome.kill('SIGTERM')
      await wait(300)
    }
  }

  return hasFailure
}

async function isServerUp(url) {
  try {
    const res = await fetch(url)
    return res.ok
  } catch {
    return false
  }
}

async function main() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'mochi-lh-'))
  const alreadyUp = await isServerUp(`${BASE_URL}/`)
  const preview = alreadyUp
    ? null
    : spawn('npx', ['vite', 'preview', '--port', String(PREVIEW_PORT), '--strictPort'], {
        stdio: 'ignore',
      })

  let failed = false
  try {
    if (!alreadyUp) {
      await waitForServer(`${BASE_URL}/`)
    }

    const sampleSlug = await discoverSampleProductSlug()
    const mobileRoutes = sampleSlug
      ? [...STOREFRONT_MOBILE_ROUTES, `/products/${sampleSlug}`]
      : STOREFRONT_MOBILE_ROUTES
    const desktopRoutes = sampleSlug
      ? [...PUBLIC_DESKTOP_ROUTES, `/products/${sampleSlug}`]
      : PUBLIC_DESKTOP_ROUTES

    for (const route of mobileRoutes) {
      const safeName = route === '/' ? 'home' : route.replaceAll('/', '_')
      const scores = runLighthouse(
        `${BASE_URL}${route}`,
        'mobile',
        path.join(tmpDir, `${safeName}-mobile.json`),
      )
      console.log(`[MOBILE ] ${route}`, JSON.stringify(scores))
      if (!assertScoresPass(`MOBILE ${route}`, scores)) {
        failed = true
      }
    }

    for (const route of desktopRoutes) {
      const safeName = route === '/' ? 'home' : route.replaceAll('/', '_')
      const scores = runLighthouse(
        `${BASE_URL}${route}`,
        'desktop',
        path.join(tmpDir, `${safeName}-desktop.json`),
      )
      console.log(`[DESKTOP] ${route}`, JSON.stringify(scores))
      if (!assertScoresPass(`DESKTOP ${route}`, scores)) {
        failed = true
      }
    }

    if (await runAuthenticatedRoleAudits(tmpDir)) {
      failed = true
    }
  } finally {
    if (preview) {
      preview.kill('SIGTERM')
    }
    fs.rmSync(tmpDir, { recursive: true, force: true })
  }

  if (failed) {
    process.exitCode = 1
  }
}

main()
