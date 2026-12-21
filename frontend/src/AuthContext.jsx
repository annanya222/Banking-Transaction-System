import { createContext, useContext, useState } from 'react'
import { api, saveSession, clearSession, getStoredUser } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(getStoredUser())

  const start = async (path, email, password) => {
    const res = await api(path, { method: 'POST', body: { email, password } })
    const u = saveSession(res)
    setUser(u)
    return u
  }

  const login = (email, password) => start('/api/auth/login', email, password)
  const signup = (email, password) => start('/api/auth/register', email, password)
  const logout = () => {
    clearSession()
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, login, signup, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => useContext(AuthContext)