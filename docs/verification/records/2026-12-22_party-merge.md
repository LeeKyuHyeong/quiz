# 2026-12-22 집 PC·행사 노트북 두 갈래 합치기

- 대상: `party` 브랜치. 집 PC `8c03826`(명단·탈출 순서·3판 2선·선물 순서·사진 꽉 채우기) + 행사 노트북 12-16~17 작업(되돌리기·보드에서 유형 고르기·저장 안전장치·단축키·스피드퀴즈 20문제·노트북 출제자 화면)
- 우선순위 P1 · 판정: **조건부** — 자동·시험 화면 통과. 실제 앱·실제 유튜브·TV 는 O-040·O-042

## 정한 규칙
- 승패·승수·선물 순서는 `PartyMatch` 한 곳에서만 계산한다(plan §4-6). 노트북의 인원수 칸·0명이면 자동 1승·승수 고치기·인원 초기화는 없앴다.
- 먼저 전원 탈출한 팀이 그 순간 이긴다. 판은 저절로 끝나지 않고, 진 팀도 다 나올 때까지 낼 수 있다. [이 판 끝내기] 뒤에만 뽑기가 막힌다.
- 명단이 비면 점수만 보인다(기본).
- [↶ 되돌리기]는 탈출·명단·판 수·끝낸 판·추첨까지 되돌린다.
- 12-17 형식 상태 파일의 승수(`wins`)는 끝낸 판으로 옮겨 읽는다.

## AC
| AC | 결과 | 증거 |
|---|---|---|
| [정상] 정답 → 이름 → 탈출 번호, 마지막 이름에서 "전원 탈출 · 1판 승리!" | ✅ | 시험 화면 · `PartyMatchTest` |
| [정상] 승리 확정 뒤에도 계속 뽑고 진 팀이 탈출한다 | ✅ | `setStaysOpenAfterFirstTeamClears` · 시험 화면 |
| [정상] 판 끝내기 → 다음 판 → 2승 종료 → 선물 순서(두 팀 각각) | ✅ | 시험 화면 2판 진행 |
| [예외] 각 단계를 되돌리면 승수·순서가 앞과 같다 | ✅ | `undoesValues`·`undoesThroughReveal`·`undoesSetTransitions`·`undoesScoreFixOnEndScreen` · 무작위 조작 |
| [예외] 옛 상태 파일(양쪽 형식)을 읽는다 | ✅ | `readsOldWinsSnapshot`·`readsOldSnapshot` |
| [경계] 명단이 없으면 점수판·승패가 점수로 나온다 | ✅ | 시험 화면 |
| [경계] 사진·유형 카드·정답 공개가 양옆 명단과 겹치거나 넘치지 않는다 | ✅ | 1920×1080·1920×940·1536×730(선물 화면)·768·480 |
| [예외] 이름을 빠르게 두 번 눌러도 탈출이 취소되지 않는다 | ✅ | 시험 화면(콘솔) |
| 실제 앱·유튜브 소리·TV | ⬜ | O-040·O-042 |

## 실행한 검증
- 전체 테스트: `./mvnw test -DforkCount=3` 696건 — 실패 3, 건너뜀 11(Docker 꺼짐 — Redis). ① `PartyControllerTest#undoAndSpeedCancel` 은 옛 인원수 기대값이 남은 것이라 고친 뒤 그 클래스 28건 통과 ② `SessionLifecycleJdbcContractTest#webSocketAlone_doesNotKeepSessionAlive` 는 단독으로 다시 돌려 9건 통과 ③ `SessionLifecycleContractTest#webSocketAlone_doesNotKeepSessionAlive` 는 단독으로도 실패하는데, **합치기 전 `e958e17` 에서도 이 노트북에서 똑같이 실패한다**(그 클래스의 첫 테스트, 세션 수명 3초 — 첫 로그인이 느려 만료된 것으로 추정, 원인 확정은 안 함). 파티 코드와 무관해 고치지 않았다. 고친 뒤 전체를 한 번 더 돌리지는 않았다.
- 무작위 조작 150게임: 받아들여진 조작 36,638번(즉시 되돌리기 9,515번, 판 끝내기 523번)을 따로 센 탈출 순서·승수와 비교 → 어긋남 0. 시험 코드는 저장소에 넣지 않았다.
- 시험 화면: 실제 컨트롤러·서비스·템플릿·JS·CSS 를 메모리 상태로 띄웠다(로그인·DB·유튜브만 대신). 이름은 가짜. 실제 앱·DB·상태 파일은 쓰지 않았다.

## 규칙 때문에 바뀐 기존 테스트
- 지움(`PartyGameServiceTest` 13): `bestOfThree`·`setWinIsCountedHoweverRevealIsLeft`·`fixesWrongWin`·`correctedLastEscapeCountsAsWin`·`zeroLeftOutsideRevealEndsSet`·`resetPeopleCannotEraseWin`·`undoAfterSetIsOver`·`adjustingWinsToTwoEndsGame`·`backFromFinalWinTakesBackLastWin`·`resetsOnlyPeople`·`leftStaysInRange`·`cancelAfterFinalWinEndsGame`·`undoBackToWaitReturnsToEnd` — 인원수·자동 1승·승수 버튼 규칙이라 대상이 없어졌다.
- 지움(`PartyControllerTest` 1): `savesTeamSizes`.
- 고침: `undoWrongJudgement`·`noopIsNotRemembered`·`undoOfValueKeepsPickedQuestion`·`undoAndSpeedCancel`(남은 인원 → 점수), 두 클래스의 `setUp`.
- 새로 넣음(`PartyMatchTest` 6): `setStaysOpenAfterFirstTeamClears`·`undoesValues`·`undoesThroughReveal`·`undoesSetTransitions`·`undoesScoreFixOnEndScreen`·`readsOldWinsSnapshot`.

## 문서
- 노트북의 O-038 을 O-042 로 옮겼다(집 PC 의 O-038~O-040 유지, O-041 은 main 이 씀). 회귀 R-057·R-060·R-061·R-063 을 새 규칙으로 고치고 R-069·R-070 추가.
- "노래 덤프 뒤 `songs-2026.sql` 을 돌린다"는 틀린 안내라 "돌리지 않는다"로 고쳤다.

## DB·설정 변경
없음.
