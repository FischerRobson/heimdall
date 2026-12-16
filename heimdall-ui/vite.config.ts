import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// https://vitejs.dev/config/
export default defineConfig(({ command }) => ({
  plugins: [react(), tailwindcss()],
  // the build is served by the host application at <root-path>/heimdall/ (heimdall-core
  // packages dist/ into META-INF/resources/heimdall). Relative asset URLs work whatever
  // the root path or proxy prefix is; the dev server keeps /heimdall/ so its proxy and
  // the page's relative API URLs line up.
  base: command === 'build' ? './' : '/heimdall/',
  server: {
    // only the backend routes go to Quarkus — the UI itself is served by Vite
    // (now also under /heimdall/), so proxying all of /heimdall would hide it
    proxy: {
      '/heimdall/api': {
        target: 'http://localhost:8080',
      },
      '/heimdall/ws': {
        target: 'http://localhost:8080',
        ws: true,
      },
    },
  },
}))
