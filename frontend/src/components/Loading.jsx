import { useEffect, useState } from 'react'

// 기다리는 동안 지금 무엇을 하는지 단계별로 보여 준다.
// 무료 서버는 한동안 안 쓰면 잠들어서 첫 요청이 1분쯤 걸릴 수 있다. 4초가 넘으면 그 사실을 알려 준다.
export default function Loading({ steps, slowAfter = 4000 }) {
  const [elapsed, setElapsed] = useState(0)
  useEffect(() => {
    const start = Date.now()
    const id = setInterval(() => setElapsed(Date.now() - start), 200)
    return () => clearInterval(id)
  }, [])
  const current = Math.min(Math.floor(elapsed / 900), steps.length - 1)
  const slow = elapsed > slowAfter
  return (
    <div className="loading" role="status" aria-live="polite">
      <div className="loading-bar"><i /></div>
      <ol>
        {steps.map((s, i) => (
          <li key={s} className={i < current ? 'done' : i === current ? 'on' : ''}>
            <span className="mono">{String(i + 1).padStart(2, '0')}</span>{s}
          </li>
        ))}
      </ol>
      <p className="small">
        <span className="mono">{(elapsed / 1000).toFixed(0)}초</span>
        {slow ? ' 서버를 깨우는 중이에요. 한동안 안 쓰면 잠들어서 처음 한 번은 1분 정도 걸릴 수 있어요.' : ' 잠시만 기다려 주세요.'}
      </p>
    </div>
  )
}
