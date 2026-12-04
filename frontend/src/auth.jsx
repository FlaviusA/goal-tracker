import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, onUnauthorized, tokenStore } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [checking, setChecking] = useState(Boolean(tokenStore.get()))

  const logout = useCallback(() => {
    tokenStore.clear()
    setUser(null)
  }, [])

  useEffect(() => {
    onUnauthorized(logout)
    if (!tokenStore.get()) return
    // Verifică la pornire dacă token-ul salvat mai este valid.
    api
      .me()
      .then((me) => setUser({ id: me.userId, email: me.email }))
      .catch(() => logout())
      .finally(() => setChecking(false))
  }, [logout])

  const handleAuth = (res) => {
    tokenStore.set(res.token)
    setUser({ id: res.userId, email: res.email })
  }

  const value = {
    user,
    checking,
    login: async (email, password) => handleAuth(await api.login(email, password)),
    register: async (email, password) => handleAuth(await api.register(email, password)),
    logout,
  }
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
