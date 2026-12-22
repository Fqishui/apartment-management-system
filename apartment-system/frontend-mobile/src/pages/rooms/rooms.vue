<template>
  <view class="rooms-page">
    <!-- 顶部小 hero：楼栋外观 + 一句文案 -->
    <view class="hero">
      <image class="hero-img" :src="BUILDING_IMAGE" mode="aspectFill" />
      <view class="hero-mask" />
      <view class="hero-text">
        <text class="hero-title">在城市里，找到属于自己的房间</text>
        <text class="hero-sub">在线选房 · 提交申请 · 物业快速审批</text>
      </view>
    </view>

    <!-- 筛选区：滚动时吸附在顶部 -->
    <view class="filter-wrap">
      <view class="filter-card">
        <view class="search-row">
          <text class="search-icon">🔍</text>
          <input
            class="search-input"
            v-model="keyword"
            placeholder="搜索房间号"
            confirm-type="search"
            @confirm="reload"
          />
          <text class="search-btn" @click="reload">搜索</text>
        </view>

        <!-- 楼宇筛选：横向可滑动胶囊标签 -->
        <scroll-view scroll-x class="pill-scroll">
          <view class="pill-line">
            <view
              v-for="(name, index) in buildingNames"
              :key="name"
              class="pill"
              :class="buildingIndex === index ? 'pill-active' : 'pill-normal'"
              @click="changeBuilding(index)"
            >
              {{ name }}
            </view>
          </view>
        </scroll-view>

        <!-- 状态筛选 -->
        <view class="pill-line pill-line--status">
          <view
            v-for="item in statusFilters"
            :key="item.value"
            class="pill"
            :class="statusFilter === item.value ? 'pill-active' : 'pill-normal'"
            @click="changeStatus(item.value)"
          >
            {{ item.label }}
          </view>
        </view>
      </view>
    </view>

    <view class="list-wrap">
      <text class="list-count">共 {{ total }} 间房源</text>

      <!-- 房源大图卡片 -->
      <view v-for="room in rooms" :key="room.id" class="room-card" @click="openRoom(room)">
        <view class="thumb-wrap">
          <image class="thumb" :src="roomImage(room)" mode="aspectFill" />
          <view
            class="thumb-badge"
            :class="`thumb-badge--${typeOf(roomStatusMap, room.useStatus)}`"
          >
            {{ labelOf(roomStatusMap, room.useStatus) }}
          </view>
        </view>

        <view class="card-body">
          <view class="title-row">
            <text class="room-name">{{ room.buildingName }} · {{ room.roomNumber }}</text>
            <view class="rent">
              <text class="rent-num">{{ roomRent(room) }}</text>
              <text class="rent-unit">元/月</text>
            </view>
          </view>

          <view class="meta-row">
            <text class="meta-strong">{{ roomArea(room) }} ㎡</text>
            <text class="meta-dot">·</text>
            <text class="meta-text">{{ roomLayout(room) }}</text>
          </view>

          <text class="room-desc">{{ roomSummary(room) }}</text>

          <view class="foot-row">
            <view class="tag-row">
              <text v-for="tag in roomTags(room)" :key="tag" class="tag">{{ tag }}</text>
            </view>
            <view class="view-btn">查看</view>
          </view>
        </view>
      </view>

      <empty-block v-if="!loading && rooms.length === 0" text="没有符合条件的房源" icon="🏠" />
      <view v-if="loading" class="loading-text">加载中…</view>
      <view v-else-if="rooms.length > 0 && rooms.length >= total" class="loading-text">
        没有更多了
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
import { listBuildings, pageRooms } from '@/utils/api'
import { roomStatusMap, labelOf, typeOf } from '@/utils/dict'
import {
  BUILDING_IMAGE,
  roomImage,
  roomArea,
  roomRent,
  roomLayout,
  roomSummary,
  roomTags
} from '@/utils/room'

