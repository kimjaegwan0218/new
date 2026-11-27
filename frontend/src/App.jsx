import { useCallback, useEffect, useState } from 'react'
import './App.css'
import { api, code } from './api'
import ShowsPage from './ShowsPage'
import PaymentResult from './PaymentResult'

const STRATEGIES = {
  'redis-atomic': 'Redis 원자 연산',
  'redis-lock': 'Redis 분산락',
  'db-lock': 'DB 비관적 락',
  none: '락 없음 (버그 재현)',
}

// 발급 방식마다 "왜 수량을 지키는지" 한 줄. 수치는 README 3단계 실측(100장/1000명, 중앙값).
const WHY = {
  'redis-atomic': 'Lua 스크립트 하나가 "이미 받았나? → 남았나? → 재고 -1"을 한 번에 처리해서 중간에 다른 요청이 끼어들 수 없어요. 실측: 100장 정확, 1,873ms.',
  'redis-lock': 'Redis 락을 잡은 요청 하나만 발급하고, DB 커밋이 끝난 뒤에 락을 풀어요. 실측: 100장 정확, 6,187ms.',
  'db-lock': '쿠폰 행을 SELECT ... FOR UPDATE로 잠가서, 다음 요청은 앞 요청이 커밋할 때까지 기다려요. 실측: 100장 정확, 2,440ms.',
  none: '락이 없어서 여러 요청이 같은 남은 수량을 읽고 각자 발급해요. 실측: 100장 쿠폰에 1000장 발급.',
}

function LoginForm({ onLogin }) {
  const [mode, setMode] = useState('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    const r = await api(`/api/auth/${mode}`, { body: { email, password } })
    if (r.ok) onLogin(r.data)
    else setError(r.status === 400 ? '이메일 형식과 8자 이상 비밀번호를 확인하세요' : r.message)
  }

  return (
    <form className="card auth" onSubmit={submit}>
      <h2>{mode === 'login' ? '로그인' : '회원가입'}</h2>
      <label>
        이메일
        <input type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
      </label>
      <label>
        비밀번호 (8자 이상)
        <input
          type="password"
          autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
          minLength={8}
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          required
        />
      </label>
      {error && <p className="error" role="alert">{error}</p>}
      <button type="submit" className="primary">{mode === 'login' ? '로그인' : '가입하기'}</button>
      <button
        type="button"
        className="link"
        onClick={() => {
          setMode(mode === 'login' ? 'signup' : 'login')
          setError('')
        }}
      >
        {mode === 'login' ? '처음이신가요? 회원가입' : '이미 계정이 있어요. 로그인'}
      </button>
    </form>
  )
}

function CreateCouponForm({ token, onCreated }) {
  const [name, setName] = useState('')
  const [quantity, setQuantity] = useState(100)
  const [message, setMessage] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    const r = await api('/api/coupons', { body: { name, totalQuantity: Number(quantity) }, token })
    setMessage(r.ok ? `"${r.data.name}" 쿠폰을 만들었어요` : r.message)
    if (r.ok) {
      setName('')
      onCreated()
    }
  }

  return (
    <form className="card create" onSubmit={submit}>
      <h2>쿠폰 만들기 <span className="badge">관리자</span></h2>
      <div className="row">
        <input placeholder="쿠폰 이름" aria-label="쿠폰 이름" value={name} onChange={(e) => setName(e.target.value)} required />
        <input type="number" min="1" aria-label="수량" value={quantity} onChange={(e) => setQuantity(e.target.value)} required />
        <button type="submit" className="primary">만들기</button>
      </div>
      {message && <p role="status">{message}</p>}
    </form>
  )
}

