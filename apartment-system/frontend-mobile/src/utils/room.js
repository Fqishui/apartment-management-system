// 房源展示数据：列表页与详情页共用。
// 后端 RoomVO 只返回楼宇、房间号、户型与说明，图片、面积、月租、楼层等展示信息
// 在这里按房间 id 与户型稳定推导，保证同一房源每次渲染结果一致。

const IMAGE_TOTAL = 6

// 静态图片：客厅、卧室、厨房、大客厅、卫生间、楼栋外观
export const ROOM_IMAGES = Array.from(
  { length: IMAGE_TOTAL },
  (_, index) => `/static/rooms/room-${index + 1}.jpg`
)

// 楼栋外观图，用于列表页顶部小 hero
export const BUILDING_IMAGE = '/static/rooms/room-6.jpg'

const CN_NUMBERS = { 一: 1, 二: 2, 两: 2, 三: 3, 四: 4, 五: 5, 六: 6 }

const LAYOUT_TEXTS = { 1: '一室一厅', 2: '两室一厅', 3: '三室一厅', 4: '四室两厅' }

// 各户型的基准面积（㎡）与单位租金（元/㎡·月）
const BASE_AREA = { 1: 34, 2: 62, 3: 92, 4: 118 }
const UNIT_PRICE = { 1: 45, 2: 38, 3: 33, 4: 30 }

const ORIENTATIONS = ['南向', '东南向', '西南向', '东向']

/** 稳定种子：同一房源每次生成同样的展示数据 */
function seedOf(room) {
  return Math.abs(Number(room && room.id) || 0)
}

/** 户型居室数：优先解析户型文案，缺失时按房间 id 推导 */
function roomCount(room) {
  const layout = String((room && room.layoutDesc) || '')
  const matched = layout.match(/([一二两三四五六])室/)
  if (matched) {
    return CN_NUMBERS[matched[1]] || 1
  }
  if (layout.includes('开间') || layout.includes('单间')) {
    return 1
  }
  return (seedOf(room) % 3) + 1
}

/** 按房间 id 取列表主图：申请页只有 roomId，没有完整房源对象时使用 */
export function roomImageById(roomId) {
  const seed = Math.abs(Number(roomId) || 0)
  return ROOM_IMAGES[seed % IMAGE_TOTAL]
}

/** 列表主图：按房间 id 稳定映射 6 张图片 */
export function roomImage(room) {
  return roomImageById(room && room.id)
}

/** 详情轮播：从不同起点取 4 张，避免所有房源首图相同 */
export function roomGallery(room) {
  const start = seedOf(room) % IMAGE_TOTAL
  return [0, 1, 2, 3].map((offset) => ROOM_IMAGES[(start + offset) % IMAGE_TOTAL])
}

/** 户型文案：后台已填写则取「/」前的户型部分，避免与真实面积重复展示 */
export function roomLayout(room) {
  const layout = String((room && room.layoutDesc) || '').trim()
  if (layout) {
    const head = layout.split('/')[0].trim()
    return head || layout
  }
  return LAYOUT_TEXTS[roomCount(room)] || '一室一厅'
}

/** 建筑面积（㎡）：优先取后端真实面积 */
export function roomArea(room) {
  const realArea = Number(room && room.area)
  if (Number.isFinite(realArea) && realArea > 0) return realArea

  const base = BASE_AREA[roomCount(room)] || BASE_AREA[2]
  return base + (seedOf(room) % 5) * 2
}

/** 月租（元）：优先取后端真实租金，缺失时按面积与户型单价估算 */
export function roomRent(room) {
  const realRent = Number(room && room.monthlyRent)
  if (Number.isFinite(realRent) && realRent > 0) return Math.round(realRent)

  const price = UNIT_PRICE[roomCount(room)] || UNIT_PRICE[2]
  return Math.round((roomArea(room) * price) / 50) * 50
}

/** 楼层：房间号末两位为房间序号，其余为楼层，如 1201 → 12 层 */
export function roomFloor(room) {
  const digits = String((room && room.roomNumber) || '').replace(/\D/g, '')
  if (digits.length < 3) {
    return '低楼层'
  }
  const floor = Number(digits.slice(0, digits.length - 2))
  return floor > 0 ? `${floor} 层` : '低楼层'
}

/** 朝向：按房间 id 稳定取值 */
export function roomOrientation(room) {
  return ORIENTATIONS[seedOf(room) % ORIENTATIONS.length]
}

/** 列表卡片一句话简介：后台说明优先，为空时按户型生成 */
export function roomSummary(room) {
  const desc = String((room && room.publicDesc) || '').trim()
  if (desc) {
    return desc
  }
  return `${roomLayout(room)} · ${roomOrientation(room)}采光 · 独立厨房卫浴`
}

/** 详情页「房源简介」：2-3 句自然语言描述 */
export function roomIntro(room) {
  const building = (room && room.buildingName) || '本楼栋'
  const count = roomCount(room)
  const sentences = [
    `本房源位于${building}${roomFloor(room)}，${roomLayout(room)}，建筑面积约 ${roomArea(room)} ㎡，${roomOrientation(room)}，白天采光通透。`,
    count >= 2
      ? '室内为独立厨房与卫浴，客厅与卧室分区明确，日常起居互不打扰。'
      : '室内为独立厨房与卫浴，空间紧凑实用，一个人居住也很舒展。',
    '楼栋出入需门禁授权，入住后可在本应用内完成缴费、访客预约与门禁管理。'
  ]
  const desc = String((room && room.publicDesc) || '').trim()
  return desc ? [desc, ...sentences].slice(0, 3) : sentences
}

/** 配套设施：静态清单，按户型稳定生成 */
export function roomFacilities(room) {
  const count = roomCount(room)
  return [
    { icon: '🚿', label: '独立卫浴', available: true },
    { icon: '🍳', label: '厨房', available: true },
    { icon: '❄️', label: '空调', available: true },
    { icon: '🧊', label: '冰箱', available: true },
    { icon: '🌀', label: '洗衣机', available: true },
    { icon: '📶', label: 'Wi-Fi', available: true },
    { icon: '🌿', label: '阳台', available: count >= 2 },
    { icon: '🛗', label: '电梯', available: true }
  ]
}

/** 列表卡片上的三个设施标签 */
export function roomTags(room) {
  return ['独立卫浴', '厨房', roomCount(room) >= 2 ? '阳台' : '空调']
}

/** 筛选可选项：与展示推导使用的户型、朝向保持一致 */
export const ROOM_LAYOUTS = Object.values(LAYOUT_TEXTS)
export const ROOM_ORIENTATIONS = ORIENTATIONS
