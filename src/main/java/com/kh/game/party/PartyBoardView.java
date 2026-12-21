package com.kh.game.party;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 보드(TV)·플레이어 창이 폴링하는 상태. 정답은 reveal 에만, 그것도 정답 공개 단계에만 실린다.
 * timerElapsedSeconds 는 서버가 잰 경과 시간 — 콘솔이 다른 기기(휴대폰)여도 시계 차이와 무관하게 쓴다.
 */
public record PartyBoardView(long version, String phase, int round, boolean practice,
                             Map<String, String> teamNames, Map<String, Integer> scores,
                             Item item, List<String> hints, String wrongTeam, boolean bothWrong, boolean freeChallenge,
                             Reveal reveal, Player player, LocalDateTime timerStartedAt,
                             Integer timerElapsedSeconds,
                             Map<String, List<Member>> rosters, Match match, Map<String, List<Gift>> gifts) {

    public record Item(String category, String subCategory, String presentation,
                       String videoId, Integer startTime, Integer duration,
                       String imageUrl, String questionText) {
    }

    public record Reveal(String answer, String detail, String source, String scoringTeam,
                         String escapee, Integer escapeOrder) {
    }

    /** order 는 이번 판의 팀 안 탈출 번호(1부터), 아직이면 null. 입력한 순서대로 실린다. */
    public record Member(String name, Integer order) {
    }

    /** winner 는 이 판을 이긴 팀(종료·선물 화면에서만, 무승부면 null). seriesWinner 는 다 끝났을 때만. */
    public record Match(int bestOf, int setNumber, Map<String, Integer> wins, String winner,
                        boolean over, String seriesWinner) {
    }

    /** 선물 고르는 순서대로 실린다. numbers 는 판마다의 탈출 번호, drawn 은 추첨으로 정해진 자리. */
    public record Gift(String name, List<Integer> numbers, int total, boolean drawn) {
    }

    public record Player(long seq, String cmd) {
    }
}
