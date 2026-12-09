# Java4Shell(CVE-2026-114938) 수정 JDK 적용 — 코드 변경 없는 재배포
- 일자: 2026-12-09
- 유형: 수정 (운영 재배포)
- 우선순위: P1 (운영 보안 패치)
- 판정: 수용 가능

## 1. 요청과 목적
- 사용자가 원한 것: 운영 quiz 의 JDK 를 Java4Shell 수정 버전(17.0.21.1 이상)으로 올린다. 11-24·12-09 실측 `quiz-app-green` = `17.0.20.1`(2026-08-18) — 수정 전. 서버 CPU 에 AVX-512 VBMI 가 없어 현재 악용은 불가했지만, 패치 덕분이 아니라 CPU 조건 덕분이었다(career 판정 기록 VJ4·VJ4F).
- 개발자 확인 결과(결정 사항, 2026-12-09):
  - main 에서 `deploy.yml` workflow_dispatch(코드 변경 없음). main 의 앱 코드는 마지막 배포 `4ea3446`(10-13)과 같다 — 그 뒤 커밋 `2308d35`·`de8fd06` 은 md 뿐
  - 배포 뒤 쉬는 green 은 워크플로대로 **stop 상태로 둔다**(롤백 수단, 다음 배포 때 새 이미지로 재생성)
- 진행 중 둔 가정: GitHub 러너가 매번 베이스를 새로 받는다 → 배포 로그·서버 실측으로 확인됨(AC 1). 배포 전 Docker Hub 확인: `17-jre-alpine` amd64 digest `0e5c2d4d9946` = `17.0.21.1_2-jre-alpine`(2026-11-20 갱신)

## 2. Acceptance Criteria
| # | 구분 | 조건 | 상태 | 근거 |
|---|---|---|---|---|
| 1 | 정상 | 배포 후 활성 색의 `java -version` 이 17.0.21.1 이상 | ✅ | 본인 서버 실행(12-09): `quiz-app-blue: openjdk version "17.0.21.1" 2026-11-17`. 배포 로그에도 `Starting GameApplication v1.0.0 using Java 17.0.21.1` |
| 2 | 정상 | 서비스 정상 — 활성 색 health UP, nginx 가 활성 색을 가리킴, 외부 200 | ✅ | 본인: `curl 127.0.0.1:8092/actuator/health` → `{"status":"UP"}` · upstream `server 127.0.0.1:8092; # active: blue` · `quiz-app-blue Up (healthy)` · `game: 200` |
| 3 | 예외 | 새 색이 헬스체크를 통과하지 못하면 전환하지 않고 기존 색이 계속 서비스한다 | ✅ | 1차 시도(run 48284987584 attempt 1)에서 실제로 발생: `헬스체크 실패 — 신규 컨테이너 정지 후 종료` → blue Stopped, green 유지. 19:59 에이전트 외부 조회 `game.kyuhyeong.com` 200 |
| 4 | 연쇄 | 전체 테스트 통과해야 배포(회귀) | ✅ | run 48284987584 `build-and-push`(`./mvnw clean test` 포함) success |
| 5 | 연쇄 | 쉬는 색(green)은 정지 상태로 남는다 | ✅ | 본인 `docker ps -a`: `quiz-app-green Exited (143)`(SIGTERM 정상 종료) |

## 3. 변경 사항
- 코드·설정 변경 없음. 배포 이미지 `quiz-app:de8fd06…`(러너 빌드, 베이스 `eclipse-temurin:17-jre-alpine` = 17.0.21.1)
- 배포 결과: green(17.0.20.1) → **blue(17.0.21.1)** 활성

## 4. 영향 범위 분석
- 앱 코드 동일(10-13 배포본 대비 md 커밋만) → 기능 영향 없음. 런타임 JRE 만 교체
- 세션: prod 는 Spring Session JDBC 라 색 전환에도 로그인 유지(CLAUDE.md 배포 규칙). 세션 직렬화 클래스 변경 없음 → `SPRING_SESSION` truncate 불필요

## 5. 실행한 검증
| 계층 | 명령/방법 | 결과 | 상태 |
|---|---|---|---|
| 빌드·전체 회귀 | CI `./mvnw --batch-mode clean test` → package → docker build/push | success | ✅ |
| 배포 | CI deploy 잡(blue-green) | 1차 failure(§8) → 재실행 success(11:01:26~11:03:24, `green -> blue`, https 200) | ✅ |
| 사용자 시나리오 | 서버 `java -version`·health·upstream·외부 200 | 위 AC 1·2·5 | ✅ |

## 6. 수동 확인 시나리오
1. [전제] run 48284987584 attempt 2 완료
2. [행동] 서버: `for c in $(docker ps --format '{{.Names}}' | grep -E 'app|api'); do echo "$c: $(docker exec $c java -version 2>&1 | grep -m1 'version')"; done` · `curl -fsS http://127.0.0.1:8092/actuator/health` · `cat /etc/nginx/conf.d/quiz-upstream.conf` · `docker ps -a --filter name=quiz-app`
3. [기대 결과] blue 17.0.21.1 이상 · UP · upstream 8092(blue) · green Exited
- 결과: ☑ 통과 (본인 12-09)

## 7. checklist 점검
- 점검함: §7 운영(같은 서버의 다른 배포와 자원 경합 — §8)
- 해당 없음: §1~§6 (코드 변경 없음)

## 8. 발견된 문제와 조치
- 문제: 1차 배포에서 blue 가 헬스체크 90초 안에 기동을 끝내지 못함(19:54:57 기동 → 19:56:23 로그까지 `Started` 없음).
- 원인: 같은 시각 account 배포가 **서버에서** Gradle `bootJar`(10:54:38~10:57:51 UTC)를 돌려 CPU 경합. quiz 단독 배포 5회(09-22~10-13)는 10~16번째 시도(약 30~50초)에 통과 — 이미지·코드 문제 아님(로그상 JDK 17.0.21.1 로 정상 기동 중이었다).
- 조치: account 빌드 종료 뒤 `gh run rerun 48284987584 --failed`(deploy 잡만, 같은 이미지) → 성공. 헬스 대기 90초는 그대로 둠(단독 배포 근거). 앞으로 **account 배포와 겹치지 않게** 배포한다.
- 추가한 테스트: 없음(운영 절차 문제)

## 9. 미검증 영역과 남은 위험
- 없음. green 컨테이너는 예전 JDK 이미지로 남아 있지만 정지 상태 — 다음 배포(green 차례)에서 새 이미지로 재생성된다.

## 10. Regression 등록
- 없음 (앱 동작 변경 없음)
