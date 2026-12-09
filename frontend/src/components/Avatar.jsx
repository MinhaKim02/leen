import { useState } from 'react'

// 유튜브 프로필 사진 주소는 끝의 =s88 로 크기를 고른다. 화면 크기의 두 배로 받아 선명하게 보이게 한다
const sized = (src, size) => src.replace(/=s\d+(-|$)/, `=s${Math.round(size * 2)}$1`)

// 사진이 없을 때 쓰는 배경. 이름마다 늘 같은 색이 나오게 이름으로 고른다
const TONES = [
  ['#2c3e4f', '#bcdcf5'],
  ['#3b3350', '#d8ccf5'],
  ['#4a3340', '#f5c9dc'],
  ['#4a3d2c', '#f5ddb8'],
  ['#2f4536', '#c4ecd0'],
  ['#2b4447', '#bdeff2'],
]
const tone = (name = '') => TONES[[...name].reduce((a, c) => a + c.codePointAt(0), 0) % TONES.length]

// 채널 프로필 사진. 화면에 맞춘 크기 → 받은 주소 그대로 → 이름 첫 글자 순서로 시도한다
// (크기를 바꾼 주소를 못 여는 사진이 있어도 원래 주소로 한 번 더 열어 본다)
export default function Avatar(props) {
  // 사진 주소가 바뀌면 처음부터 다시 시도한다. 이전 사람의 실패 상태가 남지 않게 한다
  return <AvatarImage key={props.src ?? ''} {...props} />
}

function AvatarImage({ src, name, size = 32, color }) {
  const [step, setStep] = useState(0)
  const style = { width: size, height: size, ...(color ? { boxShadow: `0 0 0 2px var(--bg), 0 0 0 4px ${color}` } : {}) }
  const tries = src ? [...new Set([sized(src, size), src])] : []
  if (step >= tries.length) {
    const [bg, fg] = tone(name)
    return (
      <span className="avatar avatar-fallback" style={{ ...style, background: bg, color: fg, fontSize: size * 0.42 }} aria-hidden="true">
        {name?.trim()?.[0]?.toUpperCase() ?? '?'}
      </span>
    )
  }
  return <img className="avatar" style={style} src={tries[step]} alt="" referrerPolicy="no-referrer" onError={() => setStep(step + 1)} />
}
