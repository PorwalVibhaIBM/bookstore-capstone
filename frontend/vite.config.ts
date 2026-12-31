import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// In development the API runs on 127.0.0.1:8080; proxying keeps browser requests same-origin
// so the SameSite=Strict session cookie works without any CORS configuration.
export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1',
    port: 5173,
    proxy: { '/api': 'http://127.0.0.1:8080' },
  },
})
