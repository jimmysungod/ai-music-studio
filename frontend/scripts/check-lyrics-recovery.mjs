import { execFile } from 'node:child_process'
import { mkdtempSync, readFileSync, realpathSync, rmSync } from 'node:fs'
import { createServer } from 'node:http'
import { tmpdir } from 'node:os'
import { dirname, join } from 'node:path'
import { promisify } from 'node:util'
import { scores } from './scoreCases.mjs'

// Injected before Vue starts in both Vite and the built page.
function installChecks(samples) {
  const requests = []
  window.fetch = (url, options) => {
    if (!['/api/lyrics/generate', '/api/lyrics/generate/structured', '/api/chords/generate',
      '/api/melodies/generate', '/api/scores/abc'].includes(url)) {
      return Promise.resolve(Response.json({}))
    }
    // Keep aborted requests pending so the test can deliver late responses.
    return new Promise((resolve, reject) => requests.push({
      url, resolve, reject, signal: options.signal, body: JSON.parse(options.body)
    }))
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

    async function checkChords() {
      const switchTo = async id => {
        find('nav [aria-controls="' + id + '"]').click()
        await tick()
      }
      const choose = (selector, value) => {
        find(selector).value = value
        find(selector).dispatchEvent(new Event('change'))
      }
      const startChord = async () => {
        find('#chords button[type=submit]').click()
        await tick()
        check(requests.length === 1 && find('#chords fieldset').disabled, 'chord loading')
        return requests.shift()
      }
      const valid = () => Response.json({
        model: 'mock', schemaVersion: '1.0.0',
        progression: { measures: [{ chords: [
          { root: 'A', quality: 'MINOR', bass: 'C', units: 3 },
          { root: 'D', quality: 'MAJOR', bass: 'A', units: 3 }
        ] }] },
        warnings: [{ code: 'OUT_OF_KEY', path: '/measures/0/chords/1' }]
      })
      const before = find('.lyrics-card').textContent
      await switchTo('chords')
      choose('#tonic', 'A')
      choose('#mode', 'NATURAL_MINOR')
      choose('#meter', '6/8')
      choose('#measure-count', '1')
      const first = await startChord()
      check(first.url === '/api/chords/generate' && first.body.key.tonic === 'A' &&
        first.body.key.mode === 'NATURAL_MINOR' && first.body.meter.numerator === 6 &&
        first.body.meter.denominator === 8 && first.body.measureCount === 1, 'chord request')
      first.resolve(valid())
      await tick()
      const draft = () => find('#chords article').textContent
      const original = draft()
      check(original.includes('Am/C') && original.includes('第一轉位') && original.includes('第二轉位') &&
        original.includes('3/8') && find('#chords mark').parentElement.textContent.includes('D/A'), 'chord layout')
      await switchTo('lyrics')
      check(find('.lyrics-card').textContent === before, 'lyrics lost after page switch')
      await switchTo('chords')
      choose('#meter', '4/4')
      const failed = await startChord()
      failed.resolve(Response.json({ code: 'TRUNCATED' }, { status: 502 }))
      await tick()
      check(draft() === original && find('#chords [role=alert]').textContent.includes('截斷'), 'draft loss')
      choose('#meter', '6/8')
      const old = await startChord()
      find('#chords button[type=button]').click()
      await tick()
      check(old.signal.aborted && draft() === original, 'chord cancel')
      const schedule = window.setTimeout
      window.setTimeout = (fn, ms, ...args) => schedule(fn, ms === 200000 ? 50 : ms, ...args)
      const timed = await startChord()
      window.setTimeout = schedule
      await new Promise(resolve => schedule(resolve, 80))
      check(timed.signal.aborted && find('#chords [role=alert]') && draft() === original, 'chord timeout')
      const retry = await startChord()
      old.reject(new Error('stale'))
      timed.resolve(Response.json({}))
      await tick()
      check(find('#chords fieldset').disabled && !find('#chords [role=alert]'), 'late chord response')
      retry.resolve(valid())
      await tick()
      check(!find('#chords fieldset').disabled && draft() === original && !find('#chords [role=alert]'), 'chord retry')
      choose('#meter', '4/4')
      const startMelody = async () => {
        find('.melody button[type=submit]').click()
        await tick()
        check(requests.length === 1 && requests[0].url === '/api/melodies/generate', 'melody request')
        return requests.shift()
      }
      const melody = await startMelody()
      check(melody.body.context.meter.numerator === 6 && melody.body.progression.measures[0].chords[0].bass === 'C'
        && melody.body.range.lowMidi === 60 && melody.body.range.highMidi === 72, 'melody snapshot')
      const response = () => Response.json({
        model: 'mock', schemaVersion: '1.0.0',
        melody: { measures: [{ events: [
          { type: 'NOTE', pitchClass: 'C', octave: 4, steps: 8 }, { type: 'REST', steps: 4 }
        ] }] },
        warnings: [{ code: 'HELD_NON_CHORD', path: '/measures/0/events/0',
          chordPath: '/progression/measures/0/chords/1' }]
      })
      melody.resolve(response())
      await tick()
      check(find('.melody b').textContent === 'C4' && find('.melody .rest') &&
        find('.melody mark').textContent.includes('和弦 2'), 'melody events')
      const panel = find('.melody')
      panel.style.maxWidth = '280px'
      check([...panel.querySelectorAll('form, li, header')].every(el => el.scrollWidth <= el.clientWidth + 1),
        'narrow melody layout')
      panel.style.maxWidth = ''
      const abc = 'X:1\nT:Untitled\nM:6/8\nL:1/16\nQ:1/4=120\nK:Am\n"Am/C"C6- "D/A"C2 z4 |]\n'
      for (let pass = 0; pass < 2; pass++) {
        find('.score button[type=submit]').click()
        await tick()
        const job = requests.shift()
        check(job?.url === '/api/scores/abc' && job.body.qpm === 120 &&
          JSON.stringify(job.body.request) === JSON.stringify(melody.body) &&
          job.body.melody.measures[0].events[0].pitchClass === 'C', 'score snapshot')
        job.resolve(Response.json({ schemaVersion: '1.0.0', abc }))
        await tick()
        for (let i = 0; i < 100 && find('.score button[type=submit]').disabled; i++) await tick()
        check(document.querySelectorAll('.score-paper svg').length === 1 &&
          find('.score-paper svg path') && !find('.score [role=alert]'), 'ABCJS render ' + pass)
      }
      const scoreButton = () => find('.score button[type=submit]')
      const play = () => find('.transport button')
      check(play().textContent.trim() === '播放', 'unexpected autoplay')
      const audio = window.AudioContext
      window.AudioContext = undefined
      play().click()
      await tick()
      check(find('.transport [role=alert]') && find('.score-paper svg'), 'unsupported audio')
      window.AudioContext = audio
      const fetch = window.fetch
      const open = XMLHttpRequest.prototype.open
      const resourceStart = performance.getEntriesByType('resource').length
      let attempts = 0
      window.fetch = XMLHttpRequest.prototype.open = () => {
        attempts++
        throw new Error('offline')
      }
      play().click()
      for (let i = 0; i < 100; i++) {
        await tick()
        if (!play().disabled) break
      }
      check(play().textContent.trim() === '暫停', 'playback ' + find('.transport').textContent)
      play().click()
      await tick()
      check(play().textContent.trim() === '繼續', 'pause')
      play().click()
      await tick()
      check(play().textContent.trim() === '暫停', 'resume')
      find('.transport button:nth-child(2)').click()
      await tick()
      check(play().textContent.trim() === '播放', 'stop')
      window.fetch = fetch
      XMLHttpRequest.prototype.open = open
      const resources = performance.getEntriesByType('resource').slice(resourceStart)
      check(!attempts && resources.every(r => new URL(r.name).origin === location.origin),
        'network during local playback')
      scoreButton().click()
      await tick()
      requests.shift().resolve(Response.json({ schemaVersion: '2.0.0', abc }))
      await tick()
      check(find('.score [role=alert]') && find('.score-paper svg'), 'score retry lost previous result')
      const speed = find('.score input')
      speed.value = '0'
      speed.dispatchEvent(new Event('input'))
      await tick()
      check(scoreButton().disabled && speed.getAttribute('aria-invalid') === 'true' &&
        document.getElementById(speed.getAttribute('aria-describedby'))?.role === 'alert', 'tempo error description')
      speed.value = '96'
      speed.dispatchEvent(new Event('input'))
      await tick()
      check(!find('.score-paper') && !find('.score [role=alert]'), 'stale tempo display')
      scoreButton().click()
      await tick()
      const lateScore = requests.shift()
      check(lateScore.body.qpm === 96, 'edited tempo')
      const stale = await startMelody()
      choose('#meter', '6/8')
      const long = await startChord()
      const entry = { root: 'F#', quality: 'MINOR', bass: 'C#', units: 3 }
      long.resolve(Response.json({
        model: 'mock', schemaVersion: '1.0.0', warnings: [],
        progression: { measures: [{ chords: [entry, entry] }] }
      }))
      await tick()
      check(stale.signal.aborted, 'melody was not cancelled')
      check(lateScore.signal.aborted, 'score was not cancelled')
      lateScore.resolve(Response.json({ schemaVersion: '1.0.0', abc: abc.replace('120', '96') }))
      await tick()
      check(!find('.score-paper'), 'stale score after chord change')
      stale.resolve(response())
      await tick()
      check(!find('.melody article'), 'old melody survived chord replacement')
      check(draft().includes('F#m/C#') && !find('#chords mark'), 'replace warning on success')

      choose('#measure-count', '8')
      const eight = await startChord()
      const chords = await valid().json()
      chords.progression.measures = Array(8).fill(chords.progression.measures[0])
      eight.resolve(Response.json(chords))
      await tick()
      const next = await startMelody()
      const notes = await response().json()
      notes.melody.measures = Array(8).fill(notes.melody.measures[0])
      next.resolve(Response.json(notes))
      await tick()
      const bar = abc.split('\n')[6]
      const full = abc.replace(bar, (bar.slice(0, -1) + '\n').repeat(7) + bar)
      const show = async text => {
        scoreButton().focus()
        scoreButton().click()
        await tick()
        check(document.activeElement === find('.score form button[type=button]') &&
          find('.score [aria-busy=true]') && find('.score [role=status]').textContent, 'busy state and cancel focus')
        requests.shift().resolve(Response.json({ schemaVersion: '1.0.0', abc: text }))
        await tick()
        for (let i = 0; i < 100 && scoreButton().disabled; i++) await tick()
        check(document.activeElement === scoreButton() && find('.score [aria-busy=false]'), 'score focus recovery')
      }
      await show('invalid')
      check(find('.score [role=alert]') && !find('.score-paper'), 'invalid ABC accepted')
      for (const sample of samples) {
        await show(sample.replace(/Q:1\/4=\d+/, 'Q:1/4=' + find('.score input').value))
        const svg = find('.score-paper svg')
        check(svg?.querySelector('path') && !find('.score [role=alert]'),
          'B07 SVG ' + sample.replaceAll('\n', ' '))
        if (sample.includes('Dm/F')) check(svg.textContent.includes('Dm/F'), 'inversion label')
      }
      // Simulate a renderer that produced no usable SVG on the first attempt.
      const query = Element.prototype.querySelector
      try {
        Element.prototype.querySelector = function (selector) {
          if (selector === 'svg' && this.classList.contains('score-paper')) return null
          return query.call(this, selector)
        }
        await show(full)
      } finally {
        Element.prototype.querySelector = query
      }
      check(find('.score [role=alert]') && scoreButton().textContent.includes('重試'), 'render failure recovery')
      await show(full)
      const box = find('.score-viewport')
      const svg = find('.score-paper svg')
      check(box?.tabIndex === 0 && box.role === 'region' && svg &&
        find('.score [role=status]').textContent.includes('8 小節'), 'eight-bar score status')
      const initialWidth = svg.getBoundingClientRect().width
      check(initialWidth >= 470, 'staff too small')
      const zoom = find('[aria-label="放大樂譜"]')
      for (let i = 0; i < 4; i++) {
        zoom.click()
        await tick()
      }
      check(zoom.disabled && svg.getBoundingClientRect().width >= 1.95 * initialWidth &&
        box.scrollHeight > box.clientHeight && box.scrollWidth > box.clientWidth &&
        document.documentElement.scrollWidth <= window.innerWidth, 'score zoom or overflow')
      box.focus()
      const key = key => box.dispatchEvent(new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true }))
      key('ArrowRight')
      check(document.activeElement === box && box.scrollLeft > 0, 'keyboard horizontal scroll')
      key('End')
      check(box.scrollTop > 0, 'keyboard end')
      key('Home')
      check(box.scrollLeft === 0 && box.scrollTop === 0, 'keyboard home')
      await switchTo('lyrics')
      await switchTo('chords')
      check(svg === find('.score-paper svg') && svg.getBoundingClientRect().width > 0 &&
        document.querySelectorAll('.score-paper svg').length === 1, 'lost score on navigation')
      find('.score .tools button:last-child').click()
      await tick()
      check(Math.abs(svg.getBoundingClientRect().width - initialWidth) < 1 && !requests.length,
        'zoom reset should reuse the score')
      check(document.documentElement.scrollWidth <= window.innerWidth &&
        [...document.querySelectorAll('#chords .entry, #chords li, #chords fieldset')].every(
          el => el.scrollWidth <= el.clientWidth + 1), 'chord layout overflow at ' + window.innerWidth)
    }

    async function checkOptions() {
      const panel = find('.lyrics-card details')
      const fields = [...panel.querySelectorAll('input')]
      const mode = panel.querySelector('select')
      const keys = ['temperature', 'topK', 'topP', 'seed', 'numPredict', 'numCtx']
      const values = [0, 100, 0.9, 0, 512, 4096]
      const set = (index, value) => {
        fields[index].value = value
        fields[index].dispatchEvent(new Event('input'))
      }
      async function choose(value) {
        mode.value = value
        mode.dispatchEvent(new Event('change'))
        await tick()
      }
      check(!panel.open && fields.length === keys.length && mode.value === 'custom', 'panel defaults')
      const initial = await start()
      check(initial.url === '/api/lyrics/generate', 'plain default')
      const base = initial.body
      check(Object.keys(base).sort().join() === 'genre,language,mood,theme', 'four-field request')
      initial.resolve(success('original'))
      await tick()
      async function verify(options, message) {
        const request = await start()
        const expected = { ...base, ...options }
        check(Object.keys(request.body).length === Object.keys(expected).length &&
          Object.entries(expected).every(([key, value]) => request.body[key] === value), message)
        request.resolve(success('verified'))
        await tick()
      }
      panel.open = true
      for (let mask = 0; mask < 64; mask++) {
        const options = {}
        keys.forEach((key, i) => {
          if (mask & (1 << i)) options[key] = values[i]
          set(i, options[key] ?? '')
        })
        await tick()
        await verify(options, 'option mask ' + mask)
      }
      for (const [name, temperature] of [['stable', 0.3], ['balanced', 0.7], ['creative', 1]]) {
        await choose(name)
        check(fields.map(input => input.value).join() === [temperature, 20, 0.8, 0, 512, 4096].join(), name)
        panel.open = false
        await verify({ temperature, topK: 20, topP: 0.8, seed: 0, numPredict: 512, numCtx: 4096 }, name)
        panel.open = true
      }
      await choose('custom')
      await verify({ temperature: 1, topK: 20, topP: 0.8, seed: 0, numPredict: 512, numCtx: 4096 }, 'custom')
      for (const [index, value] of [3, 1.5, 0, -1, 1025, 1023].entries()) {
        await choose('balanced')
        set(index, value)
        panel.open = false
        await tick()
        check(mode.value === 'custom' && find('.lyrics-card button[type=submit]').disabled &&
          fields[index].getAttribute('aria-invalid') === 'true', 'blocked ' + keys[index])
        panel.open = true
        set(index, values[index])
      }
      set(3, -1)
      await tick()
      panel.querySelector('button').click()
      await tick()
      check(!requests.length && lyrics() === 'verified' && mode.value === 'custom' &&
        fields.every(input => input.value === ''), 'reset')
      panel.open = false
      await verify({}, 'reset payload')
    }

    async function checkStructured() {
      const select = (field, value) => {
        field.value = value
        field.dispatchEvent(new Event('change'))
      }
      const format = find('#lyrics-format')
      select(format, 'structured')
      select(find('.lyrics-card details select'), 'balanced')
      const fields = document.querySelectorAll('.lyrics-card details input')
      for (const [index, value] of [0, 512, 4096].entries()) {
        fields[index + 3].value = value
        fields[index + 3].dispatchEvent(new Event('input'))
      }
      const response = title => Response.json({
        model: 'mock', schemaVersion: '1.0.0',
        lyrics: { title, sections: ['verse', 'chorus', 'verse', 'chorus', 'bridge'].map(type =>
          ({ type, lines: ['<b>text</b>', 'two', 'three', 'four'] })) }
      })
      const title = () => find('.structured-lyrics h4')?.textContent
      for (const [language, headings] of [
        ['繁體中文', '主歌一,副歌,主歌二,副歌,橋段'],
        ['English', 'Verse 1,Chorus,Verse 2,Chorus,Bridge'],
        ['日本語', 'Aメロ1,サビ,Aメロ2,サビ,Cメロ']
      ]) {
        find('input[value="' + language + '"]').click()
        await tick()
        const request = await start()
        check(request.url === '/api/lyrics/generate/structured' && request.body.language === language &&
          request.body.temperature === 0.7 && request.body.topK === 20 && request.body.topP === 0.8 &&
          request.body.seed === 0 && request.body.numPredict === 512 && request.body.numCtx === 4096 &&
          Object.keys(request.body).length === 10, 'structured payload')
        find('input[value="繁體中文"]').click()
        select(format, 'plain')
        request.resolve(response(language))
        await tick()
        const article = find('.structured-lyrics')
        check(title() === language && article.querySelectorAll('p').length === 20 &&
          !article.querySelector('b') && article.querySelector('p').textContent === '<b>text</b>' &&
          [...article.querySelectorAll('h5')].map(h => h.textContent).join() === headings, 'layout ' + language)
        select(format, 'structured')
      }
      for (const failed of [new Response('', { status: 502 }), success('invalid')]) {
        const attempt = await start()
        attempt.resolve(failed)
        await tick()
        check(alert() && title() === '日本語', 'preserve structured result')
      }
      const stale = await start()
      cancel().click()
      await tick()
      check(stale.signal.aborted && title() === '日本語', 'structured cancel')
      const retry = await start()
      retry.resolve(response('retry'))
      await tick()
      check(!alert() && title() === 'retry', 'structured retry')
      select(format, 'plain')
      const plain = await start()
      plain.resolve(success('plain again'))
      await tick()
      stale.resolve(response('late'))
      await tick()
      check(plain.url === '/api/lyrics/generate' && !title() && lyrics() === 'plain again', 'cross-format recovery')
    }

    try {
      find('#theme').value = 'recovery'
      find('#theme').dispatchEvent(new Event('input'))
      await tick()
      await checkOptions()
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
      await checkStructured()
      await checkChords()
      document.title = 'PASS'
    } catch (error) {
      document.title = 'FAIL ' + error.message
    }
  })
}

