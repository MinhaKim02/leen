import { ArrowRight, Play } from 'lucide-react'
import Silhouette from './Silhouette'

// "지금은 이렇게 하는데, 여기서는 이렇게 보여요"를 그림으로 보여 준다.
// 실제 사람 사진 대신 실루엣과 회색 자리표시만 써서 특정 크리에이터처럼 보이지 않게 한다.
export default function WhyVisual() {
  return (
    <div className="wv">
      <figure className="wv-side wv-before">
        <figcaption><b>지금은</b>채널을 하나씩 열고, 메일을 뒤져요</figcaption>
        <div className="wv-window">
          <div className="wv-tabs">
            <span /><span /><span /><span /><span className="more">+12</span>
          </div>
          <div className="wv-thumbs">
            {Array.from({ length: 6 }, (_, i) => (
              <div key={i} className="thumb"><Silhouette size={22} /><Play size={12} /></div>
            ))}
          </div>
        </div>
        <div className="wv-mails">
          <div className="mail"><span className="ln" /><span className="ln short" /><mark>보수는?</mark></div>
          <div className="mail"><span className="ln" /><mark>게시일은?</mark><span className="ln short" /></div>
          <div className="mail"><span className="ln short" /><span className="ln" /><mark>정산일은?</mark></div>
        </div>
      </figure>

      <div className="wv-arrow" aria-hidden="true"><ArrowRight size={22} /></div>

      <figure className="wv-side wv-after">
        <figcaption><b>여기서는</b>한 장에 근거와 빠진 조건이 보여요</figcaption>
        <div className="wv-card">
          <div className="wv-card-head">
            <Silhouette size={40} />
            <div><b>크리에이터 A</b><span>유튜브 구독자 42만명, 미국</span></div>
            <strong>92<small>점</small></strong>
          </div>
          <div className="wv-bars">
            <i style={{ width: '100%' }} /><i style={{ width: '100%' }} /><i style={{ width: '80%' }} /><i style={{ width: '60%' }} />
          </div>
          <div className="wv-chips">
            <span>최근 영상 30개 중 24개 스킨케어</span>
            <span className="ad">K-뷰티 광고 3번</span>
            <span>근거 영상 3개</span>
          </div>
        </div>
        <div className="wv-tally">
          <span className="ok">확정 9</span><span className="unsure">애매 1</span><span className="miss">빠짐 2</span>
        </div>
      </figure>
    </div>
  )
}
