<template>
  <div class="page consultation-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">智能咨询</h2>
        <p class="page-desc">优先使用物业知识库答复，未命中时由 AI 大模型补充，仅供参考。</p>
      </div>
      <el-button type="primary" :icon="Plus" @click="startNew">新建会话</el-button>
    </div>

    <div class="chat-layout panel">
      <aside class="session-side">
        <div class="side-title">历史会话</div>
        <div class="session-list">
          <div
            v-for="item in sessions"
            :key="item.id"
            class="session-item"
            :class="{ active: item.id === activeSessionId }"
            @click="openSession(item)"
          >
            <div class="session-name">{{ item.sessionTitle || '未命名会话' }}</div>
            <div class="session-time">{{ formatDateTime(item.updatedAt || item.createdAt) }}</div>
          </div>
          <el-empty v-if="sessions.length === 0" description="暂无历史会话" :image-size="60" />
        </div>
      </aside>

      <section class="chat-main">
        <div ref="chatBody" class="chat-body">
          <div v-if="messages.length === 0" class="chat-welcome">
            <div class="welcome-title">您好，我是公寓服务助手</div>
            <div class="welcome-desc">可以咨询入住、退房、门禁、访客登记等常见问题。</div>
            <div class="quick-list">
              <div v-for="item in quickQuestions" :key="item" class="quick-item" @click="send(item)">
                {{ item }}
              </div>
            </div>
          </div>

          <div v-for="(item, index) in messages" :key="index" class="message" :class="item.role">
            <div class="bubble">
              <div v-if="item.role === 'bot'" class="source-row">
                <span class="source-tag" :class="item.sourceClass">{{ item.sourceLabel }}</span>
              </div>
              <div class="bubble-text">{{ item.text }}</div>
            </div>
          </div>

          <div v-if="sending" class="message bot">
            <div class="bubble typing">正在回复…</div>
          </div>
        </div>

        <div class="chat-input">
          <el-input
            v-model="question"
            type="textarea"
            :rows="2"
            maxlength="500"
            resize="none"
            placeholder="请输入您的问题，Enter 发送，Shift + Enter 换行"
            @keydown.enter.exact.prevent="send()"
          />
          <div class="input-actions">
            <span class="muted">答复由知识库或 AI 生成，仅作参考</span>
            <el-button type="primary" :loading="sending" :disabled="!question.trim()" @click="send()">
              发送
            </el-button>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { listSessions, listRecords, askConsultation } from '@/api'
import { formatDateTime } from '@/utils/format'

const sessions = ref([])
const activeSessionId = ref(null)
const messages = ref([])
const question = ref('')
const sending = ref(false)
const chatBody = ref(null)

const quickQuestions = [
  '如何提交入住申请？',
  '退房流程是怎样的？',
  '门禁卡怎么办理？',
  '访客需要提前多久登记？'
]

function sourceMeta(source) {
  if (source === 'KNOWLEDGE') {
    return { label: '知识库标准答复', className: 'source-knowledge' }
  }
  if (source === 'AI') {
    return { label: 'AI 生成 · 仅供参考', className: 'source-ai' }
  }
  return { label: '未匹配到标准答案', className: 'source-none' }
}

function sourceFromRefs(refs) {
  if (!refs) {
    return 'NONE'
  }
  if (refs.indexOf('ai:') > -1) {
    return 'AI'
  }
  if (refs.indexOf('knowledge:') > -1) {
    return 'KNOWLEDGE'
  }
  return 'NONE'
}

async function loadSessions() {
  try {
    sessions.value = await listSessions()
  } catch (e) {
    sessions.value = []
  }
}

function startNew() {
  activeSessionId.value = null
  messages.value = []
  question.value = ''
}

