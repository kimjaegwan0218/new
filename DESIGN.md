---
name: 선착순 쿠폰 · 예매
description: 수량·순번·좌석 상태가 그대로 들여다보이는 동시성 시연 서비스
colors:
  band-navy: "#0b2a4a"
  band-text: "#ffffff"
  band-muted: "#b3c2d6"
  route-green: "#00a84d"
  route-off: "#c5ccd6"
  action-green: "#007a3d"
  action-green-text: "#ffffff"
  hold-orange: "#ef7c1c"
  why-bg: "#fff4ea"
  why-line: "#f3c9a3"
  why-ink: "#a2490c"
  alert-red: "#c92a2a"
  platform-bg: "#e9ecf1"
  enamel-white: "#ffffff"
  ink: "#13233a"
  slate-muted: "#55657a"
  hairline: "#d3d9e1"
  night-band: "#07101f"
  night-bg: "#0d1626"
  night-card: "#16223a"
  night-ink: "#e8edf5"
  night-muted: "#9fb0c7"
  night-hairline: "#2a3a55"
  night-route: "#2bc46a"
  night-route-off: "#34445f"
  night-action-text: "#04140b"
  night-hold: "#f59f3a"
  night-why-bg: "#2a1f14"
  night-why-line: "#5c3f22"
  night-why-ink: "#f7b77a"
  night-alert: "#ff8787"
typography:
  figure:
    fontFamily: "Overpass, 'Pretendard Variable', system-ui, sans-serif"
    fontSize: "3rem"
    fontWeight: 800
    lineHeight: 0.9
    letterSpacing: "-0.04em"
    fontFeature: "tnum"
  figure-sm:
    fontFamily: "Overpass, 'Pretendard Variable', system-ui, sans-serif"
    fontSize: "2.6rem"
    fontWeight: 800
    lineHeight: 1
    letterSpacing: "-0.03em"
    fontFeature: "tnum"
  headline:
    fontFamily: "'Pretendard Variable', system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1.35rem"
    fontWeight: 800
    lineHeight: 1.5
  title:
    fontFamily: "'Pretendard Variable', system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1.15rem"
    fontWeight: 800
    lineHeight: 1.5
    letterSpacing: "-0.01em"
  title-sm:
    fontFamily: "'Pretendard Variable', system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1rem"
    fontWeight: 700
    lineHeight: 1.5
  body:
    fontFamily: "'Pretendard Variable', system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.5
  body-sm:
    fontFamily: "'Pretendard Variable', system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.55
  label:
    fontFamily: "'Pretendard Variable', system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "0.75rem"
    fontWeight: 700
    lineHeight: 1.5
  label-en:
    fontFamily: "'Pretendard Variable', system-ui, sans-serif"
    fontSize: "0.65rem"
    fontWeight: 600
    lineHeight: 1.5
    letterSpacing: "0.02em"
  code:
    fontFamily: "Overpass, 'Pretendard Variable', system-ui, sans-serif"
    fontSize: "0.7rem"
    fontWeight: 800
    lineHeight: 1
    letterSpacing: "-0.02em"
    fontFeature: "tnum"
  price:
    fontFamily: "Overpass, 'Pretendard Variable', system-ui, sans-serif"
    fontSize: "1.2rem"
    fontWeight: 700
    lineHeight: 1.5
    fontFeature: "tnum"
rounded:
  stage: "6px"
  seat: "7px 7px 3px 3px"
  control: "8px"
  button: "10px"
  card: "14px"
  pill: "999px"
spacing:
  xxs: "4px"
  xs: "8px"
  sm: "12px"
  md: "16px"
  lg: "24px"
  xl: "32px"
  xxl: "48px"
