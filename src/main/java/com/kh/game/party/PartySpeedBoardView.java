package com.kh.game.party;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 스피드퀴즈 보드(TV)가 폴링하는 상태.
 * word 는 턴이 진행 중이고 "보드 표시" 설정일 때만 실린다. limitSeconds 는 지금 턴 팀의 제한 시간,
 * limits 는 두 팀의 제한 시간(대기·결과 화면용).
 * pickedTopic 은 다음 턴에 쓸 주제를 골랐으면 그 이름, 아직이면 null. pickedTeam 은 보드에서 그 주제를 고른 팀.
 * countdown 은 턴을 눌렀지만 아직 시작 전이면 남은 초(3·2·1), 아니면 null — 그동안 제시어는 실리지 않는다.
 * lastWord·lastCorrect 는 이번 턴에 방금 정답·패스한 제시어와 정답 여부(아직 없으면 null) — "콘솔에만" 이어도 실린다.
 * 지금 제시어가 아니라 이미 지나간 것이라 맞히는 사람이 봐도 된다.
 * wordTopic 은 지금 제시어의 주제 — 주제를 여러 개 골랐으면 제시어마다 바뀔 수 있다.
 * phase·remainingSeconds·word 는 시간이 흐르면 조작 없이도(= 버전이 그대로여도) 바뀐다 —
 * 화면은 버전이 같다고 다시 그리기를 건너뛰면 안 된다.
 */
public record PartySpeedBoardView(long version, String phase, String mode, String turnTeam,
                                  Integer limitSeconds, Integer remainingSeconds, LocalDateTime startedAt, Integer countdown,
                                  String word, String wordTopic, Map<String, TeamResult> results, String firstPick,
                                  Map<String, Integer> limits, String pickedTopic, String pickedTeam,
                                  String lastWord, Boolean lastCorrect) {

    public record TeamResult(int correct, int pass, boolean done) {
    }
}
