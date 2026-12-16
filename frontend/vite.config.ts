import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig(({ mode }) => {
  const isStaging = mode === 'staging'
  const isProd = mode === 'production'

  return {
    plugins: [
      react(),
      VitePWA({
        registerType: 'autoUpdate',
        includeAssets: ['icon.svg', 'robots.txt'],
        manifest: {
          name: isStaging ? 'MagnetixDIAN Staging' : 'MagnetixDIAN',
          short_name: isStaging ? 'MagnetixDIAN Stg' : 'MagnetixDIAN',
          description: isStaging
            ? 'Entorno de pruebas - Información exógena DIAN, RADIAN y facturación electrónica'
            : 'Información exógena DIAN, RADIAN y facturación electrónica en un solo lugar.',
          id: '/',
          start_url: '/',
          scope: '/',
          display: 'standalone',
          orientation: 'portrait-primary',
          background_color: '#FFFFFF',
          theme_color: '#0E5C55',
          lang: 'es',
          icons: [
            {
              src: '/icon.svg',
              sizes: 'any',
              type: 'image/svg+xml',
              purpose: 'any'
            },
            {
              src: '/icon.svg',
              sizes: 'any',
              type: 'image/svg+xml',
              purpose: 'maskable'
            }
          ],
          categories: ['business', 'finance', 'productivity'],
          screenshots: [],
          shortcuts: [
            {
              name: 'Facturación',
              short_name: 'Facturar',
              description: 'Crear factura electrónica',
              url: '/app/facturacion',
              icons: [{ src: '/icon.svg', sizes: '192x192' }]
            },
            {
              name: 'Dashboard',
              short_name: 'Dashboard',
              description: 'Ver KPIs y métricas',
              url: '/app',
              icons: [{ src: '/icon.svg', sizes: '192x192' }]
            },
            {
              name: 'RADIAN',
              short_name: 'RADIAN',
              description: 'Documentos RADIAN',
              url: '/app/radian',
              icons: [{ src: '/icon.svg', sizes: '192x192' }]
            }
          ]
        },
        workbox: {
          globPatterns: ['**/*.{js,css,html,ico,png,svg,woff2,json}'],
          runtimeCaching: [
            {
              urlPattern: ({ url }) => url.pathname.startsWith('/api/') && !url.pathname.startsWith('/api/auth/'),
              handler: 'NetworkFirst',
              options: {
                cacheName: 'magnetixdian-api',
                expiration: {
                  maxEntries: 200,
                  maxAgeSeconds: 60 * 60 * 24 // 24 horas
                },
                networkTimeoutSeconds: 10,
                cacheableResponse: {
                  statuses: [0, 200]
                }
              }
            },
            {
              urlPattern: ({ url }) => url.pathname.startsWith('/api/auth/'),
              handler: 'NetworkOnly'
            },
            {
              urlPattern: ({ url }) => url.pathname.match(/\.(?:png|jpg|jpeg|svg|webp|ico)$/),
              handler: 'CacheFirst',
              options: {
                cacheName: 'magnetixdian-images',
                expiration: {
                  maxEntries: 100,
                  maxAgeSeconds: 60 * 60 * 24 * 30 // 30 días
                }
              }
            },
            {
              urlPattern: ({ url }) => url.pathname.match(/\.(?:js|css)$/),
              handler: 'StaleWhileRevalidate',
              options: {
                cacheName: 'magnetixdian-assets',
                expiration: {
                  maxEntries: 50,
                  maxAgeSeconds: 60 * 60 * 24 * 7 // 7 días
                }
              }
            }
          ],
          cleanupOutdatedCaches: true,
          skipWaiting: true,
          clientsClaim: true
        },
        devOptions: {
          enabled: true,
          type: 'module'
        }
      })
    ],
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
    preview: {
      port: 4173,
      proxy: {
        '/api': {
          target: 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
    build: {
      outDir: 'dist',
      chunkSizeWarningLimit: 900,
      sourcemap: !isProd,
    },
    define: {
      'import.meta.env.APP_ENV': JSON.stringify(mode),
    },
  }
})