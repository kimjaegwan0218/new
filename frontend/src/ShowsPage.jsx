import { useCallback, useEffect, useState } from 'react'
import { api, code } from './api'
import TossCheckout from './TossCheckout'

const won = (n) => `${n.toLocaleString()}원`

const STATUS_LABEL = { AVAILABLE: '빈 좌석', HELD: '다른 사람이 선택 중', RESERVED: '예매 완료' }

// 서울 지하철 역명판처럼 한글 역 이름 아래 작은 영문
const STEPS = [['대기열', 'Queue'], ['입장', 'Entry'], ['좌석 선택', 'Seats'], ['결제', 'Payment']]

// 예매 단계를 지하철 노선처럼: 지난 역은 초록 실선, 지금 역은 크게. step=4면 모두 지남.
export function Route({ step }) {
  return (
    <ol className="route" aria-label="예매 단계">
      {STEPS.map(([name, en], i) => (
        <li key={name} className={i < step ? 'done' : i === step ? 'now' : ''} aria-current={i === step ? 'step' : undefined}>
          <span className="stop" aria-hidden="true" />
          {name}
          <small lang="en" aria-hidden="true">{en}</small>
        </li>
      ))}
    </ol>
  )
}

// 서버 시각 문자열(예: 2026-11-27T01:05:00)까지 남은 시간을 "4:59"처럼 보여 준다.
function remaining(until, now) {
  const sec = Math.max(0, Math.floor((new Date(until) - now) / 1000))
  return `${Math.floor(sec / 60)}:${String(sec % 60).padStart(2, '0')}`
}

function CreateShowForm({ token, onCreated }) {
  const [title, setTitle] = useState('')
  const [startsAt, setStartsAt] = useState('')
  const [rows, setRows] = useState(5)
  const [cols, setCols] = useState(10)
  const [price, setPrice] = useState(10000)
  const [message, setMessage] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    const r = await api('/api/shows', { body: { title, startsAt, price: Number(price), rows: Number(rows), cols: Number(cols) }, token })
    setMessage(r.ok ? `"${r.data.title}" 공연을 만들었어요 (${rows * cols}석)` : r.message)
    if (r.ok) {
      setTitle('')
      onCreated()
    }
  }

  return (
    <form className="card create" onSubmit={submit}>
      <h2>공연 만들기 <span className="badge">관리자</span></h2>
      <div className="row">
        <input placeholder="공연 이름" aria-label="공연 이름" value={title} onChange={(e) => setTitle(e.target.value)} required />
        <input type="datetime-local" aria-label="공연 시작 시각" value={startsAt} onChange={(e) => setStartsAt(e.target.value)} required />
      </div>
      <div className="row">
        <label className="inline">
          1석 가격 <input type="number" min="100" step="100" value={price} onChange={(e) => setPrice(e.target.value)} required />
        </label>
        <label className="inline">
          줄(A~Z) <input type="number" min="1" max="26" value={rows} onChange={(e) => setRows(e.target.value)} required />
        </label>
        <label className="inline">
          한 줄 좌석 <input type="number" min="1" max="30" value={cols} onChange={(e) => setCols(e.target.value)} required />
        </label>
        <button type="submit" className="primary">만들기</button>
      </div>
      {message && <p role="status">{message}</p>}
    </form>
  )
}

