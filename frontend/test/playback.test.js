import test from 'node:test'
import assert from 'node:assert/strict'
import { effectScope, ref, shallowRef } from 'vue'
import { renderMelody, useScorePlayback } from '../src/composables/useScorePlayback.js'

function fixture() {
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
  const player = scope.run(() => useScorePlayback(tune, active, ref(120), ref(8), () => context))
  return { context, tune, nodes, scope, player, active }
}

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
