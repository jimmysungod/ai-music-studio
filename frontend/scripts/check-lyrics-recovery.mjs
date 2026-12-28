import { execFile } from 'node:child_process'
import { mkdtempSync, readFileSync, realpathSync, rmSync } from 'node:fs'
import { createServer } from 'node:http'
import { tmpdir } from 'node:os'
import { dirname, join } from 'node:path'
import { promisify } from 'node:util'

// This function runs in the built page before Vue starts.
function installChecks() {
  const requests = []
  window.fetch = (url, options) => {
    if (url !== '/api/lyrics/generate') return Promise.resolve(Response.json({}))
    // Keep aborted requests pending so the test can deliver late responses.
    return new Promise((resolve, reject) => requests.push({ resolve, reject, signal: options.signal }))
  }
  window.addEventListener('load', async () => {
    const find = selector => document.querySelector(selector)
    const tick = () => new Promise(resolve => setTimeout(resolve, 20))
    const check = (condition, message) => {
      if (!condition) throw new Error(message)
    }
    const alert = () => find('.lyrics-card > [role=alert]')
    const cancel = () => find('.lyrics-card form button[type=button]')
    const lyrics = () => find('.lyrics').textContent.trim()
    const success = (text, truncated = false) => Response.json({
      model: 'mock', lyrics: text, generation: { truncated }
    })
    async function start() {
      find('.lyrics-card button[type=submit]').click()
      await tick()
      check(requests.length === 1 && cancel(), 'generation did not start')
      return requests.shift()
    }

    try {
      find('#theme').value = 'recovery'
      find('#theme').dispatchEvent(new Event('input'))
      await tick()
      const initial = await start()
      initial.resolve(success('previous', true))
      await tick()
      for (const status of [400, 500, 502, 503, 504, 'offline', 'invalid', 'empty']) {
        const request = await start()
        if (status === 'offline') request.reject(new TypeError('offline'))
        else if (status === 'invalid') request.resolve(new Response('{'))
        else if (status === 'empty') request.resolve(success(' '))
        else request.resolve(new Response('', { status }))
        await tick()
        check(alert() && !cancel() && lyrics() === 'previous' && find('.result [role=status]'),
          'failed to preserve result after ' + status)
      }
      const old = await start()
      cancel().click()
      await tick()
      check(old.signal.aborted && !alert() && lyrics() === 'previous', 'cancel')
      const retry = await start()
      old.resolve(success('stale'))
      await tick()
      check(cancel() && lyrics() === 'previous', 'late success unlocked the retry')
      cancel().click()
      await tick()
      const current = await start()
      current.resolve(success('latest'))
      await tick()
      retry.reject(new Error('late failure'))
      await tick()
      check(!alert() && lyrics() === 'latest' && !find('.result [role=status]'), 'late failure')

      const schedule = window.setTimeout
      window.setTimeout = (fn, ms, ...args) => schedule(fn, ms === 200000 ? 50 : ms, ...args)
      const timed = await start()
      window.setTimeout = schedule
      await new Promise(resolve => schedule(resolve, 80))
      check(timed.signal.aborted && alert() && !cancel() && lyrics() === 'latest', 'timeout')
      const final = await start()
      final.resolve(success('recovered'))
      await tick()
      timed.resolve(success('expired'))
      await tick()
      check(!alert() && !cancel() && lyrics() === 'recovered', 'recovery')
      document.title = 'PASS'
    } catch (error) {
      document.title = 'FAIL ' + error.message
    }
  })
}

const dist = new URL('../dist/', import.meta.url)
const page = readFileSync(new URL('index.html', dist), 'utf8')
  .replace('<head>', () => '<head><script>(' + installChecks + ')()</script>')
const server = createServer((req, res) => {
  if (req.url === '/') return res.end(page)
  if (!/^\/assets\/[\w-]+\.(js|css)$/.test(req.url)) return res.writeHead(404).end()
  res.setHeader('Content-Type', req.url.endsWith('.js') ? 'text/javascript' : 'text/css')
  res.end(readFileSync(new URL(req.url.slice(1), dist)))
})

const temp = realpathSync(tmpdir())
const profile = mkdtempSync(join(temp, 'lyrics-recovery-'))
try {
  await new Promise(resolve => server.listen(0, '127.0.0.1', resolve))
  const edge = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
  const { stdout } = await promisify(execFile)(edge, [
    '--headless', '--disable-gpu', '--no-first-run', '--user-data-dir=' + profile,
    '--virtual-time-budget=5000', '--dump-dom', 'http://127.0.0.1:' + server.address().port
  ], { timeout: 20000, windowsHide: true })
  const title = stdout.match(/<title>(.*?)<\/title>/)?.[1]
  if (title !== 'PASS') throw new Error(title || 'Browser test did not finish')
  console.log('PASS lyrics recovery')
} finally {
  server.close()
  if (dirname(profile) === temp && realpathSync(profile) === profile) {
    rmSync(profile, { recursive: true, maxRetries: 5, retryDelay: 200 })
  }
}
