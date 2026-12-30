// M09 AbcHeaderWriterTest, AbcPitchWriterTest and AbcTimelineTest.
export const scores = []
function add(key, meter, qpm, body, steps, notes) {
  const abc = ['X:1', 'T:Untitled', 'M:' + meter, 'L:1/16', 'Q:1/4=' + qpm,
    'K:' + key, body + ' |]', ''].join('\n')
  scores.push({ abc, steps, notes, qpm })
}

const majors = 'Cb Gb Db Ab Eb Bb F C G D A E B F# C#'.split(' ')
const minors = 'Abm Ebm Bbm Fm Cm Gm Dm Am Em Bm F#m C#m G#m D#m A#m'.split(' ')
for (const [index, major] of majors.entries()) {
  const fifths = index - 7
  const altered = (fifths < 0 ? 'BEADGCF' : 'FCGDAEB').slice(0, Math.abs(fifths))
  const scale = [60, 62, 64, 65, 67, 69, 71].map((pitch, i) =>
    [pitch + (altered.includes('CDEFGAB'[i]) ? Math.sign(fifths) : 0), i, 1])
  for (const key of [major, minors[index]]) {
    add(key, '2/4', 120, '"C"C D E F G A B z', 8, scale)
  }
}
for (const [meter, steps] of Object.entries({
  '2/4': 8, '3/4': 12, '4/4': 16, '5/4': 20, '6/8': 12, '7/8': 14, '9/8': 18, '12/8': 24
})) {
  add('C', meter, 93, '"C"C4' + ' z2'.repeat((steps - 4) / 2), steps, [[60, 0, 4]])
}
add('G', '4/4', 96, '"C"F4 =F4 ^f4 ^F4', 16, [[66,0,4], [65,4,4], [78,8,4], [66,12,4]])
add('C', '4/4', 96, '"C"^B,4 _C4 =C4 c4', 16, [[60,0,4], [59,4,4], [60,8,4], [72,12,4]])
add('C', '6/8', 120, '"C"C6- "Dm/F"C2 C4', 12, [[60,0,8], [60,8,4]])
add('C', '6/8', 120, '"C"z6 "Dm/F"z2 C4', 12, [[60,8,4]])