components:
  button-primary:
    backgroundColor: "{colors.action-green}"
    textColor: "{colors.action-green-text}"
    rounded: "{rounded.button}"
    padding: "9px 14px"
  button-paybar:
    backgroundColor: "{colors.action-green}"
    textColor: "{colors.action-green-text}"
    rounded: "{rounded.button}"
    padding: "13px 24px"
  button-default:
    backgroundColor: "{colors.enamel-white}"
    textColor: "{colors.ink}"
    rounded: "{rounded.button}"
    padding: "9px 14px"
  button-link:
    textColor: "{colors.action-green}"
    padding: "4px"
  input:
    backgroundColor: "{colors.platform-bg}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "9px 10px"
  card:
    backgroundColor: "{colors.enamel-white}"
    rounded: "{rounded.card}"
    padding: "16px"
  band:
    backgroundColor: "{colors.band-navy}"
    textColor: "{colors.band-text}"
    padding: "14px 16px 0"
  tab-active:
    textColor: "{colors.band-text}"
    typography: "{typography.title-sm}"
    padding: "8px 0 10px"
  code-badge:
    backgroundColor: "{colors.enamel-white}"
    textColor: "{colors.ink}"
    typography: "{typography.code}"
    rounded: "{rounded.pill}"
    size: "46px"
  why-box:
    backgroundColor: "{colors.why-bg}"
    textColor: "{colors.ink}"
    typography: "{typography.body-sm}"
    rounded: "{rounded.button}"
    padding: "10px 14px"
  badge:
    backgroundColor: "{colors.action-green}"
    textColor: "{colors.action-green-text}"
    typography: "{typography.label}"
    rounded: "{rounded.pill}"
    padding: "1px 8px"
  seat-available:
    backgroundColor: "{colors.enamel-white}"
    rounded: "{rounded.seat}"
    size: "32px"
  seat-mine:
    backgroundColor: "{colors.action-green}"
    textColor: "{colors.action-green-text}"
    rounded: "{rounded.seat}"
    size: "32px"
  seat-held:
    backgroundColor: "{colors.hold-orange}"
    textColor: "{colors.ink}"
    rounded: "{rounded.seat}"
    size: "32px"
  seat-reserved:
    backgroundColor: "{colors.hairline}"
    textColor: "{colors.slate-muted}"
    rounded: "{rounded.seat}"
    size: "32px"
  paybar:
    backgroundColor: "{colors.enamel-white}"
    padding: "12px 16px 14px"
---

# Design System: 선착순 쿠폰 · 예매

## Overview

**Creative North Star: "서울 지하철 안내판 (The Metro Signboard)"**

이 앱은 지하철 안내판처럼 읽힙니다. 예매 흐름(대기열 → 입장 → 좌석 선택 → 결제)은 하나의 노선이고, 회원의 현재 단계는 "지금 여기" 역입니다. 화면 위는 남색 안내판 머리띠가 차지하고, 그 아래 연회색 승강장 바탕에 흰 법랑 패널이 놓입니다. 노선 초록은 "누를 수 있음 / 지나온 길 / 내 것", 주황은 "다른 사람이 잡는 중", 빨강은 "실패"입니다.

모든 쿠폰과 공연은 원형 역 번호 배지(C-01, S-03)로 코드화되고, 숫자가 답인 곳은 도로 표지판 계열 Overpass로 크게(tabular) 쓰고 라벨은 작게 붙입니다. 숫자 옆에는 따뜻한 주황 톤 '왜' 상자가 한 줄로 그 숫자가 왜 정확한지 설명합니다. 밀도는 휴대폰 우선의 단일 컬럼(최대 720px)이고, 데스크톱에서도 같은 흐름이 이어집니다.

깊이는 평평합니다. 층은 바탕과 패널의 색 차이, 1px 헤어라인으로만 나누고, 그림자는 "지금 여기" 역과 내 좌석의 링 외곽선 두 곳에만 씁니다.

**Key Characteristics:**
- 남색 머리띠가 셸을 소유하고, 공연 상세에서는 같은 남색이 화면 끝까지 펼쳐진 역 띠가 됨
- 4역 노선 스테퍼(한글 역명 + 영문 보조 표기)가 대기열·좌석·결제·결과 화면 상단에 반복
- 쿠폰 진행 막대도 같은 노선 문법(출발역 원, 지금 위치 점, 회색 종착역)
- 숫자는 Overpass 800 tabular, 라벨은 Pretendard 0.75~0.8rem
- 상태는 색 + 글자 라벨로 함께 표시 (범례, aria-label, 버튼 문구)
- 라이트/다크 토큰 쌍이 `:root` 변수로 자동 전환

