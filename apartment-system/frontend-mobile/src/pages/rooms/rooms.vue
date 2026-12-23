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

        <!-- 更多筛选：价格 / 户型 / 朝向 -->
        <view
          class="filter-item"
          :class="{ 'filter-item--active': openPanel === 'more' || moreActive }"
          @click="togglePanel('more')"
        >
          <text class="filter-label">{{ moreActive ? `更多·${moreCount}` : '更多' }}</text>
          <text class="filter-caret" :class="{ 'filter-caret--open': openPanel === 'more' }">▾</text>
        </view>

        <view class="filter-divider" />

        <view
          class="filter-item filter-item--search"
          :class="{ 'filter-item--active': openPanel === 'search' || keyword !== '' }"
          @click="togglePanel('search')"
        >
          <text class="filter-icon">🔍</text>
          <text class="filter-label">{{ keyword || '房间号' }}</text>
        </view>
      </view>

      <!-- 已选条件：可单独移除，避免用户忘记自己加了什么条件 -->
      <scroll-view v-if="activeChips.length" scroll-x class="chip-scroll">
        <view class="chip-line">
          <view
            v-for="chip in activeChips"
            :key="chip.key"
            class="chip-item"
            @click="removeChip(chip.key)"
          >
            <text class="chip-text">{{ chip.label }}</text>
            <text class="chip-close">✕</text>
          </view>
          <view v-if="activeChips.length > 1" class="chip-clear" @click="clearAllFilters">清空</view>
        </view>
      </scroll-view>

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

      <view v-else-if="openPanel === 'more'" class="dropdown">
        <view class="more-group">
          <text class="more-title">价格</text>
          <view class="option-grid">
            <view
              v-for="item in priceOptions"
              :key="item.value"
              class="option"
              :class="{ 'option-active': moreDraft.price === item.value }"
              @click="moreDraft.price = item.value"
            >
              {{ item.label }}
            </view>
          </view>
        </view>

        <view class="more-group">
          <text class="more-title">面积</text>
          <view class="option-grid">
            <view
              v-for="item in areaOptions"
              :key="item.value"
              class="option"
              :class="{ 'option-active': moreDraft.area === item.value }"
              @click="moreDraft.area = item.value"
            >
              {{ item.label }}
            </view>
          </view>
        </view>

        <view class="more-group">
          <text class="more-title">户型</text>
          <view class="option-grid">
            <view
              v-for="item in layoutOptions"
              :key="item.value"
              class="option"
              :class="{ 'option-active': moreDraft.layout === item.value }"
              @click="moreDraft.layout = item.value"
            >
              {{ item.label }}
            </view>
          </view>
        </view>

        <view class="more-group">
          <text class="more-title">朝向</text>
          <view class="option-grid">
            <view
              v-for="item in orientationOptions"
              :key="item.value"
              class="option"
              :class="{ 'option-active': moreDraft.orientation === item.value }"
              @click="moreDraft.orientation = item.value"
            >
              {{ item.label }}
            </view>
          </view>
        </view>

        <view class="more-group">
          <text class="more-title">排序</text>
          <view class="option-grid">
            <view
              v-for="item in sortOptions"
              :key="item.value"
              class="option"
              :class="{ 'option-active': moreDraft.sort === item.value }"
              @click="moreDraft.sort = item.value"
            >
              {{ item.label }}
            </view>
          </view>
        </view>

        <view class="more-foot">
          <view class="more-reset" @click="resetMoreDraft">重置</view>
          <view class="more-confirm" @click="applyMore">确定</view>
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
            <image
              class="thumb"
              :src="imageSrcOf(room)"
              mode="aspectFill"
              lazy-load
              @error="onImageError(room)"
            />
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

        <empty-block
          v-else-if="!loading && loadError"
          text="房源加载失败，检查网络后重试"
          icon="⚠️"
        >
          <view class="retry-btn" @click="reload">重新加载</view>
        </empty-block>

        <empty-block v-else-if="!loading && rooms.length === 0" text="没有符合条件的房源" icon="🏠" />

        <!-- 空结果时给出快捷出口，避免用户卡在组合条件里 -->
        <view
          v-if="!loading && !loadError && rooms.length === 0 && hasFilter"
          class="empty-clear"
          @click="clearAllFilters"
        >
          清除全部筛选，看看全部房源
        </view>
        <view v-if="loading && rooms.length > 0" class="loading-text">加载中…</view>
        <view v-else-if="rooms.length > 0 && rooms.length >= total" class="loading-text">
          没有更多了
        </view>
      </view>
    </view>

    <!-- 页签二：智能推荐（复用独立页同一套组件） -->
    <view v-if="tab === 'recommend'" class="rec-wrap">
      <recommend-panel embedded @browse="applyPendingFilter" />
    </view>
  </view>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { onLoad, onPageScroll, onPullDownRefresh, onReachBottom, onShow } from '@dcloudio/uni-app'
