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

    <!-- 下拉展开时的点击遮罩：点空白处收起 -->
    <view v-if="openPanel" class="dropdown-mask" @click="closePanel" />

    <!-- 页签 + 筛选区整体吸顶：滚动时始终可切换视图与筛选条件 -->
    <view class="sticky-head">
      <view class="tabs">
        <view
          class="tab"
          :class="tab === 'rooms' ? 'tab-active' : ''"
          @click="switchTab('rooms')"
        >
          在租房源
        </view>
        <view
          class="tab"
          :class="tab === 'recommend' ? 'tab-active' : ''"
          @click="switchTab('recommend')"
        >
          智能推荐
        </view>
      </view>

      <!-- 筛选条：单行下拉，仿贝壳的紧凑筛选栏 -->
      <view class="filter-bar">
        <view
          class="filter-item"
          :class="{ 'filter-item--active': openPanel === 'building' || buildingIndex > 0 }"
          @click="togglePanel('building')"
        >
          <text class="filter-label">{{ currentBuildingLabel }}</text>
          <text class="filter-caret" :class="{ 'filter-caret--open': openPanel === 'building' }">▾</text>
        </view>

        <view class="filter-divider" />

        <view
          class="filter-item"
          :class="{ 'filter-item--active': openPanel === 'status' || statusFilter !== '' }"
          @click="togglePanel('status')"
        >
          <text class="filter-label">{{ currentStatusLabel }}</text>
          <text class="filter-caret" :class="{ 'filter-caret--open': openPanel === 'status' }">▾</text>
        </view>

        <view class="filter-divider" />

        <view
          class="filter-item"
          :class="{ 'filter-item--active': openPanel === 'search' || keyword !== '' }"
          @click="togglePanel('search')"
        >
          <text class="filter-icon">🔍</text>
          <text class="filter-label">{{ keyword || '房间号' }}</text>
        </view>
      </view>

      <!-- 下拉面板：浮在列表中，不挤压内容 -->
      <view v-if="openPanel === 'building'" class="dropdown">
        <view class="option-grid">
          <view
            v-for="(name, index) in buildingNames"
            :key="name"
            class="option"
            :class="{ 'option-active': buildingIndex === index }"
            @click="pickBuilding(index)"
          >
            {{ name }}
          </view>
        </view>
      </view>

      <view v-else-if="openPanel === 'status'" class="dropdown">
        <view class="option-grid">
          <view
            v-for="item in statusFilters"
            :key="item.value"
            class="option"
            :class="{ 'option-active': statusFilter === item.value }"
            @click="pickStatus(item.value)"
          >
            {{ item.label }}
          </view>
        </view>
      </view>

      <view v-else-if="openPanel === 'search'" class="dropdown">
        <view class="search-row">
          <text class="search-icon">🔍</text>
          <input
            class="search-input"
            v-model="keyword"
            placeholder="输入房间号，如 301"
            confirm-type="search"
            focus
            @confirm="applySearch"
          />
          <text class="search-btn" @click="applySearch">搜索</text>
        </view>
      </view>
    </view>

    <!-- 页签一：在租房源 -->
    <view v-show="tab === 'rooms'">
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

        <!-- 首屏加载：骨架屏占位，避免白屏与布局跳动 -->
        <view v-if="loading && rooms.length === 0" class="skeleton-list">
          <room-skeleton v-for="n in 3" :key="n" />
        </view>

        <empty-block v-else-if="!loading && rooms.length === 0" text="没有符合条件的房源" icon="🏠" />
        <view v-if="loading && rooms.length > 0" class="loading-text">加载中…</view>
        <view v-else-if="rooms.length > 0 && rooms.length >= total" class="loading-text">
          没有更多了
        </view>
      </view>
    </view>

    <!-- 页签二：智能推荐（复用独立页同一套组件） -->
    <view v-if="tab === 'recommend'" class="rec-wrap">
      <recommend-panel embedded />
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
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