## Colors

남색·초록·주황 세 신호를 승강장 회색 위에 올린 안내판 팔레트입니다. 토큰은 `frontend/src/index.css`의 `:root` 변수(`--band`, `--route`, `--route-off`, `--accent`, `--hold`, `--why-*`, `--error`, `--bg`, `--card`, `--text`, `--muted`, `--line`)이고, `night-*`는 `prefers-color-scheme: dark` 값입니다.

### Primary
- **노선 초록** (`route-green` / `night-route`): 노선 선의 지나온 구간, 현재 역 원, 역 번호 배지 테두리, 진행 막대, 활성 탭 밑줄, 내 좌석 링, 브랜드 원, 서버 연결 점. "지나온 길·지금 여기"를 뜻합니다.
- **행동 초록** (`action-green` / 다크에서는 `night-route`): 노선 초록보다 한 단계 어두운 글자 대비용 초록. 꽉 찬 주 버튼, 내 좌석 면, 관리자 배지, 링크, 포커스 링. 다크 모드에서는 노선 초록과 같은 값이 되고 글자는 `night-action-text`로 바뀝니다.

### Secondary
- **안내판 남색** (`band-navy` / `night-band`): 상단 머리띠, 공연 상세의 역 띠, 좌석 배치도의 "무대" 띠. 위 글자는 `band-text`, 보조 글자는 `band-muted`.

### Tertiary
- **홀드 주황** (`hold-orange` / `night-hold`): 다른 사람이 잡아 둔 좌석 하나에만.
- **왜 상자 톤** (`why-bg`, `why-line`, `why-ink` / `night-why-*`): 숫자 옆 설명 상자의 바탕, 테두리, 질문 글자. 주황 계열이지만 홀드 신호와는 채도로 구분합니다.
- **알림 레드** (`alert-red` / `night-alert`): 오류 문구와 끊긴 서버 점.

### Neutral
- **승강장 바탕** (`platform-bg` / `night-bg`): 페이지 바탕, 입력창 배경.
- **법랑 화이트** (`enamel-white` / `night-card`): 카드, 노선 스테퍼 판, 기본 버튼, 목록 행, 빈 좌석, 결제 바.
- **잉크** (`ink` / `night-ink`): 본문 글자.
- **슬레이트 뮤트** (`slate-muted` / `night-muted`): 보조 설명, 역 이름(지나지 않은 역), 범례, 푸터.
- **헤어라인** (`hairline` / `night-hairline`): 모든 1px 테두리, 예매 완료 좌석 면.
- **꺼진 노선** (`route-off` / `night-route-off`): 아직 가지 않은 노선 구간, 진행 막대 바탕, 좌석 테두리, 스크롤바.

### Named Rules
**The Line Color Rule.** 초록은 노선과 행동에만 씁니다. 지나온 길, 지금 역, 누를 버튼, 내 것. 장식 면이나 제목 색으로 쓰지 않습니다.

**The Other Person Rule.** 주황 면은 "남이 잡는 중"인 좌석에만 씁니다. 설명 상자는 옅은 `why-*` 톤으로 물러나 신호와 섞이지 않게 합니다.

**The Paired Token Rule.** 새 색은 라이트·다크 두 값을 `:root` 변수로 함께 정의합니다. 하드코딩하지 않습니다.

## Typography

**Display Font:** Overpass (700~800, 라틴·숫자·₩ 범위만 로컬 woff2로 서브셋)
**Body Font:** Pretendard Variable (with system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif)

**Character:** 한글은 Pretendard 한 서체가 모든 역할을 맡고, 숫자와 코드만 도로 표지판 계열 Overpass로 바꿔 안내판의 번호판처럼 읽히게 합니다. 위계는 크기 대비(3rem 숫자 대 0.8rem 라벨)와 굵기로 만듭니다. 줄바꿈은 `word-break: keep-all`.

