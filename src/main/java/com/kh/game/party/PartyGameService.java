package com.kh.game.party;

import com.kh.game.entity.Song;
import com.kh.game.entity.SongAnswer;
import com.kh.game.repository.SongAnswerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 파티 본게임 규칙. 상태는 서버 전체에 1개(PartyGameHolder)이고 콘솔 하나만 바꾼다.
 * 정답 텍스트 판정은 없다 — MC 가 [팀 정답]/[못 맞힘] 을 누른다.
 * 기존 게임 기록(GameSession)·통계·랭킹은 건드리지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PartyGameService {

    public static final String SONG = "SONG";
    public static final String ALL = "전체";
    static final int TEAM_NAME_MAX = 10;
    static final int TEAM_SIZE_MAX = 30;
    /** 3판 2선승. */
    static final int WINS_NEEDED = 2;
    /** 되돌리기로 거슬러 갈 수 있는 조작 수. */
    private static final int UNDO_MAX = 20;
    private static final String IMAGE_URL_PREFIX = "/admin/party/images/";

    private final PartyItemRepository partyItemRepository;
    private final PartySongRepository partySongRepository;
    private final SongAnswerRepository songAnswerRepository;
    private final PartyGameHolder holder;
    private final PartyImageStore imageStore;
    private final PartySpeedQuizService speedQuizService;
    private final Random random = new Random();
    /** 되돌릴 수 있는 조작들과 그 직전 상태. 다음 문제를 띄우거나 새 게임이면 비운다. 메모리에만 있어 앱을 다시 켜면 없다. */
    private final Deque<Undo> undos = new ArrayDeque<>();

    /** valuesOnly 면 인원·승수·고르는 팀·팀 설정만 되돌린다 — 그 뒤에 뽑은 문제나 화면 단계는 그대로 둔다. */
    private record Undo(String label, PartyGameState before, boolean valuesOnly) {
    }

    /**
     * 콘솔의 조작 하나를 적용한다. 화면이 본 버전이 지금과 다르면 적용하지 않는다 —
     * 같은 버튼을 두 번 누른 요청, 다른 창에서 먼저 바꾼 뒤 도착한 요청을 거른다.
     */
    public synchronized PartyConsoleView apply(long expectedVersion, Runnable action) {
        if (holder.get().getVersion() != expectedVersion) {
            throw new PartyStaleException();
        }
        action.run();
        return consoleView();
    }

    // ---------- 출제 ----------

    public synchronized void pick(PartyCategory category, String subCategory) {
        if (category == PartyCategory.SPEED) {
            throw new PartyInputException("스피드퀴즈 제시어는 본게임에서 낼 수 없습니다");
        }
        PartyGameState state = holder.get();
        requirePickable(state);
        Long held = heldItemId(state);

        List<PartyItem> candidates = playableItems().stream()
                .filter(item -> item.getCategory() == category)
                .filter(item -> isAll(subCategory) || subCategory.equals(item.getSubCategory())
                        || subCategory.equals(PartyBoardSub.of(category.name(), item.getSubCategory())))
                .filter(item -> !state.getUsedItemIds().contains(item.getId()) || item.getId().equals(held))
                .toList();
        if (candidates.isEmpty()) {
            throw new PartyGameException("남은 문제가 없습니다");
        }
        // 뽑을 것이 있다는 게 확인된 뒤에만 들고 있던 문제를 돌려놓는다 — 실패한 다시 뽑기가 그 문제를 안 쓴 것으로 만들지 않게
        releaseUnshown(state);
        PartyItem item = candidates.get(random.nextInt(candidates.size()));

        state.getUsedItemIds().add(item.getId());
        ready(state, toQuestion(item), subCategory);
    }

    public synchronized void pickSong(String bandLabel) {
        PartySongBand band = isAll(bandLabel) ? null : PartySongBand.ofLabel(bandLabel);
        PartyGameState state = holder.get();
        requirePickable(state);
        Long held = heldSongId(state);

        List<Long> candidates = partySongRepository.findPlayable().stream()
                .filter(song -> band == null || band.contains(song.getReleaseYear()))
                .map(PartySongRepository.SongYear::getId)
                .filter(id -> !state.getUsedSongIds().contains(id) || id.equals(held))
                .toList();
        if (candidates.isEmpty()) {
            throw new PartyGameException("남은 문제가 없습니다");
        }
        releaseUnshown(state);
        Long songId = candidates.get(random.nextInt(candidates.size()));
        Song song = partySongRepository.findById(songId).orElseThrow();

        state.getUsedSongIds().add(songId);
        ready(state, toQuestion(song), bandLabel);
    }

    /** 보드에서 고를 유형: 대분류 → 전체·보드용 중분류 → 남은 문제 수. */
    public synchronized Map<String, Map<String, Integer>> boardTypes() {
        Map<String, Map<String, Integer>> result = remaining();
        result.forEach((category, counts) ->
                counts.keySet().removeIf(sub -> !sub.equals(PartyBoardSub.of(category, sub))));
        return result;
    }

    /** 대분류 → 중분류 → 남은 문제 수. 각 대분류에 '전체' 가 있고, 보드용 묶음(PartyBoardSub)도 함께 있다. */
    public synchronized Map<String, Map<String, Integer>> remaining() {
        PartyGameState state = holder.get();
        Map<String, Map<String, Integer>> result = new LinkedHashMap<>();

        List<PartySongRepository.SongYear> songs = partySongRepository.findPlayable().stream()
                .filter(song -> !state.getUsedSongIds().contains(song.getId()))
                .toList();
        Map<String, Integer> songCounts = new LinkedHashMap<>();
        songCounts.put(ALL, songs.size());
        for (PartySongBand band : PartySongBand.all()) {
            songCounts.put(band.label(),
                    (int) songs.stream().filter(song -> band.contains(song.getReleaseYear())).count());
        }
        result.put(SONG, songCounts);

        for (PartyCategory category : PartyCategory.values()) {
            if (category != PartyCategory.SPEED) {
                Map<String, Integer> counts = new LinkedHashMap<>();
                counts.put(ALL, 0);
                result.put(category.name(), counts);
            }
        }
        for (PartyItem item : playableItems()) {
            // 다 쓴 중분류도 0 으로 남긴다 — 게임 도중 콘솔의 중분류 버튼이 사라지지 않게
            int unused = state.getUsedItemIds().contains(item.getId()) ? 0 : 1;
            Map<String, Integer> counts = result.get(item.getCategory().name());
            counts.merge(ALL, unused, Integer::sum);
            if (item.getSubCategory() != null) {
                counts.merge(item.getSubCategory(), unused, Integer::sum);
                String boardSub = PartyBoardSub.of(item.getCategory().name(), item.getSubCategory());
                if (boardSub != null && !boardSub.equals(item.getSubCategory())) {
                    counts.merge(boardSub, unused, Integer::sum);
                }
            }
        }
        return result;
    }

    /**
     * 낼 수 있는 본게임 문제. 사진 문제는 파일명만으로는 부족하고 파일이 폴더에 실제로 있어야 한다 —
     * TSV 에는 수집 전부터 파일명이 적혀 있다.
     */
    public List<PartyItem> playableItems() {
        return partyItemRepository.findPlayable().stream()
                .filter(item -> item.getPresentation() != PartyPresentation.IMAGE
                        || imageStore.exists(item.getImagePath()))
                .toList();
    }

    public synchronized void show() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.READY) {
            throw new PartyGameException("먼저 문제를 뽑으세요");
        }
        requireNobodyDone(state);
        undos.clear();
        state.setPhase(PartyPhase.SHOW);
        state.setRound(state.getRound() + 1);
        state.setTimerStartedAt(LocalDateTime.now());
        commit(state);
    }

    // ---------- 판정·점수 ----------

    public synchronized void correct(PartyTeam team) {
        PartyGameState state = requireShowing();
        remember(teamLabel(state, team) + " 정답");
        addEscaped(state, team, 1);
        reveal(state, team);
    }

    public synchronized void miss() {
        PartyGameState state = requireShowing();
        remember("못 맞힘");
        reveal(state, null);
    }

    /** 보드 표시만 바꾼다. 점수·이력에 남지 않는다. */
    public synchronized void wrong(PartyTeam team) {
        PartyGameState state = requireShowing();
        if (state.getWrongTeam() == team) {
            return; // 두 번 누름 — 바뀌는 것이 없으면 되돌리기 칸을 쓰지 않는다
        }
        remember(teamLabel(state, team) + " 오답");
        state.setWrongTeam(team);
        state.getWrongTeams().add(team);
        commit(state);
    }

    /** 탈출한 사람 수를 고친다 — delta 가 1 이면 남은 인원이 1명 준다. */
    public synchronized void adjustScore(PartyTeam team, int delta) {
        PartyGameState state = holder.get();
        if (escapedAfter(state, team, delta) == state.getScores().get(team)) {
            return;
        }
        remember(teamLabel(state, team) + " 남은 인원 " + (delta > 0 ? "−" : "+"), true);
        addEscaped(state, team, delta);
        commit(state);
    }

    public synchronized void setChooser(PartyTeam team) {
        PartyGameState state = holder.get();
        if (state.getChooser() == team) {
            return;
        }
        remember("고르는 팀 " + teamLabel(state, team), true);
        state.setChooser(team);
        commit(state);
    }

    /** 유형을 고를 팀. 정한 적이 없으면 스피드퀴즈에서 이긴 팀, 그것도 없으면 null. */
    private PartyTeam chooser(PartyGameState state) {
        if (state.getChooser() != null) {
            return state.getChooser();
        }
        String firstPick = speedQuizService.boardView().firstPick();
        return firstPick == null ? null : PartyTeam.valueOf(firstPick);
    }

    /** 이긴 판 수를 고친다. 0 ~ WINS_NEEDED. 최종 승리가 되면 종료 화면으로 간다. */
    public synchronized void adjustWins(PartyTeam team, int delta) {
        PartyGameState state = holder.get();
        if (delta > 0 && champion(state) == team.other()) {
            throw new PartyGameException("이미 " + WINS_NEEDED + "승인 팀이 있습니다");
        }
        int wins = Math.max(0, Math.min(WINS_NEEDED, state.getWins().get(team) + delta));
        if (wins == state.getWins().get(team)) {
            return;
        }
        // 문제가 떠 있으면 그 라운드를 마친 뒤(next)에 끝난다
        boolean finishes = delta > 0 && wins == WINS_NEEDED
                && state.getPhase() != PartyPhase.SHOW && state.getPhase() != PartyPhase.REVEAL;
        remember(teamLabel(state, team) + " 승수 " + (delta > 0 ? "+" : "−"), !finishes);
        state.getWins().put(team, wins);
        if (finishes) {
            releaseUnshown(state);
            clearQuestion(state);
            state.setPhase(PartyPhase.END);
        }
        commit(state);
    }

    /** 두 팀의 남은 인원만 처음으로 되돌린다. 승수·라운드·낸 문제는 그대로다. 판을 이긴 팀이 있으면 그 승리가 사라지므로 거부한다. */
    public synchronized void resetPeople() {
        PartyGameState state = holder.get();
        if (setWinner(state) != null) {
            throw new PartyGameException("판이 끝났습니다 — 다음으로 넘어가면 인원이 저절로 다시 찹니다");
        }
        if (state.getScores().equals(PartyGameState.zeroScores())) {
            return;
        }
        remember("인원 초기화", true);
        state.setScores(PartyGameState.zeroScores());
        commit(state);
    }

    /**
     * 직전 조작 하나를 취소한다: 판정·점수·승수·판 넘기기·종료·팀 설정 앞의 상태로 돌아간다.
     * 정답을 잘못 눌렀으면 문제가 떠 있던 때로 돌아가 다시 판정한다 — 인원·고르는 팀·이력이 함께 되돌아간다.
     */
    public synchronized void undo() {
        Undo last = undos.poll();
        if (last == null) {
            throw new PartyGameException("되돌릴 것이 없습니다");
        }
        PartyGameState now = holder.get();
        PartyGameState before = last.before();
        if (last.valuesOnly()) {
            now.setScores(before.getScores());
            now.setWins(before.getWins());
            now.setChooser(before.getChooser());
            now.setTeamNames(before.getTeamNames());
            now.setTeamSizes(before.getTeamSizes());
            commit(now);
            return;
        }
        before.setVersion(now.getVersion());
        // 재생 명령·힌트는 되돌리지 않는다 — 번호가 줄면 지난 명령이 다시 실행되고, 보여 준 힌트는 이미 보였다
        before.setPlayerSeq(now.getPlayerSeq());
        before.setPlayerCmd(now.getPlayerCmd());
        if (sameQuestion(before.getQuestion(), now.getQuestion())) {
            before.setHintsOpened(now.getHintsOpened());
        }
        holder.replace(before);
        commit(before);
    }

    private static boolean sameQuestion(PartyGameState.Question a, PartyGameState.Question b) {
        return a != null && b != null && Objects.equals(a.getItemId(), b.getItemId())
                && Objects.equals(a.getSongId(), b.getSongId());
    }

    private void remember(String label) {
        remember(label, false);
    }

    private void remember(String label, boolean valuesOnly) {
        undos.push(new Undo(label, holder.copy(), valuesOnly));
        if (undos.size() > UNDO_MAX) {
            undos.removeLast();
        }
    }

    private static String teamLabel(PartyGameState state, PartyTeam team) {
        return state.getTeamNames().get(team);
    }

    /**
     * 전원 탈출해 지금 판을 이긴 팀. 맞혀서든 남은 인원을 고쳐서든 0명이면 이긴 것이다. 문제가 떠 있거나 종료 화면이면 null.
     * 두 팀이 다 0명이면(± 를 잘못 누른 경우) 방금 맞힌 팀, 그것도 없으면 null.
     */
    private static PartyTeam setWinner(PartyGameState state) {
        if (state.getPhase() == PartyPhase.SHOW || state.getPhase() == PartyPhase.END) {
            return null;
        }
        boolean doneA = left(state, PartyTeam.A) == 0;
        boolean doneB = left(state, PartyTeam.B) == 0;
        if (doneA && doneB) {
            return state.getScoringTeam();
        }
        return doneA ? PartyTeam.A : doneB ? PartyTeam.B : null;
    }

    /** 판이 끝났는데 문제를 더 내지 않게 한다. */
    private static void requireNobodyDone(PartyGameState state) {
        PartyTeam winner = setWinner(state);
        if (winner != null) {
            throw new PartyGameException(teamLabel(state, winner) + " 전원 탈출 — 먼저 이 판을 끝내고 다음으로 넘어가세요");
        }
        if (left(state, PartyTeam.A) == 0) {
            throw new PartyGameException("두 팀 모두 0명입니다 — 남은 인원을 고치세요");
        }
    }

    /**
     * 다음으로 넘어갈 때 그 판의 승패를 반영한다: 이긴 팀이 있으면 1승이고 다음 유형도 그 팀이 고른다.
     * 최종 승리가 아니면 두 팀 인원을 다시 채운다. 공개 중에는 세지 않는다 — 잘못 누른 정답을 고칠 수 있게.
     *
     * @return 최종 승리가 정해졌으면 true
     */
    private static boolean settleSet(PartyGameState state) {
        if (champion(state) != null) {
            return true;
        }
        PartyTeam team = setWinner(state);
        if (team == null) {
            return false;
        }
        state.setChooser(team);
        int wins = Math.min(WINS_NEEDED, state.getWins().get(team) + 1);
        state.getWins().put(team, wins);
        if (wins == WINS_NEEDED) {
            return true;
        }
        state.setScores(PartyGameState.zeroScores());
        return false;
    }

    /** 최종 승리에 필요한 승수를 채운 팀. 없으면 null. */
    private static PartyTeam champion(PartyGameState state) {
        for (PartyTeam team : PartyTeam.values()) {
            if (state.getWins().get(team) >= WINS_NEEDED) {
                return team;
            }
        }
        return null;
    }

    private static void addEscaped(PartyGameState state, PartyTeam team, int delta) {
        state.getScores().put(team, escapedAfter(state, team, delta));
    }

    private static int escapedAfter(PartyGameState state, PartyTeam team, int delta) {
        return Math.max(0, Math.min(state.getTeamSizes().get(team), state.getScores().get(team) + delta));
    }

    /** 아직 탈출하지 못한 사람 수. 0 이면 그 팀이 이 판을 이긴다. */
    private static int left(PartyGameState state, PartyTeam team) {
        return Math.max(0, state.getTeamSizes().get(team) - state.getScores().get(team));
    }

    // ---------- 힌트·재생 ----------

    public synchronized void openHint() {
        PartyGameState state = requireShowing();
        PartyGameState.Question question = state.getQuestion();
        if (!PartyCategory.GAME.name().equals(question.getCategory())) {
            throw new PartyGameException("힌트는 GAME 문제에만 있습니다");
        }
        if (state.getHintsOpened() >= question.getHints().size()) {
            throw new PartyGameException("더 열 힌트가 없습니다");
        }
        state.setHintsOpened(state.getHintsOpened() + 1);
        commit(state);
    }

    public synchronized void play() {
        command("PLAY");
    }

    public synchronized void pause() {
        command("PAUSE");
    }

    public synchronized void restart() {
        command("RESTART");
    }

    private void command(String cmd) {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.SHOW && state.getPhase() != PartyPhase.REVEAL) {
            throw new PartyGameException("문제가 떠 있지 않습니다");
        }
        if (state.getQuestion().getPresentation() != PartyPresentation.AUDIO) {
            throw new PartyGameException("재생할 것이 없는 문제입니다");
        }
        state.setPlayerSeq(state.getPlayerSeq() + 1);
        state.setPlayerCmd(cmd);
        commit(state);
    }

    // ---------- 단계 전환 ----------

    /**
     * 최종 승리가 정해졌으면 종료 화면으로, 아니면 대기로(판이 끝났으면 다음 판).
     * 정답 공개가 아니어도 전원 탈출한 팀이 있으면(남은 인원을 고쳐서) 그 판을 끝낸다.
     */
    public synchronized void next() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.REVEAL && setWinner(state) == null) {
            throw new PartyGameException("정답 공개 뒤에만 다음으로 넘어갑니다");
        }
        remember("다음으로 넘기기");
        boolean finished = settleSet(state);
        releaseUnshown(state);
        clearQuestion(state);
        state.setPhase(finished ? PartyPhase.END : PartyPhase.WAIT);
        commit(state);
    }

    public synchronized void showScores() {
        PartyGameState state = holder.get();
        if (state.getPhase() == PartyPhase.SHOW || state.getPhase() == PartyPhase.END) {
            throw new PartyGameException(state.getPhase() == PartyPhase.SHOW
                    ? "판정을 먼저 끝내세요" : "게임이 끝났습니다");
        }
        if (state.getPhase() == PartyPhase.REVEAL || setWinner(state) != null) {
            remember("남은 인원 보이기");
        }
        boolean finished = settleSet(state);
        releaseUnshown(state);
        clearQuestion(state);
        state.setPhase(finished ? PartyPhase.END : PartyPhase.SCORES);
        commit(state);
    }

    /**
     * 점수판에서 대기로. 잘못 누른 종료도 여기로 되돌린다 — 점수·이력·낸 문제는 그대로다.
     * 뽑기만 한 상태에서는 유형 다시 고르기 — 뽑은 문제는 다시 나올 수 있게 돌려놓는다.
     */
    public synchronized void backToWait() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.SCORES && state.getPhase() != PartyPhase.END
                && state.getPhase() != PartyPhase.READY) {
            throw new PartyGameException("점수판이나 종료 화면이 떠 있지 않습니다");
        }
        if (state.getPhase() == PartyPhase.END) {
            remember("대기로 복귀");
        }
        // 최종 승리 뒤에 돌아오면 마지막 1승도 거둔다 — 이긴 팀이 있는 채로 문제를 더 내지 않게
        PartyTeam champion = state.getPhase() == PartyPhase.END ? champion(state) : null;
        if (champion != null) {
            state.getWins().put(champion, WINS_NEEDED - 1);
        }
        releaseUnshown(state);
        clearQuestion(state);
        state.setPhase(PartyPhase.WAIT);
        commit(state);
    }

    public synchronized void end() {
        PartyGameState state = holder.get();
        if (state.getPhase() == PartyPhase.SHOW) {
            throw new PartyGameException("판정을 먼저 끝내세요");
        }
        remember("게임 종료");
        settleSet(state);
        releaseUnshown(state);
        clearQuestion(state);
        state.setPhase(PartyPhase.END);
        commit(state);
        log.info("Party game ended: rounds={} scoreA={} scoreB={}", state.getRound(),
                state.getScores().get(PartyTeam.A), state.getScores().get(PartyTeam.B));
    }

    /** 전부 비우고 새로 시작한다(스피드퀴즈 포함). */
    public synchronized void newGame() {
        newGame(false);
    }

    /**
     * 새 판. keepUsed 면 점수·이력만 비우고 이미 낸 문제 기록은 남긴다 —
     * 같은 날 2판·3판에서 앞 판 문제가 다시 나오지 않게.
     * 아니면 스피드퀴즈도 함께 비운다 — 전날 리허설 결과가 첫 유형 선택권으로 남지 않게.
     */
    public synchronized void newGame(boolean keepUsed) {
        newGame(keepUsed, false);
    }

    /** practice 면 연습경기로 시작한다. 다음 새 게임(본게임)에서 저절로 풀린다. */
    public synchronized void newGame(boolean keepUsed, boolean practice) {
        PartyGameState previous = holder.get();
        undos.clear();
        releaseUnshown(previous);
        if (!keepUsed) {
            speedQuizService.reset();
        }
        holder.reset();
        PartyGameState state = holder.get();
        state.setPractice(practice);
        boolean carried = practice;
        if (keepUsed) {
            state.getUsedItemIds().addAll(previous.getUsedItemIds());
            state.getUsedSongIds().addAll(previous.getUsedSongIds());
            carried = true;
        }
        // 팀 이름·인원은 게임 기록이 아니라 설정이다 — 어느 새 게임에서도 남긴다
        if (!state.getTeamNames().equals(previous.getTeamNames())) {
            state.getTeamNames().putAll(previous.getTeamNames());
            carried = true;
        }
        if (!state.getTeamSizes().equals(previous.getTeamSizes())) {
            state.getTeamSizes().putAll(previous.getTeamSizes());
            carried = true;
        }
        if (carried) {
            commit(state);
        }
    }

    /** 팀 이름(앞뒤 공백 제거 후 1~10자, 두 팀이 달라야 함). 어느 단계에서든 바꿀 수 있다. */
    public synchronized void renameTeams(String nameA, String nameB) {
        setTeams(nameA, nameB, null, null);
    }

    /** 팀 이름과 인원(1~30명). 인원이 null 이면 그대로 둔다. 게임 중에 바꾸면 남은 인원이 그만큼 달라진다. */
    public synchronized void setTeams(String nameA, String nameB, Integer sizeA, Integer sizeB) {
        String a = teamName(nameA);
        String b = teamName(nameB);
        if (a.equals(b)) {
            throw new PartyInputException("두 팀 이름이 같습니다");
        }
        requireTeamSize(sizeA);
        requireTeamSize(sizeB);
        PartyGameState state = holder.get();
        if (a.equals(state.getTeamNames().get(PartyTeam.A)) && b.equals(state.getTeamNames().get(PartyTeam.B))
                && (sizeA == null || sizeA.equals(state.getTeamSizes().get(PartyTeam.A)))
                && (sizeB == null || sizeB.equals(state.getTeamSizes().get(PartyTeam.B)))) {
            return;
        }
        remember("팀 이름·인원 저장", true);
        state.getTeamNames().put(PartyTeam.A, a);
        state.getTeamNames().put(PartyTeam.B, b);
        if (sizeA != null) {
            state.getTeamSizes().put(PartyTeam.A, sizeA);
        }
        if (sizeB != null) {
            state.getTeamSizes().put(PartyTeam.B, sizeB);
        }
        commit(state);
    }

    private static void requireTeamSize(Integer size) {
        if (size != null && (size < 1 || size > TEAM_SIZE_MAX)) {
            throw new PartyInputException("팀 인원은 1~" + TEAM_SIZE_MAX + "명으로 정해 주세요");
        }
    }

    private static String teamName(String raw) {
        String name = raw == null ? "" : raw.strip();
        int length = name.codePointCount(0, name.length());
        if (length < 1 || length > TEAM_NAME_MAX) {
            throw new PartyInputException("팀 이름은 1~" + TEAM_NAME_MAX + "자로 정해 주세요");
        }
        return name;
    }

    /**
     * 띄운 문제를 정답 공개 없이 거둔다 — 영상이 죽었거나 사진이 깨졌을 때.
     * 라운드 번호는 되돌리고 이력에 남기지 않는다. 그 문제는 다시 나오지 않는다.
     */
    public synchronized void cancelShow() {
        PartyGameState state = requireShowing();
        remember("거두기");
        state.setRound(state.getRound() - 1);
        clearQuestion(state);
        // 문제가 떠 있는 동안 승수를 고쳐 최종 승리가 정해졌으면 종료 화면으로
        state.setPhase(champion(state) != null ? PartyPhase.END : PartyPhase.WAIT);
        commit(state);
    }

    // ---------- 조회 ----------

    public synchronized PartyBoardView boardView() {
        PartyGameState state = holder.get();
        PartyPhase phase = state.getPhase();
        PartyGameState.Question question = state.getQuestion();
        boolean onBoard = question != null && (phase == PartyPhase.SHOW || phase == PartyPhase.REVEAL);

        PartyBoardView.Item item = null;
        List<String> hints = List.of();
        PartyBoardView.Reveal reveal = null;
        if (onBoard) {
            item = toItem(question, PartyBoardSub.of(question.getCategory(), question.getSubCategory()));
            hints = List.copyOf(question.getHints().subList(0, state.getHintsOpened()));
        }
        if (onBoard && phase == PartyPhase.REVEAL) {
            reveal = new PartyBoardView.Reveal(question.getAnswer(), question.getDetail(), question.getSource(),
                    name(state.getScoringTeam()));
        }

        // 두 팀 모두 오답: 재생형은 끝까지 들으며 자유 도전, 정지형은 MC 가 [못 맞힘] (plan §4-2)
        boolean bothWrong = onBoard && state.getWrongTeams().size() == PartyTeam.values().length;

        Map<String, String> teamNames = new LinkedHashMap<>();
        Map<String, Integer> scores = new LinkedHashMap<>();
        Map<String, Integer> sizes = new LinkedHashMap<>();
        Map<String, Integer> left = new LinkedHashMap<>();
        Map<String, Integer> wins = new LinkedHashMap<>();
        for (PartyTeam team : PartyTeam.values()) {
            teamNames.put(team.name(), state.getTeamNames().get(team));
            scores.put(team.name(), state.getScores().get(team));
            sizes.put(team.name(), state.getTeamSizes().get(team));
            left.put(team.name(), left(state, team));
            wins.put(team.name(), state.getWins().get(team));
        }
        return new PartyBoardView(state.getVersion(),
                (phase == PartyPhase.READY ? PartyPhase.WAIT : phase).name(),
                state.getRound(), state.isPractice(), teamNames, scores, sizes, left, wins, WINS_NEEDED,
                name(setWinner(state)), name(chooser(state)),
                phase == PartyPhase.READY && question != null ? new PartyBoardView.Pick(question.getCategory(),
                        PartyBoardSub.of(question.getCategory(), question.getPickedSub())) : null,
                item, hints,
                onBoard ? name(state.getWrongTeam()) : null, bothWrong,
                bothWrong && question.getPresentation() == PartyPresentation.AUDIO, reveal,
                new PartyBoardView.Player(state.getPlayerSeq(), onBoard ? state.getPlayerCmd() : null),
                onBoard ? state.getTimerStartedAt() : null,
                onBoard && state.getTimerStartedAt() != null
                        ? (int) Duration.between(state.getTimerStartedAt(), LocalDateTime.now()).toSeconds() : null);
    }

    private static PartyBoardView.Item toItem(PartyGameState.Question question, String subCategory) {
        return new PartyBoardView.Item(question.getCategory(), subCategory,
                question.getPresentation().name(), question.getVideoId(), question.getStartTime(),
                question.getDuration(),
                question.getImagePath() == null ? null
                        : IMAGE_URL_PREFIX + UriUtils.encodePathSegment(question.getImagePath(), StandardCharsets.UTF_8),
                question.getQuestionText());
    }

    public synchronized PartyConsoleView consoleView() {
        PartyGameState state = holder.get();
        PartyGameState.Question question = state.getQuestion();
        PartyConsoleView.Card card = question == null ? null
                : new PartyConsoleView.Card(question.getCategory(), question.getSubCategory(), question.getPickedSub(),
                question.getPresentation().name(), question.getAnswer(), question.getAliases(),
                question.getDetail(), question.getSource(), List.copyOf(question.getHints()),
                state.getHintsOpened(), question.getDifficulty());
        return new PartyConsoleView(state.getPhase().name(), boardView(), card,
                question == null ? null : toItem(question, question.getSubCategory()),
                List.copyOf(state.getHistory()), undos.isEmpty() ? null : undos.peek().label(), holder.isSaveFailed());
    }

    // ---------- 내부 ----------

    private static boolean isAll(String subCategory) {
        return subCategory == null || subCategory.isBlank() || ALL.equals(subCategory);
    }

    private static String name(PartyTeam team) {
        return team == null ? null : team.name();
    }

    private void requirePickable(PartyGameState state) {
        if (state.getPhase() == PartyPhase.SHOW) {
            throw new PartyGameException("판정을 먼저 끝내세요");
        }
        if (state.getPhase() == PartyPhase.END) {
            throw new PartyGameException("게임이 끝났습니다. 새 게임을 시작하세요");
        }
        requireNobodyDone(state);
    }

    private PartyGameState requireShowing() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.SHOW) {
            throw new PartyGameException("문제가 떠 있지 않습니다");
        }
        return state;
    }

    /** 뽑기만 하고 아직 띄우지 않은 문제의 id. 없으면 null. */
    private static Long heldItemId(PartyGameState state) {
        return state.getPhase() == PartyPhase.READY && state.getQuestion() != null
                ? state.getQuestion().getItemId() : null;
    }

    private static Long heldSongId(PartyGameState state) {
        return state.getPhase() == PartyPhase.READY && state.getQuestion() != null
                ? state.getQuestion().getSongId() : null;
    }

    /** 뽑기만 하고 띄우지 않은 문제는 다시 나올 수 있게 돌려놓는다. */
    private void releaseUnshown(PartyGameState state) {
        PartyGameState.Question question = state.getQuestion();
        if (state.getPhase() != PartyPhase.READY || question == null) {
            return;
        }
        if (question.getItemId() != null) {
            state.getUsedItemIds().remove(question.getItemId());
        }
        if (question.getSongId() != null) {
            state.getUsedSongIds().remove(question.getSongId());
        }
    }

    private void ready(PartyGameState state, PartyGameState.Question question, String pickedSub) {
        clearQuestion(state);
        question.setPickedSub(isAll(pickedSub) ? ALL : pickedSub);
        state.setQuestion(question);
        state.setPhase(PartyPhase.READY);
        commit(state);
    }

    private void clearQuestion(PartyGameState state) {
        state.setQuestion(null);
        state.setHintsOpened(0);
        state.setWrongTeam(null);
        state.getWrongTeams().clear();
        state.setScoringTeam(null);
        state.setTimerStartedAt(null);
        state.setPlayerCmd(null);
    }

    private void reveal(PartyGameState state, PartyTeam scoringTeam) {
        PartyGameState.Question question = state.getQuestion();
        // 맞힌 팀이 이어서 고르고, 못 맞힌 라운드는 직전에 안 고른 팀 (plan §4-5)
        PartyTeam chooser = chooser(state);
        state.setChooser(scoringTeam != null ? scoringTeam : chooser == null ? null : chooser.other());
        state.setScoringTeam(scoringTeam);
        state.setPhase(PartyPhase.REVEAL);
        int set = state.getWins().values().stream().mapToInt(Integer::intValue).sum() + 1;
        state.getHistory().add(new PartyGameState.HistoryEntry(set, state.getRound(), question.getCategory(),
                question.getSubCategory(), question.getAnswer(), scoringTeam));
        commit(state);
    }

    private void commit(PartyGameState state) {
        state.setVersion(state.getVersion() + 1);
        holder.save();
    }

    private PartyGameState.Question toQuestion(PartyItem item) {
        PartyGameState.Question question = new PartyGameState.Question();
        question.setItemId(item.getId());
        question.setCategory(item.getCategory().name());
        question.setSubCategory(item.getSubCategory());
        question.setPresentation(item.getPresentation());
        question.setAnswer(item.getAnswer());
        question.setAliases(item.getAnswerAliases());
        question.setDetail(item.getDetail());
        question.setSource(item.getSourceNote());
        question.setVideoId(item.getYoutubeVideoId());
        question.setStartTime(item.getStartTime());
        question.setDuration(item.getPlayDuration());
        question.setImagePath(item.getImagePath());
        question.setQuestionText(item.getQuestionText());
        question.setDifficulty(item.getDifficulty());
        question.setHints(new ArrayList<>(Stream.of(item.getHint1(), item.getHint2(), item.getHint3())
                .filter(Objects::nonNull).toList()));
        return question;
    }

    private PartyGameState.Question toQuestion(Song song) {
        PartyGameState.Question question = new PartyGameState.Question();
        question.setSongId(song.getId());
        question.setCategory(SONG);
        question.setSubCategory(song.getReleaseYear() == null ? ALL : PartySongBand.of(song.getReleaseYear()).label());
        question.setPresentation(PartyPresentation.AUDIO);
        question.setAnswer(song.getTitle());
        question.setAliases(songAnswerRepository.findBySongId(song.getId()).stream()
                .map(SongAnswer::getAnswer)
                .filter(answer -> !answer.equals(song.getTitle()))
                .distinct()
                .collect(Collectors.joining(", ")));
        question.setDetail(song.getReleaseYear() == null ? song.getArtist()
                : song.getArtist() + " · " + song.getReleaseYear());
        question.setVideoId(song.getYoutubeVideoId());
        question.setStartTime(song.getStartTime());
        question.setDuration(song.getPlayDuration());
        return question;
    }
}