const tab = ref('rooms')
/** 当前展开的筛选下拉：building / status / search，空串表示收起 */
const openPanel = ref('')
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

onLoad(async (options) => {
  // 支持从其他入口带参进入推荐页签
  if (options && options.tab === 'recommend') {
    tab.value = 'recommend'
  }
  await loadBuildings()
  await reload()
})

onPullDownRefresh(async () => {
  if (tab.value === 'rooms') {
    await reload()
  }
  uni.stopPullDownRefresh()
})

onReachBottom(() => {
  if (tab.value === 'rooms') {
    loadMore()
  }
})

function switchTab(next) {
  tab.value = next
  closePanel()
}

/** 下拉筛选标签：默认显示维度名，选中后显示当前值 */
const currentBuildingLabel = computed(() =>
  buildingIndex.value === 0 ? '楼宇' : buildingNames.value[buildingIndex.value] || '楼宇'
)

const currentStatusLabel = computed(() => {
  if (!statusFilter.value) {
    return '状态'
  }
  const hit = statusFilters.find((item) => item.value === statusFilter.value)
  return hit ? hit.label : '状态'
})

function togglePanel(name) {
  openPanel.value = openPanel.value === name ? '' : name
}

function closePanel() {
  openPanel.value = ''
}

function pickBuilding(index) {
  buildingIndex.value = index
  closePanel()
  reload()
}

function pickStatus(value) {
  statusFilter.value = value
  closePanel()
  reload()
}

function applySearch() {
  closePanel()
  reload()
}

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
  background: #f7f4ef;
  padding-bottom: 40rpx;
}

/* ---------- 顶部小 hero ---------- */
.hero {
  position: relative;
  height: 260rpx;
  margin: 24rpx 24rpx 0;
  border-radius: 24rpx;
  overflow: hidden;
  box-shadow: 0 10rpx 26rpx rgba(84, 58, 34, 0.12);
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
  background: linear-gradient(
    120deg,
    rgba(38, 28, 20, 0.78) 0%,
    rgba(58, 40, 26, 0.44) 58%,
    rgba(120, 72, 34, 0.16) 100%
  );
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
  color: rgba(255, 255, 255, 0.88);
  font-size: 23rpx;
}

/* ---------- 页签 + 筛选（整体吸顶） ---------- */
.sticky-head {
  position: sticky;
  /* 吸附在 H5 原生导航栏下方，避免被固定头部遮挡 */
  top: var(--window-top, 0px);
  z-index: 20;
  padding: 20rpx 24rpx 16rpx;
  background: #f7f4ef;
  /* 吸顶后与滚动内容之间保留层次，避免文字直接贴在一起 */
  box-shadow: 0 14rpx 20rpx -16rpx rgba(84, 58, 34, 0.45);
}

.tabs {
  display: flex;
  padding: 6rpx;
  background: #ffffff;
  border-radius: 999rpx;
  box-shadow: 0 6rpx 18rpx rgba(84, 58, 34, 0.06);
}

.tab {
  flex: 1;
  height: 68rpx;
  line-height: 68rpx;
  text-align: center;
  border-radius: 999rpx;
  font-size: 27rpx;
  color: #6e6255;
}