### Hierarchy
- **Figure** (Overpass 800, 3rem, line-height 0.9, -0.04em, tabular): 공연 화면의 큰 숫자(내 앞 인원, 남은 시간, 남은 빈 좌석).
- **Figure-sm** (Overpass 800, 2.6rem, line-height 1): 쿠폰 카드의 남은 수량.
- **Headline** (800, 1.35rem): 공연 상세 제목.
- **Title** (800, 1.15rem): 앱 이름, 섹션 제목(h2).
- **Title-sm** (700, 1rem): 카드 제목(h3).
- **Body** (400, 1rem, 1.5): 기본 문장.
- **Body-sm** (400, 0.875rem, 1.55): 보조 설명, 라벨, 왜 상자 본문.
- **Label** (700, 0.75rem): 노선 역 이름, 배지, 범례, 무대 띠. 숫자 옆 설명은 0.8rem.
- **Label-en** (600, 0.65rem, 0.02em): 역 이름 아래 영문 보조 표기(Queue, Entry, Seats, Payment).
- **Code** (Overpass 800, 0.7rem, tabular): 역 번호 배지 안의 C-01, S-03.
- **Price** (Overpass, 1.2rem, tabular): 결제 바의 금액.

### Named Rules
**The Number Plate Rule.** 숫자가 답인 곳은 Overpass 800 tabular로 크게 쓰고, 바로 옆에 굵은 라벨 한 줄과 뮤트 설명을 작게 붙입니다.

**The Bilingual Station Rule.** 노선의 역 이름은 한글이 주, 영문이 아래 작은 보조 표기입니다. 영문은 스크린리더에서 숨깁니다(`aria-hidden`).

## Layout

- 컨테이너: 단일 컬럼 `max-width: 720px`, 가운데 정렬, 안쪽 여백 8px 16px 48px. 머리띠 안쪽과 푸터도 같은 720px 축.
- 머리띠와 역 띠는 화면 끝까지 펼치고, 내용만 720px 축에 맞춥니다(`calc(50vw - 344px)` 안쪽 여백). 가로 넘침은 `body { overflow-x: clip }`.
- 리듬: 4px 계열(4, 8, 12, 16, 24, 32, 48). 섹션 간격 32px, 카드 안쪽 16px, 그리드·폼 간격 8~12px.
- 카드 그리드: `repeat(auto-fill, minmax(220px, 1fr))`, 간격 12px. 휴대폰에서는 1열.
- 결제 바는 화면 아래 고정, 내용은 같은 720px 축. 결제 바가 있을 때 푸터 아래 여백 110px.
- 중단점은 하나(480px): 좌석을 26×28px로 줄여 한 줄 10석이 휴대폰에서 가로 스크롤 없이 들어오게 합니다. 그 외 반응형은 `flex-wrap`과 `auto-fill`.
- 로그인 폼만 360px 폭.

## Elevation & Depth

평평합니다. 깊이는 승강장 바탕 → 법랑 패널의 색 차이와 1px 헤어라인, 그리고 남색 띠의 면으로만 만듭니다. 그림자 대신 쓰는 `box-shadow`는 두 곳의 링 외곽선뿐이고, 둘 다 떠 있는 층이 아니라 "여기·내 것"을 가리키는 표시입니다.

### Shadow Vocabulary
- **현재 역 링** (`box-shadow: 0 0 0 4px var(--card), 0 0 0 6px var(--route)`): 노선 스테퍼의 지금 역 원.
- **내 좌석 링** (`box-shadow: 0 0 0 2px var(--card), 0 0 0 4px var(--route)`): 내가 잡은 좌석.

### Named Rules
**The Ring Not Lift Rule.** 층 구분은 `1px solid var(--line)`로 합니다. `box-shadow`는 흐림 없는 링 외곽선으로 위치·소유를 가리킬 때만 쓰고, 떠 보이게 하는 그림자나 그라데이션은 쓰지 않습니다.

## Shapes

