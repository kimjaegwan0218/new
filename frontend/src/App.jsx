import { useEffect, useState } from 'react'
import './App.css'

function App() {
  const [health, setHealth] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    fetch('/api/health')
      .then((res) => res.json())
      .then(setHealth)
      .catch(() => setError('백엔드에 연결할 수 없어요. Spring Boot가 켜져 있는지 확인하세요.'))
  }, [])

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
    </main>
  )
}

export default App
