<script setup>
defineProps({
  song: { type: Object, required: true },
  language: { type: String, required: true }
})

const layouts = {
  繁體中文: { lang: 'zh-Hant', headings: ['主歌一', '副歌', '主歌二', '副歌', '橋段'] },
  English: { lang: 'en', headings: ['Verse 1', 'Chorus', 'Verse 2', 'Chorus', 'Bridge'] },
  日本語: { lang: 'ja', headings: ['Aメロ1', 'サビ', 'Aメロ2', 'サビ', 'Cメロ'] }
}
</script>

<template>
  <article class="structured-lyrics" :lang="layouts[language].lang">
    <h4>{{ song.title }}</h4>
    <section v-for="(section, index) in song.sections" :key="index">
      <h5>{{ layouts[language].headings[index] }}</h5>
      <p v-for="(line, i) in section.lines" :key="i">{{ line }}</p>
    </section>
  </article>
</template>

<style scoped>
.structured-lyrics {
  overflow-wrap: anywhere;
  line-height: 1.8;
}

h4 {
  font-size: 1.5rem;
  margin: 1rem 0;
}

section {
  margin-top: 1.5rem;
  padding-inline-start: 1rem;
  border-inline-start: 3px solid #cbd5e1;
}

h5 {
  color: #475569;
  font-size: 1rem;
  margin: 0 0 0.4rem;
}

p {
  margin: 0;
  white-space: pre-wrap;
}
</style>
