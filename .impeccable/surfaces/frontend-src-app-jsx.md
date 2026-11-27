---
version: 1
slug: "frontend-src-app-jsx"
primary_target: "frontend/src/App.jsx"
related_targets: ["frontend/src/ShowsPage.jsx","frontend/src/PaymentResult.jsx","frontend/src/TossCheckout.jsx"]
---

# Surface: 앱 전체 (쿠폰 · 공연 예매 · 결제)

Mode: Operate. 모바일 우선 단일 컬럼, 데스크톱에서도 같은 흐름.
Audience/job: 몰리는 상황에서 쿠폰을 받고 좌석을 예매하는 회원, 그리고 같은 화면으로 동시성 전략을 이해하려는 심사자·학습자.
Constraints: 기존 기능·API·문구 의미 유지, 개발자 옵션 유지, 휴대폰에서 끝까지 동작, 실측 수치만 인용.

## Direction contract

THESIS: 예매 앱을 서울 지하철 안내판처럼 읽힌다. 흐름(대기열 → 입장 → 좌석 → 결제)은 노선, 내 위치는 "지금 여기" 역. 회색 카드 한 장에 인디고 버튼 하나뿐인 기본 앱 화면을 거부한다.
OWN-WORLD: 남색(#0b2a4a 계열) 안내판 머리띠가 셸을 소유, 흰 법랑 패널, 연회색 바탕. 노선 초록이 행동·내 것, 주황은 다른 사람이 잡는 중, 빨강은 실패. 원형 역 번호 배지(C-01, S-03)로 모든 쿠폰·공연을 코드화. 숫자는 크게(tabular), 라벨은 작게. 숫자마다 '왜' 한 줄(주황 왼쪽 줄 설명 박스).
STORY: 회원은 지금 어느 단계에 있고 다음에 무엇을 누르면 되는지 한눈에 안다. 학습자는 숫자 옆 한 줄로 왜 정확히 100장, 1명만인지 이해한다. 행동은 쿠폰 받기, 예매하기, 결제하기.
FIRST VIEWPORT: 상단 남색 띠(앱 이름, 계정, 탭). 공연 화면: 역 배지+공연명, 4역 노선 스테퍼(현재 역 강조), 큰 숫자(내 앞 인원 또는 남은 시간), 왜 설명, 좌석 배치도, 하단 고정 결제 바(초록 버튼). 쿠폰 화면: 코드 배지 카드 그리드, 큰 남은 수량+노선형 진행 막대, 받기 버튼.
FORM: Seoul metro signage, grounded list position 4 of 7, seed:0855fb3140a00228. Raises: 크기 대비 위계(variable-font-specimen), 숫자마다 증거 한 줄(monochrome-product-marketing), 모든 항목 고유 코드(saville-catalog-sleeve).
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

Signature move: 단계 노선 스테퍼(역 원 + 색 선, 지난 구간은 초록 실선, 남은 구간은 회색) — 대기열·좌석·결제 화면 상단, 쿠폰 진행 막대도 같은 선 문법.
