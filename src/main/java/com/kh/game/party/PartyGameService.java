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
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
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
    static final int MEMBER_NAME_MAX = 8;
    static final int ROSTER_MAX = 10;
    private static final String IMAGE_URL_PREFIX = "/admin/party/images/";

    private final PartyItemRepository partyItemRepository;
    private final PartySongRepository partySongRepository;
    private final SongAnswerRepository songAnswerRepository;
    private final PartyGameHolder holder;
    private final PartyImageStore imageStore;
    private final Random random = new Random();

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
                .filter(item -> isAll(subCategory) || subCategory.equals(item.getSubCategory()))
                .filter(item -> !state.getUsedItemIds().contains(item.getId()) || item.getId().equals(held))
                .toList();
        if (candidates.isEmpty()) {
            throw new PartyGameException("남은 문제가 없습니다");
        }
        // 뽑을 것이 있다는 게 확인된 뒤에만 들고 있던 문제를 돌려놓는다 — 실패한 다시 뽑기가 그 문제를 안 쓴 것으로 만들지 않게
        releaseUnshown(state);
        PartyItem item = candidates.get(random.nextInt(candidates.size()));

        state.getUsedItemIds().add(item.getId());
        ready(state, toQuestion(item));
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
        ready(state, toQuestion(song));
    }

    /** 대분류 → 중분류 → 남은 문제 수. 각 대분류에 '전체' 가 있다. */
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
        state.setPhase(PartyPhase.SHOW);
        state.setRound(state.getRound() + 1);
        state.setTimerStartedAt(LocalDateTime.now());
        commit(state);
    }

    // ---------- 판정·점수 ----------

    public synchronized void correct(PartyTeam team) {
        PartyGameState state = requireShowing();
        state.getScores().merge(team, 1, Integer::sum);
        reveal(state, team);
    }

    public synchronized void miss() {
        reveal(requireShowing(), null);
    }

    /** 보드 표시만 바꾼다. 점수·이력에 남지 않는다. */
    public synchronized void wrong(PartyTeam team) {
        PartyGameState state = requireShowing();
        state.setWrongTeam(team);
        state.getWrongTeams().add(team);
        commit(state);
    }

    public synchronized void adjustScore(PartyTeam team, int delta) {
        PartyGameState state = holder.get();
        requireNotGift(state);
        state.getScores().merge(team, delta, (current, change) -> Math.max(0, current + change));
        refreshEndedSet(state);
        commit(state);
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

    public synchronized void next() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.REVEAL) {
            throw new PartyGameException("정답 공개 뒤에만 다음으로 넘어갑니다");
        }
        clearQuestion(state);
        state.setPhase(PartyPhase.WAIT);
        commit(state);
    }

    public synchronized void showScores() {
        PartyGameState state = holder.get();
        requireNotGift(state);
        if (state.getPhase() == PartyPhase.SHOW || state.getPhase() == PartyPhase.END) {
            throw new PartyGameException(state.getPhase() == PartyPhase.SHOW
                    ? "판정을 먼저 끝내세요" : "게임이 끝났습니다");
        }
        releaseUnshown(state);
        clearQuestion(state);
        state.setPhase(PartyPhase.SCORES);
        commit(state);
    }

    /** 점수판에서 대기로. 잘못 누른 종료도 여기로 되돌린다 — 점수·이력·낸 문제는 그대로고 그 판의 승수만 빠진다. */
    public synchronized void backToWait() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.SCORES && state.getPhase() != PartyPhase.END) {
            throw new PartyGameException("점수판이나 종료 화면이 떠 있지 않습니다");
        }
        if (hasEndedSet(state)) {
            state.getSets().remove(state.getSets().size() - 1);
        }
        state.setPhase(PartyPhase.WAIT);
        commit(state);
    }

    /** 이 판을 끝낸다. 이긴 팀에 1승이 붙는다(연습경기는 안 붙음). */
    public synchronized void end() {
        PartyGameState state = requireSetRunning();
        if (state.getPhase() == PartyPhase.SHOW) {
            throw new PartyGameException("판정을 먼저 끝내세요");
        }
        releaseUnshown(state);
        clearQuestion(state);
        state.setPhase(PartyPhase.END);
        if (!state.isPractice()) {
            state.getSets().add(new PartyGameState.SetResult(PartyMatch.winner(state),
                    new ArrayList<>(state.getEscapes())));
        }
        commit(state);
        log.info("Party game ended: rounds={} scoreA={} scoreB={}", state.getRound(),
                state.getScores().get(PartyTeam.A), state.getScores().get(PartyTeam.B));
    }

    /** 전부 비우고 새로 시작한다. */
    public synchronized void newGame() {
        newGame(false);
    }

    /**
     * 새 판. keepUsed 면 점수·이력만 비우고 이미 낸 문제 기록은 남긴다 —
     * 같은 날 2판·3판에서 앞 판 문제가 다시 나오지 않게.
     */
    public synchronized void newGame(boolean keepUsed) {
        newGame(keepUsed, false);
    }

    /** practice 면 연습경기로 시작한다. 다음 새 게임(본게임)에서 저절로 풀린다. */
    public synchronized void newGame(boolean keepUsed, boolean practice) {
        PartyGameState previous = holder.get();
        holder.reset();
        PartyGameState state = holder.get();
        state.setPractice(practice);
        boolean carried = practice;
        if (keepUsed) {
            state.getUsedItemIds().addAll(previous.getUsedItemIds());
            state.getUsedSongIds().addAll(previous.getUsedSongIds());
            carried = true;
        }
        // 팀 이름·명단·판 수는 게임 기록이 아니라 설정이다 — 어느 새 게임에서도 남긴다
        if (!state.getTeamNames().equals(previous.getTeamNames())) {
            state.getTeamNames().putAll(previous.getTeamNames());
            carried = true;
        }
        if (!state.getRosters().equals(previous.getRosters()) || state.getBestOf() != previous.getBestOf()) {
            state.setRosters(previous.getRosters());
            state.setBestOf(previous.getBestOf());
            carried = true;
        }
        if (carried) {
            commit(state);
        }
    }

    /** 팀 이름(앞뒤 공백 제거 후 1~10자, 두 팀이 달라야 함). 어느 단계에서든 바꿀 수 있다. */
    public synchronized void renameTeams(String nameA, String nameB) {
        String a = teamName(nameA);
        String b = teamName(nameB);
        if (a.equals(b)) {
            throw new PartyInputException("두 팀 이름이 같습니다");
        }
        PartyGameState state = holder.get();
        state.getTeamNames().put(PartyTeam.A, a);
        state.getTeamNames().put(PartyTeam.B, b);
        commit(state);
    }

    private static String teamName(String raw) {
        String name = raw == null ? "" : raw.strip();
        int length = name.codePointCount(0, name.length());
        if (length < 1 || length > TEAM_NAME_MAX) {
            throw new PartyInputException("팀 이름은 1~" + TEAM_NAME_MAX + "자로 정해 주세요");
        }
        return name;
    }

    // ---------- 명단·탈출 ----------

    /**
     * 팀별 명단을 바꾼다. 게임 도중에도 된다 — 사라진 이름과 새 이름의 수가 같으면 오타를 고친 것으로 보고
     * 탈출 기록을 새 이름으로 옮긴다. 탈출한 사람을 빼는 것은 거부한다.
     */
    public synchronized void setRosters(String namesA, String namesB) {
        Map<PartyTeam, List<String>> next = new EnumMap<>(PartyTeam.class);
        next.put(PartyTeam.A, parseRoster(namesA));
        next.put(PartyTeam.B, parseRoster(namesB));
        PartyGameState state = holder.get();
        requireNotGift(state);

        Map<PartyTeam, Map<String, String>> renamed = new EnumMap<>(PartyTeam.class);
        for (PartyTeam team : PartyTeam.values()) {
            renamed.put(team, renames(state, team, next.get(team)));
        }
        Stream.concat(state.getEscapes().stream(), state.getSets().stream().flatMap(set -> set.getEscapes().stream()))
                .distinct()  // 종료 화면의 판은 지금 판과 같은 기록을 가리킨다 — 두 번 바꾸지 않게
                .forEach(escape -> escape.setName(
                        renamed.get(escape.getTeam()).getOrDefault(escape.getName(), escape.getName())));
        state.setRosters(next);
        refreshEndedSet(state);
        commit(state);
    }

    private static Map<String, String> renames(PartyGameState state, PartyTeam team, List<String> next) {
        List<String> current = state.getRosters().get(team);
        List<String> removed = current.stream().filter(name -> !next.contains(name)).toList();
        List<String> added = next.stream().filter(name -> !current.contains(name)).toList();
        Map<String, String> renames = new LinkedHashMap<>();
        if (removed.size() == added.size()) {
            for (int i = 0; i < removed.size(); i++) {
                renames.put(removed.get(i), added.get(i));
            }
            return renames;
        }
        List<String> escaped = PartyMatch.escaped(state.getEscapes(), team);
        removed.stream().filter(escaped::contains).findFirst().ifPresent(name -> {
            throw new PartyGameException("이미 탈출한 사람은 명단에서 뺄 수 없습니다: " + name);
        });
        return renames;
    }

    private static List<String> parseRoster(String raw) {
        List<String> names = Stream.of((raw == null ? "" : raw).split("[\r\n,]"))
                .map(String::strip).filter(name -> !name.isEmpty()).toList();
        if (names.size() > ROSTER_MAX) {
            throw new PartyInputException("한 팀은 " + ROSTER_MAX + "명까지입니다");
        }
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            if (name.codePointCount(0, name.length()) > MEMBER_NAME_MAX) {
                throw new PartyInputException("이름은 " + MEMBER_NAME_MAX + "자까지입니다: " + name);
            }
            if (!seen.add(name)) {
                throw new PartyInputException("같은 팀에 같은 이름이 있습니다: " + name);
            }
        }
        return new ArrayList<>(names);
    }

    /** 점수는 건드리지 않는다 — 점수는 [팀 정답]과 ± 가, 탈출은 이름이 맡는다. */
    public synchronized void escape(PartyTeam team, String name) {
        PartyGameState state = requireSetRunning();
        if (!state.getRosters().get(team).contains(name)) {
            throw new PartyInputException("명단에 없는 이름입니다: " + name);
        }
        if (PartyMatch.escaped(state.getEscapes(), team).contains(name)) {
            throw new PartyGameException("이미 탈출한 사람입니다: " + name);
        }
        state.getEscapes().add(new PartyGameState.Escape(team, name, state.getRound()));
        commit(state);
    }

    /** 잘못 누른 탈출을 되돌린다. 뒤 번호는 저절로 당겨진다. */
    public synchronized void cancelEscape(PartyTeam team, String name) {
        PartyGameState state = requireSetRunning();
        if (!state.getEscapes().removeIf(escape -> escape.getTeam() == team && escape.getName().equals(name))) {
            throw new PartyGameException("탈출하지 않은 사람입니다: " + name);
        }
        commit(state);
    }

    // ---------- 판·선물 순서 ----------

    /** 1판을 끝낸 뒤 3판 2선으로 늘리거나, 첫 판만 하고 1판으로 줄일 수 있다. */
    public synchronized void setBestOf(int bestOf) {
        if (bestOf != 1 && bestOf != 3) {
            throw new PartyInputException("1판이나 3판 2선만 됩니다");
        }
        PartyGameState state = holder.get();
        requireNotGift(state);
        boolean onlyFirstSetEnded = state.getPhase() == PartyPhase.END && state.getSets().size() == 1;
        if (bestOf == 1 && !state.getSets().isEmpty() && !onlyFirstSetEnded) {
            throw new PartyGameException("둘째 판부터는 1판으로 줄일 수 없습니다");
        }
        state.setBestOf(bestOf);
        commit(state);
    }

    /** 다음 판. 점수·라운드·탈출·이력만 비우고 이름·승수·낸 문제는 남긴다. */
    public synchronized void nextSet() {
        PartyGameState previous = holder.get();
        if (previous.getPhase() != PartyPhase.END || previous.isPractice()) {
            throw new PartyGameException("본게임 한 판을 끝낸 뒤에만 다음 판을 시작합니다");
        }
        if (PartyMatch.over(previous)) {
            throw new PartyGameException("모든 판이 끝났습니다. 새 게임을 시작하세요");
        }
        newGame(true);
        PartyGameState state = holder.get();
        state.setSets(previous.getSets());
        state.setLotSeed(previous.getLotSeed());
        commit(state);
    }

    public synchronized void showGifts() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.END || state.isPractice() || !PartyMatch.over(state)) {
            throw new PartyGameException("모든 판을 끝낸 뒤에만 선물 순서를 보여 줍니다");
        }
        if (state.getRosters().values().stream().allMatch(List::isEmpty)) {
            throw new PartyGameException("명단이 없어 선물 순서를 정할 수 없습니다");
        }
        state.setPhase(PartyPhase.GIFT);
        commit(state);
    }

    public synchronized void hideGifts() {
        PartyGameState state = holder.get();
        if (state.getPhase() != PartyPhase.GIFT) {
            throw new PartyGameException("선물 순서 화면이 떠 있지 않습니다");
        }
        state.setPhase(PartyPhase.END);
        commit(state);
    }

    private PartyGameState requireSetRunning() {
        PartyGameState state = holder.get();
        if (state.getPhase() == PartyPhase.END || state.getPhase() == PartyPhase.GIFT) {
            throw new PartyGameException("이미 끝난 판입니다. 고치려면 대기로 되돌리세요");
        }
        return state;
    }

    private static void requireNotGift(PartyGameState state) {
        if (state.getPhase() == PartyPhase.GIFT) {
            throw new PartyGameException("선물 순서 화면입니다. 결과 화면으로 돌아간 뒤 하세요");
        }
    }

    /** 종료 화면의 판이 승수에 들어 있는가(연습경기와 옛 상태 파일은 아니다). */
    private static boolean hasEndedSet(PartyGameState state) {
        return state.getPhase() == PartyPhase.END && !state.isPractice() && !state.getSets().isEmpty();
    }

    /** 종료 화면에서 점수나 명단을 고치면 그 판의 승패도 다시 정한다. */
    private static void refreshEndedSet(PartyGameState state) {
        if (hasEndedSet(state)) {
            state.getSets().get(state.getSets().size() - 1).setWinner(PartyMatch.winner(state));
        }
    }

    /**
     * 띄운 문제를 정답 공개 없이 거둔다 — 영상이 죽었거나 사진이 깨졌을 때.
     * 라운드 번호는 되돌리고 이력에 남기지 않는다. 그 문제는 다시 나오지 않는다.
     */
    public synchronized void cancelShow() {
        PartyGameState state = requireShowing();
        state.setRound(state.getRound() - 1);
        clearQuestion(state);
        state.setPhase(PartyPhase.WAIT);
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
            item = toItem(question);
            hints = List.copyOf(question.getHints().subList(0, state.getHintsOpened()));
        }
        if (onBoard && phase == PartyPhase.REVEAL) {
            PartyGameState.Escape escape = escapeOfThisRound(state);
            reveal = new PartyBoardView.Reveal(question.getAnswer(), question.getDetail(), question.getSource(),
                    name(state.getScoringTeam()), escape == null ? null : escape.getName(),
                    escape == null ? null
                            : PartyMatch.escaped(state.getEscapes(), escape.getTeam()).indexOf(escape.getName()) + 1);
        }

        // 두 팀 모두 오답: 재생형은 끝까지 들으며 자유 도전, 정지형은 MC 가 [못 맞힘] (plan §4-2)
        boolean bothWrong = onBoard && state.getWrongTeams().size() == PartyTeam.values().length;

        Map<String, String> teamNames = new LinkedHashMap<>();
        Map<String, Integer> scores = new LinkedHashMap<>();
        Map<String, List<PartyBoardView.Member>> rosters = new LinkedHashMap<>();
        Map<String, List<PartyBoardView.Gift>> gifts = new LinkedHashMap<>();
        for (PartyTeam team : PartyTeam.values()) {
            List<String> escaped = PartyMatch.escaped(state.getEscapes(), team);
            rosters.put(team.name(), state.getRosters().get(team).stream()
                    .map(member -> new PartyBoardView.Member(member,
                            escaped.contains(member) ? escaped.indexOf(member) + 1 : null))
                    .toList());
            if (phase == PartyPhase.GIFT) {
                gifts.put(team.name(), PartyMatch.giftOrder(state, team));
            }
            teamNames.put(team.name(), state.getTeamNames().get(team));
            scores.put(team.name(), state.getScores().get(team));
        }
        return new PartyBoardView(state.getVersion(),
                (phase == PartyPhase.READY ? PartyPhase.WAIT : phase).name(),
                state.getRound(), state.isPractice(), teamNames, scores, item, hints,
                onBoard ? name(state.getWrongTeam()) : null, bothWrong,
                bothWrong && question.getPresentation() == PartyPresentation.AUDIO, reveal,
                new PartyBoardView.Player(state.getPlayerSeq(), onBoard ? state.getPlayerCmd() : null),
                onBoard ? state.getTimerStartedAt() : null,
                onBoard && state.getTimerStartedAt() != null
                        ? (int) Duration.between(state.getTimerStartedAt(), LocalDateTime.now()).toSeconds() : null,
                rosters, matchView(state), gifts);
    }

    private static PartyBoardView.Match matchView(PartyGameState state) {
        boolean ended = state.getPhase() == PartyPhase.END || state.getPhase() == PartyPhase.GIFT;
        boolean over = ended && !state.isPractice() && PartyMatch.over(state);
        Map<String, Integer> wins = new LinkedHashMap<>();
        PartyMatch.wins(state).forEach((team, count) -> wins.put(team.name(), count));
        int finished = state.getSets().size();
        return new PartyBoardView.Match(state.getBestOf(), ended ? Math.max(1, finished) : finished + 1, wins,
                ended ? name(PartyMatch.winner(state)) : null, over,
                over ? name(PartyMatch.seriesWinner(state)) : null);
    }

    /** 정답 공개 화면에 함께 띄울, 이번 라운드에 탈출한 득점 팀 사람. 여럿이면 마지막. */
    private static PartyGameState.Escape escapeOfThisRound(PartyGameState state) {
        return state.getEscapes().stream()
                .filter(escape -> escape.getTeam() == state.getScoringTeam() && escape.getRound() == state.getRound())
                .reduce((first, second) -> second).orElse(null);
    }

    private static PartyBoardView.Item toItem(PartyGameState.Question question) {
        return new PartyBoardView.Item(question.getCategory(), question.getSubCategory(),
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
                : new PartyConsoleView.Card(question.getCategory(), question.getSubCategory(),
                question.getPresentation().name(), question.getAnswer(), question.getAliases(),
                question.getDetail(), question.getSource(), List.copyOf(question.getHints()),
                state.getHintsOpened(), question.getDifficulty());
        return new PartyConsoleView(state.getPhase().name(), boardView(), card,
                question == null ? null : toItem(question),
                List.copyOf(state.getHistory()), name(PartyMatch.winner(state)));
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
        if (state.getPhase() == PartyPhase.END || state.getPhase() == PartyPhase.GIFT) {
            throw new PartyGameException("게임이 끝났습니다. 새 게임을 시작하세요");
        }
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

    private void ready(PartyGameState state, PartyGameState.Question question) {
        clearQuestion(state);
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
        state.setScoringTeam(scoringTeam);
        state.setPhase(PartyPhase.REVEAL);
        state.getHistory().add(new PartyGameState.HistoryEntry(state.getRound(), question.getCategory(),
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
