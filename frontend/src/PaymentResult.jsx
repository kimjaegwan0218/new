import { useEffect, useRef, useState } from 'react'
import { api } from './api'
import { Route } from './ShowsPage'

// 토스 결제창이 돌려보내는 /payment/success, /payment/fail 화면.
// 성공이어도 아직 결제 "인증"만 된 상태라, 서버에 승인을 요청해야 실제 결제와 예매가 끝난다.
export default function PaymentResult({ auth }) {
  const params = new URLSearchParams(window.location.search)
  const success = window.location.pathname === '/payment/success'
  const [state, setState] = useState(success ? { loading: true } : { error: params.get('message') || '결제를 취소했거나 실패했어요' })
  const sent = useRef(false) // React 개발 모드는 effect를 두 번 실행하므로 승인 요청이 한 번만 가게 막는다

  useEffect(() => {
    if (!success || sent.current) return
    sent.current = true
    api('/api/payments/confirm', {
      body: { paymentKey: params.get('paymentKey'), orderId: params.get('orderId'), amount: Number(params.get('amount')) },
      token: auth?.token,
    }).then((r) => setState(r.ok ? { order: r.data } : { error: r.status === 401 ? '로그인이 만료됐어요. 다시 로그인해 주세요' : r.message }))
    // eslint-disable-next-line react-hooks/exhaustive-deps -- 주소의 값은 이 화면에서 바뀌지 않는다
  }, [])

  return (
    <div className="card result-page" role="status">
      {state.loading && <p>결제를 승인하는 중이에요...</p>}
      {state.order && (
        <>
          <Route step={4} />
          <h2>예매 완료</h2>
          <p>{state.order.orderName}</p>
          <p className="muted">{state.order.amount.toLocaleString()}원 · 테스트 결제라 실제로 청구되지 않아요</p>
        </>
      )}
      {state.error && (
        <>
          <h2>결제되지 않았어요</h2>
          <p className="error">{state.error}</p>
          {params.get('code') && <p className="muted">오류 코드: {params.get('code')}</p>}
        </>
      )}
      {!state.loading && <a className="button-link" href="/">처음으로</a>}
    </div>
  )
}
