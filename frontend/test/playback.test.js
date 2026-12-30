import test from 'node:test'
import assert from 'node:assert/strict'
import { effectScope, ref, shallowRef } from 'vue'
import abcjs from 'abcjs'
import { scores } from '../scripts/scoreCases.mjs'
import { renderMelody, useScorePlayback } from '../src/composables/useScorePlayback.js'

function fixture(steps = 8) {
  const nodes = []
  const context = {
    state: 'running', currentTime: 0,
    async resume() {},
    async close() { this.state = 'closed' },
    createBuffer(channels, length, rate) {
      const data = new Float32Array(length)
      return { duration: length / rate, getChannelData: () => data }
    },
    createBufferSource() {
      const node = {
        connect() {}, disconnect() { this.detached = true },
        start(time, offset) { this.offset = offset }, stop() {}
      }
      nodes.push(node)
      return node
    }
  }
  const tune = shallowRef({
    setUpAudio(options) {
      assert.equal(options.chordsOff, true)
      return { tracks: [[{ cmd: 'note', pitch: 69, start: 0, duration: 0.25 }]] }
    }
  })
  const scope = effectScope()
  const active = ref(true)
  const player = scope.run(() => useScorePlayback(tune, active, ref(120), ref(steps), () => context))
  return { context, tune, nodes, scope, player, active }
}

test('B07–09 ABCJS warnings, single voice MIDI, onset, length and PCM clock', () => {
  const { context, scope } = fixture()
  for (const { abc, steps, notes, qpm } of scores) {
    const [tune] = abcjs.parseOnly(abc)
    assert.deepEqual(tune.warnings ?? [], [], abc)
    const sequence = tune.setUpAudio({ chordsOff: true })
    const events = sequence.tracks.flat().filter(event => event.cmd === 'note')
    assert.deepEqual(events.map(n => [n.pitch, n.start * 16, n.duration * 16]), notes, abc)
    assert.equal(sequence.totalDuration * 16, steps, abc)
    const buffer = renderMelody(context, tune, qpm, steps)
    const expected = qpm === 120 && steps === 12 ? 1.5 : steps * 15 / qpm
    assert.ok(Math.abs(buffer.duration - expected) < 1 / 22050, abc)
    const samples = buffer.getChannelData(0)
    let cursor = 0
    for (const [pitch, start, length] of notes) {
      const first = Math.round(start * 15 * 22050 / qpm)
      assert.ok(samples.subarray(cursor, first).every(x => x === 0), abc)
      cursor = Math.round((start + length) * 15 * 22050 / qpm)
      const cycles = 440 * 2 ** ((pitch - 69) / 12) * (cursor - first) / 22050
      let crossings = 0
      for (let i = first + 1; i < cursor; i++) {
        if (samples[i - 1] <= 0 && samples[i] > 0) crossings++
      }
      assert.ok(Math.abs(crossings - cycles) <= 1, abc)
    }
    assert.ok(samples.subarray(cursor).every(x => x === 0), abc)
  }
  scope.stop()
})

test('quarter at 120 QPM followed by silence, allocation limit', () => {
  const { context, tune, scope } = fixture()
  const data = renderMelody(context, tune.value, 120, 8).getChannelData(0)
  assert.equal(data.length, 22050)
  assert.ok(data.some(x => x > 0.2))
  assert.ok(data.slice(11025).every(x => x === 0))
  assert.throws(() => renderMelody(context, tune.value, 1, 9), RangeError)
  scope.stop()
})

test('resume offset, stale end, natural end, navigation and disposal', async () => {
  const { context, nodes, player, active, scope } = fixture()
  assert.equal(nodes.length, 0)
  await player.toggle()
  const stale = nodes[0].onended
  context.currentTime = 0.25
  await player.toggle()
  await player.toggle()
  stale()
  assert.equal(nodes[1].offset, 0.25)
  nodes[1].onended()
  assert.equal(player.state.value, 'ready')
  await player.toggle()
  assert.equal(nodes[2].offset, 0)
  active.value = false
  assert.ok(nodes.every(node => node.detached))
  scope.stop()
  assert.equal(context.state, 'closed')
})

test('blocked audio is retryable and replacement cancels pending start', async () => {
  const { context, nodes, tune, player, scope } = fixture()
  context.resume = async () => { throw new Error() }
  await player.toggle()
  assert.ok(player.failure.value)
  context.resume = async () => {}
  const pending = player.toggle()
  tune.value = null
  await pending
  assert.equal(nodes.length, 0)
  assert.equal(player.failure.value, '')
  scope.stop()
})

test('B10 rapid clicks and late resume after stop or disposal', async () => {
  for (const dispose of [false, true]) {
    const { context, nodes, player, scope } = fixture()
    let release
    let calls = 0
    context.resume = () => new Promise(resolve => { calls++; release = resolve })
    const pending = player.toggle()
    await player.toggle()
    assert.equal(calls, 1)
    if (dispose) scope.stop()
    else player.stop()
    release()
    await pending
    assert.equal(nodes.length, 0)
    assert.equal(player.state.value, 'ready')
    scope.stop()
  }
})

test('B11 timeout prevents late start and allows retry', async t => {
  t.mock.timers.enable({ apis: ['setTimeout'] })
  const { context, nodes, player, scope } = fixture()
  let release
  context.resume = () => new Promise(resolve => { release = resolve })
  const pending = player.toggle()
  t.mock.timers.tick(12000)
  assert.ok(player.failure.value)
  context.resume = async () => {}
  await player.toggle()
  release()
  await pending
  assert.equal(nodes.length, 1)
  assert.equal(player.state.value, 'playing')
  scope.stop()
  assert.ok(nodes[0].detached)
})

test('B11 long score and buffer failure remain readable', async () => {
  const long = fixture(968)
  await long.player.toggle()
  assert.match(long.player.failure.value, /120/)
  assert.ok(long.tune.value)
  assert.equal(long.nodes.length, 0)
  long.scope.stop()
  const { context, nodes, player, scope, tune } = fixture()
  context.createBuffer = () => { throw new Error('allocation') }
  await player.toggle()
  assert.ok(player.failure.value)
  assert.ok(tune.value)
  assert.equal(nodes.length, 0)
  scope.stop()
})
