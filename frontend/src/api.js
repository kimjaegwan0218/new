// 모든 API 호출: 토큰이 있으면 Authorization 헤더를 붙이고, 에러면 서버가 보낸 이유를 꺼낸다.
// body를 주면 기본 POST. method로 DELETE 등을 지정할 수 있다.
export async function api(path, { body, token, method } = {}) {
  const headers = {}
  if (body) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`
  const res = await fetch(path, {
    method: method || (body !== undefined ? 'POST' : 'GET'),
    headers,
    body: body && JSON.stringify(body),
  })
  const text = await res.text()
  let data = null
  try {
    data = text ? JSON.parse(text) : null
  } catch {
    // JSON이 아닌 응답(예: 프록시 오류)은 무시
  }
  return { ok: res.ok, status: res.status, data, message: data?.message || `오류 (${res.status})` }
}

// 역 번호처럼 쓰는 고유 코드: 쿠폰 C-01, 공연 S-03
export const code = (prefix, id) => `${prefix}-${String(id).padStart(2, '0')}`
