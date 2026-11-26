---
name: 선착순 쿠폰 · 예매
description: 수량·순번·좌석 상태가 그대로 들여다보이는 동시성 시연 서비스
colors:
  signal-indigo: "#3b5bdb"
  signal-indigo-text: "#ffffff"
  hold-amber: "#f59f00"
  alert-red: "#c92a2a"
  mist-bg: "#f6f7f9"
  panel-white: "#ffffff"
  ink: "#1d2330"
  slate-muted: "#667085"
  hairline: "#e3e6eb"
  night-bg: "#16181d"
  night-panel: "#1f232a"
  night-ink: "#e8eaee"
  night-muted: "#9aa3b2"
  night-hairline: "#313743"
  night-indigo: "#748ffc"
  night-indigo-text: "#10131a"
  night-alert: "#ff8787"
typography:
  headline:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1.6rem"
    fontWeight: 700
    lineHeight: 1.5
  title:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1.1rem"
    fontWeight: 700
    lineHeight: 1.5
  title-sm:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1rem"
    fontWeight: 700
    lineHeight: 1.5
  body:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.5
  body-sm:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "0.9rem"
    fontWeight: 400
    lineHeight: 1.5
  label:
    fontFamily: "system-ui, -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif"
    fontSize: "0.8rem"
    fontWeight: 400
    lineHeight: 1.5
rounded:
  seat: "6px"
  control: "8px"
  card: "12px"
  pill: "999px"
spacing:
  xxs: "4px"
  xs: "8px"
  sm: "12px"
  md: "16px"
  lg: "24px"
  xl: "28px"
  xxl: "40px"
components:
  button-primary:
    backgroundColor: "{colors.signal-indigo}"
    textColor: "{colors.signal-indigo-text}"
    rounded: "{rounded.control}"
    padding: "8px 14px"
  button-default:
    backgroundColor: "{colors.panel-white}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "8px 14px"
  button-link:
    textColor: "{colors.signal-indigo}"
    padding: "4px"
  input:
    backgroundColor: "{colors.mist-bg}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "8px 10px"
  card:
    backgroundColor: "{colors.panel-white}"
    rounded: "{rounded.card}"
    padding: "16px"
  badge:
    backgroundColor: "{colors.signal-indigo}"
    textColor: "{colors.signal-indigo-text}"
    rounded: "{rounded.pill}"
    padding: "1px 8px"
  seat-available:
    backgroundColor: "{colors.panel-white}"
    rounded: "{rounded.seat}"
    size: "30px"
  seat-mine:
    backgroundColor: "{colors.signal-indigo}"
    textColor: "{colors.signal-indigo-text}"
    rounded: "{rounded.seat}"
    size: "30px"
  seat-held:
    backgroundColor: "{colors.hold-amber}"
    rounded: "{rounded.seat}"
    size: "30px"
  seat-reserved:
    backgroundColor: "{colors.hairline}"
    textColor: "{colors.slate-muted}"
    rounded: "{rounded.seat}"
    size: "30px"
---

# Design System: 선착순 쿠폰 · 예매

## Overview

**Creative North Star: "투명한 계기판 (The Glass Dashboard)"**

이 화면은 계기판입니다. 남은 수량, 내 앞의 대기 인원, 좌석 하나하나의 상태처럼 서버 안에서 벌어지는 일이 장식 없이 그대로 보여야 합니다. 바탕은 옅은 회색, 그 위의 흰 패널은 가는 테두리로만 구분합니다. 색은 신호에만 씁니다: 인디고는 "누를 수 있음 / 내 것", 호박색은 "다른 사람이 잡는 중", 빨강은 "실패"입니다.

밀도는 한 줄로 쌓이는 단일 컬럼(최대 720px)입니다. 휴대폰에서도 같은 흐름이 그대로 이어집니다. 글꼴은 운영체제 기본 글꼴(맑은 고딕 포함)을 쓰고, 다크 모드는 `prefers-color-scheme`으로 자동 전환됩니다.

컴포넌트는 **또렷하고 확신 있게** 보입니다. 화면마다 핵심 행동(쿠폰 받기, 예매하기, 결제하기)은 꽉 찬 인디고 버튼 하나뿐이고, 나머지는 테두리 버튼이나 링크로 물러납니다.

