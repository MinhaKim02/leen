import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowRight, Globe, ListOrdered, Loader2, Package, Search, Target, Wallet } from 'lucide-react'
import { addToShortlist, creatorSummary, recommendCreators } from '../api'
import { useAuth } from '../auth'
import CreatorCard from '../components/CreatorCard'
import CreatorRow from '../components/CreatorRow'
import Section from '../components/Section'
import Loading from '../components/Loading'

const FIELDS = [
  { key: 'category', label: '제품', icon: Package, options: [['skincare', '스킨케어'], ['sunscreen', '선크림'], ['cleansing', '클렌징'], ['makeup', '색조']] },
  { key: 'country', label: '목표 국가', icon: Globe, options: [['US', '미국'], ['JP', '일본'], ['SEA', '동남아']] },
  { key: 'budget', label: '게시물 1건 예산', icon: Wallet, options: [[500, '50만 원까지'], [1500, '150만 원까지'], [4000, '400만 원까지']] },
  { key: 'goal', label: '목적', icon: Target, options: [['aware', '신제품 알리기'], ['sales', '판매 늘리기']] },
  { key: 'count', label: '받을 채널 수', icon: ListOrdered, options: [[3, '3곳'], [10, '10곳'], [30, '30곳'], [50, '50곳'], [100, '100곳']] },
]
const NUMBER = ['budget', 'count']
// 위쪽 세 곳은 카드로 크게, 그 아래는 한 줄 목록으로
const CARDS = 3

export default function Recommend() {
  // budget은 천 원 단위
  const [query, setQuery] = useState({ category: 'skincare', country: 'US', budget: 1500, goal: 'aware', count: 3 })
  const [results, setResults] = useState([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [summary, setSummary] = useState(null)
  const navigate = useNavigate()
  const { session, enabled } = useAuth()
  const [saved, setSaved] = useState({}) // creatorId → true
  const [searched, setSearched] = useState(query) // 결과를 낸 조건 (담을 때 캠페인 조건이 된다)

  useEffect(() => { creatorSummary().then(setSummary).catch(() => {}) }, [])
  const collected = summary?.collectedAt ? new Date(summary.collectedAt).toLocaleDateString('ko-KR') : ''

  const update = (key) => (e) => setQuery({ ...query, [key]: NUMBER.includes(key) ? Number(e.target.value) : e.target.value })

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setResults([])
    setLoading(true)
    try {
      setResults(await recommendCreators(query)) // React → Spring /api/recommend
      setSearched(query)
      setSaved({})
    } catch (err) {
      setError(`${err.message}. 백엔드(8080)가 켜져 있는지 확인해 주세요.`)
    } finally {
      setLoading(false)
    }
  }

  // 후보를 고르면 2단계로 이동하면서 고른 크리에이터를 함께 넘긴다
  const choose = (creator) => navigate('/work/check', { state: { creator } })

  // 후보 담기: 로그인 안 했으면 로그인 화면으로 보냈다가 돌아온다
  async function save(rec) {
    if (!session) return navigate('/login', { state: { from: '/recommend' } })
    try {
      const { count: _count, ...campaign } = searched // 받을 채널 수는 캠페인 조건이 아니다
      await addToShortlist(campaign, rec.id)
      setSaved((s) => ({ ...s, [rec.id]: true }))
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <main className="frame page">
      <Section name="find" login={enabled && !!session} />
      <h1 className="page-title">어떤 제품을 홍보하세요?</h1>
      <p className="page-sub lines">
        <span>칸을 고르고 후보 찾기를 눌러 주세요.</span>
        <span>잘 맞는 채널을 고른 수만큼 점수와 근거 영상과 함께 보여 드려요.</span>
      </p>

      <form className="filter" onSubmit={handleSubmit}>
        {FIELDS.map(({ key, label, icon: Icon, options }) => (
          <label key={key} className="field">
            <span><Icon size={16} /> {label}</span>
            <select value={query[key]} onChange={update(key)}>
              {options.map(([v, t]) => <option key={v} value={v}>{t}</option>)}
            </select>
          </label>
        ))}
        <div className="go">
          <button className="btn" type="submit" disabled={loading}>
            <span className="t">{loading ? <Loader2 size={16} className="spin" /> : <Search size={16} />} {loading ? '찾는 중' : '후보 찾기'}</span><span className="k"><ArrowRight size={16} /></span>
          </button>
        </div>
      </form>
      {error && <p className="error" style={{ marginTop: -40, marginBottom: 40 }}>{error}</p>}

      {results.length > 0 && (
        <div className="results-head">
          <h2>{results.length === 3 ? '이 세 곳을 추천해요' : `점수가 높은 ${results.length}곳이에요`}</h2>
          <span className="small">
            {summary ? `유튜브 채널 ${summary.creators}개, 최근 영상 ${summary.videos}개를 보고 점수가 높은 순서로 골랐어요` : '점수가 높은 순서예요'}
          </span>
        </div>
      )}
      {loading ? (
        <Loading steps={[`유튜브 채널 ${summary?.creators ?? 30}개 불러오기`, '최근 영상에서 분야와 광고 이력 확인', '조건별 점수 계산', `점수 높은 ${query.count}곳 고르기`]} />
      ) : results.length === 0 ? (
        <div className="empty">
          <Search size={28} />
          <p>조건을 고르고 <b>후보 찾기</b>를 눌러 주세요.</p>
        </div>
      ) : (
        <>
          {results.length < searched.count && (
            <p className="short-note">
              조건에 맞는 뷰티 채널이 지금은 {results.length}곳이라 모두 보여 드려요. 채널은 매주 새로 모아서 점점 늘어나요.
            </p>
          )}
          <div className="results">
            {results.slice(0, CARDS).map((r, i) => <CreatorCard key={r.id} rank={i + 1} rec={r} onChoose={choose} onSave={enabled ? save : undefined} saved={saved[r.id]} />)}
          </div>
          {results.length > CARDS && (
            <>
              <p className="label plain more-head">{CARDS + 1}위부터 {results.length}위까지, 이름을 누르면 점수와 근거 영상이 열려요</p>
              <ol className="crows">
                {results.slice(CARDS).map((r, i) => <CreatorRow key={r.id} rank={i + CARDS + 1} rec={r} onChoose={choose} onSave={enabled ? save : undefined} saved={saved[r.id]} />)}
              </ol>
            </>
          )}
        </>
      )}
      {results.length > 0 && (
        <p className="data-note">
          {collected && `${collected}에 유튜브 Data API로 모은 공개 데이터예요. `}
          국가는 시청자 국가가 아니라 채널에 등록된 국가이고, 단가는 평균 조회수로 어림한 값이에요.
          광고 여부는 유튜브의 유료 광고 표시와 영상 설명의 광고 문구로 판단해요.
        </p>
      )}
    </main>
  )
}
