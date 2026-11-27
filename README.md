# 선착순 쿠폰 서비스

[![CI](https://github.com/kimjaegwan0218/new/actions/workflows/ci.yml/badge.svg)](https://github.com/kimjaegwan0218/new/actions/workflows/ci.yml)

쿠폰 100장에 수많은 사용자가 동시에 몰려도 **정확히 100장만** 발급되도록 만드는 프로젝트입니다.
동시성 제어(DB 락, Redis 분산락, Redis 원자 연산), 대기열, 부하 테스트 수치를 단계별로 쌓아갑니다.

## 기술 스택
- 백엔드: Java 21, Spring Boot 3, JPA, MySQL, Redis
- 프론트: React (Vite)
- 실행 환경: Docker Compose

## 폴더 구조
```
backend/            Spring Boot API 서버 (포트 8080)
frontend/           React 화면 (포트 5173)
docker-compose.yml  MySQL(3307), Redis(6379)
```

## 실행 방법 (터미널 3개)
1. DB와 Redis 켜기 (Docker Desktop이 켜져 있어야 함)
   ```
   docker compose up -d
   ```
2. 백엔드 실행
   ```
   cd backend
   gradlew.bat bootRun        # 맥/리눅스는 ./gradlew bootRun
   ```
3. 프론트 실행
   ```
   cd frontend
   npm install
   npm run dev
   ```
4. 브라우저에서 http://localhost:5173 을 열면 backend, mysql, redis 모두 "연결됨"이 보여야 합니다.

## 전체를 Docker로 실행하기
Java·Node 없이 Docker만으로 화면·백엔드·MySQL·Redis를 한 번에 띄웁니다.
```
docker compose --profile app up -d --build
```
브라우저에서 http://localhost:8088 을 엽니다. (nginx가 화면을 주고 `/api` 요청은 백엔드 컨테이너로 넘깁니다.)
- `docker compose up -d` 만 하면 지금처럼 MySQL과 Redis만 뜹니다 (개발용).
- 설정은 환경변수로 넣습니다. `.env.example`을 `.env`로 복사해 채우세요 (`.env`는 커밋되지 않음). 비워 두면 개발용 기본값(토스 공개 테스트 키 등)을 씁니다.
- 끄기: `docker compose --profile app down` (데이터는 `mysql-data` 볼륨에 남습니다)

## 로그인과 관리자 계정
- 화면에서 "회원가입"을 누르고 이메일과 8자 이상 비밀번호로 가입하면 바로 로그인됩니다.
- **관리자**: `admin@example.com`으로 가입한 계정이 관리자(ADMIN)가 되어 쿠폰을 만들 수 있습니다.
  다른 이메일을 쓰려면 `backend/src/main/resources/application.yml`의 `app.admin-email`을 바꾸세요.
- 로그인하면 서버가 JWT 토큰(1시간 유효)을 주고, 화면은 이후 요청마다 `Authorization: Bearer 토큰`을 붙입니다.
  1시간이 지나면 다시 로그인해야 합니다 (리프레시 토큰은 아직 없음).
- 운영에 올릴 때는 환경변수 `JWT_SECRET`(32자 이상)을 꼭 따로 설정하세요. 설정 파일의 값은 개발용입니다.

| API | 누가 |
|---|---|
| `POST /api/auth/signup`, `POST /api/auth/login` | 누구나 |
| `GET /api/coupons`, `GET /api/coupons/{id}` | 누구나 |
| `POST /api/coupons` (쿠폰 만들기) | 관리자 |
| `POST /api/coupons/{id}/issue` (받기), `GET /api/me`, `GET /api/me/coupons` | 로그인한 회원 |

## 테스트
```
cd backend
gradlew.bat test
```

## 로드맵
- [x] 1. 뼈대: 백엔드·프론트·DB·Redis 연결
- [x] 2. 쿠폰 발급 기본 기능 + 동시 요청 시 초과 발급 버그 재현
- [x] 3. 동시성 해결 단계별 적용과 성능 비교
- [x] 4. 로그인, 화면 다듬기
- [x] 5. 대기열, 좌석 티켓팅 확장
- [x] 6-1. k6 부하 테스트 수치, Docker로 전체 실행, CI(GitHub Actions)
- [ ] 6-2. 배포

## 2단계 결과: 초과 발급 버그 재현

API: `POST /api/coupons` (만들기), `GET /api/coupons` (목록), `GET /api/coupons/{id}`, `POST /api/coupons/{id}/issue` (받기, 같은 사용자는 한 번만)

| 환경 | 요청 | 쿠폰 수량 | 실제 발급(행 수) | issuedQuantity 숫자 |
|---|---|---|---|---|
| H2 테스트 (`gradlew.bat test`, 32스레드) | 1000명 동시 | 100 | 936 | 100 |
| Docker MySQL (실행 중인 서버에 1000건 동시 요청, 2회) | 1000명 동시 | 100 | 1000 / 1000 | 100 |

**왜 이렇게 되나?** 발급 코드는 "남은 수량을 읽고 → 남았으면 → 1 올리고 저장"을 순서대로 합니다.
그런데 수백 개 요청이 거의 동시에 들어오면, 여러 요청이 아직 아무도 숫자를 올리기 전의 같은 값(예: 37)을 읽습니다.
모두 "아직 남았네"라고 판단해 발급 기록을 남기고, 각자 38을 저장하면서 서로의 결과를 덮어씁니다(lost update).
그래서 숫자 컬럼은 100에서 멈춰 있는데 실제 발급 기록은 100건을 훌쩍 넘습니다. 3단계에서 락과 Redis로 이 문제를 고칩니다.

## 3단계 결과: 세 가지 방법으로 고치고 비교

발급할 때 방식을 고를 수 있습니다: `POST /api/coupons/{id}/issue?strategy=...` (기본값 `redis-atomic`).
화면에서는 아래쪽 "개발자 옵션"을 열면 고를 수 있어요.

측정 방법: 실행 중인 서버(Docker MySQL + Redis)에 쿠폰 100장을 만들고, 서로 다른 1000명이 HTTP로 동시에 요청합니다.
전략마다 3번씩 재서 중앙값을 적었습니다. 내 PC 한 대에서 잰 값이라 절대값보다 **순서와 차이**를 보세요.
(본격적인 HTTP 부하 테스트는 6단계에서 k6로 합니다.)

| 전략 | 발급 수 (100장/1000명) | 걸린 시간 (중앙값) | 장점 | 단점 |
|---|---|---|---|---|
| none (락 없음) | **1000장** (초과 발급) | 14,097ms | 없음 | 틀린 결과. 같은 행 UPDATE가 몰려 오히려 느림 |
| db-lock (비관적 락) | 100장 | 2,440ms | 추가 도구 없이 DB만으로 정확 | 요청이 DB 커넥션을 잡고 줄을 서서, 트래픽이 크면 DB가 병목 |
| redis-lock (Redisson 분산락) | 100장 | 6,187ms | 서버가 여러 대여도 정확. DB 종류와 무관 | 락 획득·해제 왕복 때문에 가장 느림. 락 시간 설정을 잘못하면 위험 |
| redis-atomic (Lua 스크립트) | 100장 | **1,873ms** | 가장 빠름. 실패할 요청은 DB에 가지도 않음 | Redis와 DB 두 곳의 수량을 맞춰야 함 (Redis가 날아가면 복구 필요) |

H2 테스트(`gradlew.bat test`, 32스레드)에서도 순서는 같았습니다: redis-atomic 114ms < db-lock 316ms < redis-lock 2,564ms. 세 전략 모두 정확히 100장이었습니다.

### 각 방법이 하는 일

**db-lock (비관적 락)**: 쿠폰 행을 `SELECT ... FOR UPDATE`로 읽어 "내가 끝낼 때까지 아무도 건드리지 마"라고 잠급니다.
다음 요청은 앞 요청의 트랜잭션이 커밋될 때까지 기다렸다가 바뀐 수량을 읽으므로 덮어쓰기가 사라집니다.
서버가 한 대이거나 트래픽이 크지 않고, Redis 같은 도구를 더 들이고 싶지 않을 때 가장 단순한 선택입니다.

**redis-lock (Redis 분산락)**: DB 대신 Redis에 "쿠폰 1번 락"을 걸고, 락을 잡은 요청만 기존 발급 로직을 실행합니다.
중요한 점은 **DB 커밋이 끝난 뒤에 락을 푼다**는 것입니다. 거꾸로 하면 다음 요청이 커밋 전 값을 읽어 다시 초과 발급됩니다.
서버가 여러 대이고, 하나의 작업을 여러 저장소에 걸쳐 한 번에 한 요청만 실행해야 할 때 씁니다.

**redis-atomic (Redis 원자 연산)**: 락 없이 Lua 스크립트 하나로 "이미 받았나? → 남았나? → 재고 -1, 받은 사람 등록"을 한 번에 처리합니다.
Redis는 스크립트를 한 번에 하나씩 끝까지 실행하므로 중간에 다른 요청이 끼어들 수 없습니다. 통과한 100명만 DB에 기록합니다.
선착순처럼 짧은 시간에 요청이 폭주하고, 대부분이 "소진" 응답을 받는 상황에 가장 잘 맞습니다.

**마지막 안전망**: `issued_coupon` 테이블의 (coupon_id, user_id) 유니크 제약이 어떤 경우에도 같은 사람의 중복 발급을 막습니다 (409 응답).

주의: redis-atomic은 Redis에 따로 재고를 셉니다. 그래서 **한 쿠폰에는 한 가지 방식만** 써야 합니다.
같은 쿠폰에 redis-atomic과 다른 방식을 섞어 쓰면 두 재고가 어긋나 초과 발급될 수 있습니다.

## 5단계 결과: 대기열과 좌석 예매

관리자가 공연을 만들면(줄 수 × 한 줄 좌석 수) A1, A2 … 좌석이 생깁니다. 화면의 "공연 예매" 탭에서 써 볼 수 있어요.

### 대기열은 이렇게 돈다 (Redis)
```
[예매하기 클릭] → 줄 서기: ZSET queue:{공연}:wait 에 (회원, 들어온 시각) 추가. 다시 눌러도 순번 유지 (ZADD NX)
       │            화면은 1초마다 "내 앞에 N명"을 물어본다 (ZRANK)
       ▼
[1초마다 서버] → 줄 맨 앞 50명을 꺼내(ZPOPMIN) 입장권 queue:{공연}:pass:{회원} 발급 (10분 뒤 자동 삭제)
       ▼
[입장권 있음] → 좌석 선택·결제 가능. 입장권이 없으면 403 "대기열을 먼저 통과해 주세요"
```
한 번에 들어오는 인원(`app.queue.batch-size`, 기본 50명/초)을 정해 두면, 몇만 명이 몰려도 DB가 받는 요청은 일정하게 유지됩니다.
쿠폰은 지금 대기열 없이 동작하지만, 같은 QueueService를 쿠폰 발급 앞에 그대로 붙일 수 있습니다.

### 좌석은 왜 락 대신 "조건부 UPDATE"인가
좌석 잡기는 SQL 한 줄입니다:
`UPDATE seat SET 상태=HELD, 잡은사람=나, 만료=지금+5분 WHERE id=? AND (빈 좌석 OR 만료된 HELD)`
DB는 같은 행의 UPDATE를 한 번에 하나씩 처리하므로, 1000명이 동시에 보내도 조건(빈 좌석)을 통과하는 건 첫 번째 한 명뿐이고 나머지는 "바뀐 행 0개"를 받습니다.
쿠폰처럼 "남은 수량을 읽어서 계산"할 필요 없이 "비어 있으면 가져간다"만 하면 되므로, 락을 따로 잡고 풀 필요가 없어 가장 단순하고 빠릅니다.
5분 안에 결제하지 않은 좌석은 만료 시각이 지나는 순간 빈 좌석으로 취급되므로, 정리하는 스케줄러 없이도 결과가 맞습니다.

### 측정
| 상황 | 결과 |
|---|---|
| 1000명이 같은 좌석을 동시에 잡기 (Docker MySQL, 32스레드, 3회) | 3회 모두 **1명만 성공**, 842 / 939 / 1,104ms (중앙값 939ms) |
| 같은 테스트, H2 | 1명 성공, 218~376ms |
| 대기열 200명 | 순번 1~200 중복 없음, 1번 tick 후 앞의 50명만 입장 |

규칙: 한 사람은 한 공연에 4석까지, 선택 후 5분 안에 결제(토스페이먼츠 테스트 결제, 아래 참고).

## 토스 테스트 결제

좌석 결제는 토스페이먼츠 **결제위젯 테스트 모드**로 합니다. 실제로 돈이 나가지 않습니다.

### 흐름
1. **주문 생성** `POST /api/payments/orders {showId, seatIds}`
   서버가 "내가 잡은 좌석인지" 확인하고, 금액(1석 가격 × 좌석 수)을 **서버에서 계산해 저장**합니다. 좌석 선택 시간은 결제용으로 10분으로 늘어납니다.
2. **결제창** 화면이 토스 결제위젯을 띄우고, 사용자가 결제수단을 골라 인증합니다.
3. **successUrl** 토스가 `/payment/success?paymentKey=...&orderId=...&amount=...` 로 돌려보냅니다. (실패/취소는 `/payment/fail?code=...&message=...`)
4. **서버 승인** `POST /api/payments/confirm` → 서버가 확인한 뒤 토스 승인 API(`/v1/payments/confirm`)를 부릅니다.
5. **좌석 확정** 승인되면 좌석을 예매 완료로 바꿉니다. 그 사이 좌석을 잃었다면(선택 시간 초과 후 다른 사람이 가져감) 결제를 바로 취소(환불)합니다.

### 왜 서버가 금액을 다시 확인하나
3번의 주소창 `amount`는 사용자가 마음대로 고칠 수 있습니다. 서버는 1번에서 저장한 금액과 다르면 **토스에 승인 요청을 보내지 않고** 거절합니다.
같은 주문의 승인은 한 번만 처리되도록(READY → IN_PROGRESS 조건부 UPDATE) 막아서, 새로고침·더블클릭으로 두 번 결제되지 않습니다.

### 테스트 결제 해보기
- 관리자가 공연을 만들 때 1석 가격을 정합니다. 좌석을 고르고 "결제하기" → 결제위젯에서 결제수단 선택 → "N원 결제하기".
- 테스트 모드라 실제 청구는 없지만, 카드사 화면(앱 결제/QR 등)은 각 카드사의 테스트 화면이 뜹니다. 결제를 취소하거나 창을 닫으면 실패 화면으로 돌아옵니다.

### 키 설정
지금은 토스 개발자 문서에 공개된 **결제위젯 테스트 키**(`test_gck_docs_…`, `test_gsk_docs_…`)가 기본값입니다.
내 키를 쓰려면 [토스페이먼츠 개발자센터](https://developers.tosspayments.com)에서 결제위젯 연동 키를 받아 환경변수로 넣으세요.

| 환경변수 | 내용 |
|---|---|
| `TOSS_CLIENT_KEY` | 클라이언트 키 (`test_gck_…` / 운영 `live_gck_…`). 브라우저에 공개돼도 되는 키 |
| `TOSS_SECRET_KEY` | 시크릿 키 (`test_gsk_…` / 운영 `live_gsk_…`). **서버에만 두고 절대 커밋하지 않기** |

## 6단계 부하 테스트 결과 (k6)

`load-test/` 폴더의 k6 스크립트로 Docker로 띄운 전체 서비스(`docker compose --profile app`)에 실제 HTTP 요청을 보냈습니다.
1000명의 테스트 계정이 각자 로그인 토큰을 갖고 **동시에 한 번씩** 요청합니다 (k6 가상 사용자 1000명).

측정 환경: Intel i9-10900F(20스레드), RAM 32GB, Windows 10 + Docker Desktop. k6·백엔드·MySQL·Redis가 **모두 PC 한 대**에서 돌았으므로
서로 CPU를 나눠 쓴 값입니다. 절대값보다 전략 사이의 **순서와 차이**를 보세요.

### 쿠폰 100장에 1000명 동시 요청 (전략마다 3회, 중앙값)
| 전략 | 요청 수 | RPS | p95 | p99 | 발급 수 | 에러 |
|---|---|---|---|---|---|---|
| redis-atomic | 1000 | **756** | **1.12s** | **1.16s** | 100 (3회 모두) | 0 |
| db-lock | 1000 | 620 | 1.45s | 1.51s | 100 (3회 모두) | 0 |
| redis-lock | 1000 | 373 | 2.40s | 2.46s | 100 (3회 모두) | 0 |
| none (락 없음, 1회) | 1000 | 85 | 10.97s | 11.45s | **1000 (초과 발급)** | 0 |

- 에러 = 200(발급)·409(소진)가 아닌 응답. 모든 실행에서 0건이었습니다.
- p95가 1초를 넘는 이유: 1000개 요청이 거의 같은 순간에 도착해서 서버(Tomcat 스레드 200개, DB 커넥션 10개) 앞에 줄을 서기 때문입니다. 실제 트래픽처럼 퍼져서 들어오면 훨씬 짧아집니다.
- 락이 없는 쪽이 가장 느린 이유: 1000건 모두 같은 쿠폰 행을 UPDATE하려고 DB 행 잠금에서 기다리기 때문입니다 (결과도 틀림).

### 좌석 5개에 1000명 (대기열 → 좌석 잡기)
| 항목 | 결과 |
|---|---|
| 좌석 잡기 성공 | 5명 (좌석마다 정확히 1명, A1~A5 모두 HELD) / 나머지 995명은 409 |
| 좌석 잡기 응답 p95 / p99 | 8.3ms / 41.5ms |
| 대기열 입장까지 기다린 시간 p95 | 19.2s (초당 50명 입장 → 1000명이 약 20초에 걸쳐 들어옴) |
| 전체 요청 (순번 확인 포함) | 15,460건, 에러 0 |

대기열이 들어오는 인원을 초당 50명으로 고르게 나눠 주기 때문에, 1000명이 몰려도 좌석 API는 수 ms 안에 응답합니다.

### 직접 돌려 보기
```
docker compose --profile app up -d --build
docker run --rm --network new_default -v "${PWD}/load-test:/scripts" grafana/k6 run -e PASSWORD=테스트용비밀번호 -e STRATEGY=redis-atomic /scripts/coupon.js
docker run --rm --network new_default -v "${PWD}/load-test:/scripts" grafana/k6 run -e PASSWORD=테스트용비밀번호 /scripts/ticket.js
```
- 테스트 계정 `lt-1@loadtest.test` ~ `lt-1000@loadtest.test`와 관리자 `loadtest-admin@loadtest.test`를 만들어 씁니다.
  쿠폰·공연을 만들려면 관리자가 필요하므로, 부하 테스트 동안은 `ADMIN_EMAIL=loadtest-admin@loadtest.test`로 백엔드를 띄웠습니다.
- 끝나면 이 계정들과 `loadtest …` 쿠폰·공연을 지우세요 (측정 후 모두 지웠습니다).

## CI
GitHub에 push하거나 PR을 열면 GitHub Actions(`.github/workflows/ci.yml`)가 돌립니다.
- 백엔드: MySQL 8.4·Redis 7.4 컨테이너를 띄우고 `./gradlew test` (PC에서는 H2로 돌던 테스트를 진짜 MySQL에서 확인)
- 프론트: `npm ci` → `npm run lint` → `npm run build`
