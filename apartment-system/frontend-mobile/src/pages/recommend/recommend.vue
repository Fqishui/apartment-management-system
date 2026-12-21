<template>
  <view class="rec-page">
    <view class="hero">
      <text class="hero-title">智能推荐</text>
      <text class="hero-sub">按户型、面积、楼宇与房源描述计算匹配度</text>
    </view>

    <view class="body">
      <view class="card">
        <view class="card-title">
          <text>推荐条件</text>
          <text class="reset" @click="handleReset">重置</text>
        </view>

        <view class="form-row">
          <text class="form-row-label">期望户型</text>
          <picker mode="selector" :range="layoutOptions" :value="layoutIndex" @change="onLayoutChange">
            <view class="picker-box">
              <text class="picker-text">{{ layoutOptions[layoutIndex] }}</text>
              <text class="picker-arrow">▾</text>
            </view>
          </picker>
        </view>

        <view class="form-row">
          <text class="form-row-label">期望面积</text>
          <view class="area-row">
            <input class="area-input" type="number" v-model="minArea" placeholder="最小" />
            <text class="area-sep">~</text>
            <input class="area-input" type="number" v-model="maxArea" placeholder="最大" />
            <text class="area-unit">㎡</text>
          </view>
        </view>

        <view class="form-row">
          <text class="form-row-label">偏好楼宇</text>
          <picker mode="selector" :range="buildingNames" :value="buildingIndex" @change="onBuildingChange">
            <view class="picker-box">
              <text class="picker-text">{{ buildingNames[buildingIndex] }}</text>
              <text class="picker-arrow">▾</text>
            </view>
          </picker>
        </view>

        <view class="form-block">
          <text class="form-row-label">房源特征（可多选）</text>
          <view class="tag-wrap">
            <view
              v-for="item in features"
              :key="item.code"
              class="tag"
              :class="{ 'tag-active': keywords.indexOf(item.code) > -1 }"
              @click="toggleKeyword(item.code)"
            >
              {{ item.label }}
            </view>
          </view>
        </view>

        <button class="btn btn-submit" :class="loading ? 'btn-disabled' : 'btn-primary'" :disabled="loading" @click="handleRecommend">
          {{ loading ? '计算中…' : '开始推荐' }}
        </button>
        <text class="form-tip">至少设置一项条件；未设置的维度不参与加权计算</text>
      </view>

      <view v-if="searched" id="results" class="card">
        <view class="card-title">
          <text>推荐结果</text>
          <text class="result-count">评估 {{ candidateCount }} 间 · 返回 {{ total }} 间</text>
        </view>
        <text class="weight-tip">四维权重：户型 35% · 面积 30% · 楼宇 15% · 描述 20%</text>

        <empty-block v-if="recommendations.length === 0" text="当前条件下没有可推荐的空置房源" icon="🔍" />

        <view
          v-for="(item, index) in recommendations"
          :key="item.roomId"
          class="rec-card"
          @click="openDetail(item)"
        >
          <view class="rec-head">
            <view class="rank" :class="{ 'rank-top': index === 0 }">{{ index + 1 }}</view>
            <view class="rec-title-wrap">
              <text class="rec-room">{{ item.buildingName }} · {{ item.roomNumber }}</text>
              <text class="rec-layout">{{ item.layoutDesc || '户型信息待完善' }}</text>
            </view>
            <view class="score-box">
              <text class="score" :class="levelClass(item.matchLevel)">{{ item.score.toFixed(1) }}</text>
              <text class="score-label">{{ item.matchLevelLabel }}</text>
            </view>
          </view>

          <text v-if="item.publicDesc" class="rec-desc">{{ item.publicDesc }}</text>

          <view class="dims">
            <text v-for="dim in dimsOf(item)" :key="dim.label" class="dim">
              {{ dim.label }} {{ dim.score }} 分
            </text>
          </view>

          <view class="reasons">
            <text v-for="reason in item.reasons" :key="reason" class="reason">· {{ reason }}</text>
          </view>

          <view class="rec-foot">
            <text class="rec-tip">推荐结果不预留房源</text>
            <text class="rec-action">申请入住 ›</text>
          </view>
        </view>
      </view>

      <empty-block v-else text="设置条件后点击「开始推荐」查看匹配房源" icon="✨" />
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { recommendationOptions, recommendRooms } from '@/utils/api'

const layoutOptions = ref(['不限'])
const layoutIndex = ref(0)
const buildingNames = ref(['不限'])
const buildingIndex = ref(0)
const buildings = ref([])
const features = ref([])
const keywords = ref([])
const minArea = ref('')
const maxArea = ref('')

