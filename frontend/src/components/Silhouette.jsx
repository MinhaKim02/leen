// 실제 사람 사진 대신 쓰는 실루엣 프로필. 특정 크리에이터처럼 보이지 않게 한다.
export default function Silhouette({ size = 40 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 40 40" aria-hidden="true" className="silhouette">
      <rect width="40" height="40" rx="2" />
      <circle cx="20" cy="15" r="7" />
      <path d="M6 40c1.5-8.5 7.2-13 14-13s12.5 4.5 14 13z" />
    </svg>
  )
}
