import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 通道 1 固定 5170；接口与静态资源都代理到本通道后端 8080
// 端口冲突时可用 VITE_API_TARGET 临时指向别的后端做本地验证，默认仍是 8080
const API_TARGET = process.env.VITE_API_TARGET || 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [vue()],
  server: {
    // 显式绑到 IPv4：本机 Chrome / CDP 只测 127.0.0.1，绑 ::1 会连不上
    host: '127.0.0.1',
    port: 5170,
    strictPort: true,
    proxy: {
      '/api': { target: API_TARGET, changeOrigin: true },
      '/uploads': { target: API_TARGET, changeOrigin: true }
    }
  }
})
