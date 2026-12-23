<template>
  <div class="page consultation-page">
    <div class="page-head">
      <div>
        <h2 class="page-title">智能咨询</h2>
        <p class="page-desc">优先使用物业知识库答复，未命中时由 AI 补充。涉及费用、合同或紧急事项，请以物业正式通知为准。</p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" :loading="sessionsLoading" @click="loadSessions">刷新会话</el-button>
        <el-button type="primary" :icon="Plus" @click="startNew">新建会话</el-button>
      </div>
    </div>

    <div class="chat-layout panel">
      <aside class="session-side">
        <div class="side-heading">
          <div>
            <div class="side-title">历史会话</div>
            <div class="side-subtitle">{{ sessions.length }} 条记录</div>
          </div>
          <el-button text :icon="Refresh" :loading="sessionsLoading" aria-label="刷新历史会话" @click="loadSessions" />
        </div>

        <div v-loading="sessionsLoading" class="session-list">
          <button
            v-for="item in sessions"
            :key="item.id"
            type="button"
            class="session-item"
            :class="{ active: item.id === activeSessionId }"
            @click="openSession(item)"
          >
            <span class="session-icon"><el-icon><ChatDotRound /></el-icon></span>
            <span class="session-content">
              <span class="session-name">{{ item.sessionTitle || '未命名会话' }}</span>
              <span class="session-time">{{ formatDateTime(item.updatedAt || item.createdAt) }}</span>
            </span>
            <el-tooltip content="结束会话" placement="top">
              <el-button
                text
                type="danger"
                size="small"
                :icon="Close"
                :loading="closingId === item.id"
                class="session-close"
                aria-label="结束会话"
                @click.stop="endSession(item)"
              />
            </el-tooltip>
          </button>
          <el-empty v-if="!sessionsLoading && sessions.length === 0" description="暂无历史会话" :image-size="64" />
          <div v-if="sessionsError" class="session-error">
            <span>会话列表加载失败</span>
            <el-button link type="primary" @click="loadSessions">重试</el-button>
          </div>
        </div>

        <div class="side-footer">
          <span class="status-dot"></span>
          <span>物业咨询服务</span>
        </div>
      </aside>

      <section class="chat-main">
        <div class="chat-topbar">
          <div class="chat-agent">
            <div class="agent-avatar"><el-icon><Service /></el-icon></div>
            <div>
              <div class="agent-name">公寓服务助手</div>
              <div class="agent-status">可咨询入住、退房、门禁及访客等问题</div>
            </div>
          </div>
          <el-tag v-if="activeSessionId" size="small" effect="plain" type="success">历史会话</el-tag>
          <el-tag v-else size="small" effect="plain">新会话</el-tag>
        </div>

        <div ref="chatBody" class="chat-body">
          <div v-if="loadingRecords" class="history-loading">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span>正在加载会话记录…</span>
          </div>

          <div v-else-if="messages.length === 0" class="chat-welcome">
            <div class="welcome-mark"><el-icon><Service /></el-icon></div>
            <div class="welcome-title">您好，我是公寓服务助手</div>
            <div class="welcome-desc">您可以直接输入问题，也可以从下面的常见问题开始。</div>
            <div class="quick-list">
              <button v-for="item in quickQuestions" :key="item" type="button" class="quick-item" :disabled="sending" @click="send(item)">
                <span>{{ item }}</span>
                <el-icon><ArrowRight /></el-icon>
              </button>
            </div>
          </div>

          <template v-else>
            <div v-for="(item, index) in messages" :key="`${index}-${item.role}`" class="message" :class="item.role">
              <div v-if="item.role === 'bot'" class="message-avatar"><el-icon><Service /></el-icon></div>
              <div class="bubble">
                <div v-if="item.role === 'bot'" class="source-row">
                  <span class="source-tag" :class="item.sourceClass">{{ item.sourceLabel }}</span>
                </div>
                <div class="bubble-text">{{ item.text }}</div>
              </div>
              <div v-if="item.role === 'user'" class="user-avatar">我</div>
            </div>
          </template>

          <div v-if="sending" class="message bot">
            <div class="message-avatar"><el-icon><Service /></el-icon></div>
            <div class="bubble typing"><span class="typing-dots"><i></i><i></i><i></i></span>正在整理答复…</div>
          </div>
        </div>

        <div class="chat-input">
          <el-input
            v-model="question"
            type="textarea"
            :rows="2"
            maxlength="500"
            resize="none"
            show-word-limit
            :disabled="sending"
            placeholder="请输入您的问题，Enter 发送，Shift + Enter 换行"
            @keydown.enter.exact.prevent="send()"
          />
          <div class="input-actions">
            <span class="muted">答复由知识库或 AI 生成，仅供参考；请勿输入密码等敏感信息。</span>
            <el-button type="primary" :icon="Promotion" :loading="sending" :disabled="!question.trim()" @click="send()">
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
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  ChatDotRound,
  Close,
  Loading,
  Plus,
  Promotion,
  Refresh,
  Service
} from '@element-plus/icons-vue'
import { askConsultation, closeSession, listRecords, listSessions } from '@/api'
import { formatDateTime } from '@/utils/format'

