const TOKEN_KEY = 'bank_token'
const USER_KEY = 'bank_user'

export const getToken = () => localStorage.getItem(TOKEN_KEY)

export function saveSession(res) {
  const user = {
    userId: res.userId,
    email: res.email,
    role: res.role,
    customerId: res.customerId,
  }
  localStorage.setItem(TOKEN_KEY, res.token)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
  return user
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
}

export function getStoredUser() {
  if (!getToken()) return null
  try {
    return JSON.parse(localStorage.getItem(USER_KEY))
  } catch {
    return null
  }
}

export async function api(path, { method = 'GET', body, params } = {}) {
  let url = path
  if (params) {
    const q = new URLSearchParams()
    Object.entries(params).forEach(([k, v]) => {
      if (v !== '' && v !== null && v !== undefined) q.append(k, v)
    })
    const s = q.toString()
    if (s) url += '?' + s
  }

  const headers = {}
  if (body) headers['Content-Type'] = 'application/json'
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const controller = new AbortController()
  const timeout = setTimeout(() => controller.abort(), 15000)
  let res
  try {
    res = await fetch(url, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
      signal: controller.signal,
    })
  } catch (err) {
    if (err.name === 'AbortError') throw new Error('The banking server did not respond within 15 seconds.')
    throw new Error('Could not reach the banking server. Check that it is running on localhost:8080.')
  } finally {
    clearTimeout(timeout)
  }

  if (res.status === 401 && token && !path.startsWith('/api/auth/')) {
    clearSession()
    window.location.href = '/login'
    throw new Error('Session expired. Please log in again.')
  }

  const text = await res.text()
  let data = null
  if (text) {
    try { data = JSON.parse(text) } catch { data = text }
  }

  if (!res.ok) {
    throw new Error((data && data.message) || `Request failed (${res.status})`)
  }
  return data
}
