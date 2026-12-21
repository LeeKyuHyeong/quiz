package com.kh.game.party;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 본게임 상태. 서버 전체에 1개(PartyGameHolder)이고 그대로 JSON 스냅샷으로 저장된다.
 * 현재 문제는 DB 행이 아니라 사본을 들고 있어 재시작 뒤에도 DB 없이 이어진다.
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PartyGameState implements PartyVersioned {

    private long version;
    private PartyPhase phase = PartyPhase.WAIT;
    private int round;
    /** 연습경기 중인가. 보드 표시용 — 규칙·점수 계산은 본게임과 같다. */
    private boolean practice;
    private Map<PartyTeam, String> teamNames = defaultTeamNames();
    private Map<PartyTeam, Integer> scores = zeroScores();

    /** 팀별 참가자 이름(팀 안에서 유일). 비어 있으면 명단 없이 점수만 쓴다. */
    private Map<PartyTeam, List<String>> rosters = emptyRosters();
    /** 이번 판에서 탈출한 순서. 두 팀이 한 줄에 섞여 있어 어느 팀이 먼저 전원 탈출했는지도 여기서 나온다. */
    private List<Escape> escapes = new ArrayList<>();
    /** 1 = 1판, 3 = 3판 2선. */
    private int bestOf = 1;
    /** 끝난 판(연습경기 제외). 종료 화면이 떠 있는 판도 들어 있다. */
    private List<SetResult> sets = new ArrayList<>();
    /** 선물 순서가 끝까지 같을 때 쓰는 추첨 씨앗. 게임마다 한 번 정해져 다시 계산해도 결과가 같다. */
    private long lotSeed = new Random().nextLong();

    private Question question;
    private int hintsOpened;
    private PartyTeam wrongTeam;
    /** 이번 문제에서 오답을 낸 팀들. 두 팀이 다 있으면 자유 도전. */
    private Set<PartyTeam> wrongTeams = new HashSet<>();
    private PartyTeam scoringTeam;
    private LocalDateTime timerStartedAt;

    private long playerSeq;
    private String playerCmd;

    private Set<Long> usedItemIds = new HashSet<>();
    private Set<Long> usedSongIds = new HashSet<>();
    private List<HistoryEntry> history = new ArrayList<>();

    private static Map<PartyTeam, String> defaultTeamNames() {
        Map<PartyTeam, String> names = new EnumMap<>(PartyTeam.class);
        names.put(PartyTeam.A, "남팀");
        names.put(PartyTeam.B, "여팀");
        return names;
    }

    private static Map<PartyTeam, Integer> zeroScores() {
        Map<PartyTeam, Integer> scores = new EnumMap<>(PartyTeam.class);
        scores.put(PartyTeam.A, 0);
        scores.put(PartyTeam.B, 0);
        return scores;
    }

    private static Map<PartyTeam, List<String>> emptyRosters() {
        Map<PartyTeam, List<String>> rosters = new EnumMap<>(PartyTeam.class);
        for (PartyTeam team : PartyTeam.values()) {
            rosters.put(team, new ArrayList<>());
        }
        return rosters;
    }

    /** round 는 탈출을 기록한 라운드 — 정답 공개 화면이 "이번에 탈출한 사람"을 고를 때 쓴다. */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Escape {
        private PartyTeam team;
        private String name;
        private int round;
    }

    /** winner 가 null 이면 무승부. */
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SetResult {
        private PartyTeam winner;
        private List<Escape> escapes = new ArrayList<>();
    }

    /** 뽑힌 문제의 사본. itemId·songId 중 하나만 있다. */
    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Question {
        private Long itemId;
        private Long songId;
        private String category;
        private String subCategory;
        private PartyPresentation presentation;
        private String answer;
        private String aliases;
        private String detail;
        private String source;
        private String videoId;
        private Integer startTime;
        private Integer duration;
        private String imagePath;
        private String questionText;
        private Integer difficulty;
        private List<String> hints = new ArrayList<>();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class HistoryEntry {
        private int round;
        private String category;
        private String subCategory;
        private String answer;
        private PartyTeam scoringTeam;
    }
}