const dev = process.argv.includes('--dev')
const fixtures = JSON.stringify(scores.map(score => score.abc))
const inject = html => html.replace('<head>', () =>
  '<head><script>(' + installChecks + ')(' + fixtures + ')</script>')
const dist = new URL('../dist/', import.meta.url)
const page = dev ? null : inject(readFileSync(new URL('index.html', dist), 'utf8'))
const vite = dev && await (await import('vite')).createServer({
  server: { host: '127.0.0.1', port: 0, strictPort: false, hmr: false },
  plugins: [{ name: 'browser-checks', transformIndexHtml: inject }]
})
const server = dev ? vite.httpServer : createServer((req, res) => {
  if (req.url === '/') return res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' }).end(page)
  if (!/^\/assets\/[\w-]+\.(js|css)$/.test(req.url)) return res.writeHead(404).end()
  res.setHeader('Content-Type', req.url.endsWith('.js') ? 'text/javascript' : 'text/css')
  res.end(readFileSync(new URL(req.url.slice(1), dist)))
})

const temp = realpathSync(tmpdir())
const profile = mkdtempSync(join(temp, 'lyrics-recovery-'))
try {
  if (dev) await vite.listen()
  else await new Promise(resolve => server.listen(0, '127.0.0.1', resolve))
  const edge = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
  for (const width of [390, 1280]) {
    const { stdout } = await promisify(execFile)(edge, [
      '--headless', '--autoplay-policy=no-user-gesture-required',
      '--disable-gpu', '--no-first-run', '--user-data-dir=' + profile,
      '--window-size=' + width + ',900', '--virtual-time-budget=12000',
      '--dump-dom', 'http://127.0.0.1:' + server.address().port
    ], { timeout: 20000, windowsHide: true })
    const title = stdout.match(/<title>(.*?)<\/title>/)?.[1]
    if (title !== 'PASS') throw new Error(title || 'Browser test did not finish')
    console.log('PASS', dev ? 'vite' : 'dist', width, 'lyrics, chords, melody snapshot, ABCJS SVG, layout, navigation and recovery')
  }
} finally {
  if (dev) await vite.close()
  else server.close()
  if (dirname(profile) === temp && realpathSync(profile) === profile) {
    rmSync(profile, { recursive: true, maxRetries: 5, retryDelay: 200 })
  }
}
