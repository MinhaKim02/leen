import { useState } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { ArrowRight, Loader2, MailCheck } from 'lucide-react'
import { supabase, useAuth } from '../auth'

// 이메일로 로그인 링크를 받는 방식 (비밀번호 없음). 링크를 누르면 원래 보던 페이지로 돌아온다.
export default function Login() {
  const { session, enabled } = useAuth()
  const from = useLocation().state?.from || '/shortlist'
  const [email, setEmail] = useState('')
  const [sent, setSent] = useState(false)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  if (session) return <Navigate to={from} replace />

  async function send(e) {
    e.preventDefault()
    setLoading(true)
    setError('')
    const { error } = await supabase.auth.signInWithOtp({
      email,
      options: { emailRedirectTo: window.location.origin + from },
    })
    setLoading(false)
    if (error) setError(error.message)
    else setSent(true)
  }

  return (
    <main className="frame page login">
      <h1 className="page-title">로그인</h1>
      <p className="page-sub lines">
        <span>후보 목록과 크리에이터와 주고받은 메일을 저장하려면 로그인이 필요해요.</span>
        <span>추천과 조건 확인은 로그인 없이도 쓸 수 있어요.</span>
      </p>
      {!enabled && <p className="error">지금은 로그인 기능이 꺼져 있어요.</p>}
      {enabled && (sent ? (
        <div className="login-sent"><MailCheck size={20} /><span><b>{email}</b>로 로그인 링크를 보냈어요. 메일의 링크를 누르면 바로 들어와요.</span></div>
      ) : (
        <form className="login-form" onSubmit={send}>
          <label htmlFor="email" className="small">회사 이메일</label>
          <input id="email" type="email" required placeholder="name@brand.com" value={email} onChange={(e) => setEmail(e.target.value)} />
          <button className="btn" disabled={loading || !email}>
            <span className="t">{loading ? <Loader2 size={20} className="spin" /> : null} 로그인 링크 받기</span><span className="k"><ArrowRight size={16} /></span>
          </button>
          {error && <p className="error">{error}</p>}
        </form>
      ))}
    </main>
  )
}
