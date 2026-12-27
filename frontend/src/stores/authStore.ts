import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { authApi } from '@/api/sdupslApi'
import { TOKEN_STORAGE_KEY } from '@/utils/http'
import type { LoginPayload, MeProfile, RoleType } from '@/types/api'

export const useAuthStore = defineStore('sdupslAuth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_STORAGE_KEY) || '')
  const profile = ref<MeProfile | null>(null)
  const loadingProfile = ref(false)

  const isAuthenticated = computed(() => Boolean(token.value))
  const roleType = computed<RoleType | null>(() => profile.value?.roleType ?? null)
  const currentSemester = computed(() => profile.value?.currentSemester ?? null)

  async function login(payload: LoginPayload) {
    const res = await authApi.login(payload)
    token.value = res.tokenValue
    localStorage.setItem(TOKEN_STORAGE_KEY, res.tokenValue)
    await fetchMe()
    return res
  }

  async function fetchMe() {
    if (!token.value) {
      profile.value = null
      return null
    }
    loadingProfile.value = true
    try {
      const me = await authApi.getMe()
      profile.value = me
      return me
    } catch (err) {
      clearSession()
      throw err
    } finally {
      loadingProfile.value = false
    }
  }

  async function logout() {
    try {
      if (token.value) {
        await authApi.logout()
      }
    } catch {
      // 忽略网络异常，确保本地凭证彻底清除
    } finally {
      clearSession()
    }
  }

  function clearSession() {
    token.value = ''
    profile.value = null
    localStorage.removeItem(TOKEN_STORAGE_KEY)
  }

  function defaultHomeRoute(): string {
    if (profile.value?.roleType === 'ADMIN') return '/admin/org-dict'
    if (profile.value?.roleType === 'TEACHER') return '/teacher/classes'
    return '/workspace'
  }

  return {
    token,
    profile,
    loadingProfile,
    isAuthenticated,
    roleType,
    currentSemester,
    login,
    fetchMe,
    logout,
    clearSession,
    defaultHomeRoute
  }
})
