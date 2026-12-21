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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 스피드퀴즈 상태. 서버 전체에 1개(PartySpeedHolder)이고 그대로 JSON 스냅샷으로 저장된다.
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PartySpeedState implements PartyVersioned {

    private long version;
    private Setup setup = new Setup();
    private Map<PartyTeam, TeamResult> results = emptyResults();
    private Set<Long> usedItemIds = new HashSet<>();
    /** 다음 턴에 쓸 주제를 골랐는가(보드 표시용). 턴을 시작하면 풀린다. */
    private boolean topicPicked;
    /** 지금 주제를 보드에서 고른 팀 — 그 팀만 시작할 수 있다. 콘솔 설정에서 고른 주제는 null 이고 두 팀이 함께 쓴다. */
    private PartyTeam pickedTeam;

    /** 진행 중이거나 막 끝난 턴. 턴을 시작한 적이 없으면 null. */
    private Turn turn;
    private Word currentWord;
    /** 되돌릴 수 있는 직전 정답·패스. 되돌리면 비운다(연속 되돌리기 없음). */
    private LastAction lastAction;
    /** 이번 턴에 지나간 제시어와 정답·패스 여부(콘솔 표시용). 턴을 시작하면 비운다. */
    private List<LastAction> turnLog = new ArrayList<>();

    static Map<PartyTeam, TeamResult> emptyResults() {
        Map<PartyTeam, TeamResult> results = new EnumMap<>(PartyTeam.class);
        for (PartyTeam team : PartyTeam.values()) {
            results.put(team, new TeamResult());
        }
        return results;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Setup {
        /** 고른 주제들. 비어 있으면 아직 안 고른 것 — 턴을 시작할 수 없다. */
        private Set<String> topics = new LinkedHashSet<>();
        private Map<PartyTeam, Integer> limitSeconds = defaultLimits();
        private PartySpeedMode mode = PartySpeedMode.TALK;
        /** false 면 제시어를 콘솔에만 보인다. */
        private boolean wordOnBoard = true;

        private static Map<PartyTeam, Integer> defaultLimits() {
            Map<PartyTeam, Integer> limits = new EnumMap<>(PartyTeam.class);
            for (PartyTeam team : PartyTeam.values()) {
                limits.put(team, 90);
            }
            return limits;
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TeamResult {
        private int correct;
        private int pass;
        private boolean done;
        /** 이 팀의 턴을 시작할 때 정해진 제한 시간. 시작 전이면 null. */
        private Integer limitSeconds;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Turn {
        private PartyTeam team;
        private LocalDateTime startedAt;
        /** 시간 종료·턴 종료·제시어 소진으로 끝났다. */
        private boolean over;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Word {
        private Long itemId;
        private String text;
        private String topic;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LastAction {
        private boolean correct;
        private Word word;
    }
}
