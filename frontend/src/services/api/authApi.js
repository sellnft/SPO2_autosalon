import config from '@/config'
import axiosInstance from './axios'
import { mockAuth } from '@/mock/auth'
import { tokenStorage } from '@/services/storage/tokenStorage'
import { mediaUrl } from './mediaUrl'

function normalizeUser(user) {
  return {
    ...user,
    name: [user.firstName, user.lastName].filter(Boolean).join(' ') || user.login,
    role: user.role === 'BASIC_USER' ? 'user' : user.role?.toLowerCase(),
    emailVerified: user.isEmailVerified,
    avatar: mediaUrl(user.avatarUrl)
  }
}

/* ============================================================
 *  Хелпер: единообразный вызов mock / API
 * ============================================================ */

async function request(mockFn, apiFn, opts = {}) {
  try {
    if (config.api.useMock) {
      return await mockFn()
    }
    const { data } = await apiFn({ signal: opts.signal })
    return data
  } catch (err) {
    // Пробрасываем дальше без изменений — стор/UI решит
    if (opts.rethrow !== false) throw err
    return null
  }
}

/* ============================================================
 *  API
 * ============================================================ */

export const authApi = {
  /* ---------- Основное ---------- */

  /**
   * Вход по email + password.
   * Возвращает: { user, accessToken, refreshToken } или { requires2FA: true }
   */
  async login(credentials, opts = {}) {
    if (config.api.useMock) return mockAuth.login(credentials)
    const { data: tokens } = await axiosInstance.post('/users/login', {
      login: credentials.email.trim(),
      password: credentials.password
    }, { signal: opts.signal })
    const { data: user } = await axiosInstance.get('/users/me', {
      headers: { Authorization: `Bearer ${tokens.access}` },
      signal: opts.signal
    })
    return { user: normalizeUser(user), accessToken: tokens.access, refreshToken: tokens.refresh }
  },

  /**
   * Регистрация.
   * Возвращает: { user, accessToken, refreshToken } или { requiresVerification: true }
   */
  async register(userData, opts = {}) {
    return request(
      () => mockAuth.register({ ...userData, name: `${userData.firstName} ${userData.lastName}` }),
      ({ signal }) => axiosInstance.post('/users/register', userData, { signal }),
      opts
    )
  },

  /**
   * Выход — инвалидация refresh-токена на бэке.
   */
  async logout(opts = {}) {
    return request(
      () => mockAuth.logout(),
      ({ signal }) => axiosInstance.post('/users/login/logout', {
        refreshToken: tokenStorage.getRefreshToken()
      }, { signal }),
      opts
    )
  },

  /**
   * Текущий юзер. При 401 — тихо возвращает null (не бросает).
   * Полезно для initAuth при старте приложения.
   */
  async getCurrentUser(opts = {}) {
    try {
      if (config.api.useMock) return await mockAuth.getCurrentUser()
      const { data } = await axiosInstance.get('/users/me', { signal: opts.signal })
      return normalizeUser(data)
    } catch (err) {
      // 401 = юзер не залогинен → не ошибка
      if (err?.status === 401 || err?.response?.status === 401) return null
      throw err
    }
  },

  /**
   * Обновить access-токен по refresh-токену.
   * При ошибке — тихо вернуть null, чтобы стор сам разлогинил.
   */
  async refreshToken(opts = {}) {
    try {
      if (config.api.useMock) return await mockAuth.refreshToken()
      const { data } = await axiosInstance.post('/users/login/refresh', {
        refreshToken: tokenStorage.getRefreshToken()
      }, { signal: opts.signal })
      return { accessToken: data.access, refreshToken: data.refresh }
    } catch {
      return null
    }
  },

  /* ---------- Профиль ---------- */

  /**
   * Обновить профиль.
   */
  async updateProfile(payload, opts = {}) {
    if (config.api.useMock) return mockAuth.updateProfile?.(payload) ?? payload
    const { data } = await axiosInstance.patch('/users/me', {
      ...payload, firstName: payload.firstName ?? payload.name
    }, { signal: opts.signal })
    return normalizeUser(data)
  },

  /**
   * Сменить пароль.
   * payload: { currentPassword, newPassword }
   */
  async changePassword(payload, opts = {}) {
    return request(
      () => mockAuth.changePassword?.(payload) ?? Promise.resolve({ ok: true }),
      ({ signal }) => axiosInstance.post('/auth/change-password', payload, { signal }),
      opts
    )
  },

  /* ---------- Верификация / сброс ---------- */

  /**
   * Подтвердить email по токену.
   * token приходит в query (типичный сценарий после письма).
   */
  async verifyEmail(token, opts = {}) {
    return request(
      () => mockAuth.verifyEmail(token),
      ({ signal }) => axiosInstance.post('/auth/verify-email', { token }, { signal }),
      opts
    )
  },

  /**
   * Отправить письмо с подтверждением ещё раз.
   */
  async resendVerification(email, opts = {}) {
    return request(
      () => mockAuth.resendVerification?.(email) ?? Promise.resolve({ ok: true }),
      ({ signal }) => axiosInstance.post('/auth/resend-verification', { email }, { signal }),
      opts
    )
  },

  /**
   * Запросить письмо сброса пароля.
   */
  async forgotPassword(email, opts = {}) {
    return request(
      () => mockAuth.forgotPassword(email),
      ({ signal }) => axiosInstance.post('/auth/forgot-password', { email }, { signal }),
      opts
    )
  },

  /**
   * Сбросить пароль по токену из письма.
   * payload: { token, password, passwordConfirm? }
   */
  async resetPassword(payload, opts = {}) {
    return request(
      () => mockAuth.resetPassword(payload),
      ({ signal }) => axiosInstance.post('/auth/reset-password', payload, { signal }),
      opts
    )
  },

  /* ---------- Двухфакторка ---------- */

  /**
   * Проверить код 2FA (после логина).
   */
  async verify2FA(code, opts = {}) {
    return request(
      () => mockAuth.verify2FA(code),
      ({ signal }) => axiosInstance.post('/auth/2fa/verify', { code }, { signal }),
      opts
    )
  },

  /**
   * Начать настройку 2FA.
   * Возвращает: { secret, qrCode, backupCodes }
   */
  async setup2FA(opts = {}) {
    return request(
      () => mockAuth.setup2FA(),
      ({ signal }) => axiosInstance.post('/auth/2fa/setup', null, { signal }),
      opts
    )
  },

  /**
   * Подтвердить и включить 2FA (по коду из приложения).
   */
  async enable2FA(code, opts = {}) {
    return request(
      () => mockAuth.enable2FA(code),
      ({ signal }) => axiosInstance.post('/auth/2fa/enable', { code }, { signal }),
      opts
    )
  },

  /**
   * Отключить 2FA (требует пароль).
   */
  async disable2FA(password, opts = {}) {
    return request(
      () => mockAuth.disable2FA(password),
      ({ signal }) => axiosInstance.post('/auth/2fa/disable', { password }, { signal }),
      opts
    )
  },

  /* ---------- Сессии ---------- */

  /**
   * Список активных сессий.
   */
  async getSessions(opts = {}) {
    return request(
      () => mockAuth.getSessions?.() ?? Promise.resolve([]),
      ({ signal }) => axiosInstance.get('/auth/sessions', { signal }),
      opts
    )
  },

  /**
   * Завершить конкретную сессию.
   */
  async revokeSession(sessionId, opts = {}) {
    return request(
      () => mockAuth.revokeSession?.(sessionId) ?? Promise.resolve({ ok: true }),
      ({ signal }) => axiosInstance.delete(`/auth/sessions/${sessionId}`, { signal }),
      opts
    )
  },

  /**
   * Завершить все сессии кроме текущей.
   */
  async revokeAllSessions(opts = {}) {
    return request(
      () => mockAuth.revokeAllSessions?.() ?? Promise.resolve({ ok: true }),
      ({ signal }) => axiosInstance.delete('/auth/sessions', { signal }),
      opts
    )
  }
}
