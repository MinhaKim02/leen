import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowUp, Check, ChevronLeft, Clapperboard, Loader2, Package, Send, Tag, X } from 'lucide-react'
import { addMessage, confirmItem, getThread, markTask, saveOffer } from '../api'
import Avatar from '../components/Avatar'
import LogoMark from '../components/LogoMark'
import { useAuth } from '../auth'

// 3단계 연락과 조건 확인, 4단계 확정을 비서와 나누는 대화로 보여 준다.
// LEEN이 메일을 써 두면 사용자는 확인하고 Gmail로 보내고, 받은 답장을 아래 칸에 붙여넣으면 LEEN이 읽고 정리해 준다.
// 메일은 LEEN이 보내지 않는다.
export const gmail = (subject, body) =>
  `https://mail.google.com/mail/?view=cm&fs=1&su=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`
// 크리에이터에게 보내는 말. 한국어는 담당자가 내용을 확인하는 번역
export const LANG = { en: '영어', ja: '일본어' }
// 조건 상태. 확정(동의함)과 불가는 정해진 것이라 다시 묻지 않는다
export const decided = (c) => c.status === '확정' || c.status === '불가'
const STATE = { 확정: '동의함', 불가: '불가', 제안됨: '제안됨', 불명확: '다시 확인', 빠짐: '미언급' }
// 제안 가격 표시. 일본어 메일은 엔, 나머지는 달러
export const money = (n, cur) => (cur === 'JPY' ? `${n.toLocaleString()}엔` : `$${n.toLocaleString()}`)
const won = (k) => (k >= 10 ? `${Math.round(k / 10).toLocaleString()}만 원` : `${k}천 원`)
export const day = (iso) => new Date(iso).toLocaleDateString('ko-KR', { month: 'long', day: 'numeric' })

function stage(t) {
  if (t.item.status === 'CONFIRMED') return 'done'
  if (t.messages.length === 0) return 'first'
  if (t.messages[t.messages.length - 1].direction === 'OUT') return 'waiting'
  return t.conditions.every(decided) ? 'ready' : 'review'
}

export default function Talk({ id, onChange }) {
  const [t, setT] = useState(null)
  const [error, setError] = useState('')
  const end = useRef(null)

  useEffect(() => {
    getThread(id).then((next) => { setT(next); setTimeout(() => end.current?.scrollIntoView({ block: 'end' }), 0) })
      .catch((e) => setError(e.message))
  }, [id])

  if (!t) return <section className="ws-pane ws-blank">{error ? <p className="error">{error}</p> : <p className="small"><Loader2 size={16} className="spin" /> 불러오는 중</p>}</section>

  const s = stage(t)
  const save = (p) => p.then((next) => {
    setT(next); setError(''); onChange?.()
    setTimeout(() => end.current?.scrollIntoView({ behavior: 'smooth', block: 'end' }), 50)
  }).catch((e) => setError(e.message))
  const lastIn = [...t.messages].reverse().find((m) => m.direction === 'IN')

  return (
    <section className="ws-pane">
      <PaneHead name={t.item.name} thumbnail={t.item.thumbnail} sub={t.campaign} conditions={t.messages.length ? t.conditions : null} />
      <div className="ws-log">
        <ol className="chat-log">
          {t.offer?.saved && t.messages.length > 0 && <Mine><OfferSummary o={t.offer} sent /></Mine>}
          {t.messages.map((m) => m.direction === 'OUT'
            ? <Sent key={m.id} m={m} />
            : <Fragment2 key={m.id}>
              <Received m={m} name={t.item.name} thumbnail={t.item.thumbnail} />
              {m.id === lastIn.id ? <Briefing conditions={t.conditions} /> : <Bot>{m.confirmed}가지가 정해졌어요.</Bot>}
            </Fragment2>)}
          <Now key={`${s}${t.messages.length}${JSON.stringify(t.offer)}`} t={t} s={s} save={save} />
        </ol>
        <div ref={end} />
      </div>
      {error && <p className="error ws-pad">{error}</p>}
      {s !== 'done' && <Composer onSend={(text) => save(addMessage(t.item.id, 'IN', null, text))} />}
    </section>
  )
}