둥근 법랑 판과 원형 역 표시의 조합입니다. 카드와 노선 판 14px, 버튼·목록 행·왜 상자 10px, 입력창 8px, 무대 띠 6px. 역 원, 역 번호 배지, 브랜드 원, 진행 막대 끝점, 배지는 모두 완전한 원(999px / 50%). 좌석은 위가 더 둥근 의자 모양(`7px 7px 3px 3px`). 노선 선과 진행 막대는 6px 두께의 모서리 없는 직선이고, 활성 탭 밑줄은 4px 초록 선입니다.

## Components

### Buttons
- **Shape:** 둥근 모서리 (10px)
- **Primary:** 행동 초록 바탕, 흰 글자, 굵기 800, 9px 14px. 화면의 핵심 행동 하나(쿠폰 받기, 예매하기, 결제하기)에만. 결제 바에서는 13px 24px, 1rem.
- **Hover:** 주 버튼은 바탕을 검정 14% 섞어 어둡게, 기본 버튼은 테두리를 뮤트로. 0.15s ease-out.
- **Default:** 법랑 화이트 바탕, 헤어라인 테두리.
- **Link:** 테두리·바탕 없이 초록 글자 600. 머리띠 위에서는 흰 글자 + 밑줄(3px 띄움).
- **Disabled:** 불투명도 0.45, `not-allowed` 커서. 소진·이미 받음 상태는 문구로도 표시.
- **Focus:** 2px 초록 외곽선, 2px 띄움 (버튼, 입력창, select, summary, 링크 공통). 머리띠 위 탭은 흰 외곽선.

### Chips
- **관리자 배지:** 행동 초록 알약, 0.75rem 700.
- **왜 상자 칩:** 법랑 화이트 알약에 `why-line` 테두리, 0.75rem 700. "1초에 50명 입장"처럼 실측 수치 하나를 담습니다.

### Cards / Containers
- **Corner Style:** 14px
- **Background:** 법랑 화이트
- **Shadow Strategy:** 없음 (Elevation 참고)
- **Border:** 1px 헤어라인
- **Internal Padding:** 16px. 쿠폰 카드는 세로 flex 간격 12px, 받기 버튼은 아래에 붙음.

### Inputs / Fields
- **Style:** 승강장 바탕, 1px 헤어라인, 8px 모서리, 9px 10px. 라벨은 위에 0.875rem로 쌓음.
- **Focus:** 2px 초록 외곽선, 2px 띄움.
- **Error:** 알림 레드 문장(`role="alert"`).

### Navigation
- **머리띠:** 남색 띠 안에 브랜드 원(흰 원 + 5px 초록 테두리)과 앱 이름(800, 1.15rem), 오른쪽에 계정과 로그아웃 링크. 아래 탭 줄.
- **Tabs:** 띠 위 글자 탭. 비활성은 `band-muted` 600, 활성은 흰 글자 800 + 4px 초록 밑줄. 호버 시 흰 글자.

### Route Stepper (Signature Component)
법랑 판(14px, 헤어라인) 안에 네 역(대기열 Queue / 입장 Entry / 좌석 선택 Seats / 결제 Payment)이 같은 폭으로 놓이고, 역 사이를 6px 노선 선이 잇습니다. 지나온 역은 초록 테두리 원과 초록 선, 지금 역은 30px 꽉 찬 초록 원 + 링 외곽선 + 잉크 800 글자(`aria-current="step"`), 남은 역은 회색 테두리 원과 회색 선. 선 색은 0.4s, 원 크기는 0.35s `cubic-bezier(0.16, 1, 0.3, 1)`로 바뀌고, 동작 줄이기 설정에서는 전환을 끕니다. 대기열·좌석·결제 화면과 결제 결과 화면에서 같은 부품을 씁니다.

### Coupon Meter
노선 문법을 그대로 쓴 진행 막대입니다. 6px 회색 선 위에 초록 채움, 왼쪽 끝에 초록 테두리 출발역 원(16px), 오른쪽 끝에 회색 테두리 종착역 원, 지금 위치(`--p`)에 10px 초록 점.