import { listBuildings, pageRooms } from '@/utils/api'
import { takePendingRoomsFilter } from '@/utils/filters'
import { roomStatusMap, labelOf, typeOf } from '@/utils/dict'
import {
  BUILDING_IMAGE,
  ROOM_LAYOUTS,
  ROOM_ORIENTATIONS,
  roomImage,
  roomArea,
  roomRent,
  roomLayout,
  roomOrientation,
  roomSummary,
  roomTags
} from '@/utils/room'

const tab = ref('rooms')
/** 当前展开的筛选下拉：building / status / more / search，空串表示收起 */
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
/** 本地筛选模式下一次拉取的最大条数，与后端 pageSize 上限一致 */
const MAX_LOCAL_POOL = 100
const loading = ref(false)
/** 首屏请求失败标记，用于展示重试态而不是空结果 */
const loadError = ref(false)
/** 列表滚动位置：从详情返回时恢复，避免用户重新往下翻 */
const listScrollTop = ref(0)
/** 主图加载失败的房源 id，失败后回退到本地楼栋图 */
const failedImages = ref([])
/** 首屏先挂几张图，滚动后逐步放开，等价于 H5 下的懒加载 */
const imageWindow = ref(4)

/** 上次「更多」筛选条件的本地缓存键 */
const MORE_FILTER_KEY = 'owner_rooms_more_filter'

/** 更多筛选的空条件模板，草稿与生效条件都基于它 */
function emptyMoreFilter() {
  return { price: '', area: '', layout: '', orientation: '', sort: '' }
}

/** 更多筛选已生效的条件（进入页面时从本地缓存恢复） */
const moreFilter = ref(emptyMoreFilter())
/** 更多筛选面板里的草稿条件，点「确定」才生效 */
const moreDraft = ref(emptyMoreFilter())
/** 本地筛选模式下的全量候选房源（价格/面积/户型/朝向为前端展示口径） */
const localPool = ref([])

// 价格档位由当前可租房源的租金分布动态推导，换数据后档位自动跟着变
const priceRange = ref({ min: 0, max: 0 })

/** 解析价格条件区间：值形如 lt2400 / 2400-2800 / gte2800 */
function priceBucketOf(value) {
  if (!value) {
    return null
  }
  let matched = /^lt(\d+)$/.exec(value)
  if (matched) {
    return { min: 0, max: Number(matched[1]) }
  }
  matched = /^gte(\d+)$/.exec(value)
  if (matched) {
    return { min: Number(matched[1]), max: Infinity }
  }
  matched = /^(\d+)-(\d+)$/.exec(value)
  if (matched) {
    return { min: Number(matched[1]), max: Number(matched[2]) }
  }
  return null
}

const priceOptions = computed(() => {
  const { min, max } = priceRange.value
  const base = [{ label: '不限', value: '' }]
  if (!max || max <= min) {
    return base
  }
  const step = Math.max(100, Math.round((max - min) / 3 / 100) * 100)
  const low = Math.floor(min / 100) * 100 + step
  const high = low + step
  return [
    ...base,
    { label: `${low} 元以下`, value: `lt${low}` },
    { label: `${low}-${high} 元`, value: `${low}-${high}` },
    { label: `${high} 元以上`, value: `gte${high}` }
  ]
})

// 面积区间贴合演示数据的面积分布（58 / 73 / 88 ㎡）
const areaOptions = [
  { label: '不限', value: '' },
  { label: '60 ㎡ 以下', value: 'lt60', min: 0, max: 60 },
  { label: '60-80 ㎡', value: '60-80', min: 60, max: 80 },
  { label: '80 ㎡ 以上', value: 'gte80', min: 80, max: Infinity }
]

const sortOptions = [
  { label: '默认排序', value: '' },
  { label: '租金从低到高', value: 'rentAsc' },
  { label: '租金从高到低', value: 'rentDesc' },
  { label: '面积从大到小', value: 'areaDesc' }
]

const layoutOptions = [{ label: '不限', value: '' }, ...ROOM_LAYOUTS.map((item) => ({ label: item, value: item }))]

const orientationOptions = [
  { label: '不限', value: '' },
  ...ROOM_ORIENTATIONS.map((item) => ({ label: item, value: item }))
]

