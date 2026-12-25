import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  build: {
    sourcemap: true,
    rollupOptions: {
      output: {
        manualChunks: {
          'react-vendor': ['react', 'react-dom', 'react-router-dom'],
          'query-vendor': ['@tanstack/react-query', 'axios', 'zustand'],
          'charts-vendor': ['recharts'],
          'maps-vendor': ['leaflet'],
          'realtime-vendor': ['@stomp/stompjs'],
        },
      },
    },
  },
  test: {
    environment: 'jsdom',
    globals: true,
  },
})