// 대기열 → 좌석 선택 → 결제까지 한 공연 화면
function ShowDetail({ show, auth, onBack, onUnauthorized }) {
  const token = auth.token
  const [queue, setQueue] = useState(null)
  const [seats, setSeats] = useState([])
  const [message, setMessage] = useState('')
  const [now, setNow] = useState(() => Date.now())
  const [checkout, setCheckout] = useState(null)
  const allowed = queue?.status === 'ALLOWED'

  // 들어오자마자 줄을 선다. 이미 줄에 있거나 입장권이 있으면 그대로 유지된다.
  useEffect(() => {
    api(`/api/shows/${show.id}/queue`, { body: null, token }).then((r) => {
      if (r.status === 401) onUnauthorized()
      else setQueue(r.ok ? r.data : { status: 'ERROR', message: r.message }) // 예: 이미 시작한 공연
    })
  }, [show.id, token, onUnauthorized])

  // 기다리는 동안 1초마다 내 순번을 다시 묻는다.
  useEffect(() => {
    if (queue?.status !== 'WAITING') return
    const timer = setInterval(() => {
      api(`/api/shows/${show.id}/queue`, { token }).then((r) => r.ok && setQueue(r.data))
    }, 1000)
    return () => clearInterval(timer)
  }, [queue?.status, show.id, token])

  const loadSeats = useCallback(() => {
    api(`/api/shows/${show.id}/seats`, { token }).then((r) => r.ok && setSeats(r.data))
  }, [show.id, token])

  // 입장하면 좌석을 불러오고, 다른 사람의 선택이 보이도록 3초마다 새로 고친다.
  useEffect(() => {
    if (!allowed) return
    loadSeats()
    const timer = setInterval(loadSeats, 3000)
    return () => clearInterval(timer)
  }, [allowed, loadSeats])

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [])

  const act = async (path, method, okMessage) => {
    const r = await api(`/api/shows/${show.id}/seats/${path}`, { body: method === 'POST' ? null : undefined, method, token })
    if (r.status === 401) return onUnauthorized()
    setMessage(r.ok ? okMessage : r.message)
    loadSeats()
  }

  const clickSeat = (seat) => {
    if (seat.mine && seat.status === 'HELD') act(`${seat.id}/hold`, 'DELETE', `${seat.seatNo} 선택을 취소했어요`)
    else if (seat.status === 'AVAILABLE') act(`${seat.id}/hold`, 'POST', `${seat.seatNo} 좌석을 5분간 잡아 뒀어요. 결제해 주세요`)
  }

  const rows = Object.entries(
    seats.reduce((acc, s) => ({ ...acc, [s.seatNo[0]]: [...(acc[s.seatNo[0]] || []), s] }), {}),
  )
  const myHeld = seats.filter((s) => s.mine && s.status === 'HELD')
  const myReserved = seats.filter((s) => s.mine && s.status === 'RESERVED')

  // 결제 주문은 서버가 만든다 (금액도 서버가 계산). 그다음 토스 결제위젯을 연다.
  const startPayment = async () => {
    const r = await api('/api/payments/orders', { body: { showId: show.id, seatIds: myHeld.map((s) => s.id) }, token })
    if (r.status === 401) return onUnauthorized()
    if (r.ok) setCheckout(r.data)
    else setMessage(r.message)
    loadSeats()
  }

  const step = checkout ? 3 : allowed ? 2 : 0
  const firstExpiry = myHeld.map((s) => s.heldUntil).sort()[0]
  const free = seats.filter((s) => s.status === 'AVAILABLE').length

  return (
    <section className="detail">
      <div className="station">
        <button className="link back" onClick={onBack}>
          <svg viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M10 3 5 8l5 5" /></svg>
          공연 목록
        </button>
        <div className="title-row">
          <span className="code" aria-label={`공연 번호 ${code('S', show.id)}`}>{code('S', show.id)}</span>
          <div>
            <h2>{show.title}</h2>
            <p className="muted">{new Date(show.startsAt).toLocaleString()} · 1석 {won(show.price)}</p>
          </div>
        </div>
      </div>
      <Route step={step} />

      {!queue && <p>대기열에 들어가는 중...</p>}
      {queue?.status === 'ERROR' && <p role="status">{queue.message}</p>}
      {queue?.status === 'WAITING' && (
        <>
          <div className="figure" role="status">
            <strong>{queue.rank - 1}</strong>
            <span><b>내 앞 대기 인원</b>전체 {queue.total}명 · 차례가 되면 좌석 화면이 자동으로 열려요</span>
          </div>
          <p className="why">
            <b>순번은 어떻게 정해질까?<span className="chip">1초에 50명 입장</span></b>
            누른 시각 순서로 Redis 줄(ZSET)에 서요. 다시 눌러도 순번은 그대로예요.
          </p>
        </>
      )}

      {allowed && (
        <>
          {firstExpiry ? (
            <div className="figure">
              <strong>{remaining(firstExpiry, now)}</strong>
              <span><b>좌석 유지 시간</b>0이 되면 다시 빈 좌석이 돼요</span>
            </div>
          ) : (
            <div className="figure">
              <strong>{free}</strong>
              <span><b>남은 빈 좌석</b>전체 {seats.length}석 · 한 사람당 4석까지</span>
            </div>
          )}
          <p className="why">
            <b>왜 한 좌석에 한 명만 잡힐까?<span className="chip">1000명 동시 → 1명 성공</span></b>
            "비어 있으면 가져간다" UPDATE 한 줄이라 먼저 도착한 1명만 성공해요.
          </p>
          {message && <p className="result" role="status">{message}</p>}
          <div className="card seat-panel">
          <div className="stage">무대</div>
          <div className="seatmap">
            {rows.map(([row, list]) => (
              <div key={row} className="seat-row">
                <span className="row-label">{row}</span>
                {list.map((s) => (
                  <button
                    key={s.id}
                    className={`seat ${s.mine ? 'mine' : s.status.toLowerCase()}`}
                    disabled={!s.mine && s.status !== 'AVAILABLE'}
                    title={`${s.seatNo} · ${s.mine ? '내 좌석' : STATUS_LABEL[s.status]}`}
                    aria-label={`${s.seatNo} ${s.mine ? '내 좌석' : STATUS_LABEL[s.status]}`}
                    onClick={() => clickSeat(s)}
                  >
                    {s.seatNo.slice(1)}
                  </button>
                ))}
              </div>
            ))}
          </div>
          <div className="legend">
            <span><i className="seat available" /> 빈 좌석</span>
            <span><i className="seat mine" /> 내 좌석</span>
            <span><i className="seat held" /> 선택 중</span>
            <span><i className="seat reserved" /> 예매 완료</span>
          </div>
          <p className="muted rules">좌석을 누르면 5분간 내 좌석으로 잡혀요. 다시 누르면 취소돼요.</p>
          </div>

          {myReserved.length > 0 && <p className="result">예매 완료: {myReserved.map((s) => s.seatNo).join(', ')}</p>}
          {checkout && <TossCheckout order={checkout} onClose={() => setCheckout(null)} />}
          {myHeld.length > 0 && !checkout && (
            <div className="paybar">
              <div className="paybar-info">
                <span>{myHeld.map((s) => s.seatNo).join(', ')} · {myHeld.length}석</span>
                <strong>{won(show.price * myHeld.length)}</strong>
              </div>
              <button className="primary" onClick={startPayment}>결제하기</button>
            </div>
          )}
        </>
      )}
    </section>
  )
}