const sessions = ref([])
const sessionsLoading = ref(false)
const sessionsError = ref(false)
const activeSessionId = ref(null)
const messages = ref([])
const question = ref('')
const sending = ref(false)
const loadingRecords = ref(false)
const closingId = ref(null)
const chatBody = ref(null)
let viewVersion = 0

const quickQuestions = [
  '如何提交入住申请？',
  '退房流程是怎样的？',
  '门禁权限怎么办理？',
  '访客需要提前多久登记？'
]

function sourceMeta(source) {
  const normalized = String(source || '').toUpperCase()
  if (normalized.includes('KNOWLEDGE')) {
    return { label: '知识库标准答复', className: 'source-knowledge' }
  }
  if (normalized.includes('AI')) {
    return { label: 'AI 生成 · 仅供参考', className: 'source-ai' }
  }
  if (normalized.includes('SYSTEM')) {
    return { label: '智能助手', className: 'source-knowledge' }
  }
  return { label: '智能问答未启用或暂未匹配', className: 'source-none' }
}

function sourceFromRefs(refs) {
  const value = Array.isArray(refs) ? refs.join(',') : String(refs || '')
  if (value.includes('ai:')) return 'AI'
  if (value.includes('knowledge:')) return 'KNOWLEDGE'
  if (value.includes('system:')) return 'SYSTEM'
  return 'NONE'
}

async function loadSessions() {
  sessionsLoading.value = true
  sessionsError.value = false
  try {
    const result = await listSessions()
    sessions.value = Array.isArray(result) ? result : []
  } catch (error) {
    sessionsError.value = true
  } finally {
    sessionsLoading.value = false
  }
}

function startNew() {
  viewVersion += 1
  activeSessionId.value = null
  messages.value = []
  question.value = ''
  loadingRecords.value = false
  scrollToBottom()
}

async function openSession(session) {
  if (!session || session.id === undefined || session.id === null) return

  const currentVersion = ++viewVersion
  activeSessionId.value = session.id
  messages.value = []
  question.value = ''
  loadingRecords.value = true

  try {
    const result = await listRecords(session.id)
    if (currentVersion !== viewVersion) return

    const records = Array.isArray(result) ? result : []
    messages.value = records.flatMap((item) => {
      const meta = sourceMeta(sourceFromRefs(item.sourceRefs))
      return [
        { role: 'user', text: item.questionText || '' },
        {
          role: 'bot',
          text: item.answerText || '暂无答复内容',
          sourceLabel: meta.label,
          sourceClass: meta.className
        }
      ]
    })
    await scrollToBottom()
  } catch (error) {
    if (currentVersion === viewVersion) {
      messages.value = [{
        role: 'bot',
        text: '会话记录加载失败，请刷新后重试。',
        sourceLabel: '系统提示',
        sourceClass: 'source-none'
      }]
    }
  } finally {
    if (currentVersion === viewVersion) loadingRecords.value = false
  }
}

async function endSession(session) {
  if (!session || closingId.value !== null) return

  try {
    await ElMessageBox.confirm(
      `结束“${session.sessionTitle || '未命名会话'}”后，将无法继续在该会话中提问。`,
      '确认结束会话',
      { confirmButtonText: '结束会话', cancelButtonText: '暂不结束', type: 'warning' }
    )
  } catch (error) {
    return
  }

  closingId.value = session.id
  try {
    await closeSession(session.id)
    if (activeSessionId.value === session.id) startNew()
    await loadSessions()
    ElMessage.success('会话已结束')
  } catch (error) {
    // 请求拦截器负责展示接口错误。
  } finally {
    closingId.value = null
  }
}

