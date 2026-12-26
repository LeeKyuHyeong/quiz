# 검증 이력

작업 단위 검증 기록의 인덱스(최신이 위). 규칙은 전역 `~/.claude/CLAUDE.md` §4·§6, 형식은 `~/.claude/verification/templates.md`.

- `records/YYYY-MM-DD_<name>.md` — 작업별 기록 (요청·결정·가정 → AC → 변경 → 영향 범위 → 실행한 검증 → 미검증)
- `regression-list.md` — 반드시 다시 확인할 시나리오 (버그 수정마다 1행 추가)
- `open-issues.md` — 미검증(⬜)·직접 확인 필요(🙋)·보류 항목
- `domain-map.md`는 인수받은 프로젝트용이라 만들지 않음 (본인 작성 소스)

**2026-09-16 이전 이력**은 이 폴더가 생기기 전이라 [`../finish.md`](../finish.md) 진행 현황 표가 기록이다. 소급 작성하지 않는다.

| 일자 | 기록 | 유형 | 우선순위 | 판정 |
|---|---|---|---|---|
| 2026-12-26 | [파티 보드 — 명단은 점으로, 유형 칸은 화면 가득](records/2026-12-26_party-board-dots.md) | 화면 변경 | P2 | 조건부 — 파티 테스트 199 ✅ · 시험 화면 ✅ · 앱 다시 켠 뒤 실제 TV 🙋 O-047 |
| 2026-12-23 | [파티 콘텐츠 마지막 점검 — 비인기곡 제외·길이 자동 정지·인정답안 2개](records/2026-12-23_party-content-final.md) | 기능 변경 | P2 | 조건부 — 699 ✅(11 건너뜀) · 실제 유튜브 자동 정지 ✅ · 앱 다시 켠 뒤 확인 🙋 O-046 |
| 2026-12-22 | [스피드퀴즈 콘솔 — 지금 할 일 하나만, 설정은 시간만](records/2026-12-22_party-speed-simple-console.md) | 화면·규칙 변경 | P2 | 조건부 — 698 ✅(11 건너뜀) · 시험 화면 ✅ · 실제 앱·TV 🙋 |
| 2026-12-22 | [스피드퀴즈 — 몸으로 말해요용 제시어 · TV 왼쪽 위 정리](records/2026-12-22_party-speed-body-words.md) | 내용·화면 | P2 | 조건부 — 701 ✅(11 건너뜀) · 시험 화면 ✅ · 노트북 DB ✅ · 실제 TV 🙋 O-045 |
| 2026-12-22 | [스피드퀴즈 — 앞 팀이 한 유형은 다음 팀이 못 고른다](records/2026-12-22_party-speed-topic-lock.md) | 규칙 변경 | P2 | 조건부 — 701 ✅(11 건너뜀) · 시험 화면 ✅ · 실제 앱·TV 🙋 |
| 2026-12-22 | [TV 보드 설명 문구 빼기 · 선택권은 눌러서 공개](records/2026-12-22_party-board-quiet.md) | 기능 변경 | P2 | 조건부 — 697 ✅ · 시험 화면 ✅ · 실제 TV 🙋 O-044 |
| 2026-12-22 | [스피드퀴즈 동점 판정 — 패스 적은 팀](records/2026-12-22_party-speed-tiebreak.md) | 규칙 변경 | P2 | 조건부 — 697 ✅(11 건너뜀) · TV 결과 화면 🙋 O-043 |
| 2026-12-22 | [집 PC·행사 노트북 두 갈래 합치기 — 승패 규칙 하나로](records/2026-12-22_party-merge.md) | 병합 | P1 | 조건부 — 실제 앱·TV 는 O-040·O-042 |
| 2026-12-21 | [파티 보드 — 참가자 명단·탈출 순서·3판 2선·선물 순서](records/2026-12-21_party-roster.md) | 신규 | P1 | 조건부 — 661 ✅(Redis 11 건너뜀) · 브라우저로 두 판 진행 ✅ · 실제 TV 는 O-040 |
| 2026-12-21 | [2026년 노래 68곡 추가](records/2026-12-21_songs-2026.md) | 데이터 | P2 | 조건부 |
| 2026-12-21 | [제 1회 연말파티 준비 정리 · 리허설 확인 목록](records/2026-12-21_party-prep.md) | 문서 | P3 | 미검증 상태 — 리허설 10항목 전부 ⬜ |
| 2026-12-17 | [스피드퀴즈 제시어는 노트북에 크게 · TV 엔 지나간 제시어만](records/2026-12-17_party-speed-laptop-word.md) | 기능 | P1 | 통과 |
| 2026-12-17 | [스피드퀴즈 한 턴 20문제 · 유형 8 → 4 (조사·적용)](records/2026-12-17_party-speed-twenty-words-research.md) | 규칙 변경 | P1 | 통과 |
| 2026-12-17 | [스피드퀴즈 한 턴 10문제 · 고른 유형에서만](records/2026-12-17_party-speed-ten-words.md) | 규칙 변경 | P1 | 통과 |
| 2026-12-17 | [파티 퀴즈 결함 고치기 + 점검 3회 — 승패·되돌리기·턴 취소·TV 화면](records/2026-12-17_party-defects-fix.md) | 버그 | P1 | 조건부 |
| 2026-12-16 | [파티 퀴즈 결함 조사 75개](records/2026-12-16_party-defects.md) | 점검 | P1 | 조사만 |
| 2026-12-16 | [파티 연습경기 표시 · 다음 선택권 문구](records/2026-12-16_party-practice.md) | 신규 | P2 | 조건부 |
| 2026-10-12 | [파티 퀴즈 정지형 두 팀 오답은 자유 도전 아님 + O-037 결정(휴대폰 예비 콘솔 안 씀)](records/2026-10-12_party-free-challenge-static.md) | 수정 | P2 | 수용 가능 |
| 2026-10-12 | [파티 퀴즈 O-034 정리 — 보통·경미 13건(올리기 결과 숨김·검사 건너뜀 알림, 콘솔·문제 관리·배치 파일 손봄)](records/2026-10-12_party-o034-cleanup.md) | 수정·문서 | P2 | 조건부 |
| 2026-10-12 | [파티 퀴즈 push 전 공격 점검 3회 — 스피드 "콘솔에만" 제시어 TV 노출 2건](records/2026-10-12_party-attack-review.md) | 점검·버그 | P1 | 수용 가능 |
| 2026-10-12 | [파티 퀴즈 P-3 ⑤ — 스피드퀴즈 콘솔·보드](records/2026-10-12_party-speed.md) | 신규 | P1 | 조건부 |
| 2026-10-12 | [파티 퀴즈 P-3 ④ — 플레이어 창](records/2026-10-12_party-player.md) | 신규 | P1 | 조건부 |
| 2026-10-10 | [파티 퀴즈 10-10 결정 반영 + 점검 3회 — 팀 이름 · 문제 관리 · 엑셀 따옴표 · 실행 배치 · 배치 스케줄](records/2026-10-10_party-decisions-review.md) | 신규·수정 | P1 | 수용 가능 |
| 2026-10-06 | [파티 퀴즈 P-3 ② — TV 보드 화면](records/2026-10-06_party-board.md) | 신규 | P1 | 조건부 |
| 2026-10-06 | [파티 퀴즈 P-3 ① — MC 콘솔 화면 + 자유 도전 표시(`freeChallenge`)](records/2026-10-06_party-console.md) | 신규 | P1 | 조건부 |
| 2026-10-02 | [quiz 운영 도구 MCP 서버 — 곡 신고·배치·회원 조회 + confirm 뒤 신고 처리 (Spring AI 1.1.8)](records/2026-10-02_mcp-ops.md) | 신규 | P1 (운영 비활성은 P0) | 수용 가능 — 497 ✅(481 + 16, 0 Skipped) · 실전송 4종 ✅ · 운영 배포 run 36998084920 + Smoke `/sse` 404 ✅(O-031 CLOSED) · Claude Code 대화 ✅(단 confirm 을 모델이 스스로 채운 실측 — §9) |
| 2026-09-30 | [파티 퀴즈 P-2 Part ④ — `/admin/party/**` 경로 + 공격·수정 3회](records/2026-09-30_party-controllers-hardening.md) | 신규 + 버그 | P1 | 조건부 — 591 ✅(481 + 110) · 실패 테스트 21건 선행 ✅ · 실제 MySQL 347행·재시작 ✅ · 실제 로그인·브라우저는 🙋 O-029 |
| 2026-09-30 | [파티 퀴즈 P-2 Part ③ — 스피드퀴즈 규칙 (`PartySpeedQuizService`)](records/2026-09-30_party-speed-quiz.md) | 신규 | P1 | 수용 가능 — 538 ✅(481 + 12 + 26 + 19) · 테스트 실패 확인 ✅ · dev 기동 ✅ · 실제 데이터는 O-028(Part ④ 뒤) |
| 2026-09-30 | [파티 퀴즈 P-2 Part ② — 본게임 규칙 (`PartyGameService`)](records/2026-09-30_party-game-service.md) | 신규 | P1 | 수용 가능 — 519 ✅(481 + 12 + 26) · 테스트 실패 확인 ✅ · dev 기동 ✅ · 실제 데이터는 O-028(Part ④ 뒤) |
| 2026-09-29 | [파티 퀴즈 P-2 Part ① — `PartyItem` 엔티티 + TSV 가져오기](records/2026-09-29_party-item-import.md) | 신규 | P1 | 수용 가능 — 493 ✅(481 + 12) · dev `validate` ✅ · 로컬 DB 적재는 O-027(Part ④ 뒤) |
| 2026-09-29 | [파티 퀴즈 착수 — 집 PC 기준선 테스트 + `party_item` 테이블](records/2026-09-29_party-item-ddl.md) | 신규 (DB 구조) | P2 | 수용 가능 — 481 ✅(0 Skipped) · 로컬 DB 생성 ✅ · dev 기동 ✅ · 엔티티 대조는 O-026 |
| 2026-09-29 | [12-26 팀전 파티 퀴즈 — 소스 분석·개발 계획 초안](records/2026-09-29_party-quiz-plan.md) | 문서 | P3 (구현은 P1) | 수용 가능 (문서만) — 결정 대기 §7, 코드 변경 없음 |
| 2026-09-23 | [AWS 시연 — EC2 2대 + ALB + RDS + ElastiCache 실기동 (`session-redis`)](records/2026-09-23_aws-demo.md) | 인프라 | P1 | 수용 가능 — 세션 외부화 양방향 실측 ✅ · RDS TLS 강제 충돌 해소 · 시연 범위는 로그인 세션 한정 |
| 2026-09-22 | [AWS 시연용 세션 저장소 프로파일 `session-redis`](records/2026-09-22_session-redis-profile.md) | 기능 추가 | P1 (prod 무영향은 P0) | 수용 가능 — 481 ✅(CI 도 Redis 포함) · 재시작 유지 ✅ · 운영 배포 run 35740318687 Smoke ✅ |
| 2026-09-22 | [O-018·O-019·O-022 운영 확인 — 창 전체 닫기·휴대폰·인앱·bfcache·기동 뒤 정리](records/2026-09-22_o018-o019-prod-checks.md) | 운영 확인 | P1 | O-018·O-019 CLOSED, R-025 게임 항목·게임 중 배포 집에서 ✅ (§6) |
| 2026-09-22 | [O-022 — 서버가 내려간 사이 창을 닫은 참가자를 기동 뒤 정리](records/2026-09-22_startup-sweep.md) | 버그 | P1 | 수용 가능 |
| 2026-09-22 | [O-023 — 요청 제한 테스트에 시계 주입](records/2026-09-22_rate-limit-clock.md) | 테스트 | P2 | 수용 가능 |
| 2026-09-22 | [로그인 세션 저장소를 DB 로 — 배포·재시작에도 로그인·방 유지 (O-020) + WS 재연결 멈춤 (O-021)](records/2026-09-22_session-store-jdbc.md) | 버그 | P0 | 수용 가능 |
| 2026-09-22 | [O-020 원인 — 서버 프로세스 교체 시 방 참가자 전원 유령](records/2026-09-22_o020-restart-session-loss.md) | 버그 원인 | P0 | 원인 확정 · 수정 대기 |
| 2026-09-22 | [멀티 접속 상태(presence) — 창 전체 닫기 나가기 (O-018)](records/2026-09-22_multi-presence.md) | 기능 | P0 | 조건부 |
| 2026-09-21 | [멀티 언로드 나가기 페이지 토큰 (게임 시작 8초 뒤 전원 이탈)](records/2026-09-21_multi-unload-token.md) | 버그 | P0 | 수용 가능 |
| 2026-09-20 | [인증 남용 방어](records/2026-09-20_auth-abuse-defense.md) | 버그 | P0 | 수용 가능 |
| 2026-09-19 | [로그인 주체 슬림화](records/2026-09-19_slim-login-principal.md) | 리팩토링 | P0 | 수용 가능 |
| 2026-09-18 | [로그인 세션 수명 정리](records/2026-09-18_session-lifecycle.md) | 버그 | P0 | 조건부 |
| 2026-09-16 | [CLAUDE.md 요약·분리](records/2026-09-16_claude-md-summary.md) | 문서 | P3 | 수용 가능 |
| 2026-09-16 | [검증 문서 체계 도입](records/2026-09-16_verification-docs-setup.md) | 문서 | P3 | 수용 가능 |
