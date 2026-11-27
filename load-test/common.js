import http from 'k6/http'

export const BASE = __ENV.BASE || 'http://backend:8080'
export const USERS = Number(__ENV.USERS || 1000)
const PASSWORD = __ENV.PASSWORD // 실행할 때 -e PASSWORD=... 로 넘긴다 (테스트 계정 전용)
const ADMIN = __ENV.ADMIN_EMAIL || 'admin@example.com'
const ADMIN_PASSWORD = __ENV.ADMIN_PASSWORD // 백엔드를 띄울 때 넣은 ADMIN_PASSWORD와 같은 값
const JSON_HEADERS = { 'Content-Type': 'application/json' }

export const auth = (token) => ({ headers: { Authorization: `Bearer ${token}`, ...JSON_HEADERS } })

// 이미 가입한 계정이면 로그인한다. 여러 번 돌려도 같은 테스트 계정을 다시 쓴다.
function tokenFor(email) {
  const body = JSON.stringify({ email, password: PASSWORD })
  let res = http.post(`${BASE}/api/auth/signup`, body, { headers: JSON_HEADERS, tags: { phase: 'setup' } })
  if (res.status === 409) res = http.post(`${BASE}/api/auth/login`, body, { headers: JSON_HEADERS, tags: { phase: 'setup' } })
  if (res.status !== 200 && res.status !== 201) throw new Error(`${email} 로그인 실패: ${res.status} ${res.body}`)
  return res.json('token')
}

// 관리자는 가입으로 만들 수 없다. 백엔드가 시작 때 만든 관리자 계정으로 로그인한다.
export function adminToken() {
  if (!ADMIN_PASSWORD) throw new Error('-e ADMIN_PASSWORD=... 를 넘겨 주세요')
  const res = http.post(`${BASE}/api/auth/login`, JSON.stringify({ email: ADMIN, password: ADMIN_PASSWORD }), { headers: JSON_HEADERS, tags: { phase: 'setup' } })
  if (res.status !== 200) throw new Error(`관리자 로그인 실패: ${res.status} ${res.body}`)
  return res.json('token')
}

// 테스트 사용자 USERS명의 토큰. 비밀번호 해시(BCrypt)가 느려서 50명씩 동시에 만든다.
export function userTokens() {
  if (!PASSWORD) throw new Error('-e PASSWORD=... 를 넘겨 주세요')
  const tokens = []
  for (let start = 1; start <= USERS; start += 50) {
    const batch = []
    for (let i = start; i < Math.min(start + 50, USERS + 1); i++) {
      batch.push(['POST', `${BASE}/api/auth/signup`, JSON.stringify({ email: `lt-${i}@loadtest.test`, password: PASSWORD }), { headers: JSON_HEADERS, tags: { phase: 'setup' } }])
    }
    http.batch(batch).forEach((res, k) => {
      tokens.push(res.status === 201 ? res.json('token') : tokenFor(`lt-${start + k}@loadtest.test`))
    })
  }
  return tokens
}
