# 작업 규칙


## 1. 작업 순서

1. **이슈** 먼저 만든다. 템플릿(기능, 버그, 디자인) 중 하나를 고르고 라벨을 단다.
2. **브랜치**를 main에서 딴다. 이름은 `타입/이슈번호-짧은-설명`.
3. 작업하고 **커밋**한다. 메시지는 아래 형식.
4. **PR**을 연다. 템플릿을 채우고 본문에 `Closes #이슈번호`.
5. PR을 연 사람이 라벨을 붙이고, **머지는 민하가 직접** 한다. 방식은 항상 **Squash and merge**. 머지할 때 제목이 커밋 규칙 형식인지 확인한다. main에는 PR 하나가 커밋 하나로 남는다.
6. 머지한 브랜치는 지우지 않고 남겨 둔다.
7. 의미 있는 묶음이 끝나면 **태그**와 릴리스 노트를 붙인다.

## 2. 커밋 메시지

Conventional Commits 형식에 한국어 요약을 씁니다.

```
타입(범위): 무엇을 했는지 한 줄 요약

(필요할 때만) 왜 바꿨는지 본문

Refs #12
```

| 타입 | 쓰는 경우 |
|---|---|
| `feat` | 새 기능 |
| `fix` | 버그 수정 |
| `design` | 화면, 스타일, 디자인 시스템 변경 |
| `refactor` | 동작은 같고 구조만 바꿈 |
| `docs` | README, 문서 |
| `test` | 테스트 추가, 수정 |
| `chore` | 설정, 의존성, 잡일 |
| `deploy` | 배포 설정 (Docker, Render, Vercel) |

| 범위 | 대상 |
|---|---|
| `be` | Spring Boot 백엔드 |
| `fe` | React 프론트 |
| `db` | 스키마, 시드 데이터 |
| `ds` | 디자인 시스템 (토큰, 질감, 폰트) |
| `repo` | 레포 설정, 템플릿 |

예시: `feat(be): 조건 분석 API에 LLM 모드 추가`, `design(ds): 배경 질감과 포인트 색 교체`, `deploy(be): Render용 Dockerfile 추가`

규칙: 요약은 50자 안쪽, 마침표 없음, "~함/~추가/~수정"처럼 끝맺기를 통일합니다.

## 3. 브랜치 이름

`feat/7-deploy-render`, `design/9-new-design-system`, `fix/11-tally-scroll`
main에는 직접 커밋하지 않습니다.

## 4. 라벨

| 종류 | 라벨 |
|---|---|
| 타입 | `type: feat`, `type: fix`, `type: design`, `type: docs`, `type: deploy`, `type: chore` |
| 영역 | `area: backend`, `area: frontend`, `area: design-system` |

## 5. 버전 태그

`vMAJOR.MINOR.PATCH` (SemVer)

| 태그 | 내용 |
|---|---|
| `v0.1.0` | 첫 PoC (추천, 조건 확인, H2) |
| `v0.2.0` | 디자인 v4까지 |
| `v0.3.0` | 새 디자인 시스템 |
| `v1.0.0` | 배포된 최종본 (12/11 발표용) |

## 6. 템플릿

- `.github/ISSUE_TEMPLATE/feature.md`: 배경, 할 일 체크리스트, 완료 기준
- `.github/ISSUE_TEMPLATE/bug.md`: 재현 방법, 기대 결과, 실제 결과, 스크린샷
- `.github/ISSUE_TEMPLATE/design.md`: 바꾸려는 화면, 레퍼런스, 전후 스크린샷
- `.github/pull_request_template.md`: 관련 이슈, 바꾼 내용, 확인 방법, 스크린샷

