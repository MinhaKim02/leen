import { useEffect } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight } from 'lucide-react'
import useReveal from '../hooks/useReveal'
import HeroScene from '../components/HeroScene'
import WhyVisual from '../components/WhyVisual'
import CreatorPreview from '../components/CreatorPreview'
import CountUp from '../components/CountUp'
import CheckFlow from '../components/CheckFlow'
import ConditionList from '../components/ConditionList'

// 랜딩 구성
//   1. 첫 화면: 제목, 설명 한 줄, 버튼 하나
//   2-1. 왜 필요한가: 시장 숫자(출처 표기), 어려운 점 두 가지, LEEN이 푸는 방식
//   3. 그림 1: 메일이 조건표로 바뀌는 장면
//   4. 기능 01 추천, 기능 02 조건 확인
//   5. 마지막 버튼

export default function Landing() {
  useReveal()
  // 랜딩에서만 띠마다 멈추는 스크롤을 켠다
  useEffect(() => {
    document.documentElement.classList.add('snap')
    return () => document.documentElement.classList.remove('snap')
  }, [])
  return (
    <main>
      <section className="band band-hero"><div className="frame">
      <div className="hero hero-center hero-intro">
        {/* 첫 화면: 제목, 설명 한 줄, 버튼 하나만. 나머지는 스크롤하면 나온다 */}
        <h1>우리 브랜드에 딱 맞는<br /><em>해외 크리에이터</em></h1>
        <p className="sub">K-뷰티 해외 마케팅,<br />크리에이터 찾기부터 조건 확인까지 한 번에</p>
        <div className="row">
          <Link to="/recommend" className="btn"><span className="t">무료로 써 보기</span><span className="k"><ArrowRight size={20} /></span></Link>
        </div>
      </div>
      </div></section>

      {/* 왜 필요한가: 큰 숫자 세 개와 한 줄 설명. 출처는 섹션 맨 아래에 모아 둔다 */}
      <section className="band band-why"><div className="frame">
      <div className="why reveal">
        <div className="why-head">
          <span className="label plain">왜 필요할까요</span>
          <h2>해외 고객은<br />크리에이터를 보고 사요</h2>
        </div>
        <div className="why-stats">
          <div><b><CountUp to={114} /><span>억 달러</span></b><p>2025년 K-뷰티 수출, 역대 최대<sup>1</sup></p></div>
          <div><b><span className="pre">3명 중</span><CountUp to={2} duration={600} /><span>명</span></b><p>인플루언서 추천으로 뷰티 제품을 산 미국 쇼핑객<sup>2</sup></p></div>
          <div><b><CountUp to={90} /><span>%</span></b><p>Z세대는 더 많아요<sup>2</sup></p></div>
        </div>
        <div className="why-pain">
          <p className="q">그런데 막상 해 보면</p>
          <WhyVisual />
        </div>
        <ol className="why-src">
          <li><a href="https://www.korea.net/NewsFocus/Business/view?articleId=285631" target="_blank" rel="noreferrer">식품의약품안전처, 2025년 화장품 수출 실적 (2026년 1월 발표)</a></li>
          <li><a href="https://tinuiti.com/research-insights/research/2025-beauty-marketing-study/" target="_blank" rel="noreferrer">Tinuiti, 2025 Beauty Marketing Study (미국 뷰티 쇼핑객 1,003명)</a></li>
        </ol>
      </div>
      </div></section>

      <section className="band"><div className="frame">
        <div className="figure-wrap reveal"><HeroScene /></div>
      </div></section>

      <section className="band"><div className="frame">
      <div className="spec reveal">
        <div className="spec-no">01</div>
        <div className="spec-text">
          <span className="label plain">크리에이터 추천</span>
          <h2>팀장님이 "왜 이 사람이야?"<br />하고 물으면</h2>
          <p className="lines">
            <span>점수표와 근거 영상을 보여 주면 돼요.</span>
            <span>최근 영상 30개를 보고 주로 뭘 찍는지, 광고는 해 봤는지 알려 드려요.</span>
          </p>
          <div className="inputs">
            <div><span className="mono">입력 1</span>제품 분야</div>
            <div><span className="mono">입력 2</span>목표 국가</div>
            <div><span className="mono">입력 3</span>게시물 1건 예산</div>
            <div><span className="mono">입력 4</span>목적</div>
          </div>
          <Link to="/recommend" className="link" style={{ justifySelf: 'start' }}>추천받아 보기 <ArrowRight size={16} /></Link>
        </div>
        <div className="spec-visual">
          <CreatorPreview />
          <p className="caption">스킨케어, 미국, 150만 원으로 실제로 찾아본 결과예요</p>
        </div>
      </div>
      </div></section>

      <section className="band band-light"><div className="frame">
      <div className="spec reveal">
        <div className="spec-no">02</div>
        <div className="spec-text">
          <span className="label plain">협업 조건 확인</span>
          <h2>보수는 정했는데,<br />정산일은 정하셨어요?</h2>
          <p className="lines">
            <span>크리에이터에게 받은 답장을 붙여넣으면</span>
            <span>정해진 조건과 빠진 조건을 표로 나눠 드려요.</span>
            <span>빠진 건 다시 물어볼 영어 답장도 써 드려요.</span>
          </p>
          <ConditionList compact />
          <Link to="/work" className="link" style={{ justifySelf: 'start' }}>답장 붙여넣어 보기 <ArrowRight size={16} /></Link>
        </div>
        <div className="spec-visual">
          <CheckFlow />
          <p className="caption">협업 조건을 메일로 주고받을 때마다 반복해서 쓸 수 있어요</p>
        </div>
      </div>
      </div></section>

      <section className="band band-cta"><div className="frame">
        <div className="closing reveal">
          <span className="label plain" style={{ color: '#0b2a2c' }}>시작하기</span>
          <h2>다음 캠페인 후보,<br />여기서 찾아보세요</h2>
          <p className="lines">
            <span>가입 없이 바로 써 볼 수 있어요.</span>
            <span>조건 네 개만 고르면 돼요.</span>
          </p>
          <Link to="/recommend" className="btn"><span className="t">크리에이터 추천받기</span><span className="k"><ArrowRight size={20} /></span></Link>
        </div>
      </div></section>
    </main>
  )
}
