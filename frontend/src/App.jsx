import { useEffect, useState } from 'react'
import './App.css'

// fetch 결과를 { ok, data } 로 바꾼다. 에러 응답이면 서버가 보낸 이유(message)를 꺼낸다.
async function api(path, body) {
  const res = await fetch(path, body && {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  const text = await res.text()
  const data = text ? JSON.parse(text) : null
  return { ok: res.ok, data, message: data?.message || `오류 (${res.status})` }
}

function App() {
  const [health, setHealth] = useState(null)
  const [error, setError] = useState(null)
  const [coupons, setCoupons] = useState([])
  const [name, setName] = useState('선착순 쿠폰')
  const [quantity, setQuantity] = useState(100)
  const [userId, setUserId] = useState(1)
  const [result, setResult] = useState('')
  const [strategy, setStrategy] = useState('redis-atomic')

  const loadCoupons = () => api('/api/coupons').then((r) => r.ok && setCoupons(r.data))

  useEffect(() => {
    fetch('/api/health')
      .then((res) => res.json())
      .then(setHealth)
      .catch(() => setError('백엔드에 연결할 수 없어요. Spring Boot가 켜져 있는지 확인하세요.'))
    loadCoupons()
  }, [])

  const create = async (e) => {
    e.preventDefault()
    const r = await api('/api/coupons', { name, totalQuantity: Number(quantity) })
    setResult(r.ok ? `"${r.data.name}" 쿠폰을 만들었어요` : r.message)
    loadCoupons()
  }

  const issue = async (coupon) => {
    const r = await api(`/api/coupons/${coupon.id}/issue?strategy=${strategy}`, { userId: Number(userId) })
    setResult(r.ok ? `사용자 ${userId}번이 "${coupon.name}" 쿠폰을 받았어요` : r.message)
    loadCoupons()
  }

  return (
    <main>
      <h1>선착순 쿠폰 서비스</h1>
      {error && <p>{error}</p>}
      {!health && !error && <p>연결 확인 중...</p>}
      {health && (
        <ul>
          {Object.entries(health).map(([name, status]) => (
            <li key={name}>
              {name}: {status === 'UP' ? '✅ 연결됨' : '❌ 연결 안 됨'}
            </li>
          ))}
        </ul>
      )}

      <h2>쿠폰 만들기</h2>
      <form onSubmit={create}>
        <label>
          이름 <input value={name} onChange={(e) => setName(e.target.value)} required />
        </label>{' '}
        <label>
          수량 <input type="number" min="1" value={quantity} onChange={(e) => setQuantity(e.target.value)} required />
        </label>{' '}
        <button type="submit">만들기</button>
      </form>

      <h2>쿠폰 받기</h2>
      <label>
        내 사용자 번호 <input type="number" min="1" value={userId} onChange={(e) => setUserId(e.target.value)} />
      </label>{' '}
      <label>
        발급 방식{' '}
        <select value={strategy} onChange={(e) => setStrategy(e.target.value)}>
          <option value="redis-atomic">redis-atomic (Redis 원자 연산)</option>
          <option value="redis-lock">redis-lock (Redis 분산락)</option>
          <option value="db-lock">db-lock (DB 비관적 락)</option>
          <option value="none">none (락 없음, 버그 재현)</option>
        </select>
      </label>
      {result && <p role="status">{result}</p>}
      <ul>
        {coupons.map((c) => (
          <li key={c.id}>
            {c.name} — 남은 수량 {c.remaining} / {c.totalQuantity} (실제 발급 {c.issuedRows}건){' '}
            <button onClick={() => issue(c)}>쿠폰 받기</button>
          </li>
        ))}
      </ul>
    </main>
  )
}

export default App
