import { defineConfig } from 'vite'
import { readFileSync } from 'node:fs'
import vue from '@vitejs/plugin-vue'

// 文档只从仓库 docs 读取。开发服务与打包产物使用相同的公开地址。
const guides = new Map([
  ['核心能力.html', 'docs/capabilities.html'],
  ['客户端接入指南.html', 'docs/integration.html']
])

function renderGuide(name) {
  const html = readFileSync(new URL('../docs/' + name, import.meta.url), 'utf8')
  return html.replace(/<a href="([^"]+)">([^<]+)<\/a>/g, (anchor, href, label) => {
    if (href.startsWith('#')) return anchor
    const page = guides.get(href)
    if (page) return '<a href="' + page.split('/').pop() + '">' + label + '</a>'
    // 离线版能打开仓库文件。控制台仅标明对应路径，避免链接到不存在的线上源码。
    const path = href.startsWith('../') ? href.slice(3) : 'docs/' + href
    return label + '（仓库 <code>' + path + '</code>）'
  })
}

function consoleGuides() {
  return {
    name: 'kaer-console-guides',
    configureServer(server) {
      for (const [name, page] of guides) {
        server.middlewares.use('/' + page, (req, res) => {
          res.setHeader('Content-Type', 'text/html; charset=utf-8')
          res.end(renderGuide(name))
        })
      }
    },
    generateBundle() {
      for (const [name, page] of guides) {
        this.emitFile({ type: 'asset', fileName: page, source: renderGuide(name) })
      }
    }
  }
}

const proxy = { '/api': { target: process.env.KAER_API_ORIGIN || 'http://127.0.0.1:8080' } }
export default defineConfig({
  build: { outDir: 'src/main/resources/static', emptyOutDir: true },
  plugins: [vue(), consoleGuides()],
  server: { host: '127.0.0.1', port: 5173, strictPort: true, proxy },
  preview: { host: '127.0.0.1', port: 5173, strictPort: true, proxy }
})
