<template>
  <div class="app" :class="{ dark: isDark }">
    <!-- 侧边栏 -->
    <aside :class="['sidebar', { closed: !sidebarOpen }]">
      <div class="sb-top">
        <div class="brand" @click="sidebarOpen = !sidebarOpen">
          <div class="brand-icon">⟐</div>
          <transition name="fade">
            <span v-show="sidebarOpen" class="brand-text">Agent Hub</span>
          </transition>
        </div>
        <el-tooltip content="切换主题" placement="right" :disabled="sidebarOpen">
          <button class="theme-btn" @click="isDark = !isDark">
            {{ isDark ? '☀️' : '🌙' }}
          </button>
        </el-tooltip>
      </div>

      <button class="btn-new" @click="newChat">
        <span>+</span>
        <transition name="fade"><span v-show="sidebarOpen">开始新对话</span></transition>
      </button>

      <div class="conv-section" v-show="sidebarOpen">
        <div class="section-label">最近对话</div>
        <div class="conv-list">
          <transition-group name="list">
            <div
              v-for="conv in conversations"
              :key="conv.id"
              :class="['conv-item', { active: conv.id === currentId }]"
              @click="switchConversation(conv.id)"
            >
              <span class="conv-bullet" />
              <span class="conv-id">#{{ conv.id }}</span>
              <span class="conv-trash" @click.stop="removeConversation(conv.id)">
                <el-icon :size="14"><Close /></el-icon>
              </span>
            </div>
          </transition-group>
          <div v-if="conversations.length === 0" class="conv-empty">✨ 点击上方按钮开始对话</div>
        </div>
      </div>

      <div class="sb-footer" v-show="sidebarOpen">
        <span class="status-dot" />
        <span>通义千问 qwen-turbo</span>
      </div>
    </aside>

    <!-- 主区域 -->
    <main class="main">
      <!-- 欢迎页 -->
      <div v-if="showWelcome" class="welcome">
        <div class="welcome-glow" />
        <div class="welcome-icon">⟐</div>
        <h1>有什么我可以帮你的？</h1>
        <p class="welcome-sub">我是你的 AI 智能助手，可以调用工具帮你完成任务</p>
        <div class="capabilities">
          <div class="cap" @click="quickSend('123 * 456 = ?')">
            <div class="cap-icon calc">∑</div>
            <div class="cap-label">数学计算</div>
            <div class="cap-hint">试试复杂运算</div>
          </div>
          <div class="cap" @click="quickSend('查询有什么商品？')">
            <div class="cap-icon db">🗄</div>
            <div class="cap-label">数据查询</div>
            <div class="cap-hint">查询系统数据</div>
          </div>
          <div class="cap" @click="quickSend('北京今天天气怎么样？')">
            <div class="cap-icon web">🌤</div>
            <div class="cap-label">实时信息</div>
            <div class="cap-hint">天气、名言等</div>
          </div>
        </div>
      </div>

      <!-- 消息区 -->
      <div class="messages" ref="msgRef" v-show="!showWelcome" @scroll="onScroll">
        <div class="msg-wrapper">
          <template v-for="(msg, i) in currentMessages" :key="i">
            <!-- 助手消息 -->
            <div v-if="msg.role === 'assistant'" class="msg assistant">
              <div class="msg-avatar">⟐</div>
              <div class="msg-body">
                <div class="msg-head">
                  <span class="msg-role">AI 助手</span>
                  <span class="msg-time">{{ formatTime(msg.time) }}</span>
                </div>

                <!-- 工具调用卡片 -->
                <div v-if="msg.toolCalls?.length" class="tool-cards">
                  <div v-for="(tc, j) in msg.toolCalls" :key="j" class="tool-card">
                    <div class="tool-card-head">
                      <span class="tool-card-icon">🔧</span>
                      <span class="tool-card-name">{{ tc.tool }}</span>
                      <span class="tool-card-time">{{ tc.duration }}ms</span>
                    </div>
                    <div class="tool-card-row">
                      <span class="tool-card-label">输入</span>
                      <code class="tool-card-code">{{ tc.args }}</code>
                    </div>
                    <div class="tool-card-row">
                      <span class="tool-card-label">输出</span>
                      <code class="tool-card-code">{{ tc.result }}</code>
                    </div>
                  </div>
                </div>

                <div class="msg-content" v-html="md(msg.content)" />
                <div v-if="msg.content" class="msg-actions">
                  <button class="msg-act" @click="copyText(msg.content)" title="复制">
                    <el-icon :size="15"><DocumentCopy /></el-icon>
                  </button>
                </div>
              </div>
            </div>

            <!-- 用户消息 -->
            <div v-else-if="msg.role === 'user'" class="msg user">
              <div class="msg-avatar">👤</div>
              <div class="msg-body">
                <div class="msg-head">
                  <span class="msg-role">你</span>
                  <span class="msg-time">{{ formatTime(msg.time) }}</span>
                </div>
                <div class="msg-content user-bubble">{{ msg.content }}</div>
              </div>
            </div>
          </template>

          <!-- 流式输出中的工具卡片 -->
          <div v-if="streamingToolCalls.length" class="tool-cards streaming-tools">
            <div v-for="(tc, j) in streamingToolCalls" :key="'s'+j" class="tool-card live">
              <div class="tool-card-head">
                <span class="tool-card-icon spinning">⚙</span>
                <span class="tool-card-name">{{ tc.tool }}</span>
                <span class="tool-card-time">{{ tc.duration }}ms</span>
              </div>
              <div class="tool-card-row">
                <span class="tool-card-label">输入</span>
                <code class="tool-card-code">{{ tc.args }}</code>
              </div>
              <div class="tool-card-row">
                <span class="tool-card-label">输出</span>
                <code class="tool-card-code result-stream">{{ tc.result }}</code>
              </div>
            </div>
          </div>

          <!-- 流式文本输出 -->
          <div v-if="streaming" class="msg assistant">
            <div class="msg-avatar">⟐</div>
            <div class="msg-body">
              <div class="msg-head"><span class="msg-role">AI 助手</span></div>
              <div class="msg-content thinking" v-html="md(streamingText)" />
              <span class="cursor-blink" />
            </div>
          </div>

          <div ref="bottomRef" />
        </div>
      </div>

      <!-- 输入区 -->
      <div class="input-area">
        <div class="input-wrapper">
          <div class="input-top">
            <button class="quick-btn" @click="appendInput('查询商品库存')">📦 查库存</button>
            <button class="quick-btn" @click="appendInput('计算 ')">🔢 计算</button>
            <button class="quick-btn" @click="appendInput('北京天气')">🌤 天气</button>
          </div>
          <div class="input-row">
            <textarea
              ref="inputRef"
              v-model="inputText"
              class="input-textarea"
              placeholder="输入你的问题..."
              rows="1"
              @keydown.enter.exact="send"
              @input="autoResize"
              :disabled="loading"
            />
            <button
              class="btn-send"
              :class="{ ready: inputText.trim() && !loading, stop: loading }"
              @click="loading ? stopGeneration() : send()"
            >
              <span v-if="!loading">↑</span>
              <span v-else>■</span>
            </button>
          </div>
        </div>
        <div class="input-footer">支持 Markdown · Enter 发送 · 可点击停止生成</div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick, onMounted } from 'vue'