// 대화 위쪽: 누구와의 대화인지, 조건이 몇 가지 정해졌는지 (눌러야 12가지가 보인다)
export function PaneHead({ name, thumbnail, sub, conditions, icon }) {
  return (
    <header className="ws-head">
      <Link to="/work" className="ws-back" aria-label="목록으로"><ChevronLeft size={20} /></Link>
      {icon ?? <Avatar src={thumbnail} name={name} size={40} />}
      <div className="ws-who">
        <h2>{name}</h2>
        {sub && <p>{sub}</p>}
      </div>
      {conditions && <CondChip conditions={conditions} />}
    </header>
  )
}

// 조건 9/12: 누르면 12가지 체크리스트가 열린다. 정해진 건 흐리게, 남은 건 밝게
function CondChip({ conditions }) {
  const [open, setOpen] = useState(false)
  const box = useRef(null)
  useEffect(() => {
    if (!open) return
    const close = (e) => { if (!box.current?.contains(e.target)) setOpen(false) }
    const esc = (e) => { if (e.key === 'Escape') setOpen(false) }
    document.addEventListener('mousedown', close)
    document.addEventListener('keydown', esc)
    return () => { document.removeEventListener('mousedown', close); document.removeEventListener('keydown', esc) }
  }, [open])
  const ok = conditions.filter(decided).length
  return (
    <div className="cond-chip" ref={box}>
      <button className={`cond-btn${open ? ' on' : ''}`} onClick={() => setOpen(!open)} aria-expanded={open}>
        조건 <b>{ok}/12</b>
      </button>
      {open && (
        <div className="cond-pop" role="dialog" aria-label="조건 12가지">
          <ul>
            {conditions.map((c) => (
              <li key={c.field} className={decided(c) ? 'ok' : ''}>
                <i>{c.status === '확정' ? <Check size={11} strokeWidth={3} /> : c.status === '불가' ? <X size={11} strokeWidth={3} /> : null}</i>
                <span className="cond-name">{c.field}</span>
                <em className={`cond-st s-${c.status}`}>{STATE[c.status] ?? c.status}</em>
                {c.quote && <q>{c.quote}</q>}
              </li>
            ))}
          </ul>
          <p>{ok === 12 ? '12가지가 모두 정해졌어요' : `체크 안 된 ${12 - ok}가지가 남았어요`}</p>
        </div>
      )}
    </div>
  )
}

const Fragment2 = ({ children }) => <>{children}</>

export function Bot({ children }) {
  return (
    <li className="msg-bot">
      <span className="bot-face"><LogoMark size={16} /></span>
      <div className="bot-body">{children}</div>
    </li>
  )
}

// 내 프로필: 구글로 로그인했으면 그 사진, 없으면 이름(또는 이메일) 첫 글자
function MyAvatar({ size = 32 }) {
  const u = useAuth().session?.user
  const meta = u?.user_metadata ?? {}
  return <Avatar src={meta.avatar_url || meta.picture} name={meta.full_name || meta.name || u?.email || '나'} size={size} />
}

// 내 자리: 오른쪽, 내 프로필과 함께. 보낸 메일과 보낼 메일 초안이 여기 놓인다
function Mine({ children, wide }) {
  return (
    <li className={`msg-me${wide ? ' wide' : ''}`}>
      <div className="me-body">{children}</div>
      <MyAvatar />
    </li>
  )
}

// 내가 보낸 메일: 오른쪽 말풍선. 길면 접어 둔다
function Sent({ m }) {
  const [open, setOpen] = useState(false)
  return (
    <Mine>
      <div className="bubble-me">
        <span className="bubble-meta">보낸 메일, {day(m.sentAt)}</span>
        {m.subject && <b>{m.subject}</b>}
        <p className={open ? '' : 'clamp'}>{m.body}</p>
        <button className="text-btn" onClick={() => setOpen(!open)}>{open ? '접기' : '전체 보기'}</button>
      </div>
    </Mine>
  )
}

// 크리에이터가 보낸 답장: 크리에이터 사진과 함께 왼쪽
export function Received({ m, name, thumbnail }) {
  const [open, setOpen] = useState(false)
  return (
    <li className="msg-them">
      <Avatar src={thumbnail} name={name} size={32} />
      <div className="bubble-them">
        <span className="bubble-meta">{name}{m.sentAt && `, ${day(m.sentAt)}`}</span>
        <p className={open ? '' : 'clamp'}>{m.body}</p>
        {m.body.length > 240 && <button className="text-btn" onClick={() => setOpen(!open)}>{open ? '접기' : '전체 보기'}</button>}
      </div>
    </li>
  )
}