async function send(preset) {
  const content = String(preset || question.value).trim()
  if (!content || sending.value) return

  const currentVersion = viewVersion
  const requestSessionId = activeSessionId.value || undefined
  question.value = ''
  messages.value.push({ role: 'user', text: content })
  await scrollToBottom()
  sending.value = true

  try {
    const result = await askConsultation({
      sessionId: requestSessionId,
      question: content
    })

    if (currentVersion === viewVersion) {
      const meta = sourceMeta(result?.answerSource)
      messages.value.push({
        role: 'bot',
        text: result?.answerText || '暂时没有获取到答复内容，请稍后重试或联系物业前台。',
        sourceLabel: meta.label,
        sourceClass: meta.className
      })
      if (!requestSessionId && result?.sessionId) activeSessionId.value = result.sessionId
      scrollToBottom()
    }
    await loadSessions()
  } catch (error) {
    if (currentVersion === viewVersion) {
      messages.value.push({
        role: 'bot',
        text: '回复失败，请稍后重试或联系物业前台。',
        sourceLabel: '系统提示',
        sourceClass: 'source-none'
      })
    }
  } finally {
    sending.value = false
    if (currentVersion === viewVersion) scrollToBottom()
  }
}

function scrollToBottom() {
  return nextTick(() => {
    if (chatBody.value) chatBody.value.scrollTop = chatBody.value.scrollHeight
  })
}

onMounted(loadSessions)
</script>

<style scoped>
.consultation-page {
  display: flex;
  flex-direction: column;
  /* 顶部导航 72 + 内容上下留白 72 + 页脚 86 + 边框余量 4，剩余高度全部给对话区，保证输入框始终在首屏 */
  height: calc(100vh - 234px);
  min-height: 460px;
}

.head-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.chat-layout {
  flex: 1;
  min-height: 0;
  display: flex;
  padding: 0;
  overflow: hidden;
  border: 1px solid #e9edf5;
}

.session-side {
  width: 272px;
  flex-shrink: 0;
  border-right: 1px solid #edf0f5;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: #fff;
}

.side-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 16px 12px;
}

.side-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-main);
}

.side-subtitle {
  margin-top: 4px;
  color: #98a2b3;
  font-size: 11px;
}

.session-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 2px 10px 12px;
}

.session-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  border: 0;
  padding: 11px 9px;
  margin-bottom: 4px;
  border-radius: 9px;
  background: transparent;
  color: inherit;
  text-align: left;
  cursor: pointer;
  transition: background 0.16s ease;
}

.session-item:hover,
.session-item.active {
  background: #f1f5ff;
}

.session-item.active {
  box-shadow: inset 3px 0 0 var(--brand);
}

.session-icon {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 9px;
  background: #f0f3f8;
  color: #73819a;
}

.session-item.active .session-icon {
  color: var(--brand);
  background: #e4ecff;
}

.session-content {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.session-name {
  overflow: hidden;
  color: var(--text-main);
  font-size: 13px;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.session-time {
  margin-top: 4px;
  color: #98a2b3;
  font-size: 11px;
}

.session-close {
  flex-shrink: 0;
  opacity: 0;
}

.session-item:hover .session-close,
.session-item:focus-within .session-close {
  opacity: 1;
}

.session-error {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  padding: 12px 4px;
  color: #909399;
  font-size: 12px;
}

.side-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 13px 17px;
  border-top: 1px solid #edf0f5;
  color: #7c8798;
  font-size: 12px;
}

.status-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #37b979;
  box-shadow: 0 0 0 3px #e8f7ef;
}

.chat-main {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fbfcfe;
}

.chat-topbar {
  flex-shrink: 0;
  min-height: 68px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 22px;
  background: #fff;
  border-bottom: 1px solid #edf0f5;
}

.chat-agent {
  display: flex;
  align-items: center;
  gap: 11px;
}

.agent-avatar,
.message-avatar,
.user-avatar {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 50%;
}

.agent-avatar {
  width: 38px;
  height: 38px;
  color: var(--brand);
  background: #edf2ff;
  font-size: 18px;
}

.agent-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-main);
}

.agent-status {
  margin-top: 3px;
  color: #929cad;
  font-size: 11px;
}

.chat-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 24px clamp(16px, 4vw, 42px);
  background: #f8faff;
  scroll-behavior: smooth;
}

.history-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding: 44px 12px;
  color: var(--text-sub);
  font-size: 13px;
}

.chat-welcome {
  max-width: 560px;
  margin: clamp(24px, 7vh, 70px) auto 0;
  text-align: center;
}

.welcome-mark {
  width: 54px;
  height: 54px;
  display: grid;
  place-items: center;
  margin: 0 auto 16px;
  border-radius: 17px;
  background: #fdeee0;
  color: var(--brand);
  font-size: 25px;
}

