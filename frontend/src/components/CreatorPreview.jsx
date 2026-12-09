import { Play, Clapperboard, MapPin, Megaphone } from 'lucide-react'
import Silhouette from './Silhouette'
import CountUp from './CountUp'

// 추천 결과 한 장을 그림처럼 보여 주는 카드. 숫자 표 대신 아이콘 세 줄과 근거 영상 썸네일로 읽히게 한다.
// 내용은 스킨케어, 미국, 150만 원으로 찾았을 때 나온 실제 1순위 채널 기준
export default function CreatorPreview() {
  return (
    <div className="cp">
      <div className="cp-head">
        <div className="cp-face"><Silhouette size={64} /><span className="cp-yt"><Play size={12} fill="currentColor" /></span></div>
        <div className="cp-who"><b>뷰티 크리에이터</b><span>유튜브 구독자 270만명, 미국</span></div>
        <div className="cp-score"><b><CountUp to={95} /></b><span>점</span></div>
      </div>
      <ul className="cp-why">
        <li style={{ '--i': 0 }}><Clapperboard size={20} /><span>최근 영상 30개 중 <b>27개</b>가 스킨케어</span></li>
        <li style={{ '--i': 1 }}><MapPin size={20} /><span><b>미국</b>에서 활동하는 채널</span></li>
        <li style={{ '--i': 2 }}><Megaphone size={20} /><span>K-뷰티 브랜드 광고 <b>1번</b></span></li>
      </ul>
      <div className="cp-ev">
        {[0, 1, 2].map(i => (
          <div key={i} className="cp-thumb" style={{ '--i': i + 3 }}><Play size={16} fill="currentColor" />{i === 0 && <span className="cp-ad">광고</span>}</div>
        ))}
      </div>
    </div>
  )
}
