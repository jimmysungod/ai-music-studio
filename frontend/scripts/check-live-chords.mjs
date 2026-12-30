// Run from frontend with the local backend on :8080. Uses real model requests.
import { spawn } from 'node:child_process'
import { once } from 'node:events'
import { mkdtempSync, realpathSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { dirname, join } from 'node:path'
import { createServer } from 'vite'

// Executed only in this test's isolated browser page.
async function checkPage(reportUrl, extended, melodies, scores) {
  const find = selector => document.querySelector(selector)
  const check = (ok, message) => { if (!ok) throw new Error(message) }
  const wait = async condition => {
    const start = performance.now()
    while (!condition()) {
      check(performance.now() - start < 205000, 'UI timeout')
      await new Promise(resolve => setTimeout(resolve, 50))
    }
  }
  const choose = (selector, value) => {
    const field = find(selector)
    field.value = value
    field.dispatchEvent(new Event('change'))
  }
  const send = window.fetch.bind(window)
  const report = message => send(reportUrl, { method: 'POST', body: message })
  let reply
  let hold
  let injectFailure = false
  window.fetch = async (url, options) => {
    if (!['/api/lyrics/generate', '/api/chords/generate', '/api/melodies/generate',
      '/api/scores/abc'].includes(url)) return send(url, options)
    const request = JSON.parse(options.body)
    if (injectFailure && url === '/api/chords/generate') {
      request.measureCount = 9
      options = { ...options, body: JSON.stringify(request) }
    }
    const start = performance.now()
    const response = await send(url, options)
    reply = { request, status: response.status, data: await response.clone().json(),
      ms: Math.round(performance.now() - start) }
    if (hold && url === '/api/melodies/generate') {
      // Delay delivery only after the real API has finished.
      hold.received = { ...reply, signal: options.signal }
      await hold.release.promise
    }
    return response
  }
  async function submit(panel) {
    reply = null
    const button = find(panel + ' button[type=submit]')
    check(button && !button.disabled, 'submit unavailable ' + panel)
    button.click()
    await wait(() => reply && !button.disabled)
    return reply
  }
  const navigate = async id => {
    find('nav [aria-controls="' + id + '"]').click()
    await wait(() => find('#' + id).getClientRects().length)
  }
  function pitch(name) {
    return { C: 0, D: 2, E: 4, F: 5, G: 7, A: 9, B: 11 }[name[0]] +
      (name.endsWith('#') ? 1 : name.endsWith('b') ? -1 : 0)
  }
  const totals = { chords: 0, first: 0, second: 0, warnings: 0, multiBar: 0, mixed: 0 }
  async function generate(tonic, mode, meter, count) {
    choose('#tonic', tonic)
    choose('#mode', mode)
    choose('#meter', meter)
    choose('#measure-count', count)
    await Promise.resolve()
    const { request, status, data, ms } = await submit('#chords')
    const label = [tonic, mode, meter, count].join(' ')
    check(status === 200, label + ' HTTP ' + status + ' ' + data.code)
    check(!find('#chords [role=alert]'), 'unexpected alert')
    const [n, d] = meter.split('/').map(Number)
    check(request.key.tonic === tonic && request.key.mode === mode && request.measureCount === count &&
      request.meter.numerator === n && request.meter.denominator === d, 'request mismatch')
    const bars = document.querySelectorAll('#chords .bars li')
    const summary = find('#chords .summary').textContent
    check(summary.includes(tonic) && summary.includes(meter) &&
      summary.includes(mode === 'MAJOR' ? '大調' : '自然小調'), 'incorrect summary')
    check(data.model === 'qwen3:4b-instruct' && find('#chords small').textContent.includes(data.model) &&
      data.schemaVersion === '1.0.0' && bars.length === count && data.progression.measures.length === count,
      'model, version or measure mismatch')
    const warnings = new Set(data.warnings.map(w => w.path))
    let first = 0
    let second = 0
    let total = 0
    data.progression.measures.forEach(({ chords }, i) => {
      const cells = bars[i].querySelectorAll('.entry')
      check(cells.length === chords.length && chords.reduce((sum, c) => sum + c.units, 0) === n, 'bar ' + i)
      chords.forEach(({ root, quality, bass, units }, j) => {
        total++
        const minor = quality === 'MINOR'
        const offset = (pitch(bass) - pitch(root) + 24) % 12
        const position = { 0: '原位', [minor ? 3 : 4]: '第一轉位', 7: '第二轉位' }[offset]
        const symbol = root + (minor ? 'm' : '') + (root === bass ? '' : '/' + bass)
        const cell = cells[j]
        if (offset === 7) second++
        else if (offset) first++
        check(position && cell.querySelector('strong').textContent === symbol &&
          cell.textContent.includes(position) && cell.textContent.includes('時值 ' + units + '/' + d),
          'wrong chord at ' + i + '/' + j)
        check(!!cell.querySelector('mark') === warnings.delete('/measures/' + i + '/chords/' + j),
          'warning location ' + i + '/' + j)
      })
    })
    check(!warnings.size && document.querySelectorAll('#chords mark').length === data.warnings.length,
      'warning count')
    totals.chords += total
    totals.first += first
    totals.second += second
    totals.warnings += data.warnings.length
    if (count > 1) {
      totals.multiBar++
      if ([total - first - second, first, second].filter(n => n > 0).length > 1) totals.mixed++
    }
    await report(label + ' 200 ms=' + ms + ' chords=' + total + ' first=' + first + ' second=' + second +
      ' warnings=' + data.warnings.length)
    return { context: request, progression: data.progression }
  }

  async function melody(snapshot, lowMidi, highMidi) {
    for (const [selector, value] of [['#low-midi', lowMidi], ['#high-midi', highMidi]]) {
      find(selector).value = value
      find(selector).dispatchEvent(new Event('input'))
    }
    await Promise.resolve()
    const { request, status, data, ms } = await submit('.melody')
    check(status === 200, 'melody HTTP ' + status + ' ' + data.code)
    check(JSON.stringify(request) === JSON.stringify({ ...snapshot, range: { lowMidi, highMidi } }), 'snapshot')
    const article = find('.melody article')
    check(article && !find('.melody [role=alert]') && data.schemaVersion === '1.0.0' &&
      data.model === 'qwen3:4b-instruct' &&
      article.lastElementChild.textContent.includes(data.model), 'model or melody display')
    const names = ['C', 'C♯', 'D', 'D♯', 'E', 'F', 'F♯', 'G', 'G♯', 'A', 'A♯', 'B']
    const name = midi => names[midi % 12] + (Math.floor(midi / 12) - 1)
    check(article.querySelector('h3').textContent.includes(name(lowMidi) + ' – ' + name(highMidi)), 'range label')
    const bars = article.querySelectorAll('.bars > li')
    const { meter, measureCount } = snapshot.context
    check(bars.length === measureCount && data.melody.measures.length === measureCount, 'melody bar count')
    const labels = { OUT_OF_KEY: '調外音', ACCENT_NON_CHORD: '強拍非和弦音', HELD_NON_CHORD: '延音跨入新和弦' }
    let notes = 0
    let rests = 0
    let warnings = 0
    data.melody.measures.forEach(({ events }, i) => {
      const rows = bars[i].querySelectorAll('.events > li')
      const symbols = [...document.querySelectorAll('#chords > article .bars > li')[i].querySelectorAll('strong')]
      check(rows.length === events.length && bars[i].querySelector('strong').textContent ===
        symbols.map(el => el.textContent).join(' → '), 'melody chord mismatch')
      let steps = 0
      const starts = new Set()
      events.forEach((event, j) => {
        starts.add(steps)
        steps += event.steps
        const row = rows[j]
        check(row.querySelector('small').textContent === event.steps + ' 格', 'event duration')
        if (event.type === 'NOTE') {
          notes++
          const midi = 12 * (event.octave + 1) + pitch(event.pitchClass)
          check(midi >= lowMidi && midi <= highMidi &&
            row.querySelector('b').textContent === event.pitchClass + event.octave, 'pitch or range')
        } else {
          rests++
          check(event.type === 'REST' && row.querySelector('b').textContent === '休止', 'rest')
        }
        const expected = data.warnings.filter(w => w.path === '/measures/' + i + '/events/' + j)
        const marks = row.querySelectorAll('mark')
        check(marks.length === expected.length, 'warning count')
        expected.forEach((warning, k) => {
          let text = labels[warning.code]
          if (warning.chordPath) {
            const index = Number(warning.chordPath.split('/').at(-1))
            check(symbols[index] && warning.chordPath === '/progression/measures/' + i + '/chords/' + index,
              'warning chord location')
            text += ' · 和弦 ' + (index + 1)
          }
          check(marks[k].textContent === text, 'warning label')
          warnings++
        })
      })
      const unit = 16 / meter.denominator
      check(steps === meter.numerator * unit, 'bar duration')
      const chords = snapshot.progression.measures[i].chords
      if (chords.length > 1) check(starts.has(chords[0].units * unit), 'chord change alignment')
    })
    check(notes > 0 && warnings === data.warnings.length, 'missing notes or warnings')
    const counts = Object.keys(labels).map(code => data.warnings.filter(w => w.code === code).length)
    await report('melody 200 ms=' + ms + ' range=' + lowMidi + '-' + highMidi +
      ' notes=' + notes + ' rests=' + rests + ' key/accent/held=' + counts.join('/'))
  }

  async function checkScore() {
    const snapshot = await generate('C', 'MAJOR', '4/4', 1)
    await melody(snapshot, 60, 72)
    const generated = reply
    const { status, request, data, ms } = await submit('.score')
    check(status === 200 && data.schemaVersion === '1.0.0', 'score HTTP ' + status)
    check(JSON.stringify(request.request) === JSON.stringify(generated.request) &&
      JSON.stringify(request.melody) === JSON.stringify(generated.data.melody), 'score snapshot')
    check(request.qpm === 120 && data.abc.includes('\nQ:1/4=120\n') &&
      find('.score-paper svg path') && !find('.score [role=alert]'), 'score render')
    const button = find('.transport button')
    check(button?.textContent.trim() === '播放', 'unexpected autoplay')
    const start = performance.now()
    button.click()
    await wait(() => button.textContent.trim() === '暫停' || find('.transport [role=alert]'))
    check(!find('.transport [role=alert]'), 'audio startup')
    await wait(() => button.textContent.trim() === '播放')
    const elapsed = Math.round(performance.now() - start)
    check(elapsed >= 1700 && elapsed < 6000, 'unexpected playback ms=' + elapsed)
    await report('score 200 ms=' + ms + ' SVG and natural end ms=' + elapsed)
  }

  async function checkMelodies() {
    await navigate('chords')
    const first = await generate('C', 'MAJOR', '4/4', 1)
    choose('#tonic', 'D')
    choose('#meter', '3/4')
    await melody(first, 60, 72)
    await melody(first, 57, 76)
    const draft = find('.melody article').textContent
    injectFailure = true
    const failed = await submit('#chords')
    injectFailure = false
    check(failed.status === 400 && find('.melody article').textContent === draft, 'draft loss after 400')
    await navigate('lyrics')
    await navigate('chords')
    check(find('.melody article').textContent === draft, 'lost melody during navigation')
    hold = { release: Promise.withResolvers() }
    const button = find('.melody button[type=submit]')
    button.click()
    await Promise.resolve()
    await wait(() => hold.received || !button.disabled)
    const delayed = hold.received
    check(delayed?.status === 200, 'delayed generation failed')
    const next = await generate('A', 'NATURAL_MINOR', '3/4', 2)
    check(delayed.signal.aborted && !find('.melody article'), 'old melody after chord replacement')
    hold.release.resolve()
    hold = null
    await new Promise(resolve => setTimeout(resolve, 100))
    check(!find('.melody article') && !find('.melody [role=alert]'), 'late response replaced new draft')
    await report('PASS snapshot, regeneration, 400, navigation, late response ms=' + delayed.ms)
    await melody(next, 57, 76)
    for (const args of [['Db', 'MAJOR', '6/8', 4], ['F#', 'NATURAL_MINOR', '4/4', 8]]) {
      const snapshot = await generate(...args)
      check(!find('.melody article'), 'missing reset')
      await melody(snapshot, 55, 79)
    }
  }

  try {
    await wait(() => find('#theme'))
    if (melodies) {
      await checkMelodies()
      await report('PASS')
      return
    }
    const theme = '清晨的港口與第一班渡輪'
    find('#theme').value = theme
    find('#theme').dispatchEvent(new Event('input'))
    await Promise.resolve()
    const song = await submit('#lyrics')
    check(song.status === 200 && song.data.model === 'qwen3:4b-instruct', 'lyrics HTTP ' + song.status)
    const lyrics = find('.lyrics').textContent.trim()
    check(lyrics && lyrics === song.data.lyrics.trim(), 'lyrics mismatch')
    await report('lyrics 200 ms=' + song.ms)
    await navigate('chords')
    if (scores) {
      await checkScore()
      await navigate('lyrics')
      check(find('.lyrics').textContent.trim() === lyrics, 'lost lyrics after playback')
      await report('PASS')
      return
    }
    await generate('C', 'MAJOR', '4/4', 1)
    await generate('A', 'NATURAL_MINOR', '3/4', 2)
    await generate('Db', 'MAJOR', '6/8', 4)
    await generate('F#', 'NATURAL_MINOR', '4/4', 8)
    // Match the two M06-09 cohorts without selecting cases based on model output.
    if (extended) {
      await generate('G', 'MAJOR', '3/4', 4)
      await generate('Bb', 'MAJOR', '4/4', 4)
      await generate('D', 'NATURAL_MINOR', '6/8', 4)
    }
    const draft = find('#chords article').textContent
    injectFailure = true
    const failure = await submit('#chords')
    injectFailure = false
    check(failure.status === 400 && failure.data.path === '/measureCount' &&
      find('#chords [role=alert]') && find('#chords article').textContent === draft, '400 draft preservation')
    await report('400 invalid measureCount, draft preserved')
    await generate('C', 'MAJOR', '4/4', 1)
    await navigate('lyrics')
    check(find('#theme').value === theme && find('.lyrics').textContent.trim() === lyrics, 'lost lyrics')
    await navigate('chords')
    check(find('#chords .bars').children.length === 1, 'lost recovered draft')
    await report('TOTAL ' + JSON.stringify(totals))
    await report('PASS')
  } catch (err) {
    await report('FAIL ' + err.message)
  } finally {
    window.fetch = send
  }
}

const token = crypto.randomUUID()
const reportUrl = '/__check/' + token
const result = Promise.withResolvers()
const vite = await createServer({
  server: { host: '127.0.0.1', strictPort: true, open: false, hmr: false },
  plugins: [{
    name: 'live-chord-check',
    transformIndexHtml(html, ctx) {
      if (ctx.originalUrl !== '/?check=' + token) return html
      return [{ tag: 'script', injectTo: 'body', children:
        'window.addEventListener("load", () => (' + checkPage + ')(' + JSON.stringify(reportUrl) +
        ',' + process.argv.includes('--extended') + ',' + process.argv.includes('--melodies') +
        ',' + process.argv.includes('--scores') + '))' }]
    },
    configureServer(server) {
      server.middlewares.use((req, res, next) => {
        if (req.url !== reportUrl || req.method !== 'POST') return next()
        let line = ''
        req.setEncoding('utf8')
        req.on('data', chunk => { line = (line + chunk).slice(0, 256) })
        req.on('end', () => {
          res.end()
          console.log(line)
          if (line === 'PASS') result.resolve()
          if (line.startsWith('FAIL ')) result.reject(new Error(line))
        })
      })
    }
  }]
})
const temp = realpathSync(tmpdir())
const profile = mkdtempSync(join(temp, 'studio-e2e-'))
let browser
let timer
try {
  await vite.listen()
  const edge = process.env.EDGE_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'
  browser = spawn(edge, ['--headless', '--disable-gpu', '--no-first-run', '--user-data-dir=' + profile,
    ...(process.argv.includes('--scores') ? ['--autoplay-policy=no-user-gesture-required'] : []),
    'http://127.0.0.1:' + vite.httpServer.address().port + '/?check=' + token],
  { windowsHide: true, stdio: 'ignore' })
  browser.on('error', result.reject)
  browser.on('exit', () => result.reject(new Error('Edge exited before completion')))
  timer = setTimeout(() => result.reject(new Error('Live check timed out')), 600000)
  await result.promise
} finally {
  clearTimeout(timer)
  if (browser?.pid && browser.exitCode === null && browser.signalCode === null) {
    const closed = once(browser, 'close')
    browser.kill()
    await closed
  }
  await vite.close()
  if (dirname(profile) === temp && realpathSync(profile) === profile) {
    rmSync(profile, { recursive: true, maxRetries: 8, retryDelay: 250 })
  }
}
