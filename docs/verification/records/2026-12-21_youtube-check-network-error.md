# YouTube 검사 — 네트워크 오류를 "삭제된 영상"으로 보던 문제
- 일자: 2026-12-21
- 유형: 버그 (운영 장애 재발 방지)
- 우선순위: P0 (곡 풀 전체가 꺼지면 모든 게임이 시작되지 않는다)
- 판정: 수용 가능 — 코드·자동 테스트·운영 배포·운영 배치 수동 실행 ✅ (배치 재활성화는 O-040)

## 1. 요청과 목적
- 사용자가 원한 것: 배치 코드 수정(party 브랜치 open-issues 의 O-035).
- 배경: 2026-12-20 03:00 운영에서 `BATCH_YOUTUBE_VIDEO_CHECK` 가 1862곡 중 1862곡을 "네트워크 오류: null" 로 `use_yn=N` 처리. 결과는 SUCCESS 라 알 수 없었다. 12-21 밤 SQL 로 복구하고 배치를 꺼 두었다(party `records/2026-12-21_songs-2026.md`).
- 진행 중 둔 가정:
  - 게임 출제(`SongService` 8곳)도 같은 판정을 쓰므로 함께 고쳤다. 영상은 사용자 브라우저가 재생하므로 서버가 YouTube 에 못 붙어도 게임은 가능하다.
  - HTTP 429·5xx 도 영상 유무와 무관한 일시 오류로 보고 "확인 못 함"에 넣었다.
  - 한 곡도 확인하지 못한 실행만 FAIL. 일부만 못 하면 SUCCESS 에 "확인 못 함: n곡" 을 남긴다.

## 2. Acceptance Criteria
| # | 구분 | 조건 | 상태 | 근거 |
|---|---|---|---|---|
| 1 | 예외 | 서버 네트워크가 끊긴 채 배치가 돌아도 한 곡도 꺼지지 않고 결과가 FAIL 로 남는다 | ✅ | `YouTubeVideoCheckBatchTest#shouldKeepAllSongsAndFailWhenNetworkIsDown` |
| 2 | 경계 | 일부만 확인하지 못하면 확인된 삭제 곡만 끄고, 못 한 수를 결과에 남긴다 | ✅ | `…#shouldDisableOnlyConfirmedWhenSomeUndetermined` |
| 3 | 정상 | 삭제·임베드 불가가 확인된 영상은 전처럼 꺼진다 | ✅ | 기존 `YouTubeVideoCheckBatchTest` 6건 수정 없이 통과 |
| 4 | 연쇄 | 서버가 YouTube 에 못 붙어도 게임 출제 8경로에서 곡이 나온다. 삭제가 확인된 곡은 전처럼 빠진다 | ✅ | `SongServiceYoutubeNetworkErrorTest` |
| 5 | 예외 | 한쪽만 네트워크 오류이거나 429·5xx 여도 삭제로 단정하지 않는다 | ✅ | `YouTubeValidationServiceTest#shouldBeUndetermined…` |
| 6 | 정상 | 운영에서 배치를 수동 실행하면 COMPLETED 이고 곡이 대량으로 꺼지지 않는다 | ✅ | 12-21 23:59 수동 실행: SUCCESS, 1886곡 검사, 비활성화 0, 확인 못 함 0, 170초 |

## 3. 변경 사항
- `YouTubeValidationService` — 결과에 "확인 못 함"(`isUndetermined`)과 "못 쓰는 영상으로 확인됨"(`isRejected`) 추가. 네트워크 예외·429·5xx 는 확인 못 함.
- `YouTubeVideoCheckBatch` — 확인 못 한 곡은 끄지 않고 수를 결과·WARN 로그에 남김. 전부 못 하면 FAIL.
- `SongService` — 출제 8곳의 조건을 `!isValid()` → `isRejected()`.
- DB·설정 변경: 없음.

## 4. 영향 범위 분석
- `validateVideo` 호출처: `YouTubeVideoCheckBatch` 1곳, `SongService` 8곳. 이 밖에는 없음(테스트 제외).
- 영향 받는 기능: 솔로·호스트·멀티·팬 챌린지·레트로의 곡 선택, 관리자 배치 화면의 결과 표시. 관리자 화면은 원래 FAIL 을 표시한다(`admin-system-index.js`).

## 5. 실행한 검증
| 계층 | 명령/방법 | 결과 | 상태 |
|---|---|---|---|
| 재현 | 판정 로직을 바꾸기 전에 새 테스트 실행 | 27건 중 10건 실패(배치 `expected: 0 but was: 2`, 출제 `Expected size: 1 but was: 0`) | ✅ 재현됨 |
| Unit | `./mvnw test -Dtest='YouTubeValidationServiceTest,YouTubeVideoCheckBatchTest,SongServiceYoutubeNetworkErrorTest'` | 27 passed | ✅ |
| 전체 회귀 | `./mvnw test -DforkCount=3 -DreuseForks=true` | 519건, 실패 0, Skipped 11 | ✅ |
| Redis 계약 | CI(Actions 50819449095, `1b3ffa1`) | 519건, 실패 0, Skipped 0 | ✅ |
| 배포 | blue → green, 23:20 완료. 배포 중 3초 간격 125회 응답 확인 | 모두 200 | ✅ |
| 사용자 시나리오 | 아래 6번(사용자가 운영에서 실행) | 1886곡 검사, 모든 영상 정상 | ✅ |

## 6. 수동 확인 시나리오
1. [전제] 배포 완료, 서버 컨테이너에서 YouTube 접속이 됨.
2. [행동] 관리자 → 배치에서 YouTube 영상 검사를 수동 실행.
3. [기대 결과] 결과에 "확인 못 함" 이 없고, 꺼진 곡은 실제로 삭제된 영상뿐이다. 접속이 안 되는 상태라면 FAIL 이고 꺼진 곡은 0이다.
4. 이상 없으면 배치를 다시 켠다.
- 결과: ☑ 1~3 통과(12-21 23:59) · 4(재활성화)는 O-040

## 7. checklist 점검
- 점검함: 호출처 전수, 장애 추적 로그(곡마다 찍지 않고 실행당 WARN 1줄, 곡별은 DEBUG), 일부 실패·전부 실패·대상 0곡.
- 해당 없음: 권한, 입력, DB 변경, 화면.

## 8. 발견된 문제와 조치
- 서버의 앱 컨테이너에서 12-21 밤에도 `www.youtube.com` 조회가 SERVFAIL — 장애 원인인 DNS 문제가 진행 중이다. 이 수정은 피해를 막을 뿐 DNS 를 고치지 않는다 → O-041.

## 9. 미검증 영역과 남은 위험
- 네트워크가 끊긴 동안에는 삭제된 영상도 출제될 수 있다(재생 실패로 보임). 모든 게임이 막히는 것보다 낫다고 판단.
- 응답이 느리게 끊기는 경우 배치는 곡마다 제한 시간까지 기다리므로 오래 걸린다(전과 같음).

## 10. Regression 등록
- R-057