const buildings = ref([])
const buildingNames = ref(['全部楼宇'])
const buildingIndex = ref(0)
const keyword = ref('')
const statusFilter = ref('')
const rooms = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)

const statusFilters = [
  { label: '全部状态', value: '' },
  { label: '可申请', value: 'VACANT' },
  { label: '已入住', value: 'OCCUPIED' }
]

onLoad(async () => {
  await loadBuildings()
  await reload()
})

onPullDownRefresh(async () => {
  await reload()
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  loadMore()
})

function loadMore() {
  if (rooms.value.length < total.value && !loading.value) {
    pageNum.value += 1
    loadRooms()
  }
}

async function loadBuildings() {
  try {
    buildings.value = await listBuildings()
    buildingNames.value = ['全部楼宇', ...buildings.value.map((item) => item.buildingName)]
  } catch (e) {
    buildings.value = []
  }
}

function changeBuilding(index) {
  if (buildingIndex.value === index) {
    return
  }
  buildingIndex.value = index
  reload()
}

function changeStatus(value) {
  statusFilter.value = value
  reload()
}

function currentBuildingId() {
  const index = buildingIndex.value
  if (index === 0) {
    return undefined
  }
  return buildings.value[index - 1]?.id
}

async function reload() {
  pageNum.value = 1
  rooms.value = []
  total.value = 0
  await loadRooms()
}

async function loadRooms() {
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    const page = await pageRooms({
      buildingId: currentBuildingId(),
      useStatus: statusFilter.value || undefined,
      keyword: keyword.value.trim() || undefined,
      pageNum: pageNum.value,
      pageSize
    })
    total.value = page.total || 0
    rooms.value = pageNum.value === 1 ? page.list || [] : rooms.value.concat(page.list || [])
  } catch (e) {
    // 请求层已提示
  } finally {
    loading.value = false
  }
}

function openRoom(room) {
  const payload = encodeURIComponent(JSON.stringify(room))
  uni.navigateTo({ url: `/pages/rooms/detail?room=${payload}` })
}
</script>

<style scoped>
.rooms-page {
  background: #f5f6fa;
  padding-bottom: 40rpx;
}

/* ---------- 顶部小 hero ---------- */
.hero {
  position: relative;
  height: 280rpx;
  margin: 24rpx 24rpx 0;
  border-radius: 24rpx;
  overflow: hidden;
  box-shadow: 0 10rpx 26rpx rgba(43, 109, 246, 0.16);
}

.hero-img {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
}

.hero-mask {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  background: linear-gradient(120deg, rgba(24, 32, 48, 0.72) 0%, rgba(24, 32, 48, 0.28) 60%, rgba(24, 32, 48, 0.08) 100%);
}

.hero-text {
  position: absolute;
  left: 28rpx;
  bottom: 28rpx;
  right: 28rpx;
}

.hero-title {
  display: block;
  color: #ffffff;
  font-size: 36rpx;
  font-weight: 700;
  letter-spacing: 1rpx;
  text-shadow: 0 4rpx 12rpx rgba(0, 0, 0, 0.24);
}

.hero-sub {
  display: block;
  margin-top: 10rpx;
  color: rgba(255, 255, 255, 0.86);
  font-size: 23rpx;
}

/* ---------- 筛选区 ---------- */
.filter-wrap {
  position: sticky;
  /* 吸附在 H5 原生导航栏下方，避免被固定头部遮挡 */
  top: var(--window-top, 0px);
  z-index: 20;
  padding: 20rpx 24rpx 0;
  background: #f5f6fa;
}

.filter-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 20rpx 0 12rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.05);
}

.search-row {
  display: flex;
  align-items: center;
  background: #f6f7fb;
  border-radius: 999rpx;
  padding: 0 24rpx;
  height: 76rpx;
  margin: 0 20rpx;
}

.search-icon {
  font-size: 24rpx;
  margin-right: 10rpx;
}