### Station Code Badge
46px 원, 4px 초록 테두리, 가운데 Overpass 0.7rem 800 코드(C-01, S-03). 모든 쿠폰·공연 제목 앞에 붙고, `aria-label`로 "쿠폰 번호 C-01"처럼 읽힙니다. 남색 역 띠 위에서는 흰 바탕.

### Station Band
공연 상세 맨 위, 머리띠 바로 아래에 화면 끝까지 이어지는 남색 띠. 뒤로 가기 링크, 역 번호 배지 + 공연명(1.35rem), 뮤트 설명이 들어갑니다. 머리띠와는 14% 흰 선 하나로 나뉩니다.

### Figure + Why
큰 숫자(Figure)와 오른쪽 굵은 라벨·뮤트 설명이 한 줄로 아래 정렬되고, 바로 아래 왜 상자가 옵니다. 왜 상자는 `why-bg` 바탕, 1px `why-line` 테두리, 10px 모서리, 첫 줄은 `why-ink` 800 질문 + 칩, 다음 줄은 한 문장 설명.

### Seat Map
법랑 카드 안 위쪽에 남색 "무대" 띠(최대 280px), 아래로 줄 이름(A, B…)과 32px 좌석 버튼이 가운데 정렬. 네 상태: 빈 좌석(화이트 + 회색 테두리, 호버 시 초록 테두리), 내 좌석(행동 초록 + 링), 선택 중(홀드 주황), 예매 완료(헤어라인 회색 + 뮤트 글자). 아래 범례가 12px 견본과 글자로 같은 상태를 설명하고, 각 좌석은 `aria-label`로 상태를 읽습니다.

### Pay Bar
좌석을 잡으면 화면 아래 고정되는 법랑 바. 위 1px 헤어라인, 왼쪽에 좌석 목록(0.8rem 뮤트)과 Overpass 금액, 오른쪽에 큰 주 버튼. 안전 영역(`env(safe-area-inset-bottom)`)만큼 아래 여백을 더합니다.

### Developer Options
페이지 아래 `<details>` 접이식 영역. 점선 헤어라인 테두리, 10px 모서리, 요약 글자는 뮤트 600. 사용자 흐름과 분리된 개발자 영역입니다.

## Do's and Don'ts

### Do:
- **Do** 새 색은 `index.css`의 `:root`와 다크 모드 블록에 쌍으로 추가하세요.
- **Do** 단계가 있는 흐름에는 노선 스테퍼를, 진행률에는 노선형 진행 막대를 쓰세요. 새 선 모양을 만들지 마세요.
- **Do** 숫자가 답인 곳은 Overpass 800 tabular로 크게, 라벨은 작게 붙이고, 필요하면 실측 수치 하나를 담은 왜 상자를 바로 아래에 두세요.
- **Do** 새 쿠폰·공연 같은 항목에는 역 번호 배지(접두사 + 두 자리 번호)를 붙이세요.
- **Do** 화면마다 꽉 찬 초록 버튼은 핵심 행동 하나에만 쓰세요.
- **Do** 상태를 색으로 표시할 때는 글자 라벨(범례, `aria-label`, 버튼 문구)도 함께 주세요.
- **Do** 포커스는 2px 외곽선(2px offset) 규칙을 따르세요. 남색 위에서는 흰색입니다.
- **Do** 움직임은 `cubic-bezier(0.16, 1, 0.3, 1)` 감속 곡선을 쓰고, `prefers-reduced-motion`에서 끄세요.

### Don't:
- **Don't** 흐린 그림자나 그라데이션으로 층을 만들지 마세요. 헤어라인과 색면만 쓰고, `box-shadow`는 위치·소유를 가리키는 링 외곽선에만 씁니다.
- **Don't** 초록을 장식 면이나 제목 색으로 쓰지 마세요.
- **Don't** 주황 면을 "남이 잡는 중" 이외의 뜻으로 쓰지 마세요.
- **Don't** 단일 컬럼 720px 폭을 넘는 다단 레이아웃을 사용자 흐름에 넣지 마세요.
