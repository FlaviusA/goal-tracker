// Client HTTP pentru API-ul backend. Adaugă token-ul JWT și transformă erorile în ApiError.

const TOKEN_KEY = 'goaltracker.token'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (t) => localStorage.setItem(TOKEN_KEY, t),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

let unauthorizedHandler = () => {}
export function onUnauthorized(handler) {
  unauthorizedHandler = handler
}

export async function request(path, { method = 'GET', body, raw = false } = {}) {
  const headers = {}
  const token = tokenStore.get()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let res
  try {
    res = await fetch(`/api${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(0, 'Serverul nu răspunde. Verifică dacă backend-ul rulează pe portul 8080.')
  }

  if (!res.ok) {
    let data = {}
    try {
      data = await res.json()
    } catch {
      /* răspuns fără JSON (ex. backend oprit în spatele proxy-ului Vite) */
    }
    if (res.status === 401 && token && !path.startsWith('/auth')) unauthorizedHandler()
    const message =
      data.message ||
      (res.status >= 500
        ? 'Serverul nu răspunde sau a apărut o eroare internă.'
        : `Eroare ${res.status}`)
    throw new ApiError(res.status, message, data.fieldErrors || {})
  }
  if (raw) return res
  if (res.status === 204) return null
  return res.json()
}

/** Elimină parametrii goi și construiește query string-ul. */
export function query(params) {
  const qs = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '' && v !== false) qs.set(k, v)
  })
  const s = qs.toString()
  return s ? `?${s}` : ''
}

export const api = {
  register: (email, password) => request('/auth/register', { method: 'POST', body: { email, password } }),
  login: (email, password) => request('/auth/login', { method: 'POST', body: { email, password } }),
  me: () => request('/me'),

  dashboard: () => request('/dashboard'),

  goals: (status) => request(`/goals${query({ status })}`),
  goal: (id) => request(`/goals/${id}`),
  createGoal: (data) => request('/goals', { method: 'POST', body: data }),
  updateGoal: (id, data) => request(`/goals/${id}`, { method: 'PUT', body: data }),
  deleteGoal: (id) => request(`/goals/${id}`, { method: 'DELETE' }),

  goalTasks: (goalId) => request(`/goals/${goalId}/tasks`),
  createTask: (goalId, data) => request(`/goals/${goalId}/tasks`, { method: 'POST', body: data }),
  searchTasks: (filters) => request(`/tasks${query(filters)}`),
  task: (id) => request(`/tasks/${id}`),
  updateTask: (id, data) => request(`/tasks/${id}`, { method: 'PUT', body: data }),
  completeTask: (id) => request(`/tasks/${id}/complete`, { method: 'PATCH' }),
  deleteTask: (id) => request(`/tasks/${id}`, { method: 'DELETE' }),

  startTimer: (taskId) => request(`/tasks/${taskId}/timer/start`, { method: 'POST' }),
  stopTimer: (taskId) => request(`/tasks/${taskId}/timer/stop`, { method: 'POST' }),
  timeEntries: (taskId) => request(`/tasks/${taskId}/time-entries`),
  addTime: (taskId, data) => request(`/tasks/${taskId}/time-entries`, { method: 'POST', body: data }),
  deleteTimeEntry: (id) => request(`/time-entries/${id}`, { method: 'DELETE' }),

  monthlyStats: (year, month) => request(`/stats/monthly${query({ year, month })}`),
  yearlyStats: (year) => request(`/stats/yearly${query({ year })}`),
  yearlyCsv: (year) => request(`/stats/yearly.csv${query({ year })}`, { raw: true }),
}
