package com.kh.game.party;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 판의 승패와 선물 순서 계산. 상태를 읽기만 한다. */
final class PartyMatch {

    private PartyMatch() {
    }

    /** 그 팀에서 탈출한 이름을 순서대로. */
    static List<String> escaped(List<PartyGameState.Escape> escapes, PartyTeam team) {
        return escapes.stream().filter(escape -> escape.getTeam() == team)
                .map(PartyGameState.Escape::getName).toList();
    }

    /** 지금 판에서 먼저 전원 탈출한 팀. 진 팀이 마저 다 나올 때까지 이어서 해도 바뀌지 않는다. 없으면 null. */
    static PartyTeam firstCleared(PartyGameState state) {
        Map<PartyTeam, Integer> counts = new EnumMap<>(PartyTeam.class);
        for (PartyGameState.Escape escape : state.getEscapes()) {
            int count = counts.merge(escape.getTeam(), 1, Integer::sum);
            if (count == state.getRosters().get(escape.getTeam()).size()) {
                return escape.getTeam();
            }
        }
        return null;
    }

    /** 지금 판을 이긴(이기고 있는) 팀. 먼저 전원 탈출한 팀이고, 그런 팀이 없으면 점수가 높은 팀, 같으면 null. */
    static PartyTeam winner(PartyGameState state) {
        PartyTeam cleared = firstCleared(state);
        return cleared != null ? cleared : ahead(state.getScores());
    }

    static Map<PartyTeam, Integer> wins(PartyGameState state) {
        Map<PartyTeam, Integer> wins = new EnumMap<>(PartyTeam.class);
        for (PartyTeam team : PartyTeam.values()) {
            wins.put(team, (int) state.getSets().stream().filter(set -> set.getWinner() == team).count());
        }
        return wins;
    }

    /** 더 할 판이 없는가. 1판이면 한 판 끝(무승부 포함), 3판 2선이면 어느 팀이든 2승. */
    static boolean over(PartyGameState state) {
        if (state.getBestOf() == 1) {
            return !state.getSets().isEmpty();
        }
        int needed = state.getBestOf() / 2 + 1;
        return wins(state).values().stream().anyMatch(count -> count >= needed);
    }

    static PartyTeam seriesWinner(PartyGameState state) {
        return ahead(wins(state));
    }

    private static PartyTeam ahead(Map<PartyTeam, Integer> counts) {
        int difference = counts.get(PartyTeam.A) - counts.get(PartyTeam.B);
        return difference == 0 ? null : difference > 0 ? PartyTeam.A : PartyTeam.B;
    }

    /**
     * 선물 고르는 순서: 판마다의 탈출 번호를 더해 작은 순서. 탈출하지 못한 판은 팀 인원수(꼴찌 번호)로 센다.
     * 합이 같으면 마지막 판에서 먼저 나간 사람, 그래도 같으면 추첨(lotSeed 라 다시 계산해도 같다).
     */
    static List<PartyBoardView.Gift> giftOrder(PartyGameState state, PartyTeam team) {
        List<String> roster = state.getRosters().get(team);
        List<String> lots = new ArrayList<>(roster);
        Collections.sort(lots);
        Collections.shuffle(lots, new Random(state.getLotSeed() + team.ordinal()));

        List<PartyBoardView.Gift> gifts = new ArrayList<>();
        for (String name : roster) {
            List<Integer> numbers = state.getSets().stream()
                    .map(set -> escaped(set.getEscapes(), team).indexOf(name))
                    .map(index -> index < 0 ? roster.size() : index + 1).toList();
            gifts.add(new PartyBoardView.Gift(name, numbers,
                    numbers.stream().mapToInt(Integer::intValue).sum(), false));
        }
        gifts.sort(Comparator.comparingInt(PartyBoardView.Gift::total)
                .thenComparingInt(PartyMatch::lastNumber)
                .thenComparingInt(gift -> lots.indexOf(gift.name())));
        return gifts.stream().map(gift -> new PartyBoardView.Gift(gift.name(), gift.numbers(), gift.total(),
                gifts.stream().anyMatch(other -> other != gift && other.total() == gift.total()
                        && lastNumber(other) == lastNumber(gift)))).toList();
    }

    private static int lastNumber(PartyBoardView.Gift gift) {
        return gift.numbers().get(gift.numbers().size() - 1);
    }
}
