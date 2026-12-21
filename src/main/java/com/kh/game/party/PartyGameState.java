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
    /** 맞힌 수 = 탈출한 사람 수. 0 ~ 팀 인원. */
    private Map<PartyTeam, Integer> scores = zeroScores();
    private Map<PartyTeam, Integer> teamSizes = defaultTeamSizes();
    /** 이긴 판 수. 전원 탈출하면 1승이고 scores 는 다음 판을 위해 0 으로 돌아간다. */
    private Map<PartyTeam, Integer> wins = zeroScores();

    /** 다음 유형을 고를 팀. 아직 정한 적이 없으면 null — 그때는 스피드퀴즈에서 이긴 팀이 고른다. */
    private PartyTeam chooser;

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

    private static Map<PartyTeam, Integer> defaultTeamSizes() {
        Map<PartyTeam, Integer> sizes = new EnumMap<>(PartyTeam.class);
        sizes.put(PartyTeam.A, 8);
        sizes.put(PartyTeam.B, 8);
        return sizes;
    }

    static Map<PartyTeam, Integer> zeroScores() {
        Map<PartyTeam, Integer> scores = new EnumMap<>(PartyTeam.class);
        scores.put(PartyTeam.A, 0);
        scores.put(PartyTeam.B, 0);
        return scores;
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
        /** 뽑을 때 고른 중분류 — 전체나 보드 묶음(PartyBoardSub)일 수 있다. */
        private String pickedSub;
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
        /** 몇 판째였나. 이 값이 없던 저장 파일이면 0. */
        private int set;
        private int round;
        private String category;
        private String subCategory;
        private String answer;
        private PartyTeam scoringTeam;
    }
}