import { Close, DocumentCopy } from '@element-plus/icons-vue'
import { marked } from 'marked'
import { createConversation, listConversations, deleteConversation, sendMessage } from './api/agent.js'

marked.setOptions({ breaks: true, gfm: true })
function md(t) { if (!t) return ''; try { return marked.parse(t) } catch { return t } }

// ── 状态 ──
const isDark = ref(false)
const sidebarOpen = ref(true)
const conversations = ref([])
const currentId = ref('')
const inputText = ref('')
const loading = ref(false)
const streaming = ref(false)
const streamingText = ref('')
const streamingToolCalls = ref([])  // 当前流式中的工具调用
const msgRef = ref(null)
const bottomRef = ref(null)
const inputRef = ref(null)
const hasScrolledUp = ref(false)
let abortController = null

const allMessages = reactive({})
const currentMessages = ref([])

const showWelcome = computed(() => !streaming.value && currentMessages.value.length === 0 && !currentId.value)

// ── 会话 ──
async function loadConversations() {
  try { conversations.value = await listConversations() } catch { /* */ }
}

async function newChat() {
  try {
    const r = await createConversation()
    switchTo(r.id)
    await loadConversations()
  } catch {
    switchTo(Date.now().toString(36))
  }
}

function switchTo(id) {
  currentId.value = id
  if (!allMessages[id]) allMessages[id] = []
  currentMessages.value = allMessages[id]
  hasScrolledUp.value = false
  nextTick(() => scrollBottom(true))
}

function switchConversation(id) { switchTo(id) }