**Key Characteristics:**
- 그림자 없이 테두리(1px)와 색면만으로 층을 나눔
- 인디고 하나가 행동과 "내 것"을 동시에 표시
- 상태는 색 + 글자 라벨로 함께 표시 (범례, aria-label)
- 단일 컬럼 720px, 카드 그리드는 200px 이상 자동 채움
- 라이트/다크 토큰 쌍이 자동 전환

## Colors

중립 회색 위에 신호색 세 개만 얹는 절제된 팔레트입니다. 토큰은 `frontend/src/index.css`의 `:root` 변수(`--bg`, `--card`, `--text`, `--muted`, `--line`, `--accent`, `--accent-text`, `--error`)이고, `night-*`는 다크 모드 값입니다.

### Primary
- **시그널 인디고** (`signal-indigo`, 다크: `night-indigo`): 주 버튼, 선택된 탭 밑줄, 진행 막대, 내 좌석, 관리자 배지, 링크, 포커스 링. "누를 수 있다"와 "내 것이다"를 뜻합니다.

### Secondary
- **홀드 앰버** (`hold-amber`): 다른 사람이 5분간 잡아 둔 좌석 하나에만 씁니다. 현재 CSS 변수가 아닌 하드코딩 값이고 다크 모드에서도 같습니다.

### Tertiary
- **알림 레드** (`alert-red`, 다크: `night-alert`): 오류 문구 전용.

### Neutral
- **미스트 바탕** (`mist-bg` / `night-bg`): 페이지 바탕, 입력창 배경.
- **패널 화이트** (`panel-white` / `night-panel`): 카드, 기본 버튼, 목록 행, 빈 좌석.
- **잉크** (`ink` / `night-ink`): 본문 글자.
- **슬레이트 뮤트** (`slate-muted` / `night-muted`): 보조 설명, 비활성 탭, 범례, 푸터.
- **헤어라인** (`hairline` / `night-hairline`): 모든 테두리, 탭 구분선, 무대 띠, 예매 완료 좌석.

### Named Rules
**The One Signal Rule.** 인디고는 행동과 소유에만 씁니다. 장식용 인디고 면이나 제목 색으로 쓰지 않습니다.

**The Paired Token Rule.** 새 색을 추가하면 라이트·다크 두 값을 `:root` 변수로 함께 정의합니다. 홀드 앰버처럼 하드코딩하지 않습니다.

## Typography

**Body Font:** system-ui (with -apple-system, 'Segoe UI', 'Malgun Gothic', sans-serif)

**Character:** 운영체제 글꼴 하나로 모든 역할을 처리합니다. 위계는 크기와 굵기로만 만듭니다.

### Hierarchy
- **Headline** (700, 1.6rem): 앱 제목 하나.
- **Title** (700, 1.1rem): 섹션 제목(h2), 폼 제목.
- **Title-sm** (700, 1rem): 카드 제목(h3).
- **Body** (400, 1rem, line-height 1.5): 기본 문장. 대기열 순번만 1.4rem로 키웁니다.
- **Body-sm** (400, 0.9rem): 보조 설명(`.muted`), 라벨, 개발자 옵션.
- **Label** (400, 0.8rem): 범례, 줄 이름, 무대 띠, 푸터. 배지는 0.75rem, 좌석 번호는 0.7rem.

### Named Rules
**The Number Leads Rule.** 숫자가 답인 곳(남은 수량, 내 앞 인원)은 숫자만 `<strong>`으로 굵게 해 문장 속에서 먼저 읽히게 합니다.

## Layout

- 컨테이너: 단일 컬럼 `max-width: 720px`, 가운데 정렬, 안쪽 여백 24px 16px 48px.
- 리듬: 4px 단위 계열(4, 8, 12, 16, 24, 28, 40). 섹션 간격 28px, 카드 안쪽 16px, 그리드·폼 간격 8~12px.
- 카드 그리드: `repeat(auto-fill, minmax(200px, 1fr))`, 간격 12px. 휴대폰에서는 자연스럽게 1열.
- 폼 줄(`.row`)과 헤더는 `flex-wrap`으로 좁은 화면에서 줄바꿈.
- 좌석 배치도는 가로 스크롤(`overflow-x: auto`)로 어떤 화면 폭에서도 좌석 크기를 유지.
- 로그인 폼만 360px 폭으로 좁힘.
- 별도 미디어쿼리 중단점 없음. 반응형은 wrap과 auto-fill로 처리.

