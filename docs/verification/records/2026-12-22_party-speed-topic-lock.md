# 2026-12-22 스피드퀴즈 — 앞 팀이 한 유형은 다음 팀이 못 고른다

- 요청: "스피드게임 앞선팀이 고른 유형은 다음팀이 아예 못 골라야할 것 같아". 우선순위 P2 · 판정: **조건부**(실제 앱·TV 확인 남음)
- 배경: "두 팀이 다른 주제로 붙는다"는 이미 정한 규칙이었지만 문서에만 있고 앱은 막지 않았다.

## AC
| AC | 결과 | 증거 |
|---|---|---|
| [정상] 앞 팀이 끝나면 TV 의 그 유형이 흐려지고 "선택됨" 으로 바뀌며 눌러도 골라지지 않는다 | ✅ | 시험 화면(1920 · 768 · 480) |
| [우회] 콘솔 설정 저장, 콘솔 주제로 바로 [시작], 요청 직접 보내기도 거부한다 | ✅ | `#nextTeamCannotUseTopicOfFirstTeam`, `#nextTeamCannotReuseConsoleTopic`, 시험 화면 |
| [정상] 시간만 고치는 저장은 그대로 된다 | ✅ | 같은 테스트, 시험 화면 |
| [해제] [재대결]·[턴 취소] 뒤에는 다시 고를 수 있다 | ✅ | `#topicLockFollowsCancelAndRestart`, 시험 화면 |
| [복구] 앱을 다시 켜도 잠긴 채다 | ✅ | `#topicLockFollowsCancelAndRestart` |
| [경계] 다른 유형에 남은 제시어가 하나도 없으면 잠그지 않는다 | ✅ | `#doesNotLockWhenNothingElseIsLeft` |
| [노출] 실제 앱·TV 에서 보인다 | 🙋 | 앱을 다시 켠 뒤 연습 한 번 |

## 변경
- `PartySpeedState.TeamResult.lockedTopics` — 턴을 시작할 때 그 팀이 한 주제를 남긴다. 결과와 함께 저장·취소·초기화된다.
- `PartySpeedQuizService` — `pickTopic`·`configure`·`start` 에서 상대 팀이 한 주제를 거부. 보드 상태에 `lockedTopics`(한 팀만 마쳤을 때).
- `party-speed-board.js`·`party-speed-console.js` — 잠긴 유형 표시, 콘솔 [시작] 잠금.
- DB·설정 변경 없음. 예전 상태 파일은 그대로 읽힌다(잠긴 주제 없음으로).

## 실행한 검증
- 실패 확인: 고치기 전 새 테스트 4건 중 3건 실패(나머지 1건은 막다른 길 방지용이라 고치기 전에도 통과).
- 전체 회귀: 아래 "결과".
- 시험 화면: 실제 컨트롤러·서비스·템플릿·JS 에 로그인·DB 만 대신한 서버. 실제 DB·상태 파일은 안 건드림.

## 결과
- 701건 실행·실패 0·건너뜀 11(Docker 꺼짐 — Redis). 이 노트북에서 복사본으로 네 번에 나눠 돌렸다(201 + 238 + 261 + 1).
- 첫 실행에서 `PartyItemImportTest#importsRealContentFiles` 1건이 오류: 복사본에 `docs` 폴더가 없던 탓. 폴더를 넣고 그 클래스만 다시 돌려 24건 통과.