async function removeConversation(id) {
  try { await deleteConversation(id) } catch { /* */ }
  delete allMessages[id]
  if (currentId.value === id) { currentId.value = ''; currentMessages.value = [] }
  await loadConversations()
}

// ── 发送 ──
function quickSend(msg) {
  if (!currentId.value) newChat().then(() => doSend(msg))
  else doSend(msg)
}

function appendInput(text) {
  inputText.value = inputText.value ? inputText.value + ' ' + text : text
  inputRef.value?.focus()
  autoResize()
}

async function send() {
  const text = inputText.value.trim()
  if (!text || loading.value) return
  if (!currentId.value) await newChat()
  doSend(text)
  inputText.value = ''
  autoResize()
}

function stopGeneration() {
  if (abortController) {
    abortController.abort()
    abortController = null
  }
  loading.value = false
  streaming.value = false
}

function doSend(text) {
  const msgs = allMessages[currentId.value] || []
  msgs.push({ role: 'user', content: text, time: Date.now() })
  allMessages[currentId.value] = msgs
  currentMessages.value = msgs
  loading.value = true
  hasScrolledUp.value = false
  streamingToolCalls.value = []

  const assistantMsg = { role: 'assistant', content: '', toolCalls: [], time: Date.now() }
  msgs.push(assistantMsg)

  streaming.value = true
  streamingText.value = ''
  nextTick(() => scrollBottom(true))

  abortController = sendMessage(currentId.value, text, {
    onToken(t) {
      streamingText.value += t
      if (!hasScrolledUp.value) scrollBottom()
    },
    onToolCall(tc) {
      // 同时加入流式展示和消息记录
      streamingToolCalls.value = [...streamingToolCalls.value, tc]
      assistantMsg.toolCalls = [...(assistantMsg.toolCalls || []), tc]
      nextTick(() => scrollBottom())
    },
    onDone(full) {
      assistantMsg.content = full || streamingText.value
      streaming.value = false; streamingText.value = ''
      streamingToolCalls.value = []
      loading.value = false
      abortController = null
      nextTick(() => scrollBottom(true))
    },
    onError(err) {
      assistantMsg.content = '⚠️ ' + err
      streaming.value = false; streamingText.value = ''
      streamingToolCalls.value = []
      loading.value = false
      abortController = null
    },
    onConversationId() {}
  })
}

function onScroll() {
  if (!msgRef.value) return
  const el = msgRef.value
  hasScrolledUp.value = el.scrollHeight - el.scrollTop - el.clientHeight > 80
}

function scrollBottom(force) {
  nextTick(() => {
    if (force || !hasScrolledUp.value) {
      bottomRef.value?.scrollIntoView({ behavior: 'instant' })
    }
  })
}

async function copyText(text) {
  try { await navigator.clipboard.writeText(text) } catch { /* */ }
}

function formatTime(ts) {
  if (!ts) return ''
  return new Date(ts).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

function autoResize() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = Math.min(el.scrollHeight, 140) + 'px'
}

onMounted(() => loadConversations())
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=Inter:opsz,wght@14..32,400..700&display=swap');

:root {
  --c-bg: #f8f8fa;
  --c-surface: #ffffff;
  --c-sidebar: #f3f3f6;
  --c-text: #1a1a2e;
  --c-sub: #868e96;
  --c-muted: #adb5bd;
  --c-border: #e9ecef;
  --c-hover: #f1f3f5;
  --c-primary: #6366f1;
  --c-primary-dim: rgba(99,102,241,.08);
  --c-primary-glow: rgba(99,102,241,.12);
  --c-user-msg: #f0f0f4;
  --c-code-bg: #1e1e2e;
  --c-code-text: #cdd6f4;
  --c-tool-bg: #fafbff;
  --c-tool-border: #e0e4ff;
  --radius-sm: 8px;
  --radius: 14px;
  --radius-lg: 20px;
  --shadow-sm: 0 1px 2px rgba(0,0,0,.04);
  --shadow: 0 1px 3px rgba(0,0,0,.06), 0 4px 16px rgba(0,0,0,.04);
  --transition: .2s cubic-bezier(.4,0,.2,1);
}