const statusFilters = [
  { label: '全部状态', value: '' },
  { label: '可申请', value: 'VACANT' },
  { label: '已入住', value: 'OCCUPIED' }
]

/** 只接受当前选项表里仍存在的值，避免旧缓存的档位或字段结构影响筛选 */
function restoreMoreFilter() {
  let cached = null
  try {
    cached = uni.getStorageSync(MORE_FILTER_KEY)
  } catch (e) {
    cached = null
  }
  if (!cached || typeof cached !== 'object') {
    return emptyMoreFilter()
  }

  const restored = emptyMoreFilter()
  if (priceBucketOf(cached.price)) {
    restored.price = cached.price
  }
  if (areaOptions.some((item) => item.value === cached.area)) {
    restored.area = cached.area
  }
  if (layoutOptions.some((item) => item.value === cached.layout)) {
    restored.layout = cached.layout
  }
  if (orientationOptions.some((item) => item.value === cached.orientation)) {
    restored.orientation = cached.orientation
  }
  if (sortOptions.some((item) => item.value === cached.sort)) {
    restored.sort = cached.sort
  }
  return restored
}

/** 缓存最近一次「更多」筛选：有条件时写入，全部清空时移除 */
function cacheMoreFilter(value) {
  try {
    const hasValue = ['price', 'area', 'layout', 'orientation', 'sort'].some((key) => value[key])
    if (hasValue) {
      uni.setStorageSync(MORE_FILTER_KEY, { ...value })
      return
    }
    uni.removeStorageSync(MORE_FILTER_KEY)
  } catch (e) {
    // 缓存失败不影响筛选本身
  }
}

// 进入页面先恢复上次筛选，再监听变化持续写回本地
moreFilter.value = restoreMoreFilter()
moreDraft.value = { ...moreFilter.value }
watch(moreFilter, cacheMoreFilter, { deep: true })

