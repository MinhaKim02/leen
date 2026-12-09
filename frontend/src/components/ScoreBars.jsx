// 점수 항목별 막대와 합계. 만점의 절반이 안 되는 항목은 노란색으로 표시한다.
export default function ScoreBars({ parts }) {
  const total = parts.reduce((a, p) => a + p.score, 0)
  return (
    <div className="bars">
      {parts.map((p) => (
        <div key={p.label} className={`bar-row ${p.score < p.max / 2 ? 'low' : ''}`}>
          <span>{p.label}</span>
          <span className="bar"><i style={{ width: `${(p.score / p.max) * 100}%` }} /></span>
          <b>{p.score}</b>
        </div>
      ))}
      <div className="bar-total"><span>합계</span><span /><b>{total}</b></div>
    </div>
  )
}