.dark {
  --c-bg: #1a1a2e;
  --c-surface: #222244;
  --c-sidebar: #1e1e34;
  --c-text: #e0e0f0;
  --c-sub: #8888aa;
  --c-muted: #666688;
  --c-border: #2a2a4e;
  --c-hover: #2a2a50;
  --c-user-msg: #2c2c50;
  --c-primary-dim: rgba(99,102,241,.15);
  --c-primary-glow: rgba(99,102,241,.2);
  --c-code-bg: #0d0d1a;
  --c-tool-bg: #1e1e38;
  --c-tool-border: #2a2a55;
  --shadow-sm: 0 1px 2px rgba(0,0,0,.2);
  --shadow: 0 2px 4px rgba(0,0,0,.3);
}

* { margin: 0; padding: 0; box-sizing: border-box; }

body {
  font-family: 'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', system-ui, sans-serif;
  background: var(--c-bg);
  color: var(--c-text);
  height: 100vh; overflow: hidden;
  -webkit-font-smoothing: antialiased;
}

#app { height: 100vh; }
.app { display: flex; height: 100vh; transition: background var(--transition), color var(--transition); }

/* ── 侧边栏 ── */
.sidebar {
  width: 260px; background: var(--c-sidebar);
  display: flex; flex-direction: column; flex-shrink: 0;
  border-right: 1px solid var(--c-border);
  transition: width var(--transition); overflow: hidden;
}
.sidebar.closed { width: 64px; }

.sb-top { display: flex; align-items: center; justify-content: space-between; padding: 18px 16px; }
.brand { display: flex; align-items: center; gap: 10px; cursor: pointer; user-select: none; }
.brand-icon { font-size: 22px; color: var(--c-primary); flex-shrink: 0; }
.brand-text { font-size: 16px; font-weight: 700; letter-spacing: -.3px; white-space: nowrap; }

.theme-btn {
  background: var(--c-hover); border: none; border-radius: var(--radius-sm);
  padding: 6px 10px; cursor: pointer; font-size: 15px; transition: background var(--transition);
}
.theme-btn:hover { background: var(--c-border); }

.btn-new {
  margin: 4px 12px 16px; display: flex; align-items: center; justify-content: center;
  gap: 8px; padding: 10px; border: 1px dashed var(--c-border); border-radius: var(--radius);
  background: transparent; color: var(--c-text); font-size: 13.5px; font-weight: 500;
  cursor: pointer; transition: all var(--transition); white-space: nowrap;
}
.btn-new:hover { border-color: var(--c-primary); background: var(--c-primary-dim); color: var(--c-primary); }
.btn-new span:first-child { font-size: 18px; font-weight: 300; }

.conv-section { flex: 1; overflow: hidden; display: flex; flex-direction: column; padding: 0 12px; }
.section-label { font-size: 11px; font-weight: 600; text-transform: uppercase; letter-spacing: .5px; color: var(--c-muted); padding: 8px 6px; }
.conv-list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 1px; }
.conv-list::-webkit-scrollbar { width: 3px; }
.conv-list::-webkit-scrollbar-thumb { background: var(--c-border); border-radius: 4px; }

