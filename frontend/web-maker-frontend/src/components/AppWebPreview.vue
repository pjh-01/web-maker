<script setup lang="ts">
defineProps<{ url: string }>()
</script>
<template>
  <div class="preview-frame-root">
    <iframe :src="url" class="preview-iframe" title="生成页面预览" />
  </div>
</template>

<style scoped>
.preview-frame-root {
  width: 100%;
  height: 100%;
  min-height: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
}
.preview-iframe {
  flex: 1;
  width: 100%;
  min-height: 0;
  border: none;
}
</style>
