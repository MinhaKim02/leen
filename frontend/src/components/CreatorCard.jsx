import { Link } from 'react-router-dom'
import { ArrowRight, ArrowUpRight, BookmarkPlus, Check } from 'lucide-react'
import Avatar from './Avatar'
import ScoreBars from './ScoreBars'

const fmt = (n) => (n >= 10000 ? `${(n / 10000).toFixed(1).replace('.0', '')}만` : n.toLocaleString())

// 추천 후보 한 명
// 보는 순서: 순위 → 프로필과 총점 → 점수 내역 → 추천 이유 → 근거 영상 → 다음 단계 버튼
export default function CreatorCard({ rank, rec, onChoose, onSave, saved }) {
  const top = rank === 1
  return (
    <article className={`creator ${top ? 'top' : ''}`}>
      <div className="creator-strip">
        <span className="mono">No.{rank}</span>
        <span>{top ? '제일 잘 맞아요' : `${rank}순위`}</span>
      </div>
      <div className="creator-head">
        <Avatar src={rec.thumbnail} name={rec.name} size={44} />
        <div className="who">
          <h3><a href={rec.url} target="_blank" rel="noreferrer">{rec.name}</a></h3>
          <span className="small">
            유튜브 구독자 {fmt(rec.followers)}명{rec.country ? `, ${rec.country}` : ''}
          </span>
        </div>
        <span className={`score ${top ? 'top' : ''}`}>{rec.total}<small>점</small></span>
      </div>
      {rec.links?.length > 0 && (
        <div className="accounts">
          {rec.links.map((l) => (
            <a key={l.platform} href={l.url} target="_blank" rel="noreferrer">
              {l.platform === 'YouTube' ? '유튜브 채널' : l.platform === 'Instagram' ? '인스타그램' : '틱톡'}<ArrowUpRight size={13} />
            </a>
          ))}
        </div>
      )}
      <ScoreBars parts={rec.parts} />
      <ul className="reasons">
        {rec.reasons.map((r) => (
          <li key={r} className={r.includes('없') || r.includes('비쌈') ? 'warn' : ''}>{r}</li>
        ))}
      </ul>
      {rec.evidence?.length > 0 && (
        <div className="evidence">
          <span className="label plain">근거 영상</span>
          {rec.evidence.map((v) => (
            <a key={v.url} className="ev" href={v.url} target="_blank" rel="noreferrer">
              <span className="ev-meta">
                <span className="mono">{v.date}</span>
                <span className="tag">{v.category}</span>
                {v.sponsored && <span className="tag ad">광고</span>}
                {v.brands.slice(0, 2).map((b) => <span key={b} className="tag brand">{b}</span>)}
              </span>
              <span className="ev-title">{v.title}<ArrowUpRight size={14} /></span>
            </a>
          ))}
        </div>
      )}
      <div className="act">
        {onSave && (saved ? (
          <Link to="/shortlist" className="btn-line saved"><Check size={16} /> 담았어요, 후보 목록 보기</Link>
        ) : (
          <button className={top ? 'btn' : 'btn-line'} onClick={() => onSave(rec)}>
            {top ? <><span className="t"><BookmarkPlus size={16} /> 후보에 담기</span><span className="k"><ArrowRight size={16} /></span></> : <><BookmarkPlus size={16} /> 후보에 담기</>}
          </button>
        ))}
        {!onSave && (
          <button className="btn-line" onClick={() => onChoose(rec)}>
            이 사람으로 조건 정리하기 <ArrowRight size={16} />
          </button>
        )}
      </div>
    </article>
  )
}
