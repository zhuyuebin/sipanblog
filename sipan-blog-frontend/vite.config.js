import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { AntDesignVueResolver } from 'unplugin-vue-components/resolvers'
import path from 'path'

export default defineConfig({
  plugins: [
    vue(),
    vueJsx(),
    AutoImport({
      imports: ['vue', 'vue-router', 'pinia'],
      resolvers: [
        AntDesignVueResolver({
          importStyle: false,
        }),
      ],
      dts: 'src/auto-imports.d.ts',
      eslintrc: {
        enabled: true,
      },
    }),
    Components({
      resolvers: [
        AntDesignVueResolver({
          importStyle: false,
        }),
      ],
      dts: 'src/components.d.ts',
    }),
  ],
  base: '/blog/',  // 部署到 /blog/ 子目录,必须使用绝对路径
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  build: {
    outDir: 'dist',
    assetsDir: 'assets',
    sourcemap: false,  // 生产环境不生成 sourcemap
    minify: 'esbuild',  // 使用 esbuild 压缩（更快，无需额外安装）
    rollupOptions: {
      output: {
        // 优化 chunk 分割，避免循环依赖
        manualChunks: {
          'vue-vendor': ['vue', 'vue-router', 'pinia'],
          'antd-vendor': ['ant-design-vue', '@ant-design/icons-vue'],
          'markdown-vendor': ['markdown-it', 'vditor'],
          'utils-vendor': ['axios', 'dayjs', 'jsencrypt'],
        },
      },
    },
  },
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',  // 使用 IPv4 地址，避免 IPv6 兼容性问题
        changeOrigin: true,
        secure: false,  // 如果是 https 接口，需要配置这个
        ws: true,       // 支持 WebSocket
        // 不需要 rewrite，因为后端接口本身就是 /api 开头
      },
      // 文件访问代理 (用于开发环境)
      '/files': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
        secure: false,
      },
    },
  },
})
