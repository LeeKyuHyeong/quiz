package com.kh.game.party;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 스피드퀴즈(몸풀기) 규칙. 본게임 첫 대분류 선택권을 정한다 — 본게임 점수와는 무관하다.
 * 타이머는 콘솔 화면이 세지만 판정은 서버 시계로 한다(시작 시각을 들고 있어 재시작 뒤에도 이어진다).
 */
@Slf4j
@Service
public class PartySpeedQuizService {

    /** 0초 직전에 누른 요청이 시계 차이·전송 지연으로 거부되지 않게 두는 여유. */
    private static final Duration GRACE = Duration.ofSeconds(1);
    /** 한 턴의 문제 수(정답 + 패스). 다 풀면 시간이 남아도 끝난다. */
    private static final int WORDS_PER_TURN = 20;

    private final PartyItemRepository partyItemRepository;
    private final PartySpeedHolder holder;
    private final Clock clock;
    /**
     * 정답·패스 사이의 최소 간격. 사람의 더블클릭(0.1~0.3초)은 두 번째 클릭 때 화면이 이미 새 버전을 들고 있어
     * 버전 확인으로는 못 거른다. 제시어 하나를 이 시간 안에 설명하고 맞히는 일은 없으므로 서버가 거른다.
     */
    private final Duration minAnswerInterval;
    /** [시작] 뒤 첫 제시어까지의 준비 시간(보드에 3·2·1). 제한 시간에 들어가지 않는다. */
    private final Duration countdown;
    private final Random random = new Random();
    private Instant lastAnswerAt;

    @Autowired
    public PartySpeedQuizService(PartyItemRepository partyItemRepository, PartySpeedHolder holder,
                                 @Value("${party.speed-min-answer-interval-ms:300}") long minAnswerIntervalMs,
                                 @Value("${party.speed-countdown-seconds:3}") long countdownSeconds) {
        this(partyItemRepository, holder, Clock.systemDefaultZone(), Duration.ofMillis(minAnswerIntervalMs),
                Duration.ofSeconds(countdownSeconds));
    }

    PartySpeedQuizService(PartyItemRepository partyItemRepository, PartySpeedHolder holder, Clock clock,
                          Duration minAnswerInterval, Duration countdown) {
        this.countdown = countdown;
        this.partyItemRepository = partyItemRepository;
        this.holder = holder;
        this.clock = clock;
        this.minAnswerInterval = minAnswerInterval;
    }

    /**
     * 콘솔의 조작 하나를 적용한다. 화면이 본 버전이 지금과 다르면 적용하지 않는다 —
     * 빠르게 두 번 누른 [정답]·[패스] 가 두 번 세지지 않게 한다.
     */
    public synchronized PartySpeedConsoleView apply(long expectedVersion, Runnable action) {
        if (holder.get().getVersion() != expectedVersion) {
            throw new PartyStaleException();
        }
        action.run();
        return consoleView();
    }

    // ---------- 설정 ----------

    /** topics 가 비어 있으면 주제를 아직 안 고른 것이다(시간·표시 설정만 저장). */
    public synchronized void configure(Collection<String> topics, int limitSecondsA, int limitSecondsB,
                                       PartySpeedMode mode, boolean wordOnBoard) {
        configure(topics, limitSecondsA, limitSecondsB, mode, wordOnBoard, false);
    }

    /** topicsChosen 이면 MC 가 주제를 다시 고른 것 — 같은 주제라도 보드에서 고른 팀에 묶인 것을 푼다(아무 팀이나 시작). */
    public synchronized void configure(Collection<String> topics, int limitSecondsA, int limitSecondsB,
                                       PartySpeedMode mode, boolean wordOnBoard, boolean topicsChosen) {
        PartySpeedState state = holder.get();
        settle(state);
        if (isRunning(state)) {
            throw new PartyGameException("턴이 진행 중일 때는 설정을 바꿀 수 없습니다");
        }
        if (limitSecondsA <= 0 || limitSecondsB <= 0) {
            throw new PartyInputException("제한 시간은 1초 이상이어야 합니다");
        }
        Set<String> chosen = topics == null ? new LinkedHashSet<>() : new LinkedHashSet<>(topics);
        Set<String> known = words().stream().map(PartyItem::getSubCategory).collect(Collectors.toSet());
        for (String topic : chosen) {
            if (!known.contains(topic)) {
                throw new PartyInputException("주제를 알 수 없습니다: '" + topic + "'");
            }
        }
        PartySpeedState.Setup setup = state.getSetup();
        if (topicsChosen || !chosen.equals(setup.getTopics())) {
            state.setTopicPicked(!chosen.isEmpty());
            state.setPickedTeam(null);
        }
        setup.setTopics(chosen);
        setup.getLimitSeconds().put(PartyTeam.A, limitSecondsA);
        setup.getLimitSeconds().put(PartyTeam.B, limitSecondsB);
        setup.setMode(mode);
        setup.setWordOnBoard(wordOnBoard);
        commit(state);
    }

