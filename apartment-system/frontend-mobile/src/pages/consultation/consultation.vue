<template>
  <view class="chat-page">
    <view class="chat-head">
      <view>
        <text class="chat-title">智能咨询</text>
        <text class="chat-sub">物业知识库 + AI 助手，入住、退房、门禁等问题都可以问</text>
      </view>
      <text class="new-session" @click="startNewSession">新会话</text>
    </view>

    <scroll-view class="chat-body" scroll-y :scroll-into-view="scrollTarget">
      <view class="chat-inner">
        <view class="welcome-card" v-if="messages.length === 0">
          <text class="welcome-title">你好，我是公寓服务助手</text>
          <text class="welcome-text">可以这样问我：</text>
          <view class="example" v-for="item in examples" :key="item" @click="useExample(item)">
            {{ item }}
          </view>
        </view>

        <view
          v-for="(msg, index) in messages"
          :key="msg.id"
          :id="`msg-${msg.id}`"
          class="msg-row"
          :class="msg.role === 'user' ? 'msg-row--user' : 'msg-row--bot'"
        >
          <view class="bubble" :class="msg.role === 'user' ? 'bubble--user' : 'bubble--bot'">
            <view v-if="msg.role === 'bot' && msg.source === 'ai'" class="source-tag source-tag--ai">AI 生成 · 仅供参考</view>
            <view v-else-if="msg.role === 'bot' && msg.source === 'system'" class="source-tag source-tag--system">智能助手</view>
            <view v-else-if="msg.role === 'bot' && msg.source === 'knowledge'" class="source-tag">知识库标准答复</view>
            <text class="bubble-text">{{ msg.text }}</text>
            <text class="bubble-time">{{ msg.time }}</text>
          </view>
          <text v-if="msg.role === 'bot' && msg.source === 'none'" class="unmatched-tip">
            未匹配到知识库内容，已记录给物业补充
          </text>
        </view>

        <view v-if="sending" class="msg-row msg-row--bot">
          <view class="bubble bubble--bot">
            <text class="bubble-text">正在思考…</text>
          </view>
        </view>
        <view id="chat-bottom" class="chat-bottom" />
      </view>
    </scroll-view>

    <view class="chat-input-bar">
      <input
        class="chat-input"
        v-model="question"
        placeholder="请输入你的问题"
        confirm-type="send"
        maxlength="500"
        @confirm="handleSend"
      />
      <view class="send-btn" :class="question.trim() ? 'send-btn--active' : ''" @click="handleSend">发送</view>
    </view>
  </view>
</template>

