package com.kh.game.party;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 보드(TV)·플레이어 창이 폴링하는 상태. 정답은 reveal 에만, 그것도 정답 공개 단계에만 실린다.
 * scores 는 맞힌 수(=탈출한 사람), left 는 아직 탈출하지 못한 사람 수 — 화면에는 left 를 보인다.
 * wins 는 이긴 판 수(전원 탈출 = 1승), winsNeeded 를 먼저 채운 팀이 최종 승리.
 * setWinner 는 전원 탈출해 지금 판을 이긴 팀 — 승수에는 아직 안 들어갔다. 다음으로 넘어가면 wins 에 더해지고 null 이 된다.
 * chooser 는 유형을 고를 팀. 정답 공개부터는 다음에 고를 팀이고, 아직 모르면 null.
 * timerElapsedSeconds 는 서버가 잰 경과 시간 — 콘솔이 다른 기기(휴대폰)여도 시계 차이와 무관하게 쓴다.
 */
public record PartyBoardView(long version, String phase, int round, boolean practice,
                             Map<String, String> teamNames, Map<String, Integer> scores,
                             Map<String, Integer> teamSizes, Map<String, Integer> left,
                             Map<String, Integer> wins, int winsNeeded, String setWinner, String chooser,
                             Pick pick, Item item, List<String> hints, String wrongTeam, boolean bothWrong, boolean freeChallenge,
                             Reveal reveal, Player player, LocalDateTime timerStartedAt,
                             Integer timerElapsedSeconds) {

    /** 뽑았지만 아직 안 띄운 문제의 유형 — 무엇을 골랐는지만. 문제·정답은 없다. */
    public record Pick(String category, String subCategory) {
    }

    public record Item(String category, String subCategory, String presentation,
                       String videoId, Integer startTime, Integer duration,
                       String imageUrl, String questionText) {
    }

    public record Reveal(String answer, String detail, String source, String scoringTeam) {
    }

    public record Player(long seq, String cmd) {
    }
}
