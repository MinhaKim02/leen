import { CONDITIONS } from '../conditions'

// 확인하는 협업 조건 12가지를 번호와 함께 보여 준다
// compact: 랜딩처럼 설명이 많은 곳에서는 이름만 칩으로 보여 준다
export default function ConditionList({ title = '확인하는 조건 12가지', compact = false }) {
  if (compact) {
    return (
      <div className="cond-list compact">
        <p className="cond-title">{title}</p>
        <ul>{CONDITIONS.map((c) => <li key={c.name}>{c.name}</li>)}</ul>
      </div>
    )
  }
  return (
    <div className="cond-list">
      <p className="cond-title">{title}</p>
      <ol>
        {CONDITIONS.map((c, i) => (
          <li key={c.name}><span className="n">{String(i + 1).padStart(2, '0')}</span><b>{c.name}</b><small>{c.hint}</small></li>
        ))}
      </ol>
    </div>
  )
}
