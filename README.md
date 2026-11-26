# 선착순 쿠폰 서비스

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

## 테스트
```
cd backend
gradlew.bat test
```

## 로드맵
- [x] 1. 뼈대: 백엔드·프론트·DB·Redis 연결
- [x] 2. 쿠폰 발급 기본 기능 + 동시 요청 시 초과 발급 버그 재현
- [ ] 3. 동시성 해결 단계별 적용과 성능 비교
- [ ] 4. 로그인, 화면 다듬기
- [ ] 5. 대기열, 좌석 티켓팅 확장
- [ ] 6. k6 부하 테스트 수치, 배포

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