onLoad(async (options) => {
  // 支持从其他入口带参进入推荐页签
  if (options && options.tab === 'recommend') {
    tab.value = 'recommend'
  }
  await loadBuildings()
  const pending = takePendingRoomsFilter()
  if (pending) {
    applyPendingFilter(pending)
  } else {
    await reload()
  }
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

onPageScroll((event) => {
  listScrollTop.value = event.scrollTop
  // 每滚动约 500px 多放开 3 张图片，兼顾首屏速度与滚动流畅
  const need = 4 + Math.ceil(event.scrollTop / 500) * 3
  if (need > imageWindow.value) {
    imageWindow.value = need
  }
})

// 页面栈保留：从详情返回时恢复滚动位置，筛选条件与已加载分页本来就不会丢
onShow(() => {
  // 推荐页用 switchTab 跳过来时页面可能已存在，这里再取一次待应用条件
  const pending = takePendingRoomsFilter()
  if (pending) {
    applyPendingFilter(pending)
    return
  }
  if (tab.value !== 'rooms' || listScrollTop.value <= 0) {
    return
  }
  restoreScroll(listScrollTop.value)
})

/** 应用推荐页带来的条件（户型 + 楼宇），并切回在租房源 */
function applyPendingFilter(pending) {
  const layout = pending && pending.layout
  if (layout && layoutOptions.some((item) => item.value === layout)) {
    moreFilter.value = { ...moreFilter.value, layout }
  }

  const buildingId = pending && pending.buildingId
  if (buildingId) {
    const index = buildings.value.findIndex((item) => String(item.id) === String(buildingId))
    if (index > -1) {
      buildingIndex.value = index + 1
    }
  }

  tab.value = 'rooms'
  closePanel()
  reload()
}

/** H5 返回时路由可能重置滚动，多次重试确保落到原位置 */
function restoreScroll(target) {
  let tries = 0
  const apply = () => {
    tries += 1
    uni.pageScrollTo({ scrollTop: target, duration: 0, fail: () => {} })
    if (tries < 5) {
      setTimeout(apply, 100)
    }
  }
  setTimeout(apply, 40)
}

/** 首屏只挂前几张图，滚动后逐个放开，避免一次性拉取全部实景图 */
function imageSrcOf(room) {
  const index = rooms.value.findIndex((item) => item.id === room.id)
  if (index > -1 && index >= imageWindow.value) {
    return ''
  }
  return imageOf(room)
}

/** 主图加载失败时回退到楼栋实景图，避免出现空白卡片 */
function imageOf(room) {
  return failedImages.value.indexOf(room.id) > -1 ? BUILDING_IMAGE : roomImage(room)
}

function onImageError(room) {
  if (failedImages.value.indexOf(room.id) < 0) {
    failedImages.value.push(room.id)
  }
}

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

/** 更多筛选生效中的条件个数（含排序）：0 表示未启用 */
const moreCount = computed(
  () => ['price', 'area', 'layout', 'orientation', 'sort'].filter((key) => moreFilter.value[key]).length
)

const moreActive = computed(() => moreCount.value > 0)

/** 是否存在任何生效筛选，用于空结果时提供一键清除 */
const hasFilter = computed(
  () => moreActive.value || keyword.value !== '' || statusFilter.value !== '' || buildingIndex.value > 0
)

/** 按选项表取展示文案，找不到时回退为空 */
function labelOfOption(options, value) {
  const hit = options.find((item) => item.value === value)
  return hit ? hit.label : ''
}

/** 已选条件胶囊：在筛选条下方逐项展示并支持单独移除 */
const activeChips = computed(() => {
  const chips = []

  if (buildingIndex.value > 0) {
    chips.push({ key: 'building', label: buildingNames.value[buildingIndex.value] })
  }
  if (statusFilter.value) {
    chips.push({ key: 'status', label: labelOfOption(statusFilters, statusFilter.value) })
  }
  if (keyword.value) {
    chips.push({ key: 'keyword', label: `房间号 ${keyword.value}` })
  }

  const more = moreFilter.value
  if (more.price) {
    chips.push({ key: 'price', label: `价格 ${labelOfOption(priceOptions.value, more.price)}` })
  }
  if (more.area) {
    chips.push({ key: 'area', label: `面积 ${labelOfOption(areaOptions, more.area)}` })
  }
  if (more.layout) {
    chips.push({ key: 'layout', label: more.layout })
  }
  if (more.orientation) {
    chips.push({ key: 'orientation', label: `朝向 ${more.orientation}` })
  }
  if (more.sort) {
    chips.push({ key: 'sort', label: labelOfOption(sortOptions, more.sort) })
  }

  return chips
})

function removeChip(key) {
  if (key === 'building') {
    buildingIndex.value = 0
  } else if (key === 'status') {
    statusFilter.value = ''
  } else if (key === 'keyword') {
    keyword.value = ''
  } else {
    moreFilter.value = { ...moreFilter.value, [key]: '' }
  }
  reload()
}

function togglePanel(name) {
  if (openPanel.value === name) {
    openPanel.value = ''
    return
  }
  if (name === 'more') {
    // 每次展开都用已生效条件重置草稿，取消不会污染已选条件
    moreDraft.value = { ...moreFilter.value }
    ensurePriceRange()
  }
  openPanel.value = name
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

function resetMoreDraft() {
  moreDraft.value = { price: '', area: '', layout: '', orientation: '', sort: '' }
}

/** 一键清空所有筛选条件，回到全部房源 */
function clearAllFilters() {
  moreFilter.value = { price: '', area: '', layout: '', orientation: '', sort: '' }
  keyword.value = ''
  statusFilter.value = ''
  buildingIndex.value = 0
  closePanel()
  reload()
}

function applyMore() {
  moreFilter.value = { ...moreDraft.value }
  closePanel()
  reload()
}

/** 价格、面积、户型、朝向是前端展示口径，按推导后的值匹配 */
function matchMore(room) {
  const { price, area, layout, orientation } = moreFilter.value

  if (price) {
    const bucket = priceBucketOf(price)
    if (bucket) {
      const rent = roomRent(room)
      if (rent < bucket.min || rent >= bucket.max) {
        return false
      }
    }
  }

  if (area) {
    const bucket = areaOptions.find((item) => item.value === area)
    if (bucket) {
      const value = roomArea(room)
      if (value < bucket.min || value >= bucket.max) {
        return false
      }
    }
  }

  if (layout && roomLayout(room) !== layout) {
    return false
  }

  if (orientation && roomOrientation(room) !== orientation) {
    return false
  }

  return true
}

/** 排序：租金或面积，未选择时保持后端默认顺序 */
function sortRooms(list) {
  const sort = moreFilter.value.sort
  if (!sort) {
    return list
  }
  const result = [...list]
  if (sort === 'rentAsc') {
    result.sort((a, b) => roomRent(a) - roomRent(b))
  } else if (sort === 'rentDesc') {
    result.sort((a, b) => roomRent(b) - roomRent(a))
  } else if (sort === 'areaDesc') {
    result.sort((a, b) => roomArea(b) - roomArea(a))
  }
  return result
}

function loadMore() {
  if (loading.value || rooms.value.length >= total.value) {
    return
  }
  if (moreActive.value) {
    // 本地筛选模式：从候选池里继续截取
    pageNum.value += 1
    rooms.value = localPool.value.slice(0, pageNum.value * pageSize)
    return
  }
  pageNum.value += 1
  loadRooms()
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

/** 首次打开更多筛选时按真实租金分布生成价格档位 */
async function ensurePriceRange() {
  if (priceRange.value.max > 0) {
    return
  }
  try {
    const page = await pageRooms({ ...serverParams(), pageNum: 1, pageSize: MAX_LOCAL_POOL })
    const rents = (page.list || []).map((room) => roomRent(room)).filter((value) => value > 0)
    if (rents.length > 0) {
      priceRange.value = { min: Math.min(...rents), max: Math.max(...rents) }
    }
  } catch (e) {
    // 取不到时价格档位只保留「不限」
  }
}

/** 服务端支持的查询条件：楼宇、状态、关键字 */
function serverParams() {
  return {
    buildingId: currentBuildingId(),
    useStatus: statusFilter.value || undefined,
    keyword: keyword.value.trim() || undefined
  }
}

async function reload() {
  pageNum.value = 1
  rooms.value = []
  localPool.value = []
  total.value = 0
  await loadRooms()
}

async function loadRooms() {
  if (loading.value) {
    return
  }
  loading.value = true
  try {
    if (moreActive.value) {
      // 价格/户型/朝向不在后端查询条件里：先取满足服务端条件的房源，再本地过滤与分页
      const page = await pageRooms({ ...serverParams(), pageNum: 1, pageSize: MAX_LOCAL_POOL })
      loadError.value = false
      localPool.value = sortRooms((page.list || []).filter(matchMore))
      total.value = localPool.value.length
      rooms.value = localPool.value.slice(0, pageSize)
      pageNum.value = 1
      return
    }
    const page = await pageRooms({ ...serverParams(), pageNum: pageNum.value, pageSize })
    loadError.value = false
    total.value = page.total || 0
    rooms.value = pageNum.value === 1 ? page.list || [] : rooms.value.concat(page.list || [])
  } catch (e) {
    // 首屏失败时展示重试态，请求层已有 toast 提示
    loadError.value = pageNum.value === 1 && rooms.value.length === 0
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
  gap: 6rpx;
  height: 100%;
}

.filter-item--search {
  flex: 1.15;
}

.filter-label {
  max-width: 130rpx;
  font-size: 24rpx;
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

/* 已选条件胶囊行 */
.chip-scroll {
  margin-top: 14rpx;
  white-space: nowrap;
}

.chip-line {
  display: flex;
  width: max-content;
  gap: 12rpx;
  padding: 0 2rpx;
}

.chip-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background: #fdf1e6;
  color: #c96a22;
  font-size: 22rpx;
}

.chip-close {
  font-size: 18rpx;
  color: #d89a63;
}

.chip-clear {
  padding: 8rpx 18rpx;
  border-radius: 999rpx;
  background: #f3ede6;
  color: #8d8175;
  font-size: 22rpx;
}

/* 下拉面板：绝对定位浮在列表之上，不挤压内容 */
.dropdown {
  position: absolute;
  left: 24rpx;
  right: 24rpx;
  top: calc(100% + 4rpx);
  z-index: 30;
  max-height: 62vh;
  overflow-y: auto;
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

/* 更多筛选：价格 / 户型 / 朝向 三组条件 */
.more-group + .more-group {
  margin-top: 20rpx;
  padding-top: 18rpx;
  border-top: 1rpx dashed #f0e7dd;
}

.more-title {
  display: block;
  margin-bottom: 14rpx;
  font-size: 23rpx;
  color: #8d8175;
}

.more-foot {
  display: flex;
  align-items: center;
  gap: 20rpx;
  margin-top: 24rpx;
  padding-top: 20rpx;
  border-top: 1rpx solid #f4ece3;
}

.more-reset {
  flex: 1;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  border-radius: 999rpx;
  background: #f3ede6;
  color: #6e6255;
  font-size: 26rpx;
}

.more-confirm {
  flex: 2;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  border-radius: 999rpx;
  background: linear-gradient(135deg, #e08a45, #d9782f);
  color: #ffffff;
  font-size: 26rpx;
  font-weight: 600;
  box-shadow: 0 8rpx 18rpx rgba(217, 120, 47, 0.24);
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

.empty-clear {
  margin: 8rpx auto 24rpx;
  padding: 16rpx 32rpx;
  width: 380rpx;
  text-align: center;
  border-radius: 999rpx;
  background: #fdf1e6;
  color: #c96a22;
  font-size: 25rpx;
  font-weight: 600;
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
  /* 图片未挂载或加载中时的浅色占位，避免闪白 */
  background: #f0ebe4;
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