    /** 보드에서 다음 턴의 팀이 주제 하나를 고른다. 나머지 설정은 그대로다. */
    public synchronized void pickTopic(PartyTeam team, String topic) {
        PartySpeedState state = holder.get();
        settle(state);
        if (isRunning(state)) {
            throw new PartyGameException("턴이 진행 중일 때는 주제를 바꿀 수 없습니다");
        }
        if (state.getResults().get(team).isDone()) {
            throw new PartyGameException("이미 턴을 마친 팀입니다");
        }
        Integer left = topics().get(topic);
        if (left == null) {
            throw new PartyInputException("주제를 알 수 없습니다: '" + topic + "'");
        }
        if (left == 0) {
            throw new PartyGameException("남은 제시어가 없습니다");
        }
        state.getSetup().setTopics(new LinkedHashSet<>(Set.of(topic)));
        state.setTopicPicked(true);
        state.setPickedTeam(team);
        commit(state);
    }

    // ---------- 턴 ----------

    public synchronized void start(PartyTeam team) {
        PartySpeedState state = holder.get();
        settle(state);
        if (isRunning(state)) {
            throw new PartyGameException("턴이 진행 중입니다");
        }
        if (state.getResults().get(team).isDone()) {
            throw new PartyGameException("이미 턴을 마친 팀입니다. 다시 하려면 재대결을 누르세요");
        }
        if (state.getSetup().getTopics().isEmpty()) {
            throw new PartyGameException("주제를 먼저 고르세요");
        }
        if (state.getPickedTeam() != null && state.getPickedTeam() != team) {
            throw new PartyGameException("상대 팀이 고른 주제입니다 — 이 팀의 주제를 먼저 고르세요");
        }
        PartySpeedState.Word word = draw(state);
        if (word == null) {
            throw new PartyGameException("고른 주제의 제시어를 다 썼습니다 — 다른 주제를 고르세요");
        }
        state.setTurn(new PartySpeedState.Turn(team, LocalDateTime.now(clock).plus(countdown), false));
        state.getResults().get(team).setLimitSeconds(state.getSetup().getLimitSeconds().get(team));
        state.setCurrentWord(word);
        state.setTopicPicked(false);
        state.setLastAction(null);
        state.getTurnLog().clear();
        lastAnswerAt = null;
        commit(state);
    }

    public synchronized void correct() {
        answer(true);
    }

    public synchronized void pass() {
        answer(false);
    }

    private void answer(boolean correct) {
        PartySpeedState state = holder.get();
        PartySpeedState.Turn turn = requireTurn(state);
        // 정답·패스만 여유를 둔다: 0초 직전에 누른 요청이 늦게 도착해도 받는다
        boolean timeUp = !turn.isOver() && isTimeUp(state, turn);
        if (timeUp && elapsed(turn).compareTo(limitDuration(state, turn).plus(GRACE)) > 0) {
            endTurn(state);
            commit(state);
        }
        if (turn.isOver()) {
            throw new PartyGameException("턴이 끝났습니다");
        }
        if (elapsed(turn).isNegative()) {
            throw new PartyGameException("아직 시작 전입니다");
        }
        Instant now = clock.instant();
        if (lastAnswerAt != null && Duration.between(lastAnswerAt, now).compareTo(minAnswerInterval) < 0) {
            throw new PartyGameException("방금 누른 것과 너무 가깝습니다 — 한 번만 적용했습니다");
        }
        lastAnswerAt = now;

        PartySpeedState.TeamResult result = state.getResults().get(turn.getTeam());
        if (correct) {
            result.setCorrect(result.getCorrect() + 1);
        } else {
            result.setPass(result.getPass() + 1);
        }
        state.setLastAction(new PartySpeedState.LastAction(correct, state.getCurrentWord()));
        state.getTurnLog().add(state.getLastAction());
        if (timeUp || state.getTurnLog().size() >= WORDS_PER_TURN) {
            // 이미 끝났다 — 아무도 볼 수 없는 새 제시어를 뽑아 소모하지 않는다
            endTurn(state);
        } else {
            state.setCurrentWord(draw(state));
            if (state.getCurrentWord() == null) {
                endTurn(state);
            }
        }
        commit(state);
    }

