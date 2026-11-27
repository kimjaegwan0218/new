// USERS명이 대기열에 줄을 서고, 입장하면 좌석 5개 중 하나(i % 5)를 잡으려고 한다. 좌석마다 성공은 1명이어야 한다.
import http from 'k6/http'
import exec from 'k6/execution'
import { sleep } from 'k6'
import { Counter, Trend } from 'k6/metrics'
import { BASE, USERS, auth, adminToken, userTokens } from './common.js'

const SEATS = 5

export const options = {
  setupTimeout: '10m',
  summaryTrendStats: ['avg', 'p(95)', 'p(99)', 'max'],
  scenarios: { rush: { executor: 'shared-iterations', vus: USERS, iterations: USERS, maxDuration: '5m' } },
}

const holdTime = new Trend('hold_duration', true)
const waitTime = new Trend('queue_wait', true)
const held = new Counter('hold_200')
const taken = new Counter('hold_409')
const failed = new Counter('hold_error')

export function setup() {
  const admin = adminToken()
  const show = http.post(`${BASE}/api/shows`, JSON.stringify({ title: 'loadtest show', startsAt: '2027-01-01T19:00:00', price: 10000, rows: 1, cols: SEATS }), auth(admin)).json()
  const seats = http.get(`${BASE}/api/shows/${show.id}/seats`).json().map((s) => s.id)
  return { showId: show.id, seats, tokens: userTokens(), start: Date.now() }
}

export default function (data) {
  const i = exec.scenario.iterationInTest
  const opts = auth(data.tokens[i])
  const entered = Date.now()
  let status = http.post(`${BASE}/api/shows/${data.showId}/queue`, null, opts).json('status')
  while (status !== 'ALLOWED') {
    sleep(1) // 화면처럼 1초마다 순번을 묻는다
    status = http.get(`${BASE}/api/shows/${data.showId}/queue`, opts).json('status')
  }
  waitTime.add(Date.now() - entered)
  const res = http.post(`${BASE}/api/shows/${data.showId}/seats/${data.seats[i % SEATS]}/hold`, null, opts)
  holdTime.add(res.timings.duration)
  if (res.status === 200) held.add(1)
  else if (res.status === 409) taken.add(1)
  else failed.add(1)
}

export function teardown(data) {
  const seats = http.get(`${BASE}/api/shows/${data.showId}/seats`).json()
  console.log(`RESULT ${JSON.stringify({ seconds: (Date.now() - data.start) / 1000, seats: seats.map((s) => `${s.seatNo}:${s.status}`) })}`)
}
