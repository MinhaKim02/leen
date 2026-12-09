import { useEffect, useRef, useState } from 'react'

// 화면에 들어오면 0에서 목표 숫자까지 세어 올라간다.
// 움직임 줄이기 설정이 켜져 있으면 처음부터 목표 숫자를 보여 준다.
const reduce = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

export default function CountUp({ to, duration = 1100 }) {
  const ref = useRef(null)
  const [n, setN] = useState(() => (reduce() ? to : 0))
  useEffect(() => {
    if (reduce()) return
    let raf
    const io = new IntersectionObserver(([e]) => {
      if (!e.isIntersecting) return
      io.disconnect()
      const start = performance.now()
      const tick = (now) => {
        const t = Math.min(1, (now - start) / duration)
        setN(Math.round(to * (1 - Math.pow(1 - t, 3))))
        if (t < 1) raf = requestAnimationFrame(tick)
      }
      raf = requestAnimationFrame(tick)
    }, { threshold: 0.6 })
    io.observe(ref.current)
    return () => { io.disconnect(); cancelAnimationFrame(raf) }
  }, [to, duration])
  return <span ref={ref} className="count">{n}</span>
}
