package com.kh.game.party;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;

/**
 * 스피드퀴즈 보드(TV)가 폴링하는 상태.
 * 지금 제시어는 싣지 않는다 — 맞히는 사람들이 TV 를 본다. limitSeconds 는 지금 턴 팀의 제한 시간,
 * limits 는 두 팀의 제한 시간(대기·결과 화면용).
 * pickedTopic 은 다음 턴에 쓸 주제를 골랐으면 그 이름, 아직이면 null. pickedTeam 은 보드에서 그 주제를 고른 팀.
 * countdown 은 턴을 눌렀지만 아직 시작 전이면 남은 초(3·2·1), 아니면 null.
 * lastWord·lastCorrect 는 이번 턴에 방금 정답·패스한 제시어와 정답 여부(아직 없으면 null).
 * 이미 지나간 것이라 맞히는 사람이 봐도 된다.
 * lockedTopics 는 앞 팀이 해서 다음 팀이 고를 수 없는 주제 — 한 팀만 마쳤을 때만 실린다.
 * wordTopic 은 지금 제시어의 주제.
 * phase·remainingSeconds 는 시간이 흐르면 조작 없이도(= 버전이 그대로여도) 바뀐다 —
 * 화면은 버전이 같다고 다시 그리기를 건너뛰면 안 된다.
 */
public record PartySpeedBoardView(long version, String phase, String turnTeam,
                                  Integer limitSeconds, Integer remainingSeconds, LocalDateTime startedAt, Integer countdown,
                                  String wordTopic, Map<String, TeamResult> results, String firstPick,
                                  Map<String, Integer> limits, String pickedTopic, String pickedTeam,
                                  String lastWord, Boolean lastCorrect, Collection<String> lockedTopics) {

    public record TeamResult(int correct, int pass, boolean done) {
    }
}