function App() {
  const [auth, setAuth] = useState(() => JSON.parse(localStorage.getItem('auth') || 'null'))
  const [health, setHealth] = useState(null)
  const [coupons, setCoupons] = useState([])
  const [mine, setMine] = useState([])
  const [strategy, setStrategy] = useState('redis-atomic')
  const [result, setResult] = useState('')
  const [tab, setTab] = useState('coupons')

  const login = (data) => {
    localStorage.setItem('auth', JSON.stringify(data))
    setAuth(data)
  }
  const logout = useCallback(() => {
    localStorage.removeItem('auth')
    setAuth(null)
    setMine([])
    setResult('')
  }, [])

  const load = useCallback(async () => {
    const list = await api('/api/coupons')
    if (list.ok) setCoupons(list.data)
    if (!auth) return
    const my = await api('/api/me/coupons', { token: auth.token })
    if (my.status === 401) logout() // 토큰 만료(1시간)
    else if (my.ok) setMine(my.data)
  }, [auth, logout])

  useEffect(() => {
    api('/api/health').then((r) => setHealth(r.ok ? r.data : null))
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const issue = async (coupon) => {
    const r = await api(`/api/coupons/${coupon.id}/issue?strategy=${strategy}`, { body: null, token: auth.token })
    if (r.status === 401) return logout()
    setResult(r.ok ? `"${coupon.name}" 쿠폰을 받았어요!` : r.message)
    load()
  }

  const received = new Set(mine.map((m) => m.couponId))
  const allUp = health && Object.values(health).every((s) => s === 'UP')

  const paymentPage = window.location.pathname.startsWith('/payment/')

  return (
    <>
    <header className="band">
      <div className="band-inner">
        <div className="band-top">
          <h1><span className="brand-mark" aria-hidden="true" />선착순 쿠폰 · 예매</h1>
          {auth && (
            <div className="who">
              <span>{auth.email}{auth.role === 'ADMIN' && <span className="badge">관리자</span>}</span>
              <button className="link" onClick={logout}>로그아웃</button>
            </div>
          )}
        </div>
        {auth && !paymentPage && (
          <nav className="tabs">
            <button className={tab === 'coupons' ? 'active' : ''} aria-current={tab === 'coupons' ? 'page' : undefined} onClick={() => setTab('coupons')}>선착순 쿠폰</button>
            <button className={tab === 'shows' ? 'active' : ''} aria-current={tab === 'shows' ? 'page' : undefined} onClick={() => setTab('shows')}>공연 예매</button>
          </nav>
        )}
      </div>
    </header>
    <main>
      {paymentPage ? (
        <PaymentResult auth={auth} />
      ) : !auth ? (
        <LoginForm onLogin={login} />
      ) : (
        <>
          {tab === 'shows' ? (
            <ShowsPage auth={auth} onUnauthorized={logout} />
          ) : (
          <>
          {auth.role === 'ADMIN' && <CreateCouponForm token={auth.token} onCreated={load} />}

          <section>
            <h2>지금 받을 수 있는 쿠폰</h2>
            <p className="why">
              <b>{strategy === 'none' ? '왜 수량보다 많이 나갈까?' : '왜 수량을 넘지 않을까?'}<span className="chip">{STRATEGIES[strategy]}</span></b>
              {WHY[strategy]}
            </p>
            {result && <p className="result" role="status">{result}</p>}
            {coupons.length === 0 && <p className="muted">아직 쿠폰이 없어요.</p>}
            <div className="grid">
              {coupons.map((c) => {
                const soldOut = c.remaining <= 0
                const mineAlready = received.has(c.id)
                return (
                  <article key={c.id} className="card coupon">
                    <div className="title-row">
                      <span className="code" aria-label={`쿠폰 번호 ${code('C', c.id)}`}>{code('C', c.id)}</span>
                      <h3>{c.name}</h3>
                    </div>
                    <p className="count"><strong>{c.remaining}</strong><span>/ {c.totalQuantity}장 남음</span></p>
                    <div className="meter" style={{ '--p': (c.totalQuantity - c.remaining) / c.totalQuantity }}>
                      <progress value={c.totalQuantity - c.remaining} max={c.totalQuantity} aria-label="발급된 비율" />
                      <span className="meter-now" aria-hidden="true" />
                    </div>
                    <button className="primary" disabled={soldOut || mineAlready} onClick={() => issue(c)}>
                      {mineAlready ? '받은 쿠폰' : soldOut ? '소진' : '쿠폰 받기'}
                    </button>
                  </article>
                )
              })}
            </div>
          </section>

          <section>
            <h2>내 쿠폰함</h2>
            {mine.length === 0 ? (
              <p className="muted">받은 쿠폰이 없어요.</p>
            ) : (
              <ul className="mine">
                {mine.map((m) => (
                  <li key={m.couponId}>
                    {m.name} <span className="muted">{new Date(m.issuedAt).toLocaleString()}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <details className="dev">
            <summary>개발자 옵션</summary>
            <label>
              발급 방식{' '}
              <select value={strategy} onChange={(e) => setStrategy(e.target.value)}>
                {Object.entries(STRATEGIES).map(([value, label]) => (
                  <option key={value} value={value}>{value} ({label})</option>
                ))}
              </select>
            </label>
            <p className="muted">한 쿠폰에는 한 가지 방식만 쓰세요. 섞으면 Redis와 DB의 재고가 어긋납니다.</p>
          </details>
          </>
          )}
        </>
      )}

    </main>
    <footer title={health ? Object.entries(health).map(([k, v]) => `${k}: ${v}`).join(', ') : ''}>
      <span className={`dot${allUp ? '' : ' bad'}`} aria-hidden="true" />
      {health === null ? '서버에 연결할 수 없어요' : allUp ? '서버 정상' : '일부 서버 연결 안 됨'}
      {health && !allUp && ` (${Object.entries(health).filter(([, v]) => v !== 'UP').map(([k]) => k).join(', ')})`}
    </footer>
    </>
  )
}

export default App
