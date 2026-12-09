import { ArrowRight, Mail } from 'lucide-react'
import Avatar from './Avatar'

// 랜딩 첫 화면 그림: 메일 한 통이 조건표로 바뀌는 모습
export default function HeroScene() {
  return (
    <figure className="figure" style={{ margin: 0 }}>
      <span className="crop" />
      <div className="scene" aria-hidden="true">
        <div className="sheet">
          <div className="sheet-head mail-from">
            <span className="mail-icon"><Mail size={16} /></span>
            <div>
              <b>브랜드 A 마케팅팀</b>
              <span className="small">Re: 세럼 신제품 협업 제안</span>
            </div>
          </div>
          <div className="sheet-body scene-mail">
            <p><mark className="m-ok">틱톡 영상 1개와 스토리 2개</mark>를 부탁드려요.</p>
            <p>고정비는 800달러이고, 링크 판매분은 10% 드리는 <mark className="m-unsure">방향으로 내부 확인 중</mark>입니다.</p>
            <p>광고 2차 활용은 <mark className="m-unsure">팀과 상의 후</mark> 다시 말씀드릴게요.</p>
          </div>
        </div>

        <span className="scene-arrow"><ArrowRight size={22} /></span>

        <div className="sheet">
          <div className="sheet-head">
            <Avatar name="@hana.dewlab" size={36} />
            <div className="who"><b>@hana.dewlab</b><span className="small">TikTok 팔로워 18.2만명</span></div>
            <span className="score top" style={{ fontSize: "var(--fs-num)" }}>95<small>점</small></span>
          </div>
          <div className="rows">
            {[['콘텐츠 수량', 'ok', '확정'], ['보수', 'unsure', '불명확'], ['2차 활용 권한', 'unsure', '불명확'], ['정산 방식과 시점', 'missing', '빠짐']].map(([l, c, s], i) => (
              <div key={l}><span><span className="mono">0{i + 1}</span>{l}</span><span className={`st ${c}`}>{s}</span></div>
            ))}
          </div>
        </div>
      </div>
      <figcaption className="caption"><span className="mono">그림 1</span>메일 속 문장에서 조건을 찾아 확정, 불명확, 빠짐으로 나눠요.</figcaption>
    </figure>
  )
}
