<div align="center">

# LEEN

K-뷰티 브랜드가 해외 뷰티 크리에이터를 근거와 함께 찾고,<br>
협업 조건 12가지를 빠짐없이 정리해 확정까지 가도록 돕는 웹 서비스입니다.

<p>
  <a href="https://creator-collab-ten.vercel.app"><img alt="서비스 상태" src="https://img.shields.io/website?url=https%3A%2F%2Fcreator-collab-ten.vercel.app&label=service&up_message=online&down_message=offline"></a>
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white">
  <img alt="Spring Boot 3.5" src="https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white">
  <img alt="React 19" src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black">
  <img alt="Vite" src="https://img.shields.io/badge/Vite-646CFF?logo=vite&logoColor=white">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-Supabase-4169E1?logo=postgresql&logoColor=white">
  <img alt="Vercel" src="https://img.shields.io/badge/Frontend-Vercel-000000?logo=vercel&logoColor=white">
  <img alt="Render" src="https://img.shields.io/badge/Backend-Render-46E3B7?logo=render&logoColor=black">
</p>

**[서비스 바로가기](https://creator-collab-ten.vercel.app)** &nbsp;&nbsp;&nbsp; [작업 규칙](CONTRIBUTING.md) &nbsp;&nbsp;&nbsp; [디자인 기준](docs/design-system.md)

<img src="docs/screens/landing.png" alt="LEEN 첫 화면" width="900">

</div>

> 크리에이터 정보는 YouTube 공개 데이터이고, 화면의 메일은 지어낸 예시입니다.

## 목차

1. [왜 만들었나](#왜-만들었나)
2. [주요 기능](#주요-기능)
3. [빠르게 실행하기](#빠르게-실행하기)
4. [기술 구성](#기술-구성)
5. [시스템 구조](#시스템-구조)
6. [동작 방식](#동작-방식)
7. [환경변수와 배포](#환경변수와-배포)
8. [폴더 구성](#폴더-구성)
9. [데이터 출처와 한계](#데이터-출처와-한계)
10. [문의](#문의)

## 왜 만들었나

해외 크리에이터와 협업하려면 채널을 하나씩 열어 보고, 메일을 여러 번 주고받아야 합니다. 그 사이 보수는 정했지만 게시일, 정산일, 광고 재사용 권한이 빠진 채로 진행되는 경우가 많습니다.

LEEN은 이 일을 두 메뉴로 나눴습니다.

| 메뉴 | 언제 쓰나 | 하는 일 |
|---|---|---|
| **크리에이터 찾기** | 캠페인을 시작할 때 한 번 | 조건에 맞는 크리에이터를 추천받고, 담은 후보를 비교해 연락할 사람을 고릅니다 |
| **협업 관리** | 연락하는 동안 매일 | 사람별로 메일을 주고받으며 조건 12가지를 채우고, 확정하면 할 일이 생깁니다 |

## 주요 기능

### 크리에이터 찾기

| 추천받기 `/recommend` | 후보 고르기 `/shortlist` |
|---|---|
| ![추천받기](docs/screens/recommend.png) | ![후보 고르기](docs/screens/compare.png) |
| 제품, 국가, 예산, 목적을 고르면 실제 유튜브 데이터로 잘 맞는 채널을 3곳에서 100곳까지 원하는 만큼 점수와 근거 영상과 함께 보여 줍니다. | 담은 후보를 캠페인별로 모읍니다. 순위표로 비교하고, 메모를 남기고, 엑셀로 내보냅니다. |

### 협업 관리

메신저처럼 왼쪽에 연락 중인 사람, 오른쪽에 그 사람과 주고받은 메일이 한 화면에 나옵니다.

| 첫 제안 정하기 `/work/{id}` | 메일 대화 | 확정과 할 일 |
|---|---|---|
| ![첫 제안 정하기](docs/screens/work.png) | ![메일 대화](docs/screens/conversation.png) | ![확정](docs/screens/confirmed.png) |
| 첫 메일을 쓰기 전에 제품, 홍보 영상 링크, 제안 가격을 정합니다. 가격은 채널의 추정 단가로 미리 채워 두고, 제품 정보는 같은 캠페인의 다른 후보에게도 그대로 들어갑니다. | 정한 제안으로 크리에이터 나라 말로 첫 메일을 써 주고 Gmail로 엽니다. 받은 답장을 붙여넣으면 조건이 정리되고, 이미 답한 조건은 다시 묻지 않습니다. 거절한 조건은 불가로 표시합니다. | 보수, 콘텐츠, 게시일, 정산일, 광고 재사용을 적어 확정하면 날짜에 맞춘 할 일 다섯 개가 생깁니다. |

**답장 바로 확인** `/work/check`: 후보를 담지 않고 메일 하나만 붙여넣어 조건 12가지를 바로 확인합니다.

로그인 없이도 추천받기와 답장 바로 확인은 쓸 수 있습니다. 후보 담기부터는 로그인이 필요합니다.

## 빠르게 실행하기

필요한 것: JDK 17 이상, Node.js 20 이상. Maven은 `mvnw`가 내려받습니다.

```bash
# 1. 백엔드 (http://localhost:8080)
#    DB 설정이 없으면 H2 메모리 DB로 켜집니다
cd backend
./mvnw spring-boot:run
```

이 저장소에는 유튜브 데이터가 들어 있지 않습니다. 크리에이터 추천까지 써 보려면 YouTube Data API 키를 넣고 한 번 모아 주세요. 할당량은 약 3,000 단위를 씁니다.

```bash
cd backend
YOUTUBE_API_KEY=발급받은키 LEEN_YOUTUBE_REFRESH=true ./mvnw spring-boot:run
```

```bash
# 2. 프론트 (http://localhost:5173)
#    /api 요청은 8080으로 넘어갑니다
cd frontend
npm install
npm run dev
```

로그인까지 쓰려면 `frontend/.env.local`에 `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY`를, 백엔드 환경변수에 `SUPABASE_URL`을 넣습니다. 값이 없으면 로그인 메뉴가 숨겨지고 추천받기와 답장 바로 확인만 보입니다.

### 테스트

```bash
cd backend
./mvnw test
```

테스트 50개가 추천 점수와 쿼리 횟수, 유튜브 스냅숏 저장, 영상 분류, 조건 분석, 로그인 토큰 검증, 후보 담기와 동시 수정, 대화와 확정 API를 검사합니다.

## 기술 구성

| 부분 | 사용한 것 | 배포 |
|---|---|---|
| 백엔드 | Java 17, Spring Boot 3.5, Spring Data JPA, Flyway, Spring Security (JWT 리소스 서버), Apache POI | Render (Docker) |
| 프론트 | React 19, Vite, React Router, supabase-js, lucide-react | Vercel |
| DB | PostgreSQL (Supabase). 로컬과 테스트는 H2를 PostgreSQL 모드로 씁니다 | Supabase |
| 로그인 | Supabase Auth 이메일 링크. 서버는 토큰만 검증합니다 | Supabase |
| 데이터 | YouTube Data API v3로 모은 공개 채널 90개와 최근 영상. 미국, 일본, 동남아 채널이 중심입니다. 운영 서버는 매주 월요일 새로 받습니다 | 운영 DB |

프론트에서 `/api`로 보내는 요청은 Vercel이 Render 서버로 넘깁니다 (`frontend/vercel.json`).

## 시스템 구조

```mermaid
flowchart LR
    user["사용자<br/>브라우저"]

    subgraph vercel["Vercel"]
        fe["React 프론트<br/>Vite 빌드"]
    end

    subgraph render["Render"]
        be["Spring Boot API<br/>Docker"]
    end

    subgraph supabase["Supabase"]
        auth["Auth<br/>이메일 링크 로그인"]
        db[("PostgreSQL")]
    end

    yt["YouTube Data API v3"]
    snap["유튜브 스냅숏<br/>youtube-snapshot.json"]
    llm["Claude API<br/>선택"]
    gmail["Gmail<br/>사용자가 직접 보냄"]

    user --> fe
    fe -- "/api 요청을 넘김" --> be
    fe -- "로그인" --> auth
    auth -. "JWT 발급" .-> fe
    be -- "JWT 검증" --> auth
    be -- "JPA, Flyway" --> db
    snap -- "서버 시작 시 적재" --> be
    yt -. "새로 모을 때만" .-> be
    be -. "LEEN_MODE=llm일 때" .-> llm
    fe -. "메일 초안 열기" .-> gmail
```

| 흐름 | 설명 |
|---|---|
| 화면 | 사용자는 Vercel에 올린 React 화면만 봅니다. `/api` 요청은 Vercel이 Render 서버로 넘기므로 브라우저는 한 주소만 씁니다. |
| 로그인 | Supabase Auth가 이메일 링크로 로그인시키고 JWT를 줍니다. Spring 서버는 이 토큰을 검증만 하고, 사용자 ID로 데이터를 나눕니다. |
| 데이터 | 서버가 켜질 때 유튜브 스냅숏을 DB에 넣습니다. `LEEN_YOUTUBE_REFRESH=true`이고 키가 있으면 YouTube Data API로 새로 모읍니다. |
| 조건 분석 | 기본은 규칙 기반이고, `LEEN_MODE=llm`일 때만 Claude API를 씁니다. 실패하면 규칙 기반으로 돌아갑니다. |
| 메일 | LEEN은 메일을 직접 보내지 않습니다. 초안을 Gmail로 열어 주고, 사용자가 보낸 뒤 기록합니다. |

## 동작 방식

### 추천 점수

머신러닝 대신 항목별 점수를 더합니다. 그래서 왜 추천됐는지 점수표와 근거 영상으로 그대로 설명할 수 있습니다. 최근 영상의 40% 이상이 뷰티 영상인 채널만 후보로 봅니다.

| 항목 | 배점 | 계산 |
|---|---|---|
| 분야 일치 | 35점 | 최근 영상 중 요청한 분야 영상 비율 (50% 이상이면 만점) |
| 국가 일치 | 30점 | 채널 등록 국가가 같으면 30점, 국가 정보가 없고 영상 언어가 맞으면 20점 |
| 예산 적합 | 20점 | 추정 단가가 예산 안이면 20점, 30% 초과까지는 8점 |
| K-뷰티 이력 | 10점 | K-뷰티 브랜드 광고 1번에 4점, 광고가 아닌 언급 1번에 2점 |
| 목적 보너스 | 5점 | 알리기가 목적이면 구독자 대비 조회수, 판매가 목적이면 광고 경험 |

쿼리는 두 번만 나갑니다. 계정마다 따로 읽으면 30명 기준 90번이 넘게 나가는 N+1 문제가 생기는데, `RecommendServiceTest`가 이 횟수를 검사합니다.

### 협업 조건 12가지

메일 한 통을 제품, 협업 방식, 국가와 판매 채널, 콘텐츠 형식과 수량, 게시 일정, 보수, 샘플 발송, 필수 포함 내용, 금지 표현과 광고 표기, 2차 활용 권한, 정산 방식과 시점, 성과 공유로 나눕니다.

1. 기본은 규칙 기반입니다. 조건마다 한국어와 영어 키워드가 있고, 키워드가 들어간 첫 문장을 근거로 잡습니다.
2. 근거가 없으면 **아직**, "검토 중", "maybe", "?" 같은 표현이 있으면 **다시 확인**, 나머지는 **정해짐**입니다. 게시 일정은 "sometime", "next month"처럼 날짜가 모호해도 다시 확인으로 둡니다.
3. `LEEN_MODE=llm`이고 키가 있으면 Claude API로 나눕니다. AI가 원문에 없는 문장을 근거로 대면 정해짐을 다시 확인으로 낮추고, 호출이 실패하면 규칙 기반으로 돌아갑니다.
4. 대화에서는 크리에이터 답장만 오래된 것부터 겹칩니다. 새 답장에서 언급한 조건만 이전 값을 덮습니다. 그래서 "next month"라고 했다가 "March 14"로 정하면 게시 일정이 정해짐으로 바뀝니다.

### 데이터 모델

`backend/src/main/resources/db/migration`의 SQL이 스키마의 기준입니다. JPA는 엔티티와 테이블이 맞는지 검사만 합니다 (`ddl-auto=validate`).

| 묶음 | 테이블 | 내용 |
|---|---|---|
| 수집 데이터 | `collection_run`, `creator`, `creator_account`, `content`, `brand`, `content_brand`, `account_category_stat` | 크리에이터, 플랫폼 계정, 최근 영상, 영상에 나온 브랜드, 분야별 요약 |
| 추천받기 | `campaign`, `recommendation` | 사용자가 고른 조건과 그때의 추천 결과 |
| 후보 고르기 | `shortlist_item`, `note` | 담은 후보, 상태와 우선순위, 메모. 두 사람이 동시에 고치면 한쪽은 409를 받습니다 (`@Version`) |
| 메일 대화 | `message`, `condition_check`, `condition_item` | 주고받은 메일과 메일마다 나눈 12가지 조건 |
| 확정 | `agreement`, `task` | 합의한 조건과 할 일 |

모든 업무 데이터는 로그인한 사용자 ID로 거릅니다. 다른 사람의 후보 번호를 넣어도 404가 나옵니다.

## 환경변수와 배포

키와 비밀번호는 코드나 깃에 올리지 않고 Render와 Vercel 대시보드에만 넣습니다.

| 어디 | 이름 | 내용 |
|---|---|---|
| Render | `DB_URL`, `DB_USER`, `DB_PASSWORD` | Supabase PostgreSQL 접속 정보 (JDBC 주소) |
| Render | `SUPABASE_URL` | Supabase 프로젝트 주소. 공개키로 로그인 토큰을 검증합니다 |
| Render | `SUPABASE_JWT_SECRET` | 예전 방식(HS256) 프로젝트일 때만 넣습니다 |
| Render | `CORS_ORIGINS` | 프론트 주소 |
| Render | `LEEN_MODE`, `ANTHROPIC_API_KEY` | 조건 분석을 AI로 할 때만 넣습니다 |
| Render | `YOUTUBE_API_KEY`, `LEEN_YOUTUBE_REFRESH` | 서버가 켜질 때 유튜브에서 새로 모을 때만 넣습니다 (할당량 약 3,000 사용) |
| Vercel | `VITE_SUPABASE_URL`, `VITE_SUPABASE_ANON_KEY` | 로그인 화면용 공개 값 |

Render 무료 서버는 15분 동안 요청이 없으면 잠들고, 깨는 데 1분쯤 걸립니다. 발표 전에는 주소를 한 번 열어 두세요.

## 폴더 구성

| 경로 | 내용 |
|---|---|
| `backend/.../controller` | API 창구. 추천, 조건 분석, 후보, 대화 |
| `backend/.../service` | 추천 점수, 조건 분석기, 후보와 대화 처리, 엑셀 만들기, 스냅숏 불러오기 |
| `backend/.../youtube` | 유튜브 수집기와 스냅숏 형식 |
| `backend/.../domain`, `repository` | 엔티티와 조회 |
| `frontend/src/pages` | 랜딩, 추천받기, 후보 고르기, 진행 중, 메일 대화, 답장 바로 확인, 로그인 |
| `frontend/src/components` | 섹션 탭, 후보 카드, 조건표, 메일 초안 등 |
| `frontend/src/index.css` | 디자인 토큰과 전체 스타일 |
| `docs/design-system.md` | 색, 글씨, 간격, 모서리, 아이콘, 움직임, 문구 기준 |
| `docs/screens` | README에 쓰는 화면 캡처 |

## 데이터 출처와 한계

- 크리에이터 정보는 YouTube API 서비스로 모은 공개 데이터입니다. YouTube 개발자 정책에 따라 모은 데이터는 저장소에 올리지 않고, 운영 서버에서 30일 안에 새로 받습니다. 인스타그램은 수집하지 않고, 채널 설명에 적힌 링크만 보여 줍니다.
- 추정 단가는 평균 조회수로 계산한 값이라 실제 견적과 다를 수 있습니다.
- 화면의 메일 예시는 지어낸 내용입니다. LEEN은 메일을 직접 보내지 않고, 사용자가 Gmail에서 보낸 뒤 기록합니다.

## 문의

버그나 제안은 [GitHub 이슈](https://github.com/MinhaKim02/leen/issues)로 남겨 주세요. 메일 문의는 서비스 아래쪽의 문의하기 버튼을 쓰면 됩니다.

## 라이선스

[MIT](LICENSE)

---

인터넷 쇼핑몰 구축과 창업 수업 기말 프로젝트 (2026년 12월)<br>
개발: 김민하 (1인 개발)