export default function ShowsPage({ auth, onUnauthorized }) {
  const [shows, setShows] = useState([])
  const [selected, setSelected] = useState(null)
  const [mine, setMine] = useState([])

  const load = useCallback(async () => {
    const list = await api('/api/shows')
    if (list.ok) setShows(list.data)
    const my = await api('/api/me/reservations', { token: auth.token })
    if (my.status === 401) onUnauthorized()
    else if (my.ok) setMine(my.data)
  }, [auth.token, onUnauthorized])

  useEffect(() => {
    load()
  }, [load, selected])

  if (selected) {
    return <ShowDetail show={selected} auth={auth} onBack={() => setSelected(null)} onUnauthorized={onUnauthorized} />
  }

  return (
    <>
      {auth.role === 'ADMIN' && <CreateShowForm token={auth.token} onCreated={load} />}
      <section>
        <h2>공연</h2>
        {shows.length === 0 && <p className="muted">아직 공연이 없어요.</p>}
        <div className="grid">
          {shows.map((s) => (
            <article key={s.id} className="card coupon">
              <div className="title-row">
                <span className="code" aria-label={`공연 번호 ${code('S', s.id)}`}>{code('S', s.id)}</span>
                <h3>{s.title}</h3>
              </div>
              <p className="meta">{new Date(s.startsAt).toLocaleString()}<br />1석 {won(s.price)}</p>
              <button className="primary" onClick={() => setSelected(s)}>예매하기</button>
            </article>
          ))}
        </div>
      </section>
      <section>
        <h2>내 예매</h2>
        {mine.length === 0 ? (
          <p className="muted">예매한 좌석이 없어요.</p>
        ) : (
          <ul className="mine">
            {mine.map((m) => (
              <li key={m.seatId}>
                <span>{m.title} · {m.seatNo}</span>
                <span className="muted">{m.status === 'RESERVED' ? '예매 완료' : '결제 대기'}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  )
}
