import { useLayoutEffect } from 'react'
import { Routes, Route, NavLink, Link, Navigate, useLocation, useParams } from 'react-router-dom'
import { Mail, LogOut } from 'lucide-react'
import Landing from './pages/Landing'
import Recommend from './pages/Recommend'
import LogoMark from './components/LogoMark'
import Login from './pages/Login'
import Shortlist from './pages/Shortlist'
import Work from './pages/Work'
import { supabase, useAuth } from './auth'

// 공통 레이아웃: 칸으로 나뉜 머리띠, 페이지 본문, 소개와 메뉴, 문의처가 있는 푸터 (로고는 헤더에만 둔다)
//   /           랜딩
// 메뉴는 두 갈래다
//   크리에이터 찾기  /recommend 추천받기, /shortlist 담은 후보
//   협업 관리       /work 왼쪽 사람 목록 + 오른쪽 대화, /work/:id 그 사람과의 대화, /work/check 답장 바로 정리
const CONTACT = 'mimha0123@gmail.com'

// 다른 페이지로 넘어가면 맨 위에서 시작한다 (랜딩에서 내려온 위치가 남지 않게)
function ScrollToTop() {
  const { pathname } = useLocation()
  useLayoutEffect(() => {
    // 랜딩의 멈춤 스크롤(scroll-snap)이 남아 있으면 위치가 다시 끌려가므로 먼저 끈다
    if (pathname !== '/') document.documentElement.classList.remove('snap')
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' })
  }, [pathname])
  return null
}

const OldTalk = () => <Navigate to={`/work/${useParams().id}`} replace />

export default function App() {
  const { session, enabled } = useAuth()
  const { pathname } = useLocation()
  const find = /^\/(recommend|shortlist)/.test(pathname)
  const work = /^\/(work|check)/.test(pathname)
  return (
    <>
      <ScrollToTop />
      <header className="masthead">
        <div className="masthead-inner">
          <Link to="/" className="wordmark" aria-label="LEEN 처음으로"><LogoMark />LEEN</Link>
          <nav className="nav" aria-label="주요 메뉴">
            <Link to="/recommend" className={`tab${find ? ' active' : ''}`}>크리에이터 찾기</Link>
            <Link to="/work" className={`tab${work ? ' active' : ''}`}>협업 관리</Link>
            {enabled && (session
              ? <button className="tab tab-btn" onClick={() => supabase.auth.signOut()} title={session.user.email}><LogOut size={16} /><span className="tab-label">로그아웃</span></button>
              : <NavLink to="/login" className="tab">로그인</NavLink>)}
          </nav>
        </div>
      </header>

      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/recommend" element={<Recommend />} />
        <Route path="/check" element={<Navigate to="/work/check" replace />} />
        <Route path="/login" element={<Login />} />
        <Route path="/shortlist" element={<Shortlist />} />
        <Route path="/shortlist/:id" element={<OldTalk />} />
        <Route path="/work" element={<Work />} />
        <Route path="/work/check" element={<Work check />} />
        <Route path="/work/:id" element={<Work />} />
      </Routes>

      <footer className="footer">
        <div className="frame">
          <div className="footer-top">
            <div className="footer-brand">
              <p>K-뷰티 브랜드가 해외 크리에이터를 근거와 함께 고르고, 협업 조건을 빠짐없이 정리하도록 돕는 도구예요.</p>
              <a className="btn-line" href={`mailto:${CONTACT}?subject=${encodeURIComponent('[LEEN] 문의')}`}>
                <Mail size={16} /> 문의하기
              </a>
            </div>
            <nav className="footer-col" aria-label="서비스">
              <span className="label plain">서비스</span>
              <Link to="/recommend">크리에이터 찾기</Link>
              <Link to="/work">협업 관리</Link>
            </nav>
            <div className="footer-col">
              <span className="label plain">프로젝트</span>
              <a href="https://github.com/MinhaKim02/leen" target="_blank" rel="noreferrer">GitHub</a>
              <a href="https://www.youtube.com/t/terms" target="_blank" rel="noreferrer">YouTube 서비스 약관</a>
              <a href="https://policies.google.com/privacy" target="_blank" rel="noreferrer">Google 개인정보처리방침</a>
            </div>
            <div className="footer-col">
              <span className="label plain">문의</span>
              <a href={`mailto:${CONTACT}`}>{CONTACT}</a>
              <span>협업 제안, 피드백 모두 환영해요</span>
            </div>
          </div>
          <div className="footer-bottom">
            <span>© 2026 LEEN. 창업 수업 최종 프로젝트</span>
            <span>크리에이터 정보는 YouTube API 서비스로 모은 공개 데이터예요. 메일 예시는 지어낸 내용이에요.</span>
          </div>
        </div>
      </footer>
    </>
  )
}
