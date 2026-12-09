import { ArrowDown, Mail, ListChecks, Send } from 'lucide-react'

// 조건 확인이 하는 일을 세 칸으로 보여 준다.
// 1 크리에이터가 보낸 답장  →  2 조건표(정해짐, 애매함, 빠짐)  →  3 빠진 걸 되묻는 영어 답장
export default function CheckFlow() {
  return (
    <div className="cf">
      <div className="cf-step">
        <div className="cf-label"><Mail size={16} /><b>1</b>크리에이터가 보낸 답장</div>
        <p className="cf-mail">Hi! I'd love to make <mark className="ok">1 video</mark> for your serum. My rate is <mark className="ok">$800</mark>. I can post it <mark className="unsure">sometime next month</mark>.</p>
      </div>
      <ArrowDown size={20} className="cf-arrow" aria-hidden="true" />
      <div className="cf-step">
        <div className="cf-label"><ListChecks size={16} /><b>2</b>조건 12가지로 나눈 표</div>
        <ul className="cf-table">
          <li><span>보수</span><em>$800</em><i className="c-ok">확정</i></li>
          <li><span>게시일</span><em>다음 달 언젠가</em><i className="c-unsure">불명확</i></li>
          <li><span>정산일</span><em>얘기 없음</em><i className="c-missing">빠짐</i></li>
        </ul>
      </div>
      <ArrowDown size={20} className="cf-arrow" aria-hidden="true" />
      <div className="cf-step">
        <div className="cf-label"><Send size={16} /><b>3</b>다시 물어볼 답장 초안</div>
        <p className="cf-mail en">Which exact date works for the post? And when would you like to receive payment?</p>
      </div>
    </div>
  )
}
