// 쿠폰 100장에 USERS명이 동시에 한 번씩 요청한다. STRATEGY = redis-atomic | db-lock | redis-lock | none
import http from 'k6/http'
import exec from 'k6/execution'
import { Counter, Trend } from 'k6/metrics'
import { BASE, USERS, auth, adminToken, userTokens } from './common.js'

const STRATEGY = __ENV.STRATEGY || 'redis-atomic'
const RATE = Number(__ENV.RATE || 0)

export const options = {
  setupTimeout: '10m',
  summaryTrendStats: ['avg', 'p(95)', 'p(99)', 'max'],
  // 기본: USERS명이 동시에 한 번씩. RATE·DURATION을 주면 그 속도로 계속 보낸다(그래프로 병목을 보기 위한 지속 부하).
  // 지속 부하에서 같은 사람이 다시 요청하면 "이미 받은 쿠폰"(409)이 된다.
  scenarios: RATE
    ? { steady: { executor: 'constant-arrival-rate', rate: RATE, timeUnit: '1s', duration: __ENV.DURATION || '30s', preAllocatedVUs: 1000, maxVUs: 3000 } }
    : { rush: { executor: 'shared-iterations', vus: USERS, iterations: USERS, maxDuration: '5m' } },
}

const issueTime = new Trend('issue_duration', true)
const issued = new Counter('issue_200')
const rejected = new Counter('issue_409')
const failed = new Counter('issue_error')

export function setup() {
  const admin = adminToken()
  const coupon = http.post(`${BASE}/api/coupons`, JSON.stringify({ name: `loadtest ${STRATEGY}`, totalQuantity: 100 }), auth(admin)).json()
  return { couponId: coupon.id, tokens: userTokens(), start: Date.now() }
}

export default function (data) {
  const token = data.tokens[exec.scenario.iterationInTest % data.tokens.length]
  const res = http.post(`${BASE}/api/coupons/${data.couponId}/issue?strategy=${STRATEGY}`, null, auth(token))
  issueTime.add(res.timings.duration)
  if (res.status === 200) issued.add(1)
  else if (res.status === 409) rejected.add(1)
  else failed.add(1)
}

export function teardown(data) {
  const seconds = (Date.now() - data.start) / 1000
  const coupon = http.get(`${BASE}/api/coupons/${data.couponId}`).json()
  // 지속 부하(RATE)의 RPS는 요약의 issue_200 + issue_409 + issue_error 합계를 DURATION으로 나눈다
  console.log(`RESULT ${JSON.stringify({ strategy: STRATEGY, seconds, rps: RATE ? undefined : USERS / seconds, issuedRows: coupon.issuedRows, issuedQuantity: coupon.issuedQuantity })}`)
}