    /** 직전 정답·패스 1번을 취소한다. 턴이 끝난 뒤에는 수만 줄이고 제시어는 다시 띄우지 않는다. */
    public synchronized void undo() {
        PartySpeedState state = holder.get();
        settle(state);
        PartySpeedState.Turn turn = requireTurn(state);
        PartySpeedState.LastAction last = state.getLastAction();
        if (last == null) {
            throw new PartyGameException("되돌릴 것이 없습니다");
        }
        PartySpeedState.TeamResult result = state.getResults().get(turn.getTeam());
        if (last.isCorrect()) {
            result.setCorrect(result.getCorrect() - 1);
        } else {
            result.setPass(result.getPass() - 1);
        }
        if (!turn.isOver()) {
            // 뒤에 뽑혔던 제시어는 아직 풀지 않았으니 다시 나올 수 있게 돌려놓는다
            state.getUsedItemIds().remove(state.getCurrentWord().getItemId());
            state.setCurrentWord(last.getWord());
        }
        state.setLastAction(null);
        if (!state.getTurnLog().isEmpty()) {
            state.getTurnLog().remove(state.getTurnLog().size() - 1);
        }
        lastAnswerAt = null;
        commit(state);
    }

    public synchronized void finish() {
        PartySpeedState state = holder.get();
        settle(state);
        PartySpeedState.Turn turn = requireTurn(state);
        if (!turn.isOver()) {
            endTurn(state);
            commit(state);
        }
    }

    /**
     * 마지막 턴을 없던 것으로 한다: 그 팀의 정답·패스를 지우고 다시 시작할 수 있게 한다. 상대 팀 결과와 고른 주제는 그대로다.
     * 나온 제시어는 이미 보였으므로 다시 내지 않는다. 그래서 고른 주제를 다 썼으면 주제부터 다시 고른다.
     */
    public synchronized void cancelTurn() {
        PartySpeedState state = holder.get();
        PartySpeedState.Turn turn = requireTurn(state);
        PartyTeam other = turn.getTeam().other();
        if (state.getPickedTeam() == other) {
            // 상대 팀이 다음 주제를 이미 골랐다 — 다시 할 팀이 먼저니 주제부터 다시 고른다
            clearTopics(state);
        }
        state.getResults().put(turn.getTeam(), new PartySpeedState.TeamResult());
        // 상대 팀이 이미 마쳤으면 그 턴이 끝난 화면으로, 아니면 시작 전 화면으로
        state.setTurn(state.getResults().get(other).isDone()
                ? new PartySpeedState.Turn(other, turn.getStartedAt(), true) : null);
        state.setCurrentWord(null);
        state.setLastAction(null);
        state.getTurnLog().clear();
        lastAnswerAt = null;
        Map<String, Integer> left = topics();
        if (state.getSetup().getTopics().stream().anyMatch(topic -> left.getOrDefault(topic, 0) > 0)) {
            state.setTopicPicked(true);
        } else {
            clearTopics(state);
        }
        commit(state);
    }

    private static void clearTopics(PartySpeedState state) {
        state.getSetup().setTopics(new LinkedHashSet<>());
        state.setTopicPicked(false);
        state.setPickedTeam(null);
    }