.tab-active {
  background: linear-gradient(135deg, #e08a45, #d9782f);
  color: #ffffff;
  font-weight: 600;
  box-shadow: 0 6rpx 14rpx rgba(217, 120, 47, 0.26);
}

/* ---------- 筛选条：单行下拉，仿贝壳紧凑筛选栏 ---------- */
.filter-bar {
  display: flex;
  align-items: center;
  margin-top: 16rpx;
  height: 80rpx;
  background: #ffffff;
  border-radius: 20rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.filter-item {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  height: 100%;
}

.filter-label {
  max-width: 150rpx;
  font-size: 25rpx;
  color: #5b5147;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.filter-caret {
  font-size: 20rpx;
  color: #b3a696;
  transition: transform 0.18s ease;
}

.filter-caret--open {
  transform: rotate(180deg);
  color: #d9782f;
}

.filter-icon {
  font-size: 22rpx;
}

.filter-item--active .filter-label,
.filter-item--active .filter-icon {
  color: #d9782f;
  font-weight: 600;
}

.filter-divider {
  width: 1rpx;
  height: 28rpx;
  background: #efe6dc;
  flex-shrink: 0;
}

/* 下拉面板：绝对定位浮在列表之上，不挤压内容 */
.dropdown {
  position: absolute;
  left: 24rpx;
  right: 24rpx;
  top: calc(100% + 4rpx);
  z-index: 30;
  padding: 20rpx;
  background: #ffffff;
  border-radius: 20rpx;
  box-shadow: 0 16rpx 32rpx rgba(84, 58, 34, 0.16);
}

.dropdown-mask {
  position: fixed;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  z-index: 15;
  background: rgba(43, 36, 28, 0.16);
}

.option-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.option {
  padding: 12rpx 28rpx;
  border-radius: 999rpx;
  background: #f3ede6;
  color: #6e6255;
  font-size: 24rpx;
  line-height: 1.4;
  border: 1rpx solid transparent;
}

.option-active {
  background: #fdf1e6;
  color: #c96a22;
  border-color: rgba(217, 120, 47, 0.4);
  font-weight: 600;
}

.search-row {
  display: flex;
  align-items: center;
  background: #f8f3ed;
  border-radius: 999rpx;
  padding: 0 24rpx;
  height: 76rpx;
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
  color: #d9782f;
  font-size: 25rpx;
  padding-left: 16rpx;
}

/* ---------- 房源卡片 ---------- */
.list-wrap {
  padding: 24rpx 24rpx 0;
}

.list-count {
  display: block;
  font-size: 24rpx;
  color: #8d8175;
  margin: 0 4rpx 16rpx;
}

.skeleton-list {
  padding-bottom: 8rpx;
}

.room-card {
  background: #ffffff;
  border-radius: 24rpx;
  overflow: hidden;
  margin-bottom: 24rpx;
  box-shadow: 0 10rpx 26rpx rgba(84, 58, 34, 0.07);
}

.thumb-wrap {
  position: relative;
  width: 100%;
  /* 16:10 大图 */
  padding-top: 62.5%;
  background: #f0ebe4;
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
  background: rgba(217, 120, 47, 0.92);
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
  color: #2b241c;
}

.rent {
  display: flex;
  align-items: baseline;
}

.rent-num {
  font-size: 36rpx;
  font-weight: 700;
  color: #d9782f;
}

.rent-unit {
  font-size: 22rpx;
  color: #d9782f;
  margin-left: 4rpx;
}

.meta-row {
  display: flex;
  align-items: center;
  margin-top: 10rpx;
}

.meta-strong {
  font-size: 25rpx;
  color: #5b5147;
  font-weight: 600;
}

.meta-dot {
  margin: 0 10rpx;
  color: #cdc0b2;
}

.meta-text {
  font-size: 25rpx;
  color: #8d8175;
}

.room-desc {
  display: block;
  margin-top: 12rpx;
  font-size: 23rpx;
  color: #8d8175;
  line-height: 1.6;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.foot-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f4ece3;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  flex: 1;
  min-width: 0;
}

.tag {
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  background: #fdf6ee;
  color: #a1703f;
  font-size: 21rpx;
}

.view-btn {
  flex-shrink: 0;
  margin-left: 16rpx;
  padding: 10rpx 26rpx;
  border-radius: 999rpx;
  background: #fdf1e6;
  color: #c96a22;
  font-size: 24rpx;
  font-weight: 600;
}

.loading-text {
  text-align: center;
  color: #b3a696;
  font-size: 23rpx;
  padding: 24rpx 0;
}

/* ---------- 推荐页签 ---------- */
.rec-wrap {
  padding: 24rpx 24rpx 0;
}
</style>
