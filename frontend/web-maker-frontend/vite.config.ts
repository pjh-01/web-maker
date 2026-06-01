import { fileURLToPath, URL } from 'node:url'

import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const profile = env.VITE_ENV_PROFILE === 'prod' ? 'prod' : 'local'
  const previewProxyTarget =
    profile === 'prod'
      ? env.VITE_PROD_API_BASE_URL || env.VITE_LOCAL_API_BASE_URL || 'http://localhost:8123/api'
      : env.VITE_LOCAL_API_BASE_URL || env.VITE_PROD_API_BASE_URL || 'http://localhost:8123/api'

  return {
    plugins: [
      vue(),
      vueDevTools(),
    ],
    server: {
      proxy: {
        // 对话页 iframe 预览与主站同源，便于注入可视化选元素脚本。
        '/__wm_code_output': {
          target: previewProxyTarget,
          changeOrigin: true,
          rewrite: (p) => p.replace(/^\/__wm_code_output/, ''),
          // 避免 dev 代理层或浏览器强缓存生成产物，导致对话更新后 iframe 仍显示旧页面。
          configure: (proxy) => {
            proxy.on('proxyRes', (proxyRes) => {
              proxyRes.headers['cache-control'] =
                'no-store, no-cache, must-revalidate, proxy-revalidate, max-age=0'
              proxyRes.headers['pragma'] = 'no-cache'
              proxyRes.headers['expires'] = '0'
            })
          },
        },
      },
    },
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url))
      },
    },
  }
})