    /** 결과만 비운다. 보드에서 고른 주제는 다시 고른다. 설정과 나온 제시어 기록은 남는다(동점 재대결에서 같은 제시어가 다시 나오지 않게). */
    public synchronized void rematch() {
        PartySpeedState state = holder.get();
        settle(state);
        if (isRunning(state)) {
            throw new PartyGameException("턴이 진행 중입니다");
        }
        state.setResults(PartySpeedState.emptyResults());
        state.setTopicPicked(false);
        if (state.getPickedTeam() != null) {
            clearTopics(state);
        }
        state.setTurn(null);
        state.setCurrentWord(null);
        state.setLastAction(null);
        state.getTurnLog().clear();
        commit(state);
    }

    public synchronized void reset() {
        holder.reset();
    }

    // ---------- 조회 ----------

    public synchronized PartySpeedBoardView boardView() {
        PartySpeedState state = holder.get();
        PartySpeedState.Turn turn = state.getTurn();
        Integer limit = turn == null ? null : limitOf(state, turn.getTeam());
        // 시작 전(준비 시간)이면 countdown 에 남은 초, 남은 시간은 제한 시간 그대로
        long toStart = turn == null || turn.isOver() ? 0 : Math.max(0, (-elapsed(turn).toMillis() + 999) / 1000);
        Integer remaining = turn == null ? null : toStart > 0 ? limit
                : Integer.valueOf((int) Math.max(0, limit - elapsed(turn).toSeconds()));
        boolean over = turn != null && (turn.isOver() || remaining == 0);

        Map<String, PartySpeedBoardView.TeamResult> results = new LinkedHashMap<>();
        Map<String, Integer> limits = new LinkedHashMap<>();
        boolean allDone = true;
        for (PartyTeam team : PartyTeam.values()) {
            limits.put(team.name(), limitOf(state, team));
            PartySpeedState.TeamResult result = state.getResults().get(team);
            boolean done = result.isDone() || (over && turn.getTeam() == team);
            results.put(team.name(), new PartySpeedBoardView.TeamResult(result.getCorrect(), result.getPass(), done));
            allDone &= done;
        }

        String phase = turn == null ? "WAIT" : allDone ? "RESULT" : over ? "OVER" : "RUN";
        String word = turn != null && !over && toStart == 0 && state.getSetup().isWordOnBoard() && state.getCurrentWord() != null
                ? state.getCurrentWord().getText() : null;
        List<PartySpeedState.LastAction> log = state.getTurnLog();
        PartySpeedState.LastAction last = turn == null || log.isEmpty() ? null : log.get(log.size() - 1);
        return new PartySpeedBoardView(state.getVersion(), phase, state.getSetup().getMode().name(),
                turn == null ? null : turn.getTeam().name(), limit, over ? Integer.valueOf(0) : remaining,
                turn == null ? null : turn.getStartedAt(), toStart == 0 ? null : (int) toStart, word,
                turn != null && !over && state.getCurrentWord() != null ? state.getCurrentWord().getTopic() : null, results,
                allDone ? firstPick(state) : null, limits,
                state.isTopicPicked() ? String.join(", ", state.getSetup().getTopics()) : null,
                state.isTopicPicked() ? name(state.getPickedTeam()) : null,
                last == null ? null : last.getWord().getText(), last == null ? null : last.isCorrect());
    }

    public synchronized PartySpeedConsoleView consoleView() {
        PartySpeedState state = holder.get();
        PartySpeedBoardView board = boardView();
        boolean running = "RUN".equals(board.phase());
        String word = running && board.countdown() == null && state.getCurrentWord() != null ? state.getCurrentWord().getText() : null;
        List<PartySpeedConsoleView.LogEntry> log = state.getTurnLog().stream()
                .map(entry -> new PartySpeedConsoleView.LogEntry(entry.getWord().getText(), entry.isCorrect()))
                .toList();
        return new PartySpeedConsoleView(board, word, state.getSetup(), state.getLastAction() != null,
                name(state.getPickedTeam()), log, holder.isSaveFailed());
    }

    /** 주제 → 남은 제시어 수. 다 쓴 주제도 0 으로 남는다. */
    public synchronized Map<String, Integer> topics() {
        PartySpeedState state = holder.get();
        Map<String, Integer> topics = new LinkedHashMap<>();
        for (PartyItem item : words()) {
            int unused = state.getUsedItemIds().contains(item.getId()) ? 0 : 1;
            if (item.getSubCategory() != null) {
                topics.merge(item.getSubCategory(), unused, Integer::sum);
            }
        }
        return topics;
    }

