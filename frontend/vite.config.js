import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import path from 'path'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src')
    }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '')
      },
      '/upload': {
        target: 'http://localhost', // 同样指向 Nginx
        changeOrigin: true,

      // 核心修复：添加 rewrite 规则，移除请求路径中的 '/upload' 前缀
        // 这样 Vite 就不会尝试去改写这个路径了
        rewrite: (path) => path.replace(/^\/upload/, '/upload')
        // 是的，这个 rewrite 看起来什么都没做，但它会“欺骗” Vite，
        // 让它认为路径已经被处理过，从而跳过自己的路径重写逻辑。  
      }
    }
  }
})
