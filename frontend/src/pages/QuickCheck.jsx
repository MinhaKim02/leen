import { useRef, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { Copy, Check, FileText, Send } from 'lucide-react'
import { analyzeMail } from '../api'
import { SAMPLE_MAIL } from '../sampleMail'
import LogoMark from '../components/LogoMark'
import { Bot, Briefing, Composer, LANG, PaneHead, Received, decided, gmail } from './Talk'

// 답장 확인: 후보로 담지 않은 사람의 답장도 붙여넣으면 바로 정리해 주는 대화.
// 로그인하지 않아도 쓸 수 있고, 저장하지는 않는다.
export default function QuickCheck({ guest }) {
  const creator = useLocation().state?.creator // 추천 화면에서 고르고 넘어왔으면 그 사람
  const [text, setText] = useState('')
  const [turns, setTurns] = useState([]) // [{ body, result?, error? }]
  const [busy, setBusy] = useState(false)
  const end = useRef(null)
  const down = () => setTimeout(() => end.current?.scrollIntoView({ behavior: 'smooth', block: 'end' }), 50)

  async function send(body) {
    const n = turns.length
    setTurns((ts) => [...ts, { body }])
    setBusy(true)
    down()
    try {
      const result = await analyzeMail(body)
      setTurns((ts) => ts.map((x, i) => (i === n ? { ...x, result } : x)))
    } catch (e) {
      setTurns((ts) => ts.map((x, i) => (i === n ? { ...x, error: e.message } : x)))
    } finally {
      setBusy(false)
      down()
    }
  }

  const last = [...turns].reverse().find((x) => x.result)?.result
  const name = creator?.name ?? '받은 답장'
  return (
    <section className="ws-pane">
      <PaneHead name={creator ? `${creator.name}님 답장 확인` : '답장 확인'} sub={guest ? '로그인 없이 써 볼 수 있어요. 저장되지는 않아요.' : '후보로 담지 않은 사람의 답장도 바로 정리해요'}
        icon={<span className="avatar avatar-fallback ws-bot" style={{ width: 40, height: 40 }} aria-hidden="true"><LogoMark size={18} /></span>}
        conditions={last?.items} />
      <div className="ws-log">
        <ol className="chat-log">
          <Bot>
            <p>크리에이터에게 받은 답장을 아래 칸에 붙여넣어 주세요. 영어도 그대로 괜찮아요. 협업 조건 12가지로 나눠서, 정해진 것과 다시 물어볼 것을 알려 드려요.</p>
            {turns.length === 0 && <div className="bot-actions"><button className="text-btn" onClick={() => setText(SAMPLE_MAIL)}><FileText size={14} /> 예시 답장 넣어 보기</button></div>}
          </Bot>
          {turns.map((x, i) => (
            <Turn key={i} x={x} name={name} />
          ))}
        </ol>
        <div ref={end} />
      </div>
      <Composer value={text} onValue={setText} onSend={send} busy={busy} />
    </section>
  )
}

function Turn({ x, name }) {
  return (
    <>
      <Received m={{ body: x.body }} name={name} />
      {x.error ? <Bot><p>{x.error}. 잠시 뒤에 다시 넣어 주세요.</p></Bot>
        : !x.result ? <Bot><p className="muted">읽고 있어요. 서버가 쉬고 있었다면 처음 한 번은 1분쯤 걸려요.</p></Bot>
        : <>
          <Briefing conditions={x.result.items} />
          {x.result.items.some((c) => !decided(c)) && (
            <Bot>
              <p>다시 물어볼 메일이에요.</p>
              <Draft subject={x.result.lang === 'ja' ? 'Re: PRのご相談' : 'Re: Collaboration details'} ko={x.result.message} text={x.result.reply} lang={x.result.lang} />
            </Bot>
          )}
        </>}
    </>
  )
}

// 저장하지 않는 대화라 "보냈어요" 없이 Gmail로 열기와 복사만
function Draft({ subject, ko, text, lang }) {
  const [showKo, setShowKo] = useState(false)
  const [copied, setCopied] = useState(false)
  const body = text || ko
  return (
    <div className="card-mail">
      <p className="mail-body">{showKo ? ko : body}</p>
      <div className="card-mail-foot">
        <a className="btn btn-sm" href={gmail(subject, body)} target="_blank" rel="noreferrer"><span className="t"><Send size={16} /> Gmail로 열기</span></a>
        <button className="text-btn" onClick={() => navigator.clipboard?.writeText(body).then(() => setCopied(true))}>{copied ? <><Check size={14} /> 복사했어요</> : <><Copy size={14} /> 복사</>}</button>
        {text && ko && <button className="text-btn" onClick={() => setShowKo(!showKo)}>{showKo ? `${LANG[lang] ?? '원문'}로 보기` : '한국어로 보기'}</button>}
      </div>
    </div>
  )
}
