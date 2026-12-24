import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react-swc'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  plugins: [react(), tailwindcss()],
  esbuild: {
    drop: mode === 'production' ? ['console', 'debugger'] : [],
  },
  build: {
    rollupOptions: {
      output: {
        // Chart.js hanya dipakai dashboard seller: pisahkan agar tidak ikut dimuat pembeli. React diberi chunk
        // sendiri; tanpa itu Rollup ikut memasukkan React (dependensi react-chartjs-2) ke chunk chart.
        manualChunks(id) {
          if (/[\\/]node_modules[\\/](chart\.js|react-chartjs-2|@kurkle)[\\/]/.test(id)) return 'chart'
          if (/[\\/]node_modules[\\/](react|react-dom|scheduler)[\\/]/.test(id)) return 'vendor-react'
        },
      },
    },
  },
  test: {
    environment: 'jsdom',
    setupFiles: 'src/test/setup.js',
  },
}))