// 답장을 읽고 한 문장으로 알려 준다. 12가지 전체는 위쪽 "조건 n/12"에서 본다
export function Briefing({ conditions }) {
  const ok = conditions.filter(decided).length
  const no = conditions.filter((c) => c.status === '불가').map((c) => c.field)
  const left = conditions.filter((c) => !decided(c)).map((c) => c.field)
  return (
    <Bot>
      <p>
        {left.length === 0 ? '12가지가 모두 정해졌어요.' : `${ok}가지가 정해졌어요.`}
        {no.length > 0 && <> 그중 <b>{no.join(', ')}</b>은(는) 하지 않기로 했어요.</>}
        {left.length > 0 && <> <b>{left.join(', ')}</b>{left.length > 4 ? '는' : '만'} 다시 물어보면 돼요.</>}
      </p>
    </Bot>
  )
}

// 지금 차례에 LEEN이 하는 말과 승인 카드
function Now({ t, s, save }) {
  const [mode, setMode] = useState('main')
  if (s === 'done') return <Done a={t.agreement} />
  // 첫 메일 전에 제안부터 정한다: 제품, 홍보 영상, 가격. 정하면 첫 메일에 그대로 들어간다
  if (s === 'first' && (!t.offer?.saved || mode === 'offer')) return (
    <>
      <Bot><p>먼저 보낼 제안을 정해 주세요. 제품과 홍보 영상 링크, 제안 가격을 적으면 첫 메일에 그대로 넣어 드려요.</p></Bot>
      <Mine wide><OfferCard t={t} save={save} onCancel={t.offer?.saved ? () => setMode('main') : null} /></Mine>
    </>
  )
  if (mode === 'confirm') return <Bot><p>합의한 내용을 적어 주세요.</p><ConfirmCard t={t} onCancel={() => setMode('main')} save={save} /></Bot>
  if (s === 'waiting') return mode === 'nudge'
    ? <><Bot><p>일주일쯤 지나도 답이 없으면 이 메일을 한 번만 보내 보세요.</p></Bot><Mine wide><MailCard t={t} draft={t.nudge} save={save} /></Mine></>
    : t.nudge && <div className="bot-actions solo"><button className="text-btn" onClick={() => setMode('nudge')}>답장이 없나요?</button></div>
  if (s === 'ready') return (
    <Bot>
      <p>이대로 확정할까요?</p>
      <div className="bot-actions"><button className="btn btn-sm" onClick={() => setMode('confirm')}><span className="t"><Check size={16} /> 확정하기</span></button></div>
    </Bot>
  )
  return (
    <>
      {s === 'first' && (
        <Mine>
          <OfferSummary o={t.offer} />
          <div className="bot-actions end"><button className="text-btn" onClick={() => setMode('offer')}>제안 고치기</button></div>
        </Mine>
      )}
      <Bot>
        <p>{s === 'first'
          ? <>제안을 넣어 첫 메일을 써 뒀어요. 표시된 칸만 채워 주세요.</>
          : <>다시 물어볼 메일을 써 뒀어요.</>}</p>
      </Bot>
      <Mine wide>
        <MailCard t={t} draft={t.draft} save={save} />
        {s === 'review' && <div className="bot-actions end"><button className="text-btn" onClick={() => setMode('confirm')}>더 묻지 않고 확정하기</button></div>}
      </Mine>
    </>
  )
}

// 보낼 제안 요약: 내 자리(오른쪽)에 놓인다. 첫 메일을 보낸 뒤에는 대화 맨 위에 남는다
function OfferSummary({ o, sent }) {
  return (
    <div className="bubble-me offer-sum">
      <span className="bubble-meta">{sent ? '보낸 제안' : '보낼 제안'}</span>
      <ul>
        <li><Package size={15} /><span>제품</span>{o.productUrl ? <a href={o.productUrl} target="_blank" rel="noreferrer">{o.productName || '제품 페이지'}</a> : <b>{o.productName || '링크 없음'}</b>}</li>
        <li><Clapperboard size={15} /><span>홍보 영상</span>{o.videoUrl ? <a href={o.videoUrl} target="_blank" rel="noreferrer">영상 보기</a> : <b>없음</b>}</li>
        <li><Tag size={15} /><span>제안 가격</span><b>영상 1개 {money(o.amount, o.currency)}</b></li>
      </ul>
    </div>
  )
}

