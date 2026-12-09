import { useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowUpRight, BookmarkPlus, Check, ChevronDown, ClipboardCheck } from 'lucide-react'
import Avatar from './Avatar'
import ScoreBars from './ScoreBars'

const fmt = (n) => (n >= 10000 ? `${(n / 10000).toFixed(1).replace('.0', '')}만` : n.toLocaleString())
const won = (k) => (k >= 10 ? `${Math.round(k / 10).toLocaleString()}만 원` : `${k}천 원`)

// 4순위부터는 한 줄로 보여 준다. 많이 받아도 한눈에 훑고, 궁금한 사람만 눌러서 점수와 근거 영상을 연다
export default function CreatorRow({ rank, rec, onChoose, onSave, saved }) {
  const [open, setOpen] = useState(false)
  return (
    <li className={`crow${open ? ' open' : ''}`}>
      <div className="crow-line">
        <span className="crow-rank mono">{rank}</span>
        <Avatar src={rec.thumbnail} name={rec.name} size={36} />
        <button className="crow-who" onClick={() => setOpen(!open)} aria-expanded={open}>
          <b>{rec.name}</b>
          <span className="small">구독자 {fmt(rec.followers)}명{rec.country ? `, ${rec.country}` : ''}</span>
        </button>
        <span className="crow-price small">영상 1개 약 {won(rec.price)}</span>
        <span className="crow-score"><b>{rec.total}</b>점</span>
        <span className="crow-act">
          {onSave ? (saved
            ? <Link to="/shortlist" className="btn-line btn-sm saved" aria-label="담았어요"><Check size={16} /><span className="crow-label">담았어요</span></Link>
            : <button className="btn-line btn-sm" onClick={() => onSave(rec)} aria-label="후보에 담기"><BookmarkPlus size={16} /><span className="crow-label">담기</span></button>)
            : <button className="btn-line btn-sm" onClick={() => onChoose(rec)} aria-label="이 사람으로 조건 정리하기"><ClipboardCheck size={16} /><span className="crow-label">조건 정리</span></button>}
          <button className="crow-toggle" onClick={() => setOpen(!open)} aria-label={open ? '접기' : '점수와 근거 보기'}><ChevronDown size={18} /></button>
        </span>
      </div>
      {open && (
        <div className="crow-more">
          <ScoreBars parts={rec.parts} />
          <ul className="reasons">
            {rec.reasons.map((r) => <li key={r} className={r.includes('없') || r.includes('비쌈') ? 'warn' : ''}>{r}</li>)}
          </ul>
          <div className="evidence">
            <span className="label plain">근거 영상</span>
            {rec.evidence.map((v) => (
              <a key={v.url} className="ev" href={v.url} target="_blank" rel="noreferrer">
                <span className="ev-meta">
                  <span className="mono">{v.date}</span>
                  <span className="tag">{v.category}</span>
                  {v.sponsored && <span className="tag ad">광고</span>}
                </span>
                <span className="ev-title">{v.title}<ArrowUpRight size={14} /></span>
              </a>
            ))}
          </div>
        </div>
      )}
    </li>
  )
}