## Elevation & Depth

완전히 평평합니다. 그림자는 하나도 없고, 깊이는 바탕(미스트) → 패널(화이트) 색 차이와 1px 헤어라인 테두리로만 표현합니다.

### Named Rules
**The Hairline Only Rule.** 층 구분은 `1px solid var(--line)`로 합니다. `box-shadow`를 추가하지 않습니다.

## Shapes

부드럽지만 둥글지는 않은 모서리입니다. 카드 12px, 버튼·입력창·목록 행 8px, 무대 띠 6px, 배지는 알약형(999px). 좌석은 위쪽이 더 둥근 의자 모양(`6px 6px 3px 3px`)이라는 점이 유일한 형태 장식입니다.

## Components

### Buttons
- **Shape:** 살짝 둥근 모서리 (8px)
- **Primary:** 시그널 인디고 바탕, 흰 글자, 굵기 600, 안쪽 여백 8px 14px. 화면의 핵심 행동 하나에만.
- **Default:** 패널 화이트 바탕에 헤어라인 테두리.
- **Link:** 테두리·바탕 없이 인디고 글자 (로그아웃, 회원가입 전환, 뒤로 가기).
- **Disabled:** 불투명도 0.5, `not-allowed` 커서. 소진·이미 받음 상태를 글자로도 표시("소진", "받은 쿠폰").
- **Focus:** 2px 인디고 외곽선, 2px 띄움 (버튼, 입력창, select, summary 공통). 호버 상태는 따로 없음.

### Chips (Badge)
- **Style:** 인디고 알약, 0.75rem. "관리자" 표시에만 씁니다.

### Cards / Containers
- **Corner Style:** 12px
- **Background:** 패널 화이트
- **Shadow Strategy:** 없음 (Elevation 참고)
- **Border:** 1px 헤어라인
- **Internal Padding:** 16px. 쿠폰·공연 카드는 세로 flex, 간격 8px.

### Inputs / Fields
- **Style:** 미스트 바탕, 1px 헤어라인, 8px 모서리, 8px 10px 여백. 라벨은 입력창 위에 0.9rem로 쌓음.
- **Focus:** 2px 인디고 외곽선.
- **Error:** 폼 아래 알림 레드 문장(`role="alert"`).

### Navigation
- **Tabs:** 아래 헤어라인 위에 놓인 글자 탭. 비활성은 슬레이트 뮤트, 활성은 잉크 + 굵게 + 2px 인디고 밑줄.

### Seat Map (Signature Component)
30px 정사각 좌석 버튼이 줄 이름(A, B…)과 함께 가운데 정렬로 놓이고, 위에 회색 "무대" 띠가 있습니다. 네 가지 상태: 빈 좌석(화이트), 내 좌석(인디고), 선택 중(앰버), 예매 완료(헤어라인 회색 + 뮤트 글자). 아래 범례가 같은 색을 14px 견본으로 설명합니다.

### Queue Panel
가운데 정렬 카드에 "내 앞에 **N**명"을 1.4rem로 크게, 그 아래 전체 대기 인원과 안내를 뮤트로. `role="status"`로 읽힙니다.

### Developer Options
페이지 아래 `<details>` 접이식 영역. 요약 글자는 뮤트, 내용은 0.9rem. 사용자 흐름과 분리된 개발자 영역입니다.

## Do's and Don'ts

### Do:
- **Do** 새 색은 `index.css`의 `:root`와 다크 모드 블록에 쌍으로 추가하세요.
- **Do** 화면마다 꽉 찬 인디고 버튼은 핵심 행동 하나에만 쓰세요.
- **Do** 상태를 색으로 표시할 때는 글자 라벨(범례, `aria-label`, 버튼 문구)도 함께 주세요.
- **Do** 좁은 화면 대응은 `flex-wrap`, `auto-fill` 그리드, 가로 스크롤로 하세요.
- **Do** 포커스는 2px 인디고 외곽선(2px offset) 규칙을 따르세요.

### Don't:
- **Don't** `box-shadow`나 그라데이션으로 층을 만들지 마세요. 헤어라인과 색면만 씁니다.
- **Don't** 인디고를 장식이나 제목 색으로 쓰지 마세요.
- **Don't** 단일 컬럼 720px 폭을 넘는 다단 레이아웃을 사용자 흐름에 넣지 마세요.
