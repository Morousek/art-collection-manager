import axios from 'axios'

declare module 'axios' {
  interface InternalAxiosRequestConfig {
    _retry?: boolean
  }
}

export const client = axios.create({
  withCredentials: true,
})

client.interceptors.request.use((config) => {
  if (!config.url?.startsWith('/api/v1')) {
    config.url = `/api/v1${config.url}`
  }
  return config
})

// Auth endpoints must not trigger a refresh attempt — doing so would cause an infinite loop
// when the refresh token itself is expired or invalid.
const SKIP_REFRESH_URLS = [
  '/api/v1/auth/login',
  '/api/v1/auth/register',
  '/api/v1/auth/refresh',
  '/api/v1/auth/logout',
]

// While a token refresh is in flight, concurrent 401 responses are queued here.
// Once the refresh resolves, all queued requests are either retried or rejected together,
// preventing multiple simultaneous refresh calls.
let isRefreshing = false
let failedQueue: Array<{ resolve: () => void; reject: (err: unknown) => void }> = []

function processQueue(error: unknown) {
  failedQueue.forEach((p) => (error ? p.reject(error) : p.resolve()))
  failedQueue = []
}

client.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config

    if (
      error.response?.status !== 401 ||
      originalRequest._retry ||
      SKIP_REFRESH_URLS.some((url) => originalRequest.url?.includes(url))
    ) {
      return Promise.reject(error)
    }

    if (isRefreshing) {
      return new Promise<void>((resolve, reject) => {
        failedQueue.push({ resolve, reject })
      })
        .then(() => client(originalRequest))
        .catch((err) => Promise.reject(err))
    }

    originalRequest._retry = true
    isRefreshing = true

    try {
      await axios.post('/api/v1/auth/refresh', null, { withCredentials: true })
      processQueue(null)
      return client(originalRequest)
    } catch (refreshError) {
      processQueue(refreshError)
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
      return Promise.reject(refreshError)
    } finally {
      isRefreshing = false
    }
  }
)