// 제안 카드: 제품 정보는 같은 캠페인에서 한 번 적으면 다음 후보에게 미리 채워진다. 가격은 추정 단가로 미리 넣어 둔다
function OfferCard({ t, save, onCancel }) {
  const o = t.offer
  const [form, setForm] = useState({ productName: o.productName ?? '', productUrl: o.productUrl ?? '', videoUrl: o.videoUrl ?? '', amount: o.amount ?? o.suggested })
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    await save(saveOffer(t.item.id, { ...form, amount: Number(form.amount), currency: o.currency }))
    setBusy(false)
  }
  const unit = o.currency === 'JPY' ? '엔' : '달러'
  return (
    <form className="card-form" onSubmit={submit}>
      <div className="cf-grid">
        <label className="tf"><span>제품 이름</span><input value={form.productName} onChange={set('productName')} placeholder="데일리 선젤" /></label>
        <label className="tf"><span>제품 링크</span><input type="url" value={form.productUrl} onChange={set('productUrl')} placeholder="https://" /></label>
        <label className="tf"><span>홍보 영상 링크 (선택)</span><input type="url" value={form.videoUrl} onChange={set('videoUrl')} placeholder="https://youtu.be/" /></label>
        <label className="tf"><span>제안 가격, 영상 1개 ({unit})</span><input type="number" min="1" step="1" value={form.amount} onChange={set('amount')} required /></label>
      </div>
      <p className="small offer-hint">가격은 이 채널의 추정 단가 약 {won(t.item.price)}을 {unit}로 바꿔서 {money(o.suggested, o.currency)}로 넣어 뒀어요. 제품 정보는 같은 캠페인의 다른 후보에게도 그대로 채워져요.</p>
      <div className="card-mail-foot">
        <button className="btn btn-sm" disabled={busy}><span className="t">{busy ? <Loader2 size={16} className="spin" /> : <Check size={16} />} 이 제안으로 메일 쓰기</span></button>
        {onCancel && <button type="button" className="text-btn" onClick={onCancel}>취소</button>}
      </div>
    </form>
  )
}

// [이름]처럼 대괄호 칸은 채워야 할 곳이라 눈에 띄게 표시한다
export const Fill = ({ text }) => text.split(/(\[[^\]\n]+\])/).map((x, i) => i % 2 ? <mark key={i} className="fill">{x}</mark> : x)

// 승인 카드: 메일 미리 보기, 고치기, Gmail로 열기, 보냈어요
function MailCard({ t, draft, save }) {
  const [subject, setSubject] = useState(draft.subject)
  const [body, setBody] = useState(draft.text)
  const [edit, setEdit] = useState(false)
  const [ko, setKo] = useState(false)
  const [opened, setOpened] = useState(false)
  const [busy, setBusy] = useState(false)
  async function sent() {
    setBusy(true)
    await save(addMessage(t.item.id, 'OUT', subject, body))
    setBusy(false)
  }
  return (
    <div className="card-mail">
      {edit ? <>
        <input className="mail-subject-input" value={subject} onChange={(e) => setSubject(e.target.value)} aria-label="제목" />
        <textarea className="mail-edit" rows={12} value={body} onChange={(e) => setBody(e.target.value)} aria-label="본문" />
      </> : <>
        <p className="mail-subject"><Fill text={subject} /></p>
        <p className="mail-body"><Fill text={ko ? draft.ko : body} /></p>
      </>}
      <div className="card-mail-foot">
        {opened ? <>
          <span className="ask">보냈나요?</span>
          <button className="btn btn-sm" onClick={sent} disabled={busy}><span className="t">{busy ? <Loader2 size={16} className="spin" /> : <Check size={16} />} 보냈어요</span></button>
          <button className="text-btn" onClick={() => setOpened(false)}>아직이요</button>
        </> : <>
          <a className="btn btn-sm" href={gmail(subject, body)} target="_blank" rel="noreferrer" onClick={() => setOpened(true)}><span className="t"><Send size={16} /> Gmail로 열기</span></a>
          <button className="text-btn" onClick={() => { setEdit(!edit); setKo(false) }}>{edit ? '완료' : '고치기'}</button>
          {!edit && <button className="text-btn" onClick={() => setKo(!ko)}>{ko ? `${LANG[draft.lang] ?? '원문'}로 보기` : '한국어로 보기'}</button>}
        </>}
      </div>
    </div>
  )
}

