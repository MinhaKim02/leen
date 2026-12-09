import { NavLink } from 'react-router-dom'

// 각 메뉴 맨 위: 지금 어느 메뉴인지와 그 안의 화면들. 위쪽 메뉴와 같은 이름을 써서 길을 잃지 않게 한다
const SECTIONS = {
  find: ['크리에이터 찾기', [['1  추천받기', '/recommend'], ['2  후보 고르기', '/shortlist']]],
}

export default function Section({ name, login = true }) {
  const [title, tabs] = SECTIONS[name]
  const shown = login ? tabs : tabs.filter(([, to]) => to !== '/shortlist')
  return (
    <div className="section-nav">
      <p className="section-name">{title}</p>
      {shown.length > 1 && (
        <nav className="section-tabs" aria-label={title}>
          {shown.map(([label, to]) => <NavLink key={to} to={to} >{label}</NavLink>)}
        </nav>
      )}
    </div>
  )
}
