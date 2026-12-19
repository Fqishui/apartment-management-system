<template>
  <view class="rooms-page">
    <!-- 筛选区固定，只有房源列表滚动 -->
    <view class="filter-wrap">
      <view class="filter-card">
      <view class="search-row">
        <input
          class="search-input"
          v-model="keyword"
          placeholder="搜索房间号"
          confirm-type="search"
          @confirm="reload"
        />
        <text class="search-btn" @click="reload">搜索</text>
      </view>

      <view class="building-row">
        <picker mode="selector" :range="buildingNames" :value="buildingIndex" @change="onBuildingChange">
          <view class="picker-box">
            <text class="picker-text">{{ buildingNames[buildingIndex] }}</text>
            <text class="picker-arrow">▾</text>
          </view>
        </picker>
      </view>

      <view class="chip-row">
        <view
          v-for="item in statusFilters"
          :key="item.value"
          class="chip"
          :class="statusFilter === item.value ? 'chip-active' : 'chip-normal'"
          @click="changeStatus(item.value)"
        >
          {{ item.label }}
        </view>
      </view>
    </view>
    </view>

    <scroll-view class="rooms-scroll" scroll-y :lower-threshold="60" @scrolltolower="loadMore">
      <text class="list-count">共 {{ total }} 间房源</text>

      <view v-for="room in rooms" :key="room.id" class="room-card" @click="openRoom(room)">
        <view class="room-head">
          <view>
            <text class="room-name">{{ room.buildingName }} · {{ room.roomNumber }}</text>
            <text class="room-layout">{{ room.layoutDesc || '户型信息待完善' }}</text>
          </view>
          <status-tag :text="labelOf(roomStatusMap, room.useStatus)" :type="typeOf(roomStatusMap, room.useStatus)" />
        </view>
        <text class="room-desc">{{ room.publicDesc || '暂无房源说明' }}</text>
        <view class="room-foot">
          <text class="room-hint">{{ room.useStatus === 'VACANT' ? '可提交入住申请' : '当前不可申请' }}</text>
          <text class="room-action">查看详情 ›</text>
        </view>
      </view>

      <empty-block v-if="!loading && rooms.length === 0" text="没有符合条件的房源" icon="🏠" />
      <view v-if="loading" class="loading-text">加载中…</view>
      <view v-else-if="rooms.length > 0 && rooms.length >= total" class="loading-text">没有更多了</view>
      <view class="scroll-bottom-space" />
    </scroll-view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { listBuildings, pageRooms } from '@/utils/api'
import { roomStatusMap, labelOf, typeOf } from '@/utils/dict'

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

function onBuildingChange(event) {
  buildingIndex.value = Number(event.detail.value)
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
  position: fixed;
  left: 0;
  right: 0;
  top: var(--window-top, 0);
  bottom: 0;
  display: flex;
  flex-direction: column;
  background: #f5f6fa;
}

.filter-wrap {
  padding: 24rpx 24rpx 0;
}

.rooms-scroll {
  flex: 1;
  min-height: 0;
  padding: 0 24rpx;
}

.scroll-bottom-space {
  height: 40rpx;
}

.filter-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}

.search-row {
  display: flex;
  align-items: center;
  background: #f6f7fb;
  border-radius: 14rpx;
  padding: 0 20rpx;
  height: 80rpx;
}

.search-input {
  flex: 1;
  font-size: 27rpx;
  height: 80rpx;
}

.search-btn {
  color: #2b6df6;
  font-size: 26rpx;
  padding-left: 16rpx;
}

.building-row {
  margin-top: 18rpx;
}

.picker-box {
  height: 76rpx;
  background: #f6f7fb;
  border-radius: 14rpx;
  padding: 0 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.picker-text {
  font-size: 27rpx;
  color: #1f2430;
}

.picker-arrow {
  color: #9aa1b3;
  font-size: 22rpx;
}

.chip-row {
  display: flex;
  gap: 16rpx;
  margin-top: 18rpx;
}

.chip {
  flex: 1;
  text-align: center;
  padding: 14rpx 0;
  border-radius: 12rpx;
}

.list-count {
  display: block;
  font-size: 24rpx;
  color: #8a90a2;
  margin: 8rpx 4rpx 16rpx;
}

.room-card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 26rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 36, 48, 0.04);
}

.room-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.room-name {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
}

.room-layout {
  display: block;
  margin-top: 8rpx;
  font-size: 24rpx;
  color: #8a90a2;
}

.room-desc {
  display: block;
  margin-top: 16rpx;
  font-size: 25rpx;
  color: #5a6072;
  line-height: 1.6;
}

.room-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18rpx;
  padding-top: 18rpx;
  border-top: 1rpx solid #f2f4f8;
}

.room-hint {
  font-size: 23rpx;
  color: #9aa1b3;
}

.room-action {
  font-size: 25rpx;
  color: #2b6df6;
}

.loading-text {
  text-align: center;
  color: #9aa1b3;
  font-size: 24rpx;
  padding: 24rpx 0;
}
</style>
