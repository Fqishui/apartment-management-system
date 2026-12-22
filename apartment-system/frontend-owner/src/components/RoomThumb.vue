<template>
  <div class="room-thumb" :style="ratioStyle">
    <img
      v-if="!imageFailed"
      class="thumb-img"
      :src="src"
      :alt="alt"
      loading="lazy"
      @error="imageFailed = true"
    />
    <div v-else class="thumb-fallback" aria-hidden="true">
      <el-icon><Picture /></el-icon>
    </div>
    <slot />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Picture } from '@element-plus/icons-vue'
import { roomImageById } from '@/utils/roomDisplay'

const props = defineProps({
  /** 房源 id，与房源中心使用同一套实景图映射 */
  roomId: { type: [Number, String], default: null },
  /** 图片宽高比，如 16 / 10、4 / 3 */
  ratio: { type: String, default: '16 / 10' },
  alt: { type: String, default: '' }
})

const imageFailed = ref(false)
const src = computed(() => roomImageById(props.roomId))
const ratioStyle = computed(() => ({ aspectRatio: props.ratio }))

watch(src, () => {
  imageFailed.value = false
})
</script>

<style scoped>
.room-thumb {
  position: relative;
  display: block;
  width: 100%;
  overflow: hidden;
  border-radius: 12px;
  background: linear-gradient(135deg, #f2e7d9, #dbe4ef);
}

.thumb-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  color: rgba(255, 255, 255, 0.85);
  font-size: 22px;
  background: linear-gradient(135deg, #e9dcc9 0%, #cfd9e6 48%, #b7c6d8 100%);
}
</style>