.search-input {
  flex: 1;
  font-size: 26rpx;
  height: 76rpx;
}

.search-btn {
  color: #2b6df6;
  font-size: 25rpx;
  padding-left: 16rpx;
}

.pill-scroll {
  white-space: nowrap;
  margin-top: 16rpx;
}

.pill-line {
  display: flex;
  /* 内容宽度自适应，保证横向可滑动时胶囊不被压缩 */
  width: max-content;
  gap: 14rpx;
  padding: 4rpx 20rpx;
}

.pill-line--status {
  margin-top: 10rpx;
}

.pill {
  flex-shrink: 0;
  padding: 12rpx 28rpx;
  border-radius: 999rpx;
  font-size: 24rpx;
  line-height: 1.4;
}

.pill-active {
  background: #2b6df6;
  color: #ffffff;
  box-shadow: 0 6rpx 16rpx rgba(43, 109, 246, 0.24);
}

.pill-normal {
  background: #f0f2f7;
  color: #616879;
}

/* ---------- 房源卡片 ---------- */
.list-wrap {
  padding: 24rpx 24rpx 0;
}

.list-count {
  display: block;
  font-size: 24rpx;
  color: #8a90a2;
  margin: 16rpx 4rpx 16rpx;
}

.room-card {
  background: #ffffff;
  border-radius: 22rpx;
  overflow: hidden;
  margin-bottom: 24rpx;
  box-shadow: 0 8rpx 24rpx rgba(31, 36, 48, 0.06);
}

.thumb-wrap {
  position: relative;
  width: 100%;
  /* 16:10 大图 */
  padding-top: 62.5%;
  background: #eef0f5;
}

.thumb {
  position: absolute;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
}

.thumb-badge {
  position: absolute;
  left: 20rpx;
  top: 20rpx;
  padding: 8rpx 20rpx;
  border-radius: 999rpx;
  font-size: 22rpx;
  color: #ffffff;
  backdrop-filter: blur(6rpx);
}

.thumb-badge--success {
  background: rgba(22, 163, 74, 0.92);
}

.thumb-badge--primary {
  background: rgba(43, 109, 246, 0.92);
}

.thumb-badge--info {
  background: rgba(90, 96, 114, 0.9);
}

.card-body {
  padding: 24rpx 26rpx 22rpx;
}

.title-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.room-name {
  font-size: 32rpx;
  font-weight: 700;
  color: #1f2430;
}

.rent {
  display: flex;
  align-items: baseline;
}

.rent-num {
  font-size: 36rpx;
  font-weight: 700;
  color: #f97316;
}

.rent-unit {
  font-size: 22rpx;
  color: #f97316;
  margin-left: 4rpx;
}

.meta-row {
  display: flex;
  align-items: center;
  margin-top: 10rpx;
}

.meta-strong {
  font-size: 25rpx;
  color: #4a5163;
  font-weight: 600;
}

.meta-dot {
  margin: 0 10rpx;
  color: #c4c9d6;
}

.meta-text {
  font-size: 25rpx;
  color: #5a6072;
}

.room-desc {
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #8a90a2;
  line-height: 1.6;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
}

.foot-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid #f2f4f8;
}

.tag-row {
  display: flex;
  gap: 12rpx;
  flex: 1;
  overflow: hidden;
}

.tag {
  padding: 8rpx 18rpx;
  border-radius: 10rpx;
  background: #f4f7ff;
  color: #4a6fa5;
  font-size: 21rpx;
}

.view-btn {
  flex-shrink: 0;
  margin-left: 16rpx;
  padding: 12rpx 32rpx;
  border-radius: 999rpx;
  background: linear-gradient(135deg, #2b6df6, #4f8bff);
  color: #ffffff;
  font-size: 24rpx;
  box-shadow: 0 6rpx 16rpx rgba(43, 109, 246, 0.24);
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