const loading = ref(false)
const searched = ref(false)
const recommendations = ref([])
const candidateCount = ref(0)
const total = ref(0)

onLoad(async () => {
  await loadOptions()
})

async function loadOptions() {
  try {
    const data = await recommendationOptions()
    layoutOptions.value = ['不限', ...(data.layouts || [])]
    buildings.value = data.buildings || []
    buildingNames.value = ['不限', ...buildings.value.map((item) => item.name)]
    features.value = data.features || []
  } catch (e) {
    // 请求层已提示
  }
}

function onLayoutChange(event) {
  layoutIndex.value = Number(event.detail.value)
}

function onBuildingChange(event) {
  buildingIndex.value = Number(event.detail.value)
}

function toggleKeyword(code) {
  const index = keywords.value.indexOf(code)
  if (index > -1) {
    keywords.value.splice(index, 1)
    return
  }
  keywords.value.push(code)
}

function parseArea(value) {
  const text = String(value || '').trim()
  if (!text) {
    return null
  }
  const num = Number(text)
  if (!Number.isFinite(num)) {
    return null
  }
  return Math.round(num)
}

async function handleRecommend() {
  const min = parseArea(minArea.value)
  const max = parseArea(maxArea.value)

  if (min === null && max === null && layoutIndex.value === 0 && buildingIndex.value === 0 && keywords.value.length === 0) {
    uni.showToast({ title: '请至少设置一项推荐条件', icon: 'none' })
    return
  }
  if ((min !== null && (min < 0 || min > 500)) || (max !== null && (max < 0 || max > 500))) {
    uni.showToast({ title: '面积需在 0~500 平方米之间', icon: 'none' })
    return
  }
  if (min !== null && max !== null && min > max) {
    uni.showToast({ title: '最小面积不能大于最大面积', icon: 'none' })
    return
  }

  const payload = {}
  if (layoutIndex.value > 0) {
    payload.layout = layoutOptions.value[layoutIndex.value]
  }
  if (buildingIndex.value > 0) {
    payload.buildingId = buildings.value[buildingIndex.value - 1].id
  }
  if (keywords.value.length > 0) {
    payload.keywords = [...keywords.value]
  }
  if (min !== null) {
    payload.minArea = min
  }
  if (max !== null) {
    payload.maxArea = max
  }

  loading.value = true
  try {
    const data = await recommendRooms(payload)
    recommendations.value = data.recommendations || []
    candidateCount.value = data.candidateCount || 0
    total.value = data.total || 0
    searched.value = true
    setTimeout(() => {
      uni.pageScrollTo({ selector: '#results', duration: 300, fail: () => {} })
    }, 60)
  } catch (e) {
    recommendations.value = []
    searched.value = true
  } finally {
    loading.value = false
  }
}

function handleReset() {
  layoutIndex.value = 0
  buildingIndex.value = 0
  keywords.value = []
  minArea.value = ''
  maxArea.value = ''
  recommendations.value = []
  candidateCount.value = 0
  total.value = 0
  searched.value = false
}

function dimsOf(item) {
  const details = item.scoreDetails || {}
  const dims = [
    { key: 'layoutScore', label: '户型' },
    { key: 'areaScore', label: '面积' },
    { key: 'buildingScore', label: '楼宇' },
    { key: 'descriptionScore', label: '描述' }
  ]
  return dims
    .filter((dim) => details[dim.key] !== null && details[dim.key] !== undefined)
    .map((dim) => ({ label: dim.label, score: details[dim.key] }))
}

function levelClass(level) {
  if (level === 'HIGH') {
    return 'score-high'
  }
  if (level === 'MEDIUM') {
    return 'score-medium'
  }
  return 'score-normal'
}

/** 推荐卡点击后进入现有房源详情页，申请流程与房源中心保持一致 */
function openDetail(item) {
  const room = {
    id: item.roomId,
    buildingName: item.buildingName,
    roomNumber: item.roomNumber,
    layoutDesc: item.layoutDesc,
    publicDesc: item.publicDesc,
    useStatus: 'VACANT'
  }
  uni.navigateTo({ url: `/pages/rooms/detail?room=${encodeURIComponent(JSON.stringify(room))}` })
}
</script>

<style scoped>
.rec-page {
  min-height: calc(100vh - var(--window-top, 0px));
  background: #f5f6fa;
}

