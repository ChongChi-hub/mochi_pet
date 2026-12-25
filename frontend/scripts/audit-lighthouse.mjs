import { execFileSync, spawn } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

const PREVIEW_PORT = Number(process.env.LH_PORT || 4173)
const BASE_URL = `http://localhost:${PREVIEW_PORT}`
const PUBLIC_ROUTES = [
  '/',
  '/products',
  '/services',
  '/login',
  '/register',
  '/forgot-password',
  '/reset-password',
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

function runLighthouse(url, preset, outPath) {
  const args = [
    '--yes',
    'lighthouse',
    url,
    '--output=json',
    `--output-path=${outPath}`,
    '--chrome-flags=--headless=new --no-sandbox',
    '--quiet',
  ]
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

async function main() {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'mochi-lh-'))
  const preview = spawn('npx', ['vite', 'preview', '--port', String(PREVIEW_PORT), '--strictPort'], {
    stdio: 'ignore',
  })

  let failed = false
  try {
    await waitForServer(`${BASE_URL}/`)
    const homeMobile = runLighthouse(`${BASE_URL}/`, 'mobile', path.join(tmpDir, 'home-mobile.json'))
    console.log('[MOBILE ] /', JSON.stringify(homeMobile))
    if (
      homeMobile.performance < 95 ||
      homeMobile.accessibility < 100 ||
      homeMobile.bestPractices < 100 ||
      homeMobile.seo < 100 ||
      homeMobile.agenticBrowsing < 100
    ) {
      failed = true
    }

    for (const route of PUBLIC_ROUTES) {
      const safeName = route === '/' ? 'home' : route.replaceAll('/', '_')
      const scores = runLighthouse(
        `${BASE_URL}${route}`,
        'desktop',
        path.join(tmpDir, `${safeName}-desktop.json`),
      )
      console.log(`[DESKTOP] ${route}`, JSON.stringify(scores))
      if (
        scores.performance < 95 ||
        scores.accessibility < 100 ||
        scores.bestPractices < 100 ||
        scores.seo < 100 ||
        scores.agenticBrowsing < 100
      ) {
        failed = true
      }
    }
  } finally {
    preview.kill('SIGTERM')
    fs.rmSync(tmpDir, { recursive: true, force: true })
  }

  if (failed) {
    process.exitCode = 1
  }
}

main()
