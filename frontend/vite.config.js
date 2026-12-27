import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// 開発時は /api を Spring Boot（8080番）へ中継する
export default defineConfig({
  plugins: [react()],
  test: { environment: 'jsdom' },
  server: { port: 5173, strictPort: true, proxy: { '/api': process.env.API_TARGET ?? 'http://localhost:8080' } },
});