function ConfirmCard({ t, onCancel, save }) {
  const quote = (f) => t.conditions.find((c) => c.field === f && c.status === '확정')?.quote ?? ''
  const fee = quote('보수').match(/\$\s?[\d,]+|[\d,]+\s?(달러|만 ?원)/)?.[0] ?? ''
  const [form, setForm] = useState({ fee, deliverables: '', postDate: '', paymentDate: '', usageRights: '' })
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  async function submit(e) {
    e.preventDefault()
    setBusy(true)
    await save(confirmItem(t.item.id, { ...form, postDate: form.postDate || null, paymentDate: form.paymentDate || null }))
    setBusy(false)
  }
  return (
    <form className="card-form" onSubmit={submit}>
      <div className="cf-grid">
        <label className="tf"><span>보수</span><input value={form.fee} onChange={set('fee')} placeholder="$800" required /></label>
        <label className="tf"><span>콘텐츠</span><input value={form.deliverables} onChange={set('deliverables')} placeholder="유튜브 영상 1개" required /></label>
        <label className="tf"><span>게시일</span><input type="date" value={form.postDate} onChange={set('postDate')} /></label>
        <label className="tf"><span>정산일</span><input type="date" value={form.paymentDate} onChange={set('paymentDate')} /></label>
        <label className="tf wide"><span>광고 재사용 (선택)</span><input value={form.usageRights} onChange={set('usageRights')} placeholder="3개월, 유료 광고에 사용" /></label>
      </div>
      <div className="card-mail-foot">
        <button className="btn btn-sm" disabled={busy}><span className="t">{busy ? <Loader2 size={16} className="spin" /> : <Check size={16} />} 이 조건으로 확정</span></button>
        <button type="button" className="text-btn" onClick={onCancel}>취소</button>
      </div>
    </form>
  )
}

function Done({ a }) {
  const [tasks, setTasks] = useState(() => [...a.tasks].sort((x, y) => (x.due ?? '9999').localeCompare(y.due ?? '9999')))
  async function toggle(task) {
    setTasks((xs) => xs.map((x) => (x.id === task.id ? { ...x, done: !x.done } : x)))
    await markTask(task.id, !task.done).catch(() => {})
  }
  const terms = [a.fee, a.deliverables, a.postDate && `${day(a.postDate)} 게시`, a.paymentDate && `${day(a.paymentDate)} 정산`, a.usageRights && `광고 재사용 ${a.usageRights}`].filter(Boolean).join(', ')
  return (
    <Bot>
      <p>{day(a.confirmedAt)}에 확정했어요.</p>
      <p className="terms">{terms}</p>
      <p className="brief-title">할 일</p>
      <ul className="tasks">
        {tasks.map((x) => (
          <li key={x.id} className={x.done ? 'done' : ''}>
            <label><input type="checkbox" checked={x.done} onChange={() => toggle(x)} /><span>{x.title}</span></label>
            {x.due && <span className="small">{day(x.due)}</span>}
          </li>
        ))}
      </ul>
    </Bot>
  )
}

// 아래 입력칸: 받은 답장 붙여넣기. Ctrl(⌘)+Enter로도 넣는다
export function Composer({ onSend, value, onValue, busy: outerBusy }) {
  const [own, setOwn] = useState('')
  const text = value ?? own
  const setText = onValue ?? setOwn
  const [busy, setBusy] = useState(false)
  async function submit(e) {
    e.preventDefault()
    if (!text.trim() || busy || outerBusy) return
    setBusy(true)
    await onSend(text)
    setText('')
    setBusy(false)
  }
  const wait = busy || outerBusy
  return (
    <form className="composer ws-composer" onSubmit={submit}>
      <textarea rows={2} value={text} onChange={(e) => setText(e.target.value)} placeholder="받은 답장 붙여넣기" aria-label="받은 답장"
        onKeyDown={(e) => { if (e.key === 'Enter' && (e.metaKey || e.ctrlKey)) submit(e) }} />
      <button className="composer-send" disabled={wait || !text.trim()} aria-label="답장 넣기">{wait ? <Loader2 size={20} className="spin" /> : <ArrowUp size={20} />}</button>
    </form>
  )
}
