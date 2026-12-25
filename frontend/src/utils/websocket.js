import { getToken } from './auth'

class WebSocketClient {
  constructor() {
    this.ws = null
    this.reconnectTimer = null
    this.listeners = new Map()
    this.userId = null
    this.baseUrl = import.meta.env.VITE_WS_URL || 'ws://localhost:8080'
  }

  connect(userId) {
    // 断开旧连接
    if (this.ws) {
      try { this.ws.close() } catch {}
      this.ws = null
    }
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    this.userId = userId
    const token = getToken()
    this.ws = new WebSocket(`${this.baseUrl}/ws/chat/${userId}?token=${token}`)

    this.ws.onopen = () => {
      console.log('WebSocket connected')
      this.emit('connected')
    }

    this.ws.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data)
        this.emit(data.type, data.data)
      } catch (e) {
        console.error('WebSocket message parse error:', e)
      }
    }

    this.ws.onclose = () => {
      console.log('WebSocket disconnected')
      this.emit('disconnected')
      this.reconnect()
    }

    this.ws.onerror = (err) => {
      console.error('WebSocket error:', err)
      this.ws.close()
    }
  }

  disconnect() {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    if (this.ws) {
      this.ws.close()
      this.ws = null
    }
  }

  reconnect() {
    if (this.reconnectTimer) return
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      if (this.userId) {
        this.connect(this.userId)
      }
    }, 5000)
  }

  send(data) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(data))
    }
  }

  sendMessage(receiverId, content, msgType = 'TEXT') {
    this.send({ receiverId, content, msgType })
  }

  on(event, callback) {
    if (!this.listeners.has(event)) {
      this.listeners.set(event, [])
    }
    this.listeners.get(event).push(callback)
  }

  off(event, callback) {
    if (!this.listeners.has(event)) return
    const callbacks = this.listeners.get(event)
    const idx = callbacks.indexOf(callback)
    if (idx > -1) callbacks.splice(idx, 1)
  }

  emit(event, data) {
    const callbacks = this.listeners.get(event)
    if (callbacks) {
      callbacks.forEach(cb => cb(data))
    }
  }
}

export default new WebSocketClient()