.welcome-title {
  color: var(--text-main);
  font-size: 19px;
  font-weight: 650;
}

.welcome-desc {
  margin-top: 9px;
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.7;
}

.quick-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-top: 26px;
}

.quick-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px 14px;
  border: 1px solid #e3e9f5;
  border-radius: 10px;
  color: #4d5c73;
  background: #fff;
  font-size: 12px;
  text-align: left;
  cursor: pointer;
  transition: all 0.16s ease;
}

.quick-item:hover:not(:disabled) {
  border-color: #b9caff;
  color: var(--brand);
  background: #fdfdff;
  transform: translateY(-1px);
}

.quick-item:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.message {
  display: flex;
  align-items: flex-end;
  gap: 9px;
  margin-bottom: 18px;
}

.message.user {
  justify-content: flex-end;
}

.message-avatar,
.user-avatar {
  width: 30px;
  height: 30px;
  margin-bottom: 2px;
  font-size: 13px;
}

.message-avatar {
  color: var(--brand);
  background: #fdeee0;
}

.user-avatar {
  color: #fff;
  background: #8495b3;
  font-size: 11px;
}

.bubble {
  max-width: min(720px, 78%);
  padding: 12px 15px;
  border: 1px solid #edf0f5;
  border-radius: 13px 13px 13px 4px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(25, 48, 92, 0.035);
}

.message.user .bubble {
  border: 0;
  border-radius: 13px 13px 4px 13px;
  color: #fff;
  background: var(--brand);
  box-shadow: 0 5px 14px rgba(47, 99, 242, 0.16);
}

.bubble-text {
  font-size: 13px;
  line-height: 1.85;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.source-row {
  margin-bottom: 7px;
}

.source-tag {
  display: inline-flex;
  align-items: center;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 10px;
  line-height: 1.3;
}

.source-knowledge {
  color: #1d63d8;
  background: #eaf1ff;
}

.source-ai {
  color: #7645c4;
  background: #f2ecff;
}

.source-none {
  color: #8a6d3b;
  background: #fff5df;
}

.typing {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--text-sub);
  font-size: 12px;
}

.typing-dots {
  display: inline-flex;
  gap: 3px;
}

.typing-dots i {
  width: 5px;
  height: 5px;
  display: block;
  border-radius: 50%;
  background: #9aa8c0;
  animation: typingPulse 1s infinite ease-in-out;
}

.typing-dots i:nth-child(2) { animation-delay: 0.15s; }
.typing-dots i:nth-child(3) { animation-delay: 0.3s; }

@keyframes typingPulse {
  0%, 60%, 100% { opacity: 0.35; transform: translateY(0); }
  30% { opacity: 1; transform: translateY(-3px); }
}

.chat-input {
  flex-shrink: 0;
  padding: 14px 20px 16px;
  border-top: 1px solid #edf0f5;
  background: #fff;
}

.chat-input :deep(.el-textarea__inner) {
  min-height: 60px !important;
  padding: 10px 12px;
  border-color: #e5eaf2;
  box-shadow: none;
  line-height: 1.65;
}

.chat-input :deep(.el-textarea__inner:focus) {
  border-color: var(--brand);
}

.input-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 10px;
}

@media (max-width: 900px) {
  .session-side { width: 224px; }
  .chat-body { padding: 20px 18px; }
}

@media (max-width: 680px) {
  .consultation-page { min-height: 0; height: auto; }
  .head-actions { width: 100%; justify-content: flex-end; }
  .chat-layout { min-height: 660px; flex-direction: column; }
  .session-side {
    width: 100%;
    height: 145px;
    flex: 0 0 145px;
    border-right: 0;
    border-bottom: 1px solid #edf0f5;
  }
  .side-heading { padding: 10px 14px 6px; }
  .session-list { display: flex; gap: 7px; overflow-x: auto; overflow-y: hidden; padding: 2px 12px 8px; }
  .session-item { width: 190px; min-width: 190px; height: 66px; margin: 0; }
  .session-close { opacity: 1; }
  .session-list :deep(.el-empty) { padding: 0 12px; }
  .side-footer { display: none; }
  .chat-main { min-height: 500px; }
  .chat-topbar { min-height: 60px; padding: 10px 14px; }
  .chat-body { padding: 18px 12px; }
  .quick-list { grid-template-columns: 1fr; gap: 8px; }
  .bubble { max-width: 84%; padding: 10px 12px; }
  .chat-input { padding: 12px; }
  .input-actions { align-items: flex-end; }
  .input-actions .muted { max-width: 68%; line-height: 1.5; }
}
</style>
