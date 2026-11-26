import { useEffect, useRef, useState } from 'react'

const won = (n) => `${n.toLocaleString()}원`

// 토스페이먼츠 결제위젯 (index.html에서 https://js.tosspayments.com/v2/standard 를 불러온다).
// order = 서버가 만든 주문 { orderId, orderName, amount, clientKey, customerKey }
export default function TossCheckout({ order, onClose }) {
  const [widgets, setWidgets] = useState(null)
  const [error, setError] = useState('')
  const rendered = useRef(null) // 위젯은 한 화면에 한 번만 그릴 수 있다 (React 개발 모드는 effect를 두 번 실행)

  useEffect(() => {
    if (rendered.current === order.orderId) return
    rendered.current = order.orderId
    async function render() {
      try {
        const w = window.TossPayments(order.clientKey).widgets({ customerKey: order.customerKey })
        await w.setAmount({ currency: 'KRW', value: order.amount }) // 금액은 서버가 계산한 값만 쓴다
        await Promise.all([
          w.renderPaymentMethods({ selector: '#payment-method', variantKey: 'DEFAULT' }),
          w.renderAgreement({ selector: '#agreement', variantKey: 'AGREEMENT' }),
        ])
        setWidgets(w)
      } catch (e) {
        setError(e?.message || '결제 화면을 불러오지 못했어요')
      }
    }
    render()
  }, [order])

  const pay = async () => {
    try {
      // 결제창에서 인증이 끝나면 토스가 successUrl(?paymentKey&orderId&amount)로 돌려보낸다.
      await widgets.requestPayment({
        orderId: order.orderId,
        orderName: order.orderName,
        successUrl: `${window.location.origin}/payment/success`,
        failUrl: `${window.location.origin}/payment/fail`,
      })
    } catch (e) {
      setError(e?.message || '결제를 요청하지 못했어요') // 사용자가 결제창을 닫은 경우 등
    }
  }

  return (
    <div className="card checkout">
      <h3>{order.orderName}</h3>
      <p className="muted">테스트 결제예요. 실제로 돈이 나가지 않아요.</p>
      <div id="payment-method" />
      <div id="agreement" />
      {error && <p className="error" role="alert">{error}</p>}
      <div className="row">
        <button className="primary" disabled={!widgets} onClick={pay}>{won(order.amount)} 결제하기</button>
        <button onClick={onClose}>닫기</button>
      </div>
    </div>
  )
}
