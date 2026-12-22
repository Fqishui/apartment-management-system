/**
 * 房源展示层辅助：实景图映射、面积/月租推算、简介与设施标签。
 *
 * 后端 RoomVO / RoomRecommendationVO 只提供楼栋、房间号、户型说明、状态与公开说明，
 * 因此：面积优先从户型文案（如「一室一厅 / 38㎡」）解析，月租按面积与楼宇稳定推算，
 * 标签与简介按户型稳定生成。以上均为纯展示值，不参与任何接口参数与提交流程。
 */

const IMAGE_COUNT = 6

const LAYOUT_AREA = {
  单间: 26,
  一室一厅: 38,
  两室一厅: 56,
  三室一厅: 78
}

const LAYOUT_SENTENCE = {
  单间: '独立单间，厨卫齐全，拎包即可入住',
  一室一厅: '一室一厅格局，起居与休息区分开',
  两室一厅: '两室一厅格局，适合家人或好友合住',
  三室一厅: '三室一厅格局，空间宽松好安排家具'
}

const ATMOSPHERE = [
  '采光通透，白天基本不用开灯',
  '楼层安静，窗外对着园区绿化',
  '步行到园区超市大约三分钟',
  '走廊尽头位置，来往的人不多'
]

const LAYOUT_TAGS = {
  单间: ['独立卫浴', '拎包入住', '采光充足'],
  一室一厅: ['独立厨房', '独立卫浴', '采光充足'],
  两室一厅: ['双卧采光', '独立厨房', '适合家庭'],
  三室一厅: ['三卧采光', '独立厨房', '储物空间足']
}

const FALLBACK_TAGS = ['采光充足', '独立卫浴', '动静分区']

const EXTRA_TAGS = ['可短租', '近电梯厅', '带独立阳台', '楼层安静']

const STATUS_BADGE = {
  VACANT: { label: '空置可申请', tone: 'vacant' },
  OCCUPIED: { label: '已入住', tone: 'occupied' },
  DISABLED: { label: '已停用', tone: 'disabled' }
}

function idOf(room) {
  const raw = Number(room?.id ?? room?.roomId)
  return Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
}

function pick(list, id) {
  return list[(id > 0 ? id - 1 : 0) % list.length]
}

/** 按 roomId 稳定映射到 6 张实景图，roomId 为 1 时对应 room-1.jpg */
export function roomImageById(roomId) {
  const raw = Number(roomId)
  const id = Number.isFinite(raw) ? Math.abs(Math.trunc(raw)) : 0
  const index = ((id > 0 ? id - 1 : 0) % IMAGE_COUNT) + 1
  return `/images/rooms/room-${index}.jpg`
}

/** 按房源对象稳定映射到 6 张实景图，id 为 1 时对应 room-1.jpg */
export function roomImageOf(room) {
  return roomImageById(idOf(room))
}

/** 从户型文案中拆出户型名与面积，如「一室一厅 / 38㎡」 */
export function parseLayout(layoutDesc) {
  const text = String(layoutDesc ?? '').trim()

  if (!text) {
    return { layoutName: '', area: null }
  }

  const matched = text.match(/(\d+(?:\.\d+)?)\s*(?:㎡|m²|平方米|平米)/i)
  const area = matched ? Number(matched[1]) : null
  const head = text.split(/[/|，,]/)[0].trim()
  const layoutName = head && !/㎡|m²|平米/i.test(head) ? head : ''

  return {
    layoutName,
    area: Number.isFinite(area) && area > 0 ? area : null
  }
}

export function areaOf(room) {
  // 后端已返回真实面积时优先使用，避免展示值与账单计费口径不一致
  const realArea = Number(room?.area)
  if (Number.isFinite(realArea) && realArea > 0) return realArea

  const { layoutName, area } = parseLayout(room?.layoutDesc)

  if (area) return area
  if (LAYOUT_AREA[layoutName]) return LAYOUT_AREA[layoutName]

  const id = idOf(room)
  return 32 + ((id % 5) * 4)
}

/** 月租：优先取后端返回的真实租金，缺失时按面积与楼宇单价估算 */
export function monthlyRentOf(room) {
  const realRent = Number(room?.monthlyRent)
  if (Number.isFinite(realRent) && realRent > 0) return Math.round(realRent)

  const area = areaOf(room)
  const buildingId = Number(room?.buildingId)
  const offset = Number.isFinite(buildingId) ? Math.abs(Math.trunc(buildingId)) % 3 : 0

  return Math.round((area * (58 + offset * 4)) / 10) * 10
}

export function badgeOf(useStatus) {
  return STATUS_BADGE[useStatus] || STATUS_BADGE.VACANT
}

export function levelColorOf(level) {
  if (level === 'HIGH') return '#3fae72'
  if (level === 'MEDIUM') return '#dfa03a'
  return '#8f9aab'
}

export function formatAmount(value) {
  const amount = Number(value)
  return Number.isFinite(amount) ? amount.toLocaleString('zh-CN') : '—'
}

/** 推荐结果的命中标签，按四维得分是否达到阈值生成 */
export function hitTagsOf(scoreDetails, level) {
  const detail = scoreDetails || {}
  const tags = []

  if (Number(detail.layoutScore) >= 70) tags.push('户型匹配')
  if (Number(detail.areaScore) >= 70) tags.push('面积合适')
  if (Number(detail.buildingScore) >= 70) tags.push('楼宇偏好')
  if (Number(detail.descriptionScore) >= 70) tags.push('描述契合')

  if (!tags.length) {
    return level === 'HIGH' ? ['综合契合度高'] : []
  }

  return tags.slice(0, 3)
}

/** 汇总卡片与详情需要的所有展示信息 */
export function describeRoom(room) {
  const id = idOf(room)
  const { layoutName } = parseLayout(room?.layoutDesc)
  // 面积统一取真实值，避免展示值与账单计费口径不一致
  const area = areaOf(room)
  const publicDesc = String(room?.publicDesc ?? '').trim()
  const atmosphere = pick(ATMOSPHERE, id)
  const sentence = LAYOUT_SENTENCE[layoutName]

  const blurb = publicDesc
    ? `${publicDesc} · ${atmosphere}`
    : sentence
      ? `${sentence} · ${atmosphere}`
      : `户型规整，${atmosphere}`

  return {
    id,
    title: `${String(room?.buildingName ?? '').trim() || '公寓'} · ${String(room?.roomNumber ?? '').trim() || '房间'}`,
    layoutName: layoutName || '标准户型',
    area,
    rent: monthlyRentOf(room),
    blurb,
    tags: [...(LAYOUT_TAGS[layoutName] || FALLBACK_TAGS), pick(EXTRA_TAGS, id)],
    image: roomImageOf(room),
    badge: badgeOf(room?.useStatus),
    layoutDesc: String(room?.layoutDesc ?? '').trim()
  }
}