.conv-item {
  display: flex; align-items: center; gap: 8px; padding: 8px 10px;
  border-radius: var(--radius-sm); cursor: pointer; font-size: 13px; transition: all var(--transition);
}
.conv-item:hover { background: var(--c-hover); }
.conv-item.active { background: var(--c-primary-dim); }
.conv-item.active .conv-bullet { background: var(--c-primary); }
.conv-bullet { width: 6px; height: 6px; border-radius: 50%; background: var(--c-muted); flex-shrink: 0; }
.conv-id { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.conv-trash { opacity: 0; transition: opacity var(--transition); color: var(--c-sub); display: flex; }
.conv-trash:hover { color: #ef4444; }
.conv-item:hover .conv-trash { opacity: 1; }
.conv-empty { text-align: center; color: var(--c-muted); font-size: 12px; padding: 24px 12px; }

.sb-footer {
  display: flex; align-items: center; gap: 8px; padding: 12px 16px;
  border-top: 1px solid var(--c-border); font-size: 11px; color: var(--c-sub);
}
.status-dot { width: 6px; height: 6px; border-radius: 50%; background: #22c55e; flex-shrink: 0; }

/* ── 主区域 ── */
.main { flex: 1; display: flex; flex-direction: column; min-width: 0; background: var(--c-bg); position: relative; }

/* ── 欢迎页 ── */
.welcome {
  flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 18px; padding: 40px; position: relative; overflow: hidden;
}
.welcome-glow {
  position: absolute; width: 400px; height: 400px;
  background: radial-gradient(circle, var(--c-primary-glow) 0%, transparent 70%);
  top: 50%; left: 50%; transform: translate(-50%, -60%); pointer-events: none;
}
.welcome-icon { font-size: 52px; color: var(--c-primary); opacity: .85; position: relative; animation: float 3s ease-in-out infinite; }
@keyframes float { 0%,100%{transform:translateY(0)} 50%{transform:translateY(-8px)} }
.welcome h1 { font-size: 30px; font-weight: 700; letter-spacing: -.6px; position: relative; }
.welcome-sub { font-size: 14px; color: var(--c-sub); position: relative; }

.capabilities { display: flex; gap: 14px; margin-top: 16px; position: relative; }
.cap {
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  padding: 20px 28px; background: var(--c-surface); border: 1px solid var(--c-border);
  border-radius: var(--radius-lg); cursor: pointer; transition: all var(--transition); box-shadow: var(--shadow-sm);
}
.cap:hover { border-color: var(--c-primary); box-shadow: var(--shadow), 0 0 0 4px var(--c-primary-dim); transform: translateY(-2px); }
.cap-icon { font-size: 28px; width: 52px; height: 52px; display: flex; align-items: center; justify-content: center; border-radius: var(--radius); }
.cap-icon.calc { background: #eef2ff; }
.cap-icon.db   { background: #f0fdf4; }
.cap-icon.web  { background: #fefce8; }
.cap-label { font-size: 14px; font-weight: 600; }
.cap-hint { font-size: 11px; color: var(--c-muted); }

/* ── 消息区 ── */
.messages { flex: 1; overflow-y: auto; scroll-behavior: smooth; }
.messages::-webkit-scrollbar { width: 5px; }
.messages::-webkit-scrollbar-thumb { background: var(--c-border); border-radius: 6px; }
.msg-wrapper { max-width: 800px; margin: 0 auto; padding: 28px 24px; }

.msg { display: flex; gap: 14px; margin-bottom: 24px; animation: msgIn .35s cubic-bezier(.4,0,.2,1); }
.msg.user { justify-content: flex-end; }
@keyframes msgIn { from{opacity:0;transform:translateY(12px)} to{opacity:1;transform:translateY(0)} }

.msg-avatar {
  width: 34px; height: 34px; border-radius: var(--radius-sm);
  display: flex; align-items: center; justify-content: center;
  font-size: 16px; flex-shrink: 0; background: var(--c-hover);
}
.msg-body { min-width: 0; max-width: 90%; }
.msg-head { display: flex; align-items: baseline; gap: 8px; margin-bottom: 4px; }
.msg-role { font-size: 12px; font-weight: 600; color: var(--c-sub); }
.msg-time { font-size: 11px; color: var(--c-muted); }

.msg-content { font-size: 14px; line-height: 1.72; color: var(--c-text); }
.msg-content p { margin: 6px 0; }
.msg-content p:first-child { margin-top: 0; }
.msg-content pre {
  background: var(--c-code-bg); color: var(--c-code-text);
  padding: 16px; border-radius: var(--radius); overflow-x: auto;
  font-size: 13px; line-height: 1.55; font-family: 'SF Mono','Fira Code','JetBrains Mono',monospace; margin: 10px 0;
}
.msg-content code { background: var(--c-hover); padding: 2px 6px; border-radius: 4px; font-size: .9em; font-family: 'SF Mono','Fira Code',monospace; }
.msg-content pre code { background: none; padding: 0; font-size: inherit; }
.msg-content.thinking { opacity: .9; }

.user-bubble {
  background: var(--c-user-msg);
  border-radius: var(--radius-lg) 4px var(--radius-lg) var(--radius-lg);
  padding: 12px 16px; display: inline-block;
}

.msg-actions { display: flex; gap: 4px; margin-top: 8px; opacity: 0; transition: opacity var(--transition); }
.msg:hover .msg-actions { opacity: 1; }
.msg-act {
  background: var(--c-hover); border: none; border-radius: 6px;
  padding: 4px 8px; cursor: pointer; color: var(--c-sub); transition: all var(--transition); display: flex;
}
.msg-act:hover { background: var(--c-border); color: var(--c-text); }

/* ── 工具调用卡片 ── */
.tool-cards { margin-bottom: 14px; }
.tool-card {
  background: var(--c-tool-bg);
  border: 1px solid var(--c-tool-border);
  border-radius: var(--radius);
  padding: 12px 16px;
  margin-bottom: 8px;
  animation: toolIn .4s cubic-bezier(.4,0,.2,1);
  box-shadow: var(--shadow-sm);
}
.tool-card.live { border-color: var(--c-primary); }
@keyframes toolIn { from{opacity:0;transform:translateY(-8px) scale(.96)} to{opacity:1;transform:translateY(0) scale(1)} }

.tool-card-head {
  display: flex; align-items: center; gap: 8px; margin-bottom: 8px;
}
.tool-card-icon { font-size: 16px; }
.tool-card-icon.spinning { animation: spin 1.5s linear infinite; }
@keyframes spin { to{transform:rotate(360deg)} }
.tool-card-name { font-size: 13px; font-weight: 600; color: var(--c-primary); }
.tool-card-time { margin-left: auto; font-size: 11px; color: var(--c-muted); font-family: 'SF Mono',monospace; }

.tool-card-row { display: flex; align-items: baseline; gap: 8px; margin-bottom: 4px; font-size: 12px; }
.tool-card-row:last-child { margin-bottom: 0; }
.tool-card-label { color: var(--c-muted); flex-shrink: 0; min-width: 28px; font-weight: 500; }
.tool-card-code {
  font-size: 12px; font-family: 'SF Mono','Fira Code',monospace;
  background: var(--c-code-bg); color: var(--c-code-text);
  padding: 2px 8px; border-radius: 4px; word-break: break-all; flex: 1;
  max-height: 60px; overflow-y: auto;
}
.result-stream { max-height: 40px; }

/* ── 流式光标 ── */
.cursor-blink { animation: blink .8s infinite; color: var(--c-primary); font-weight: 700; font-size: 15px; }
@keyframes blink { 0%,100%{opacity:1} 50%{opacity:0} }

/* ── 输入区 ── */
.input-area { padding: 12px 24px 18px; background: var(--c-bg); }
.input-wrapper {
  max-width: 800px; margin: 0 auto; background: var(--c-surface);
  border: 1px solid var(--c-border); border-radius: var(--radius-lg);
  padding: 12px 12px 12px 18px; box-shadow: var(--shadow-sm); transition: all var(--transition);
}
.input-wrapper:focus-within { border-color: var(--c-primary); box-shadow: var(--shadow), 0 0 0 4px var(--c-primary-dim); }

.input-top { display: flex; gap: 6px; margin-bottom: 10px; flex-wrap: wrap; }
.quick-btn {
  padding: 4px 12px; border-radius: 20px; border: 1px solid var(--c-border);
  background: var(--c-bg); font-size: 12px; color: var(--c-sub);
  cursor: pointer; transition: all var(--transition); font-family: inherit;
}
.quick-btn:hover { border-color: var(--c-primary); color: var(--c-primary); background: var(--c-primary-dim); }

.input-row { display: flex; align-items: flex-end; gap: 10px; }
.input-textarea {
  flex: 1; border: none; outline: none; resize: none; font-size: 14px;
  line-height: 1.5; font-family: inherit; background: transparent;
  color: var(--c-text); padding: 4px 0; max-height: 140px;
}
.input-textarea::placeholder { color: var(--c-muted); }
.input-textarea:disabled { opacity: .5; }

.btn-send {
  width: 34px; height: 34px; border-radius: 10px; border: none;
  background: var(--c-border); color: var(--c-muted); font-size: 16px;
  cursor: pointer; transition: all var(--transition); display: flex;
  align-items: center; justify-content: center; flex-shrink: 0;
}
.btn-send.ready { background: var(--c-primary); color: #fff; }
.btn-send.ready:hover { transform: scale(1.06); box-shadow: 0 2px 8px var(--c-primary-glow); }
.btn-send.stop { background: #ef4444; color: #fff; animation: pulse 1.5s infinite; }
.btn-send:active { transform: scale(.94); }
@keyframes pulse {
  0%,100%{box-shadow:0 0 0 0 rgba(239,68,68,.4)}
  50%{box-shadow:0 0 0 8px rgba(239,68,68,0)}
}

.input-footer { text-align: center; font-size: 11px; color: var(--c-muted); margin-top: 8px; }

/* ── 过渡 ── */
.fade-enter-active,.fade-leave-active{transition:opacity .2s}
.fade-enter-from,.fade-leave-to{opacity:0}
.list-enter-active{transition:all .3s ease}
.list-leave-active{transition:all .2s ease}
.list-enter-from{opacity:0;transform:translateX(-20px)}
.list-leave-to{opacity:0;transform:translateX(-10px)}
.list-move{transition:transform .25s ease}
</style>
