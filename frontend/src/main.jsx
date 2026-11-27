import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
// 한글 UI 글꼴: 화면에 쓰인 글자 묶음만 내려받는 동적 서브셋
import 'pretendard/dist/web/variable/pretendardvariable-dynamic-subset.css'
import './index.css'
import App from './App.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
