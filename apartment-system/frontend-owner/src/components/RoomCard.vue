<template>
  <article class="room-card">
    <div class="room-cover">
      <img
        v-if="!imageFailed"
        class="cover-img"
        :src="detail.image"
        :alt="detail.title"
        loading="lazy"
        @error="imageFailed = true"
      />
      <div v-else class="cover-fallback" aria-hidden="true">
        <el-icon><Picture /></el-icon>
      </div>

      <span class="status-badge" :class="`is-${detail.badge.tone}`">
        {{ detail.badge.label }}
      </span>

      <span v-if="rank > 0" class="rank-chip">TOP {{ rank }}</span>
    </div>

    <div class="room-body">
      <div class="room-head">
        <h3 class="room-title">{{ detail.title }}</h3>

        <div v-if="matchView" class="match-ring" :style="ringStyle">
          <span class="match-score">{{ matchView.scoreText }}</span>
          <em class="match-score-label">匹配度</em>
        </div>
      </div>

      <div class="room-stats">
        <div class="stat">
          <span class="stat-value">{{ detail.area }}</span>
          <span class="stat-label">面积 ㎡</span>
        </div>
        <div class="stat is-rent">
          <span class="stat-value"><em>¥</em>{{ formatAmount(detail.rent) }}</span>
          <span class="stat-label">月租 元/月</span>
        </div>
        <div class="stat">
          <span class="stat-value is-text">{{ detail.layoutName }}</span>
          <span class="stat-label">户型</span>
        </div>
      </div>

      <p class="room-blurb">{{ detail.blurb }}</p>

      <div class="room-tags">
        <span v-for="tag in detail.tags" :key="tag" class="room-tag">{{ tag }}</span>
      </div>

      <div v-if="matchView && (matchView.hitTags.length || matchView.reasons.length)" class="room-match">
        <div v-if="matchView.hitTags.length" class="hit-tags">
          <span v-for="tag in matchView.hitTags" :key="tag" class="hit-tag">{{ tag }}</span>
        </div>

        <ul v-if="matchView.reasons.length" class="match-reasons">
          <li v-for="(reason, index) in matchView.reasons" :key="index">{{ reason }}</li>
        </ul>

        <p v-if="matchView.dims" class="match-dims">{{ matchView.dims }}</p>
      </div>
    </div>

    <footer class="room-foot">
      <slot name="footer" />
    </footer>
  </article>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { Picture } from '@element-plus/icons-vue'
import { describeRoom, formatAmount, levelColorOf } from '@/utils/roomDisplay'

const props = defineProps({
  room: { type: Object, required: true },
  /** 推荐结果排名，0 表示不展示 */
  rank: { type: Number, default: 0 },
  /** 推荐匹配信息：{ score, level, hitTags, reasons, dims } */
  match: { type: Object, default: null }
})

const imageFailed = ref(false)
const detail = computed(() => describeRoom(props.room))

const matchView = computed(() => {
  if (!props.match) return null

  const score = Number(props.match.score)
  const percentage = Number.isFinite(score) ? Math.min(100, Math.max(0, score)) : 0
  const dims = Array.isArray(props.match.dims) ? props.match.dims : []

  return {
    percentage,
    color: levelColorOf(props.match.level),
    scoreText: Number.isFinite(score) ? score.toFixed(1) : '—',
    hitTags: Array.isArray(props.match.hitTags) ? props.match.hitTags : [],
    reasons: Array.isArray(props.match.reasons) ? props.match.reasons : [],
    dims: dims.length ? dims.map(item => `${item.label} ${item.score}`).join(' · ') : ''
  }
})

const ringStyle = computed(() => ({
  background: `conic-gradient(${matchView.value.color} ${matchView.value.percentage}%, #eef1f6 0)`
}))

watch(
  () => detail.value.image,
  () => {
    imageFailed.value = false
  }
)
</script>

<style scoped>
.room-card {
  --warm: #e07c35;
  --ink: #20262f;
  --ink-soft: #6f7b8c;

  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid rgba(31, 45, 61, 0.07);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 16px rgba(28, 42, 68, 0.05);
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
}

.room-card:hover {
  transform: translateY(-3px);
  border-color: rgba(224, 124, 53, 0.22);
  box-shadow: 0 14px 30px rgba(28, 42, 68, 0.12);
}

