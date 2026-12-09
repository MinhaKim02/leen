// LEEN 로고 마크: 렌즈(찾기) 안에 체크(조건 확인). 서비스의 두 기능을 한 모양에 담았다.
export default function LogoMark({ size = 22 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true" className="logomark">
      <circle cx="10.5" cy="10.5" r="7.5" fill="none" stroke="currentColor" strokeWidth="2.6" />
      <path d="M16.2 16.2 21.5 21.5" stroke="currentColor" strokeWidth="2.6" strokeLinecap="square" />
      <path d="M7 10.8 9.6 13.3 14.2 8.4" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="square" strokeLinejoin="miter" />
    </svg>
  )
}