    // ---------- 내부 ----------

    private static String name(PartyTeam team) {
        return team == null ? null : team.name();
    }

    private List<PartyItem> words() {
        return partyItemRepository.findByCategoryAndUseYn(PartyCategory.SPEED, "Y");
    }

    /** 턴을 시작한 팀은 시작할 때의 제한 시간, 아직이면 지금 설정. */
    private int limitOf(PartySpeedState state, PartyTeam team) {
        Integer used = state.getResults().get(team).getLimitSeconds();
        return used != null ? used : state.getSetup().getLimitSeconds().get(team);
    }

    private Duration elapsed(PartySpeedState.Turn turn) {
        return Duration.between(turn.getStartedAt(), LocalDateTime.now(clock));
    }

    private boolean isRunning(PartySpeedState state) {
        return state.getTurn() != null && !state.getTurn().isOver();
    }

    private PartySpeedState.Turn requireTurn(PartySpeedState state) {
        if (state.getTurn() == null) {
            throw new PartyGameException("턴을 시작하세요");
        }
        return state.getTurn();
    }

    private Duration limitDuration(PartySpeedState state, PartySpeedState.Turn turn) {
        return Duration.ofSeconds(limitOf(state, turn.getTeam()));
    }

    /** 제한 시간이 됐다. 화면이 "끝남"으로 보이는 시점과 같다. */
    private boolean isTimeUp(PartySpeedState state, PartySpeedState.Turn turn) {
        return elapsed(turn).compareTo(limitDuration(state, turn)) >= 0;
    }

    /**
     * 제한 시간이 된 턴을 끝난 것으로 확정한다. 콘솔이 턴 종료를 보내지 못했어도 진행이 막히지 않는다.
     * 여유 1초는 정답·패스에만 있다 — 화면이 "끝남"을 보이는 순간부터 상대 팀 시작·설정·재대결이 된다.
     */
    private void settle(PartySpeedState state) {
        PartySpeedState.Turn turn = state.getTurn();
        if (turn == null || turn.isOver()) {
            return;
        }
        if (isTimeUp(state, turn)) {
            endTurn(state);
            commit(state);
        }
    }

    private void endTurn(PartySpeedState state) {
        PartySpeedState.Turn turn = state.getTurn();
        turn.setOver(true);
        PartySpeedState.TeamResult result = state.getResults().get(turn.getTeam());
        result.setDone(true);
        log.info("Party speed turn ended: team={} correct={} pass={}", turn.getTeam(),
                result.getCorrect(), result.getPass());
    }

    /**
     * 고른 주제들에서 아직 안 나온 제시어 하나. 다 떨어졌으면 null — 고르지 않은 주제로 넘어가지 않는다.
     */
    private PartySpeedState.Word draw(PartySpeedState state) {
        Set<String> topics = state.getSetup().getTopics();
        List<PartyItem> candidates = words().stream()
                .filter(item -> !state.getUsedItemIds().contains(item.getId()))
                .filter(item -> topics.contains(item.getSubCategory()))
                .toList();
        if (candidates.isEmpty()) {
            return null;
        }
        PartyItem item = candidates.get(random.nextInt(candidates.size()));
        state.getUsedItemIds().add(item.getId());
        return new PartySpeedState.Word(item.getId(), item.getAnswer(), item.getSubCategory());
    }

    /** 정답 수가 많은 팀, 같으면 패스가 적은 팀. 둘 다 같으면 null(앱은 정하지 않는다). */
    private String firstPick(PartySpeedState state) {
        var a = state.getResults().get(PartyTeam.A);
        var b = state.getResults().get(PartyTeam.B);
        int difference = a.getCorrect() != b.getCorrect()
                ? a.getCorrect() - b.getCorrect()
                : b.getPass() - a.getPass();
        return difference == 0 ? null : (difference > 0 ? PartyTeam.A : PartyTeam.B).name();
    }

    private void commit(PartySpeedState state) {
        state.setVersion(state.getVersion() + 1);
        holder.save();
    }
}