.room-cover {
  position: relative;
  aspect-ratio: 16 / 10;
  overflow: hidden;
  background: linear-gradient(135deg, #f2e7d9, #dbe4ef);
}

.cover-img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.room-card:hover .cover-img {
  transform: scale(1.05);
}

.cover-fallback {
  display: grid;
  width: 100%;
  height: 100%;
  place-items: center;
  color: rgba(255, 255, 255, 0.85);
  font-size: 28px;
  background: linear-gradient(135deg, #e9dcc9 0%, #cfd9e6 48%, #b7c6d8 100%);
}

.status-badge {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 4px 10px;
  border-radius: 999px;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.3px;
  backdrop-filter: blur(4px);
}

.is-vacant {
  background: linear-gradient(135deg, #43b379, #2f9660);
  box-shadow: 0 4px 12px rgba(47, 150, 96, 0.28);
}

.is-occupied {
  background: rgba(43, 56, 78, 0.78);
}

.is-disabled {
  background: rgba(120, 128, 140, 0.8);
}

.rank-chip {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 4px 9px;
  border-radius: 8px;
  background: rgba(20, 26, 38, 0.62);
  color: #fff;
  font-size: 11px;
  letter-spacing: 0.8px;
  backdrop-filter: blur(4px);
}

.room-body {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 10px;
  padding: 15px 16px 0;
}

.room-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.room-title {
  margin: 0;
  color: var(--ink);
  font-size: 17px;
  font-weight: 650;
  line-height: 1.35;
  letter-spacing: 0.2px;
}

.match-ring {
  position: relative;
  display: flex;
  flex-shrink: 0;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  width: 58px;
  height: 58px;
  border-radius: 50%;
}

.match-ring::before {
  position: absolute;
  inset: 5px;
  border-radius: 50%;
  background: #fff;
  content: '';
}

.match-score {
  position: relative;
  color: var(--ink);
  font-size: 15px;
  font-weight: 700;
  line-height: 1;
}

.match-score-label {
  position: relative;
  color: var(--ink-soft);
  font-size: 9px;
  font-style: normal;
  letter-spacing: 0.5px;
}

.room-stats {
  display: flex;
  align-items: flex-end;
}

.stat {
  min-width: 0;
  flex: 1;
  padding-right: 10px;
}

.stat + .stat {
  padding-left: 12px;
  border-left: 1px solid rgba(31, 45, 61, 0.08);
}

.stat-value {
  display: block;
  overflow: hidden;
  color: #2a313b;
  font-size: 16px;
  font-weight: 650;
  line-height: 1.25;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.stat-value.is-text {
  font-size: 14.5px;
}

.stat-value em {
  margin-right: 1px;
  font-size: 12px;
  font-style: normal;
}

.stat-label {
  display: block;
  margin-top: 3px;
  color: #8b96a6;
  font-size: 11px;
  letter-spacing: 0.3px;
}

.stat.is-rent .stat-value {
  color: var(--warm);
}

.room-blurb {
  display: -webkit-box;
  overflow: hidden;
  margin: 0;
  color: #5d6878;
  font-size: 13px;
  line-height: 1.7;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.room-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.room-tag {
  padding: 3px 9px;
  border: 1px solid rgba(224, 124, 53, 0.14);
  border-radius: 6px;
  background: #fdf6ee;
  color: #a1703f;
  font-size: 11.5px;
  line-height: 1.5;
}

.room-match {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 2px;
  padding-top: 10px;
  border-top: 1px dashed rgba(31, 45, 61, 0.1);
}

.hit-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.hit-tag {
  padding: 3px 9px;
  border-radius: 999px;
  background: #eef4fd;
  color: #2f63f2;
  font-size: 11.5px;
  font-weight: 500;
  line-height: 1.5;
}

.match-reasons {
  margin: 0;
  padding-left: 14px;
  color: #7b8798;
  font-size: 12px;
  line-height: 1.7;
}

.match-dims {
  margin: 0;
  color: #9aa4b3;
  font-size: 11.5px;
  letter-spacing: 0.2px;
}

.room-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding: 12px 16px 14px;
  border-top: 1px solid rgba(31, 45, 61, 0.06);
  background: linear-gradient(180deg, #fff, #fcfbf9);
}

.room-foot :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
