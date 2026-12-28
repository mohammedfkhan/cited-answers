import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react()],
  // In development, send API calls to the backend so the browser sees one origin.
  server: { proxy: { '/api': 'http://localhost:8080' } },
  // jsdom simulates a browser page for the tests.
  test: { environment: 'jsdom' },
})
