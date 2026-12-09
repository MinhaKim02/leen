import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// /api 로 시작하는 요청은 스프링 서버(8080)로 넘긴다.
// 덕분에 React 코드에서는 fetch('/api/analyze')처럼 짧게 쓰고, CORS 설정도 필요 없다.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