<script setup>
import { nextTick, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { askConsultation, listSessions, listRecords } from '@/utils/api'

const messages = ref([])
const question = ref('')
const sending = ref(false)
const sessionId = ref(null)
const scrollTarget = ref('')
let messageSeed = 0

const examples = ['如何提交入住申请？', '入住后多久能拿到门禁权限？', '退房需要提前多久申请？']

onLoad(async () => {
  await loadLatestSession()
})

function currentTime() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function pushMessage(role, text, source = 'none') {
  messageSeed += 1
  messages.value.push({
    id: `${Date.now()}-${messageSeed}`,
    role,
    text,
    time: currentTime(),
    source
  })
  scrollToBottom()
}

/** 历史记录没有 answerSource 字段，按依据标识与处理结果推断来源 */
function sourceOfRecord(record) {
  if (record.answerSource) {
    return sourceOf(record.answerSource)
  }
  if ((record.sourceRefs || '').indexOf('"ai:') >= 0) {
    return 'ai'
  }
  return record.processResult === 'NO_MATCH' ? 'none' : 'knowledge'
}

/** 后端 answerSource：KNOWLEDGE / AI / SYSTEM / NONE */
function sourceOf(answerSource) {
  const text = String(answerSource || '').toUpperCase()
  if (text.includes('AI')) {
    return 'ai'
  }
  if (text.includes('SYSTEM')) {
    return 'system'
  }
  if (text.includes('KNOWLEDGE')) {
    return 'knowledge'
  }
  return 'none'
}

function scrollToBottom() {
  nextTick(() => {
    scrollTarget.value = ''
    nextTick(() => {
      scrollTarget.value = 'chat-bottom'
    })
  })
}

async function loadLatestSession() {
  try {
    const sessions = await listSessions()
    if (!sessions || sessions.length === 0) {
      return
    }
    const target = sessions.find((item) => item.sessionStatus === 'ACTIVE') || sessions[0]
    sessionId.value = target.id
    const records = await listRecords(target.id)
    records.forEach((record) => {
      pushMessage('user', record.questionText)
      pushMessage('bot', record.answerText, sourceOfRecord(record))
    })
  } catch (e) {
    // 历史会话加载失败不阻塞提问
  }
}

function startNewSession() {
  sessionId.value = null
  messages.value = []
  question.value = ''
  uni.showToast({ title: '已开启新会话', icon: 'none' })
}

function useExample(text) {
  question.value = text
  handleSend()
}

async function handleSend() {
  const text = question.value.trim()
  if (!text || sending.value) {
    return
  }
  question.value = ''
  pushMessage('user', text)
  sending.value = true
  try {
    const result = await askConsultation({
      sessionId: sessionId.value || undefined,
      question: text
    })
    sessionId.value = result.sessionId
    pushMessage('bot', result.answerText || '暂时没有找到相关答案', sourceOf(result.answerSource))
  } catch (e) {
    pushMessage('bot', '网络或服务异常，请稍后再试')
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.chat-page {
  position: fixed;
  left: 0;
  right: 0;
  /* 适配 H5：扣除顶部导航栏与底部 tabBar 占用的高度，保证输入框始终贴底 */
  top: var(--window-top, 0);
  bottom: var(--window-bottom, 0);
  display: flex;
  flex-direction: column;
  background: #f7f4ef;
}

.chat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 32rpx;
  background: #ffffff;
  border-bottom: 1rpx solid #f4ece3;
}

.chat-title {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
}

.chat-sub {
  display: block;
  margin-top: 6rpx;
  font-size: 22rpx;
  color: #8d8175;
}

.new-session {
  font-size: 24rpx;
  color: #c96a22;
  background: #fdf1e6;
  padding: 10rpx 20rpx;
  border-radius: 999rpx;
}

.chat-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.chat-inner {
  padding: 24rpx;
  padding-bottom: 40rpx;
}

.welcome-card {
  background: #ffffff;
  border-radius: 24rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 8rpx 22rpx rgba(84, 58, 34, 0.05);
}

.welcome-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
}

.welcome-text {
  display: block;
  margin: 14rpx 0 10rpx;
  font-size: 24rpx;
  color: #8d8175;
}

.example {
  font-size: 25rpx;
  color: #c96a22;
  background: #fdf6ee;
  border-radius: 12rpx;
  padding: 16rpx 20rpx;
  margin-top: 12rpx;
}

.msg-row {
  display: flex;
  flex-direction: column;
  margin-bottom: 24rpx;
}

.msg-row--user {
  align-items: flex-end;
}

.msg-row--bot {
  align-items: flex-start;
}

.bubble {
  max-width: 82%;
  border-radius: 18rpx;
  padding: 20rpx 24rpx;
}

.bubble--user {
  background: linear-gradient(135deg, #e08a45, #d9782f);
  border-bottom-right-radius: 6rpx;
}

.bubble--bot {
  background: #ffffff;
  border-bottom-left-radius: 6rpx;
  box-shadow: 0 4rpx 14rpx rgba(84, 58, 34, 0.06);
}

.bubble-text {
  display: block;
  font-size: 27rpx;
  line-height: 1.7;
  white-space: pre-wrap;
}

.bubble--user .bubble-text {
  color: #ffffff;
}

.bubble--bot .bubble-text {
  color: #3a322a;
}

.bubble-time {
  display: block;
  margin-top: 8rpx;
  font-size: 20rpx;
  color: rgba(255, 255, 255, 0.7);
}

.bubble--bot .bubble-time {
  color: #c3b7a9;
}

.unmatched-tip {
  margin-top: 8rpx;
  font-size: 21rpx;
  color: #d97706;
}

.source-tag {
  display: inline-block;
  margin-bottom: 10rpx;
  padding: 4rpx 14rpx;
  border-radius: 999rpx;
  font-size: 19rpx;
  color: #b07a3c;
  background: #fdf3e6;
}

.source-tag--ai {
  color: #7b5cf0;
  background: #f1edff;
}

.source-tag--system {
  color: #c96a22;
  background: #fdf1e6;
}

.chat-bottom {
  height: 20rpx;
}

.chat-input-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 18rpx 24rpx calc(18rpx + env(safe-area-inset-bottom));
  background: #ffffff;
  box-shadow: 0 -6rpx 20rpx rgba(84, 58, 34, 0.06);
}

.chat-input {
  flex: 1;
  height: 76rpx;
  background: #f8f3ed;
  border-radius: 999rpx;
  padding: 0 28rpx;
  font-size: 27rpx;
}

.send-btn {
  width: 120rpx;
  height: 76rpx;
  line-height: 76rpx;
  text-align: center;
  border-radius: 999rpx;
  font-size: 27rpx;
  background: #eee7df;
  color: #b3a696;
}

.send-btn--active {
  background: linear-gradient(135deg, #e08a45, #d9782f);
  color: #ffffff;
}
</style>
