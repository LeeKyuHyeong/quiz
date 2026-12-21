# 검증 이력

작업 단위 검증 기록의 인덱스(최신이 위). 규칙은 전역 `~/.claude/CLAUDE.md` §4·§6, 형식은 `~/.claude/verification/templates.md`.

- `records/YYYY-MM-DD_<name>.md` — 작업별 기록 (요청·결정·가정 → AC → 변경 → 영향 범위 → 실행한 검증 → 미검증)
- `regression-list.md` — 반드시 다시 확인할 시나리오 (버그 수정마다 1행 추가)
- `open-issues.md` — 미검증(⬜)·직접 확인 필요(🙋)·보류 항목
- `domain-map.md`는 인수받은 프로젝트용이라 만들지 않음 (본인 작성 소스)

**2026-09-16 이전 이력**은 이 폴더가 생기기 전이라 [`../finish.md`](../finish.md) 진행 현황 표가 기록이다. 소급 작성하지 않는다.

| 일자 | 기록 | 유형 | 우선순위 | 판정 |
|---|---|---|---|---|
| 2026-12-21 | [관리자 노래 검색 — 2페이지 이후에서 검색하면 빈 목록](records/2026-12-21_admin-song-search-page.md) | 버그 | P2 | 조건부 — 로컬 재현·수정 확인 ✅ · 운영 배포 ✅ · 운영 화면 확인 🙋 O-042 |
| 2026-12-21 | [YouTube 검사 — 네트워크 오류를 삭제로 보던 문제](records/2026-12-21_youtube-check-network-error.md) | 버그 | P0 | **수용 가능** — 재현 10건 실패 → CI 519 ✅(0 Skipped) · 배포 blue→green · 운영 수동 실행 1886곡·비활성화 0 ✅ · 배치 재활성화 O-040 · 서버 DNS O-041 |
| 2026-12-09 | [Java4Shell 수정 JDK 재배포(green 17.0.20.1 → blue 17.0.21.1)](records/2026-12-09_java4shell-jdk-redeploy.md) | 수정 | P1 | 수용 가능 |
| 2026-10-13 | [N+1 제거 Part 1 — `Song.genre`(관리자 곡·정답 목록) · `Member.selectedBadge`(랭킹) (career 【확인 43】)](records/2026-10-13_n-plus-one-part1.md) | 수정 (JPA fetch, 스키마 변경 없음) | P2 | **수용 가능** — 재현 테스트 전 ❌(곡 목록 7·랭킹 5) → 후 ✅(2·1) · 렌더링 가드 3 ✅ · OSIV 끔 실험(게시판만 깨짐, 기존 LAZY) · 회귀 507 ✅ · 배포 blue→green·Smoke·실험 4(차이 없음) ✅ O-034 CLOSED · Part 2 ⬜ O-035 |
| 2026-10-10 | [랭킹 첫 목록 쿼리 인덱스 — `member (status, guess_score)` (career 【확인 42】)](records/2026-10-10_member-ranking-index.md) | 신규 (DB 구조) + 문서 | P2 (운영 반영은 P0 규칙) | **수용 가능**(10-13) — 코드·로컬 DB ✅ · 운영 ALTER·EXPLAIN ✅(ALL+filesort → range·rows 22) · 배포 green→blue·Smoke ✅ · O-032 CLOSED, O-033 은 O-032 로 대체 · 회귀 497 ✅(Redis 11 Skipped, Docker 부재) |
| 2026-10-02 | [quiz 운영 도구 MCP 서버 — 곡 신고·배치·회원 조회 + confirm 뒤 신고 처리 (Spring AI 1.1.8)](records/2026-10-02_mcp-ops.md) | 신규 | P1 (운영 비활성은 P0) | 수용 가능 — 497 ✅(481 + 16, 0 Skipped) · 실전송 4종 ✅ · 운영 배포 run 36998084920 + Smoke `/sse` 404 ✅(O-031 CLOSED) · Claude Code 대화 ✅(단 confirm 을 모델이 스스로 채운 실측 — §9) |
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