.hero {
  background: linear-gradient(150deg, #2b6df6, #4f8bff);
  padding: 40rpx 32rpx 48rpx;
  border-bottom-left-radius: 32rpx;
  border-bottom-right-radius: 32rpx;
}

.hero-title {
  display: block;
  color: #ffffff;
  font-size: 40rpx;
  font-weight: 700;
}

.hero-sub {
  display: block;
  margin-top: 10rpx;
  color: rgba(255, 255, 255, 0.85);
  font-size: 24rpx;
}

.body {
  padding: 24rpx 24rpx 48rpx;
  margin-top: -28rpx;
}

.reset {
  font-size: 24rpx;
  font-weight: 400;
  color: #8a90a2;
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18rpx 0;
  border-bottom: 1rpx solid #f2f4f8;
}

.form-row-label {
  font-size: 26rpx;
  color: #5a6072;
}

.picker-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12rpx;
  min-width: 220rpx;
  height: 72rpx;
  padding: 0 22rpx;
  background: #f6f7fb;
  border-radius: 12rpx;
}

.picker-text {
  font-size: 26rpx;
  color: #1f2430;
}

.picker-arrow {
  font-size: 22rpx;
  color: #9aa1b3;
}

.area-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.area-input {
  width: 140rpx;
  height: 72rpx;
  padding: 0 16rpx;
  background: #f6f7fb;
  border-radius: 12rpx;
  font-size: 26rpx;
  text-align: center;
}

.area-sep,
.area-unit {
  font-size: 24rpx;
  color: #8a90a2;
}

.form-block {
  padding: 18rpx 0 6rpx;
}

.tag-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
  margin-top: 14rpx;
}

.tag {
  padding: 12rpx 26rpx;
  border-radius: 999rpx;
  background: #f0f2f7;
  color: #616879;
  font-size: 24rpx;
  border: 1rpx solid transparent;
}

.tag-active {
  background: #eaf1ff;
  color: #2b6df6;
  border-color: #b9d0ff;
}

.btn-submit {
  margin-top: 26rpx;
}

.form-tip {
  display: block;
  margin-top: 14rpx;
  font-size: 22rpx;
  color: #9aa1b3;
  line-height: 1.6;
}

.result-count {
  font-size: 23rpx;
  font-weight: 400;
  color: #8a90a2;
}

.weight-tip {
  display: block;
  margin: -6rpx 0 18rpx;
  font-size: 22rpx;
  color: #9aa1b3;
}

.rec-card {
  padding: 24rpx 22rpx;
  border: 1rpx solid #eef1f8;
  border-radius: 18rpx;
  margin-bottom: 18rpx;
  background: #ffffff;
}

.rec-card:last-child {
  margin-bottom: 0;
}

.rec-head {
  display: flex;
  align-items: flex-start;
  gap: 16rpx;
}

.rank {
  width: 44rpx;
  height: 44rpx;
  flex-shrink: 0;
  border-radius: 12rpx;
  background: #eef2fb;
  color: #5a6b87;
  font-size: 24rpx;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rank-top {
  background: linear-gradient(135deg, #2b6df6, #4f8bff);
  color: #ffffff;
}

.rec-title-wrap {
  flex: 1;
  min-width: 0;
}

.rec-room {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
}

.rec-layout {
  display: block;
  margin-top: 6rpx;
  font-size: 23rpx;
  color: #8a90a2;
}

.score-box {
  text-align: right;
  flex-shrink: 0;
}

.score {
  display: block;
  font-size: 40rpx;
  font-weight: 700;
  line-height: 1;
}

.score-high {
  color: #16a34a;
}

.score-medium {
  color: #d97706;
}

.score-normal {
  color: #8a90a2;
}

.score-label {
  display: block;
  margin-top: 6rpx;
  font-size: 21rpx;
  color: #9aa1b3;
}

.rec-desc {
  display: block;
  margin-top: 14rpx;
  font-size: 24rpx;
  color: #5a6072;
  line-height: 1.6;
}

.dims {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin-top: 14rpx;
}

.dim {
  padding: 6rpx 16rpx;
  border-radius: 10rpx;
  background: #f0f5ff;
  color: #3a5a9b;
  font-size: 22rpx;
}

.reasons {
  margin-top: 12rpx;
}

.reason {
  display: block;
  font-size: 22rpx;
  color: #8a90a2;
  line-height: 1.8;
}

.rec-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f2f4f8;
}

.rec-tip {
  font-size: 21rpx;
  color: #b6bccb;
}

.rec-action {
  font-size: 25rpx;
  color: #2b6df6;
}
</style>
