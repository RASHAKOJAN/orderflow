import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// The dev server forwards /api/* to the two backend services. The browser only
// ever talks to localhost:5173, so there is no cross-origin request and no CORS
// configuration needed on the Spring side.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api/orders': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
      '/api/inventory': {
        target: 'http://localhost:8081',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, ''),
      },
    },
  },
})
