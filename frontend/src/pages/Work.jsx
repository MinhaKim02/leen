import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Loader2, Plus } from 'lucide-react'
import { listShortlist } from '../api'
import { useAuth } from '../auth'
import Avatar from '../components/Avatar'
import Talk from './Talk'
import QuickCheck from './QuickCheck'

// 협업 관리: 메신저처럼 왼쪽은 연락 중인 사람, 오른쪽은 고른 사람과의 대화 한 화면.
//   /work         사람 목록 (로그인 안 했으면 답장 확인 대화)
//   /work/:id     그 사람과의 대화
//   /work/check   후보로 담지 않은 사람의 답장을 바로 정리
// 좁은 화면에서는 목록과 대화를 한 번에 하나씩 보여 준다.
const GROUPS = [
  ['진행 중', ['SAVED', 'NEGOTIATING']],
  ['답장 기다리는 중', ['CONTACTED']],
  ['확정', ['CONFIRMED']],
]
const LINE = { SAVED: '첫 메일 보낼 차례', NEGOTIATING: '조건 맞추는 중' }

export const active = (campaigns) => campaigns.flatMap((c) => c.items.map((i) => ({ ...i, campaign: c.title })))
  .filter((i) => ['NEGOTIATING', 'CONTACTED', 'CONFIRMED'].includes(i.status))

export default function Work({ check = false }) {
  const { id } = useParams()
  const { session, ready, enabled } = useAuth()
  const guest = !enabled || (ready && !session)
  const [people, setPeople] = useState(null)
  const [error, setError] = useState('')

  // 연락 중인 사람 + 지금 연 사람(아직 연락 전이어도)
  const load = useCallback(() => {
    if (!session) return
    listShortlist().then((cs) => {
      const list = active(cs)
      const me = id && cs.flatMap((c) => c.items.map((i) => ({ ...i, campaign: c.title }))).find((i) => String(i.id) === id)
      setPeople(me && !list.some((i) => i.id === me.id) ? [me, ...list] : list)
    }).catch((e) => setError(e.message))
  }, [session, id])
  useEffect(load, [load])

  if (enabled && !ready) return <main className="ws"><p className="small ws-wait"><Loader2 size={16} className="spin" /> 불러오는 중</p></main>

  const pane = guest || check ? 'check' : id ? 'talk' : null
  return (
    <main className={`ws${pane ? ' has-pane' : ''}`}>
      <aside className="ws-list" aria-label="연락 중인 크리에이터">
        <div className="ws-list-head">
          <h1>협업 관리</h1>
          {!guest && <Link to="/work/check" className={`ws-new${check ? ' on' : ''}`}><Plus size={14} /> 답장 붙여넣기</Link>}
        </div>
        {guest ? <GuestList enabled={enabled} />
          : error ? <p className="error ws-pad">{error}</p>
          : !people ? <p className="small ws-pad"><Loader2 size={16} className="spin" /> 불러오는 중</p>
          : people.length === 0 ? <p className="ws-empty">아직 연락 중인 크리에이터가 없어요. <Link to="/shortlist" className="link">담은 후보</Link>에서 연락하기를 눌러 보세요.</p>
          : GROUPS.map(([title, sts]) => {
            const list = people.filter((p) => sts.includes(p.status))
            if (!list.length) return null
            return (
              <section key={title}>
                <p className="ws-group">{title} {list.length}</p>
                <ul>
                  {list.map((p) => (
                    <li key={p.id}>
                      <Link to={`/work/${p.id}`} className={`ws-row${String(p.id) === id ? ' on' : ''}`} aria-current={String(p.id) === id ? 'page' : undefined}>
                        <Avatar src={p.thumbnail} name={p.name} size={36} />
                        <span className="ws-name">{p.name}</span>
                        <span className={`ws-line${LINE[p.status] ? ' act' : ''}`}>{LINE[p.status] ?? p.campaign}</span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </section>
            )
          })}
      </aside>
      {pane === 'check' ? <QuickCheck guest={guest} />
        : pane === 'talk' ? <Talk key={id} id={id} onChange={load} />
        : <section className="ws-pane ws-blank"><p>왼쪽에서 크리에이터를 골라 주세요.</p></section>}
    </main>
  )
}

function GuestList({ enabled }) {
  return (
    <>
      <ul>
        <li>
          <span className="ws-row on">
            <span className="avatar avatar-fallback ws-bot" style={{ width: 36, height: 36 }} aria-hidden="true">✓</span>
            <span className="ws-name">답장 확인</span>
            <span className="ws-line">받은 답장을 조건 12가지로 정리</span>
          </span>
        </li>
      </ul>
      {enabled && <p className="ws-empty">로그인하면 연락 중인 크리에이터가 여기 모이고, 메일을 이어서 주고받을 수 있어요. <Link to="/login" state={{ from: '/work' }} className="link">로그인</Link></p>}
    </>
  )
}
