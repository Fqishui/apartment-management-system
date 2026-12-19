import { defineConfig } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

// 业主端 H5 演示服务，端口与电脑端后台（5173）错开
export default defineConfig({
  plugins: [uni()],
  server: {
    port: 5174,
    host: '127.0.0.1'
  }
})
