import { Fragment, useEffect, useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { ArrowUpRight, BarChart3, ChevronDown, List, Download, Loader2, Mail, MessageSquare, Search, Star, Trash2, X } from 'lucide-react'
import { addNote, downloadShortlist, listShortlist, removeFromShortlist, updateShortlist } from '../api'
import { useAuth } from '../auth'
import Avatar from '../components/Avatar'
import Section from '../components/Section'

// 크리에이터 찾기 2단계, 후보 고르기: 담은 후보를 캠페인(찾을 때 고른 조건)별로 모아 보고, 비교하고, 메모하고, 엑셀로 내보낸다
const STATUS = [['SAVED', '검토 중'], ['CONTACTED', '연락함'], ['NEGOTIATING', '조건 확인 중'], ['CONFIRMED', '확정'], ['DROPPED', '제외']]
const fmt = (n) => (n >= 10000 ? `${(n / 10000).toFixed(1).replace('.0', '')}만` : n.toLocaleString())
const won = (k) => (k >= 10 ? `${Math.round(k / 10)}만 원` : `${k}천 원`)

export default function Shortlist() {
  const { session, ready, enabled } = useAuth()
  const [campaigns, setCampaigns] = useState(null)
  const [error, setError] = useState('')

  const load = () => listShortlist().then(setCampaigns).catch((e) => setError(e.message))
  useEffect(() => { if (session) load() }, [session])

  if (!enabled) return <Navigate to="/recommend" replace />
  if (ready && !session) return <Navigate to="/login" replace state={{ from: '/shortlist' }} />

  return (
    <main className="frame page">
      <Section name="find" />
      <h1 className="page-title">후보 고르기</h1>
      <p className="page-sub lines">
        <span>담은 크리에이터를 캠페인별로 모았어요.</span>
        <span>비교해 보고 마음에 들면 연락하기를 눌러 주세요. 그다음은 협업 관리에서 이어져요.</span>
      </p>
      {error && <p className="error">{error}</p>}
      {!campaigns ? <p className="small"><Loader2 size={16} className="spin" /> 불러오는 중</p>
        : campaigns.length === 0 ? (
          <div className="empty">
            <Search size={28} />
            <p>아직 담은 후보가 없어요. <Link to="/recommend" className="link">추천받기</Link>에서 <b>후보에 담기</b>를 눌러 보세요.</p>
          </div>
        ) : campaigns.map((c) => <CampaignBlock key={c.id} campaign={c} reload={load} onError={setError} />)}
    </main>
  )
}

function CampaignBlock({ campaign, reload, onError }) {
  const [items, setItems] = useState(campaign.items)
  const [view, setView] = useState('list') // list | compare
  const [open, setOpen] = useState(null) // 메모를 펼친 후보 id
  const [busy, setBusy] = useState(false)
  useEffect(() => setItems(campaign.items), [campaign])

  // 상태, 우선순위 바꾸기: 화면이 가진 version을 함께 보내고, 그사이 바뀌었으면(409) 새로 불러온다
  async function change(item, patch) {
    try {
      const { version } = await updateShortlist(item.id, { ...patch, version: item.version })
      setItems((xs) => xs.map((x) => (x.id === item.id ? { ...x, ...patch, version } : x)))
    } catch (e) {
      onError(e.message)
      reload()
    }
  }
  async function remove(item) {
    await removeFromShortlist(item.id).catch((e) => onError(e.message))
    setItems((xs) => xs.filter((x) => x.id !== item.id))
  }
  async function exportXlsx() {
    setBusy(true)
    await downloadShortlist(campaign.id, campaign.title).catch((e) => onError(e.message))
    setBusy(false)
  }

  return (
    <section className="sl-block">
      <div className="sl-head">
        <div><h2>{campaign.title}</h2><span className="small">{campaign.goal === 'sales' ? '판매를 늘리는' : '신제품을 알리는'} 캠페인, 후보 {items.length}명</span></div>
        <div className="sl-actions">
          <div className="seg" role="tablist" aria-label="보기 방식">
            <button role="tab" aria-selected={view === 'list'} onClick={() => setView('list')}><List size={16} /> 목록</button>
            <button role="tab" aria-selected={view === 'compare'} onClick={() => setView('compare')}><BarChart3 size={16} /> 비교</button>
          </div>
          <button className="btn-line" onClick={exportXlsx} disabled={busy || items.length === 0}>
            {busy ? <Loader2 size={16} className="spin" /> : <Download size={16} />} 엑셀로 내보내기
          </button>
        </div>
      </div>

      {view === 'compare' ? <Ranking items={items.filter((x) => x.status !== 'DROPPED')} category={items[0]?.category ?? '해당 분야'} budget={campaign.budget} /> : (
      <div className="sl-table-wrap">
        <table className="sl-table">
          <thead>
            <tr><th>우선순위</th><th>크리에이터</th><th>점수</th><th>구독자</th><th>추정 단가</th><th>주력 분야</th><th>상태</th><th>메모</th><th>연락</th><th aria-label="빼기" /></tr>
          </thead>
          <tbody>
            {items.map((it) => (
              <Fragment key={it.id}>
                <tr className={it.status === 'DROPPED' ? 'dropped' : ''}>
                  <td><Stars value={it.priority} onChange={(p) => change(it, { priority: p })} /></td>
                  <td className="who">
                    <Avatar src={it.thumbnail} name={it.name} size={36} />
                    <div>
                      <Link to={`/work/${it.id}`} className="who-name">{it.name}</Link>
                      <span className="links">{it.links.map((l) => <a key={l.platform} href={l.url} target="_blank" rel="noreferrer">{l.platform}<ArrowUpRight size={12} /></a>)}</span>
                    </div>
                  </td>
                  <td className="num">{it.score}</td>
                  <td className="num">{fmt(it.followers)}</td>
                  <td className="num">{won(it.price)}</td>
                  <td>{it.mainTopic}</td>
                  <td>
                    <select value={it.status} onChange={(e) => change(it, { status: e.target.value })} aria-label="상태">
                      {STATUS.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
                    </select>
                  </td>
                  <td><button className="icon-btn" onClick={() => setOpen(open === it.id ? null : it.id)}><MessageSquare size={16} /> {it.notes.length}</button></td>
                  <td><Link className="icon-btn" to={`/work/${it.id}`}><Mail size={16} /> {it.status === 'SAVED' ? '연락하기' : it.status === 'CONFIRMED' ? '할 일' : '이어서'}</Link></td>
                  <td><button className="icon-btn" aria-label="후보에서 빼기" onClick={() => remove(it)}><Trash2 size={16} /></button></td>
                </tr>
                {open === it.id && (
                  <tr className="sl-notes"><td colSpan={10}><Notes item={it} onAdd={(n) => setItems((xs) => xs.map((x) => (x.id === it.id ? { ...x, notes: [n, ...x.notes] } : x)))} onError={onError} /></td></tr>
                )}
              </Fragment>
            ))}
          </tbody>
        </table>
      </div>
      )}
    </section>
  )
}

function Stars({ value, onChange }) {
  return (
    <span className="stars" role="radiogroup" aria-label="우선순위">
      {[1, 2, 3].map((n) => (
        <button key={n} role="radio" aria-checked={value === n} aria-label={`${n}점`} className={n <= value ? 'on' : ''} onClick={() => onChange(value === n ? 0 : n)}>
          <Star size={16} fill={n <= value ? 'currentColor' : 'none'} />
        </button>
      ))}
    </span>
  )
}

function Notes({ item, onAdd, onError }) {
  const [text, setText] = useState('')
  async function submit(e) {
    e.preventDefault()
    if (!text.trim()) return
    try {
      onAdd(await addNote(item.id, text))
      setText('')
    } catch (err) {
      onError(err.message)
    }
  }
  return (
    <div className="notes">
      <form onSubmit={submit}>
        <input value={text} onChange={(e) => setText(e.target.value)} placeholder="예) 단가 다시 물어보기, 팀장님이 좋아함" maxLength={2000} />
        <button className="btn-line" disabled={!text.trim()}>메모 남기기</button>
      </form>
      {item.notes.map((n) => (
        <p key={n.id}><span className="small">{n.author ?? '나'}<span className="gap" />{new Date(n.createdAt).toLocaleString('ko-KR', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })}</span>{n.body}</p>
      ))}
    </div>
  )
}

// 비교: 담은 후보 전체를 한 줄에 한 명씩 놓은 순위표.
// 사람이 늘어도 줄만 늘어난다. 열 제목을 누르면 그 기준으로 다시 줄을 세우고, 열마다 가장 나은 값만 밝게 표시한다.
const man = (n) => (n / 10000).toFixed(1).replace(/\.0$/, '')
const METRICS = [
  { key: 'score', label: '점수', value: (x) => x.score, show: (x) => x.score },
  { key: 'views', label: '평균 조회수', unit: '만', value: (x) => x.medianViews, show: (x) => man(x.medianViews) },
  { key: 'price', label: '예상 비용', unit: '만 원', value: (x) => x.price, show: (x) => Math.round(x.price / 10), lowerIsBetter: true },
  { key: 'share', label: '분야 비중', value: (x) => x.topicShare, show: (x) => `${x.topicShare}%` },
  { key: 'ads', label: 'K-뷰티 광고', value: (x) => x.kbeautyAds, show: (x) => `${x.kbeautyAds}건` },
]
const STRENGTH = { score: '종합 1위', views: '조회수 1위', price: '비용 최저', share: '분야 비중 1위', ads: 'K-뷰티 광고 최다' }

function Ranking({ items, category, budget }) {
  const [sort, setSort] = useState('score')
  const [open, setOpen] = useState(null)
  if (items.length === 0) return <p className="small">비교할 후보가 없어요. 제외한 후보는 빼고 보여 줘요.</p>

  const stats = Object.fromEntries(METRICS.map((m) => {
    const vs = items.map(m.value)
    const best = m.lowerIsBetter ? Math.min(...vs) : Math.max(...vs)
    return [m.key, { best, max: Math.max(...vs), min: Math.min(...vs), tie: vs.every((v) => v === best) }]
  }))
  const isBest = (m, x) => !stats[m.key].tie && m.value(x) === stats[m.key].best
  const m0 = METRICS.find((m) => m.key === sort)
  const rows = [...items].sort((a, b) => (m0.lowerIsBetter ? m0.value(a) - m0.value(b) : m0.value(b) - m0.value(a)))
  const byScore = [...items].sort((a, b) => b.score - a.score)
  const top = byScore[0]
  const fill = (m, x) => {
    const { max, min } = stats[m.key]
    const v = m.value(x)
    if (!max) return 0
    return Math.max(6, (m.lowerIsBetter ? (min || 1) / (v || 1) : v / max) * 100)
  }
  const strengths = (x) => {
    const t = METRICS.filter((m) => isBest(m, x)).map((m) => STRENGTH[m.key])
    if (x.kbeautyAds === 0) t.push('광고 경험 없음')
    return t.slice(0, 2)
  }

  // 1순위를 왜 골랐는지 사실만으로 한 문장
  const viewsRank = items.filter((y) => y.medianViews > top.medianViews).length + 1
  const facts = [
    viewsRank === 1 ? `조회수가 ${man(top.medianViews)}만으로 가장 높아요` : `조회수는 ${items.length}명 중 ${viewsRank}번째예요`,
    top.kbeautyAds > 0 ? `K-뷰티 광고를 ${top.kbeautyAds}번 해 봤어요` : 'K-뷰티 광고 경험은 없어요',
    budget ? `예상 비용은 예산 ${Math.round(budget / 10)}만 원 중 ${Math.round(top.price / 10)}만 원이에요` : null,
  ].filter(Boolean)

  return (
    <div className="rk">
      <div className="rk-lead">
        <h3>추천 1순위는 {top.name}예요</h3>
        <p>{facts.join('. ')}.</p>
      </div>
      <div className="rk-scroll">
        <table>
          <thead>
            <tr>
              <th className="rk-no" aria-label="순위" />
              <th className="rk-name">크리에이터</th>
              {METRICS.map((m) => (
                <th key={m.key} aria-sort={sort === m.key ? (m.lowerIsBetter ? 'ascending' : 'descending') : 'none'}>
                  <button className={sort === m.key ? 'on' : ''} onClick={() => setSort(m.key)}>
                    {m.label}{m.unit && <span className="rk-unit">({m.unit})</span>}
                    {sort === m.key && <ChevronDown size={14} />}
                  </button>
                </th>
              ))}
              <th className="rk-more" aria-label="펼치기" />
            </tr>
          </thead>
          <tbody>
            {rows.map((x, i) => (
              <Fragment key={x.id}>
                <tr className={`rk-row${x.id === top.id ? ' is-top' : ''}${open === x.id ? ' is-open' : ''}`} onClick={() => setOpen(open === x.id ? null : x.id)}>
                  <td className="rk-no">{i + 1}</td>
                  <td className="rk-name">
                    <div className="rk-who">
                      <Avatar src={x.thumbnail} name={x.name} size={32} />
                      <b>{x.name}</b>
                      {strengths(x).map((t) => <span key={t} className={`badge${t === '광고 경험 없음' ? ' quiet' : ''}`}>{t}</span>)}
                    </div>
                  </td>
                  {METRICS.map((m) => (
                    <td key={m.key} className={isBest(m, x) ? 'best' : ''}>
                      <span className="rk-val">{m.show(x)}</span>
                      <span className="rk-bar"><i style={{ width: `${fill(m, x)}%` }} /></span>
                    </td>
                  ))}
                  <td className="rk-more"><ChevronDown size={16} /></td>
                </tr>
                {open === x.id && (
                  <tr className="rk-detail">
                    <td />
                    <td colSpan={METRICS.length + 2}>
                      <div className="rk-parts">
                        {x.parts.map((p) => (
                          <div key={p.label}>
                            <span>{p.label}</span>
                            <b>{p.score}점<small>{p.max}점 만점</small></b>
                          </div>
                        ))}
                      </div>
                      <ul className="rk-reasons">{x.reasons.map((r) => <li key={r}>{r}</li>)}</ul>
                    </td>
                  </tr>
                )}
              </Fragment>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
