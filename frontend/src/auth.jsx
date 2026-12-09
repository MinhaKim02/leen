import { createContext, useContext, useEffect, useState } from 'react'
import { createClient } from '@supabase/supabase-js'

// Supabase Auth: 로그인 화면과 세션 관리는 Supabase가 하고, 우리 서버는 받은 토큰을 검증만 한다.
// VITE_SUPABASE_URL, VITE_SUPABASE_ANON_KEY는 브라우저에 공개되는 값이라 Vercel 환경변수로 넣는다.
// 두 값이 없으면 로그인 기능 없이(추천, 조건 확인만) 동작한다.
const url = import.meta.env.VITE_SUPABASE_URL
const anonKey = import.meta.env.VITE_SUPABASE_ANON_KEY
export const supabase = url && anonKey ? createClient(url, anonKey) : null

const AuthContext = createContext({ session: null, ready: true, enabled: false })

export function AuthProvider({ children }) {
  const [session, setSession] = useState(null)
  const [ready, setReady] = useState(!supabase)
  useEffect(() => {
    if (!supabase) return
    supabase.auth.getSession().then(({ data }) => { setSession(data.session); setReady(true) })
    const { data } = supabase.auth.onAuthStateChange((_event, s) => setSession(s))
    return () => data.subscription.unsubscribe()
  }, [])
  return <AuthContext.Provider value={{ session, ready, enabled: !!supabase }}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)

/** API 호출에 붙일 Authorization 헤더. 로그인 안 했으면 빈 객체 */
export async function authHeader() {
  if (!supabase) return {}
  const { data } = await supabase.auth.getSession()
  return data.session ? { Authorization: `Bearer ${data.session.access_token}` } : {}
}