async function openSession(session) {
  activeSessionId.value = session.id
  messages.value = []
  try {
    const records = await listRecords(session.id)
    records.forEach((item) => {
      messages.value.push({ role: 'user', text: item.questionText })
      const meta = sourceMeta(sourceFromRefs(item.sourceRefs))
      messages.value.push({
        role: 'bot',
        text: item.answerText,
        sourceLabel: meta.label,
        sourceClass: meta.className
      })
    })
    scrollToBottom()
  } catch (e) {
    messages.value = []
  }
}

async function send(preset) {
  const text = (preset || question.value).trim()
  if (!text || sending.value) {
    return
  }
  question.value = ''
  messages.value.push({ role: 'user', text })
  scrollToBottom()
  sending.value = true
  try {
    const result = await askConsultation({
      sessionId: activeSessionId.value || undefined,
      question: text
    })
    const meta = sourceMeta(result.answerSource)
    messages.value.push({
      role: 'bot',
      text: result.answerText,
      sourceLabel: meta.label,
      sourceClass: meta.className
    })
    if (!activeSessionId.value) {
      activeSessionId.value = result.sessionId
      await loadSessions()
    }
  } catch (e) {
    messages.value.push({
      role: 'bot',
      text: '回复失败，请稍后重试或联系物业前台。',
      sourceLabel: '系统提示',
      sourceClass: 'source-none'
    })
  } finally {
    sending.value = false
    scrollToBottom()
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBody.value) {
      chatBody.value.scrollTop = chatBody.value.scrollHeight
    }
  })
}

onMounted(loadSessions)
</script>

<style scoped>
.consultation-page {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.chat-layout {
  flex: 1;
  min-height: 0;
  display: flex;
  padding: 0;
  overflow: hidden;
}

.session-side {
  width: 260px;
  flex-shrink: 0;
  border-right: 1px solid #eef1f7;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.side-title {
  padding: 16px 18px 10px;
  font-size: 13px;
  color: var(--text-sub);
}

.session-list {
  flex: 1;
  overflow-y: auto;
  padding: 0 10px 12px;
}

.session-item {
  padding: 11px 12px;
  border-radius: 8px;
  cursor: pointer;
  margin-bottom: 4px;
}

.session-item:hover {
  background: #f5f8ff;
}

.session-item.active {
  background: var(--brand-light);
}

.session-name {
  font-size: 13px;
  color: var(--text-main);
  line-height: 1.5;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-time {
  margin-top: 4px;
  font-size: 11px;
  color: #9aa6ba;
}

.chat-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.chat-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 22px 24px;
  background: #fafbfe;
}

.chat-welcome {
  max-width: 520px;
  margin: 40px auto 0;
  text-align: center;
}

.welcome-title {
  font-size: 18px;
  font-weight: 600;
}

.welcome-desc {
  margin-top: 8px;
  font-size: 13px;
  color: var(--text-sub);
}

.quick-list {
  margin-top: 22px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.quick-item {
  padding: 8px 14px;
  border-radius: 999px;
  background: #fff;
  border: 1px solid #dfe7f5;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.quick-item:hover {
  border-color: var(--brand);
  color: var(--brand);
}

.message {
  display: flex;
  margin-bottom: 14px;
}

.message.user {
  justify-content: flex-end;
}

.bubble {
  max-width: 620px;
  padding: 12px 16px;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(20, 40, 90, 0.05);
}

.message.user .bubble {
  background: var(--brand);
  color: #fff;
  box-shadow: 0 6px 16px rgba(47, 99, 242, 0.2);
}

.bubble-text {
  font-size: 14px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.source-row {
  margin-bottom: 6px;
}

.source-tag {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
}

.source-knowledge {
  color: #1d63d8;
  background: #eaf1ff;
}

.source-ai {
  color: #7c3aed;
  background: #f3ecff;
}

.source-none {
  color: #8a6d3b;
  background: #fff6e5;
}

.typing {
  color: var(--text-sub);
  font-size: 13px;
}

.chat-input {
  flex-shrink: 0;
  border-top: 1px solid #eef1f7;
  padding: 14px 18px;
  background: #fff;
}

.input-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 10px;
}
</style>
