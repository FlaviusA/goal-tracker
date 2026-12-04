import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// În dezvoltare, cererile către /api (și consola H2) sunt redirecționate către backend-ul Spring Boot.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
      '/h2-console': 'http://localhost:8080',
    },
  },
})
