// 백엔드 호출을 한곳에 모아 둔 파일. /api 요청은 vite 프록시가 8080으로 넘긴다.
import { authHeader } from './auth'
async function post(url, body) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  if (!res.ok) throw new Error(`서버 오류 (${res.status})`)
  return res.json()
}

// POST /api/recommend → [{ name, url, country, followers, total, parts, reasons, evidence: [{title, url, date, category, sponsored, brands}] }] 점수 높은 순서로 count곳 (기본 3, 최대 100)
export const recommendCreators = (query) => post('/api/recommend', query)

// POST /api/analyze → { mode, items: [{ field, status, quote }], questions, message }
export const analyzeMail = (text) => post('/api/analyze', { text })

// GET /api/creators/summary → { creators, videos, collectedAt } 모아 둔 유튜브 데이터 규모
export async function creatorSummary() {
  const res = await fetch('/api/creators/summary')
  if (!res.ok) throw new Error(`서버 오류 (${res.status})`)
  return res.json()
}

// 로그인이 필요한 API. Supabase 토큰을 Authorization 헤더에 실어 보낸다
export async function api(method, url, body) {
  const res = await fetch(url, {
    method,
    headers: { ...(body ? { 'Content-Type': 'application/json' } : {}), ...(await authHeader()) },
    body: body ? JSON.stringify(body) : undefined,
  })
  if (res.status === 401) throw new Error('로그인이 필요해요')
  if (res.status === 409) throw new Error('다른 곳에서 먼저 바뀌었어요. 새로고침해 주세요')
  if (!res.ok) throw new Error(`서버 오류 (${res.status})`)
  return res.status === 204 ? null : res.json()
}

export const me = () => api('GET', '/api/me')

// 2단계 후보 검토
export const listShortlist = () => api('GET', '/api/shortlist')
export const addToShortlist = (query, creatorId) => api('POST', '/api/shortlist', { ...query, creatorId })
export const updateShortlist = (id, patch) => api('PATCH', `/api/shortlist/${id}`, patch)
export const removeFromShortlist = (id) => api('DELETE', `/api/shortlist/${id}`)
export const addNote = (id, body) => api('POST', `/api/shortlist/${id}/notes`, { body })

// 엑셀 파일은 JSON이 아니라 파일로 받아서 바로 내려받게 한다
export async function downloadShortlist(campaignId, title) {
  const res = await fetch(`/api/campaigns/${campaignId}/export`, { headers: await authHeader() })
  if (!res.ok) throw new Error(`내보내기 실패 (${res.status})`)
  const url = URL.createObjectURL(await res.blob())
  const a = Object.assign(document.createElement('a'), { href: url, download: `LEEN 후보 목록 (${title}).xlsx` })
  a.click()
  URL.revokeObjectURL(url)
}

// 3단계 연락과 조건 확인, 4단계 확정
export const getThread = (id) => api('GET', `/api/shortlist/${id}/thread`)
// 첫 메일 전 제안: { productName, productUrl, videoUrl, amount, currency }
export const saveOffer = (id, offer) => api('PUT', `/api/shortlist/${id}/offer`, offer)
export const addMessage = (id, direction, subject, body) => api('POST', `/api/shortlist/${id}/messages`, { direction, subject, body })
export const confirmItem = (id, form) => api('POST', `/api/shortlist/${id}/confirm`, form)
export const markTask = (id, done) => api('PATCH', `/api/tasks/${id}`, { done })
