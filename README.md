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
- [ ] 2. 쿠폰 발급 기본 기능 + 동시 요청 시 초과 발급 버그 재현
- [ ] 3. 동시성 해결 단계별 적용과 성능 비교
- [ ] 4. 로그인, 화면 다듬기
- [ ] 5. 대기열, 좌석 티켓팅 확장
- [ ] 6. k6 부하 테스트 수치, 배포
