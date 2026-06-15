const BASE = '/api'

export async function createConversation() {
  const res = await fetch(`${BASE}/conversations`, { method: 'POST' })
  return res.json()
}

export async function listConversations() {
  const res = await fetch(`${BASE}/conversations`)
  return res.json()
}

export async function deleteConversation(id) {
  const res = await fetch(`${BASE}/conversations/${id}`, { method: 'DELETE' })
  return res.json()
}

/**
 * SSE流式对话，支持 token / tool_call / done / error 事件
 * callbacks: { onToken, onToolCall, onDone, onError, onConversationId }
 */
export function sendMessage(conversationId, message, callbacks) {
  const controller = new AbortController()

  fetch(`${BASE}/chat/send`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ conversationId, message }),
    signal: controller.signal
  }).then(async response => {
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let buffer = ''

    while (true) {
      const { done, value } = await reader.read()
      if (done) break

      buffer += decoder.decode(value, { stream: true })
      const lines = buffer.split('\n')
      buffer = lines.pop() || ''

      let eventType = ''
      for (const line of lines) {
        if (line.startsWith('event:')) {
          eventType = line.slice(6).trim()
        } else if (line.startsWith('data:')) {
          const data = line.slice(5).trim()
          switch (eventType) {
            case 'token':
              callbacks.onToken(data)
              break
            case 'tool_call':
              try {
                const parsed = JSON.parse(data)
                callbacks.onToolCall(parsed)
              } catch {
                callbacks.onToolCall({ tool: data, args: '', result: '', duration: 0 })
              }
              break
            case 'done':
              callbacks.onDone(data)
              break
            case 'error':
              callbacks.onError(data)
              break
            case 'conversationId':
              callbacks.onConversationId(data)
              break
          }
        }
      }
    }
  }).catch(err => {
    if (err.name !== 'AbortError') {
      callbacks.onError(err.message)
    }
  })

  return controller
}
