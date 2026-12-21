package com.kh.game.party;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kh.game.repository.SongAnswerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 명단 · 탈출 순서 · 판(1판 / 3판 2선) · 선물 순서.
 * 명단은 새 게임에도 남는 설정이라, 공용 상태를 더럽히지 않게 테스트마다 따로 만든 상태 파일을 쓴다.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("파티 명단·탈출·판·선물 순서")
class PartyMatchTest {

    @Autowired
    private PartyItemRepository partyItemRepository;
    @Autowired
    private PartySongRepository partySongRepository;
    @Autowired
    private SongAnswerRepository songAnswerRepository;
    @Autowired
    private PartySpeedQuizService speedService;
    @Autowired
    private ObjectMapper objectMapper;

    @TempDir
    Path tempDir;

    private Path file;
    private PartyGameService game;

    @BeforeEach
    void setUp() {
        speedService.reset(); // 첫 유형을 고를 팀이 스피드퀴즈 결과에서 온다
        file = tempDir.resolve("party-state.json");
        game = open();
    }

    private PartyGameService open() {
        return new PartyGameService(partyItemRepository, partySongRepository, songAnswerRepository,
                new PartyGameHolder(objectMapper, file.toString()), new PartyImageStore(tempDir.toString()),
                speedService);
    }

    private void escape(PartyTeam team, String... names) {
        for (String name : names) {
            game.escape(team, name);
        }
    }

    private List<String> names(String team) {
        return game.boardView().rosters().get(team).stream().map(PartyBoardView.Member::name).toList();
    }

    private Integer order(String team, String name) {
        return game.boardView().rosters().get(team).stream()
                .filter(member -> member.name().equals(name)).findFirst().orElseThrow().order();
    }

    private List<String> gifts(String team) {
        return game.boardView().gifts().get(team).stream().map(PartyBoardView.Gift::name).toList();
    }

    private void quiz(String answer) {
        PartyItem item = new PartyItem();
        item.setCategory(PartyCategory.QUIZ);
        item.setPresentation(PartyPresentation.TEXT);
        item.setAnswer(answer);
        item.setQuestionText("[문제] " + answer);
        partyItemRepository.save(item);
    }

    private void playRound(PartyTeam team) {
        game.pick(PartyCategory.QUIZ, null);
        game.show();
        game.correct(team);
    }

    // ---------- 명단 ----------

    @Test
    @DisplayName("[정상] 줄바꿈·쉼표로 나눈 이름이 입력한 순서대로 명단이 되고, 빈 줄과 앞뒤 공백은 버린다")
    void setsRosters() {
        game.setRosters(" 가 \n\n나, 다\r\n라", "마,바,");

        assertThat(names("A")).containsExactly("가", "나", "다", "라");
        assertThat(names("B")).containsExactly("마", "바");
        assertThat(order("A", "가")).isNull();
    }

    @Test
    @DisplayName("[예외] 같은 팀에 같은 이름·너무 긴 이름·너무 많은 인원은 거부되고 명단은 그대로다")
    void rejectsBadRosters() {
        game.setRosters("가\n나", "다");

        assertThatThrownBy(() -> game.setRosters("라\n라", "다"))
                .isInstanceOf(PartyInputException.class).hasMessageContaining("라");
        assertThatThrownBy(() -> game.setRosters("가나다라마바사아자", "다"))
                .isInstanceOf(PartyInputException.class).hasMessageContaining("8자");
        assertThatThrownBy(() -> game.setRosters("1,2,3,4,5,6,7,8,9,10,11", "다"))
                .isInstanceOf(PartyInputException.class).hasMessageContaining("10명");

        assertThat(names("A")).containsExactly("가", "나");
    }

    @Test
    @DisplayName("[경계] 명단이 비어 있으면 보드에 실리는 명단도 비어 있고 점수로 승패를 정한다")
    void worksWithoutRosters() {
        game.adjustScore(PartyTeam.B, 1);
        game.end();

        assertThat(names("A")).isEmpty();
        assertThat(game.boardView().phase()).isEqualTo("END");
        assertThat(game.boardView().match().winner()).isEqualTo("B");
        assertThatThrownBy(() -> game.showGifts()).isInstanceOf(PartyGameException.class);
    }

    @Test
    @DisplayName("[연쇄] 게임 도중 오타를 고치면 탈출 번호가 따라가고, 순서만 바꿔도 번호는 그 사람 것이다")
    void renamingKeepsEscapeOrder() {
        game.setRosters("가\n나\n다", "라");
        escape(PartyTeam.A, "나", "가");

        game.setRosters("다\n가\n너", "라");

        assertThat(order("A", "너")).isEqualTo(1);
        assertThat(order("A", "가")).isEqualTo(2);
        assertThat(order("A", "다")).isNull();
    }

    @Test
    @DisplayName("[예외] 이미 탈출한 사람은 명단에서 뺄 수 없고, 아직 안 나간 사람은 빼거나 더할 수 있다")
    void cannotRemoveEscapedMember() {
        game.setRosters("가\n나\n다", "라");
        escape(PartyTeam.A, "나");

        assertThatThrownBy(() -> game.setRosters("가\n다", "라"))
                .isInstanceOf(PartyGameException.class).hasMessageContaining("나");
        game.setRosters("나\n다", "라\n마");

        assertThat(names("A")).containsExactly("나", "다");
        assertThat(names("B")).containsExactly("라", "마");
    }

    // ---------- 탈출 ----------

    @Test
    @DisplayName("[정상] 탈출 번호는 팀마다 따로 1부터 붙고 점수는 바뀌지 않는다")
    void numbersEscapesPerTeam() {
        game.setRosters("가\n나", "다\n라");

        escape(PartyTeam.A, "나");
        escape(PartyTeam.B, "다");
        escape(PartyTeam.A, "가");

        assertThat(order("A", "나")).isEqualTo(1);
        assertThat(order("A", "가")).isEqualTo(2);
        assertThat(order("B", "다")).isEqualTo(1);
        assertThat(game.boardView().scores()).containsEntry("A", 0).containsEntry("B", 0);
    }

    @Test
    @DisplayName("[정상] 탈출을 취소하면 뒤 번호가 당겨진다")
    void cancellingShiftsNumbers() {
        game.setRosters("가\n나\n다", "라");
        escape(PartyTeam.A, "가", "나", "다");

        game.cancelEscape(PartyTeam.A, "가");

        assertThat(order("A", "가")).isNull();
        assertThat(order("A", "나")).isEqualTo(1);
        assertThat(order("A", "다")).isEqualTo(2);
    }

    @Test
    @DisplayName("[예외] 명단에 없는 이름·이미 탈출한 사람·탈출하지 않은 사람의 취소·끝난 판은 거부한다")
    void rejectsBadEscapes() {
        game.setRosters("가\n나", "다");
        escape(PartyTeam.A, "가");

        assertThatThrownBy(() -> game.escape(PartyTeam.A, "다")).isInstanceOf(PartyInputException.class);
        assertThatThrownBy(() -> game.escape(PartyTeam.A, "가")).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.cancelEscape(PartyTeam.A, "나")).isInstanceOf(PartyGameException.class);
        game.end();
        assertThatThrownBy(() -> game.escape(PartyTeam.A, "나")).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.cancelEscape(PartyTeam.A, "가")).isInstanceOf(PartyGameException.class);
    }

    @Test
    @DisplayName("[노출] 정답 공개에는 이번 라운드에 탈출한 득점 팀 사람만 실린다")
    void revealShowsWhoEscapedThisRound() {
        quiz("포카칩");
        quiz("홈런볼");
        game.setRosters("가\n나", "다");
        playRound(PartyTeam.A);
        assertThat(game.boardView().reveal().escapee()).isNull();

        escape(PartyTeam.A, "나");
        assertThat(game.boardView().reveal().escapee()).isEqualTo("나");
        assertThat(game.boardView().reveal().escapeOrder()).isEqualTo(1);

        playRound(PartyTeam.A);
        assertThat(game.boardView().reveal().escapee()).as("앞 라운드 사람은 안 보임").isNull();
    }

    // ---------- 승패 ----------

    @Test
    @DisplayName("[정상] 먼저 전원 탈출한 팀이 이긴다 — 상대가 뒤이어 전원 탈출하고 점수가 앞서도")
    void firstTeamFullyEscapedWins() {
        game.setRosters("가\n나", "다\n라");
        escape(PartyTeam.B, "다");
        escape(PartyTeam.A, "가");
        escape(PartyTeam.B, "라");
        escape(PartyTeam.A, "나");
        game.adjustScore(PartyTeam.A, 3);
        assertThat(game.consoleView().leader()).isEqualTo("B");

        game.end();

        assertThat(game.boardView().match().winner()).isEqualTo("B");
        assertThat(game.boardView().match().seriesWinner()).isEqualTo("B");
    }

    @Test
    @DisplayName("[경계] 전원 탈출한 팀이 없는데 끝내면 점수가 높은 팀, 같으면 무승부다")
    void fallsBackToScore() {
        game.setRosters("가\n나", "다\n라");
        escape(PartyTeam.A, "가");
        game.end();
        assertThat(game.boardView().match().winner()).isNull();

        game.adjustScore(PartyTeam.B, 1);

        assertThat(game.boardView().match().winner()).as("끝난 화면에서 점수를 고치면 승패도 바뀐다").isEqualTo("B");
        assertThat(game.boardView().match().wins()).containsEntry("B", 1);
    }

    // ---------- 3판 2선 ----------

    @Test
    @DisplayName("[정상] 3판 2선: 2승이면 끝나고, 다음 판은 점수·탈출만 비우고 이름·승수·낸 문제는 남긴다")
    void bestOfThree() {
        quiz("포카칩");
        game.setRosters("가\n나", "다\n라");
        game.setBestOf(3);
        playRound(PartyTeam.A);
        escape(PartyTeam.A, "가", "나");
        game.end();
        assertThat(game.boardView().match().over()).isFalse();
        assertThat(game.boardView().match().setNumber()).isEqualTo(1);
        assertThatThrownBy(() -> game.showGifts()).isInstanceOf(PartyGameException.class);

        game.nextSet();

        PartyBoardView second = game.boardView();
        assertThat(second.phase()).isEqualTo("WAIT");
        assertThat(second.match().setNumber()).isEqualTo(2);
        assertThat(second.match().wins()).containsEntry("A", 1).containsEntry("B", 0);
        assertThat(second.scores()).containsEntry("A", 0);
        assertThat(second.round()).isZero();
        assertThat(order("A", "가")).isNull();
        assertThatThrownBy(() -> game.pick(PartyCategory.QUIZ, null))
                .as("앞 판에 낸 문제는 안 나온다").isInstanceOf(PartyGameException.class);

        escape(PartyTeam.B, "다", "라");
        game.end();
        assertThat(game.boardView().match().over()).isFalse();
        game.nextSet();
        escape(PartyTeam.B, "라", "다");
        game.end();

        assertThat(game.boardView().match().over()).isTrue();
        assertThat(game.boardView().match().seriesWinner()).isEqualTo("B");
        assertThat(game.boardView().match().wins()).containsEntry("A", 1).containsEntry("B", 2);
        assertThatThrownBy(() -> game.nextSet()).isInstanceOf(PartyGameException.class);
    }

    @Test
    @DisplayName("[예외] 잘못 끝낸 판을 되돌리면 승수도 되돌아가고, 두 번 끝내도 한 번만 센다")
    void undoingEndTakesBackTheWin() {
        game.setRosters("가", "나");
        game.setBestOf(3);
        escape(PartyTeam.A, "가");
        game.end();
        assertThatThrownBy(() -> game.end()).isInstanceOf(PartyGameException.class);
        assertThat(game.boardView().match().wins()).containsEntry("A", 1);

        game.backToWait();

        assertThat(game.boardView().match().wins()).containsEntry("A", 0);
        assertThat(order("A", "가")).isEqualTo(1);
    }

    @Test
    @DisplayName("[경계] 1판을 끝낸 뒤 3판 2선으로 늘리거나 되돌릴 수 있지만, 둘째 판부터는 1판으로 줄일 수 없다")
    void changesBestOf() {
        game.setRosters("가", "나");
        assertThatThrownBy(() -> game.setBestOf(2)).isInstanceOf(PartyInputException.class);
        escape(PartyTeam.A, "가");
        game.end();
        assertThat(game.boardView().match().over()).isTrue();

        game.setBestOf(3);
        assertThat(game.boardView().match().over()).isFalse();
        game.setBestOf(1);
        assertThat(game.boardView().match().over()).as("1판만 하고 끝내기").isTrue();
        game.setBestOf(3);
        game.nextSet();
        assertThatThrownBy(() -> game.setBestOf(1)).as("둘째 판 도중").isInstanceOf(PartyGameException.class);
        escape(PartyTeam.B, "나");
        game.end();
        assertThatThrownBy(() -> game.setBestOf(1)).as("1승 1패").isInstanceOf(PartyGameException.class);
    }

    @Test
    @DisplayName("[연쇄] 연습경기는 승수·선물 순서에 안 들어가고, 본게임으로 가면 이름은 남고 탈출은 비워진다")
    void practiceDoesNotCount() {
        game.setRosters("가", "나");
        game.setBestOf(3);
        game.newGame(true, true);
        escape(PartyTeam.A, "가");
        game.end();
        assertThat(game.boardView().match().winner()).isEqualTo("A");
        assertThat(game.boardView().match().wins()).containsEntry("A", 0);
        assertThatThrownBy(() -> game.nextSet()).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.showGifts()).isInstanceOf(PartyGameException.class);

        game.newGame(true);

        assertThat(names("A")).containsExactly("가");
        assertThat(order("A", "가")).isNull();
        assertThat(game.boardView().match().bestOf()).isEqualTo(3);
        assertThat(game.boardView().match().setNumber()).isEqualTo(1);
    }

    @Test
    @DisplayName("[연쇄] 전부 초기화는 승수를 비우고 명단은 남긴다 — 앱을 다시 켜도 남는다")
    void newGameClearsWins() {
        game.setRosters("가", "나");
        game.setBestOf(3);
        escape(PartyTeam.A, "가");
        game.end();

        game.newGame(false);

        assertThat(game.boardView().match().wins()).containsEntry("A", 0);
        assertThat(names("B")).containsExactly("나");
        assertThat(open().boardView().rosters().get("A")).hasSize(1);
    }

    @Test
    @DisplayName("[합침] 전원 탈출한 순간 승리가 확정되지만 판은 저절로 안 끝난다 — 진 팀이 다 나올 때까지 더 내고, 끝낼 때 1승만 붙는다")
    void setStaysOpenAfterFirstTeamClears() {
        quiz("포카칩");
        quiz("홈런볼");
        game.setRosters("가", "나\n다");
        game.setBestOf(3);
        playRound(PartyTeam.A);
        assertThat(game.boardView().setWinner()).as("이름을 누르기 전").isNull();
        escape(PartyTeam.A, "가");
        assertThat(game.boardView().setWinner()).isEqualTo("A");
        assertThat(game.boardView().left()).containsEntry("A", 0).containsEntry("B", 2);
        game.next();

        playRound(PartyTeam.B);
        escape(PartyTeam.B, "나", "다");
        game.next();
        assertThat(game.consoleView().phase()).isEqualTo("WAIT");
        assertThat(game.boardView().setWinner()).as("진 팀도 다 나왔지만 승자는 그대로").isEqualTo("A");
        assertThat(game.boardView().match().wins()).as("끝내기 전에는 승수가 없다").containsEntry("A", 0);

        game.end();

        assertThat(game.boardView().match().wins()).containsEntry("A", 1).containsEntry("B", 0);
        assertThat(game.boardView().setWinner()).isNull();
        assertThatThrownBy(() -> game.pick(PartyCategory.QUIZ, null)).as("끝낸 판에서는 못 뽑는다")
                .isInstanceOf(PartyGameException.class).hasMessageContaining("끝났습니다");

        game.nextSet();
        assertThat(game.boardView().chooser()).as("다음 판 첫 유형은 이긴 팀").isEqualTo("A");
        assertThat(game.boardView().left()).containsEntry("A", 1).containsEntry("B", 2);
    }

    // ---------- 되돌리기 ----------

    @Test
    @DisplayName("[합침] 탈출·탈출 취소·명단·판 수·점수를 되돌리면 그 값만 돌아온다")
    void undoesValues() {
        game.setRosters("가\n나", "다");
        escape(PartyTeam.A, "가");
        escape(PartyTeam.A, "나");
        assertThat(game.consoleView().undo()).isEqualTo("나 탈출");
        game.undo();
        assertThat(order("A", "나")).isNull();
        assertThat(order("A", "가")).isEqualTo(1);
        assertThat(game.boardView().setWinner()).isNull();

        game.cancelEscape(PartyTeam.A, "가");
        game.undo();
        assertThat(order("A", "가")).isEqualTo(1);

        game.setRosters("너\n나", "다");
        assertThat(order("A", "너")).isEqualTo(1);
        game.undo();
        assertThat(names("A")).containsExactly("가", "나");
        assertThat(order("A", "가")).isEqualTo(1);

        game.setBestOf(3);
        game.undo();
        assertThat(game.boardView().match().bestOf()).isEqualTo(1);

        long version = game.boardView().version();
        game.setRosters("가\n나", "다");
        game.setBestOf(1);
        assertThat(game.boardView().version()).as("바뀐 것이 없으면 칸을 안 쓴다").isEqualTo(version);
    }

    @Test
    @DisplayName("[합침] 정답 → 이름 → 다음을 차례로 되돌려 다시 판정할 수 있다")
    void undoesThroughReveal() {
        quiz("포카칩");
        game.setRosters("가", "나");
        playRound(PartyTeam.A);
        escape(PartyTeam.A, "가");
        game.next();

        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("REVEAL");
        assertThat(game.boardView().reveal().escapee()).isEqualTo("가");
        game.undo();
        assertThat(order("A", "가")).isNull();
        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("SHOW");
        assertThat(game.boardView().scores()).containsEntry("A", 0);
    }

    @Test
    @DisplayName("[합침] 판 끝내기·다음 판·선물 화면을 되돌려도 승수와 선물 순서가 맞다")
    void undoesSetTransitions() {
        game.setRosters("가\n나", "다\n라\n마");
        game.setBestOf(3);
        escape(PartyTeam.A, "나", "가");
        escape(PartyTeam.B, "마");
        game.end();
        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("WAIT");
        assertThat(game.boardView().match().wins()).containsEntry("A", 0);
        assertThat(game.boardView().setWinner()).isEqualTo("A");

        game.end();
        game.nextSet();
        assertThat(order("A", "나")).isNull();
        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("END");
        assertThat(order("A", "나")).isEqualTo(1);
        assertThat(game.boardView().match().wins()).containsEntry("A", 1);
        game.nextSet();
        assertThat(game.boardView().match().wins()).as("다시 넘겨도 1승").containsEntry("A", 1);

        escape(PartyTeam.A, "나", "가");
        game.end();
        game.showGifts();
        List<String> giftsB = gifts("B");
        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("END");
        assertThat(game.boardView().match().wins()).containsEntry("A", 2);
        game.showGifts();
        assertThat(gifts("B")).as("추첨 결과 그대로").isEqualTo(giftsB);
        game.hideGifts();
        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("GIFT");
        game.undo();

        game.backToWait();
        assertThat(game.boardView().match().wins()).containsEntry("A", 1);
        game.undo();
        assertThat(game.boardView().phase()).isEqualTo("END");
        assertThat(game.boardView().match().wins()).containsEntry("A", 2);
        assertThat(game.boardView().match().over()).isTrue();
    }

    @Test
    @DisplayName("[합침] 종료 화면에서 점수를 고쳐 바뀐 승패도 되돌리면 돌아온다")
    void undoesScoreFixOnEndScreen() {
        game.adjustScore(PartyTeam.A, 1);
        game.end();
        game.adjustScore(PartyTeam.B, 2);
        assertThat(game.boardView().match().wins()).containsEntry("A", 0).containsEntry("B", 1);

        game.undo();

        assertThat(game.boardView().match().wins()).containsEntry("A", 1).containsEntry("B", 0);
        assertThat(game.boardView().match().winner()).isEqualTo("A");
    }

    // ---------- 선물 순서 ----------

    @Test
    @DisplayName("[정상] 선물 순서는 판별 탈출 번호의 합이 작은 순서, 탈출 못 한 판은 팀 인원수로 센다")
    void giftOrderSumsSets() {
        game.setRosters("가\n나\n다\n라", "마\n바\n사\n아");
        game.setBestOf(3);
        escape(PartyTeam.A, "가", "나", "다", "라");
        escape(PartyTeam.B, "마", "바");
        game.end();
        game.nextSet();
        escape(PartyTeam.A, "라", "다", "나", "가");  // 합이 모두 5 → 마지막 판에서 먼저 나간 순서
        escape(PartyTeam.B, "사", "바");              // 합: 바 4 · 마 5 · 사 5 · 아 8
        game.end();

        game.showGifts();

        assertThat(game.boardView().phase()).isEqualTo("GIFT");
        assertThat(gifts("A")).containsExactly("라", "다", "나", "가");
        assertThat(gifts("B")).containsExactly("바", "사", "마", "아");
        PartyBoardView.Gift first = game.boardView().gifts().get("B").get(0);
        assertThat(first.numbers()).containsExactly(2, 2);
        assertThat(first.total()).isEqualTo(4);
        assertThat(game.boardView().gifts().get("B")).noneMatch(PartyBoardView.Gift::drawn);
    }

    @Test
    @DisplayName("[경계] 끝까지 같은 사람들은 추첨하고, 되돌렸다 다시 끝내거나 앱을 다시 켜도 추첨 결과가 그대로다")
    void drawsLotsOnce() {
        game.setRosters("가", "나\n다\n라\n마\n바\n사\n아\n자");
        escape(PartyTeam.B, "자");
        escape(PartyTeam.A, "가");
        game.end();
        game.showGifts();
        List<String> drawn = gifts("B");

        assertThat(drawn).hasSize(8).startsWith("자");
        assertThat(game.boardView().gifts().get("B").get(0).drawn()).isFalse();
        assertThat(game.boardView().gifts().get("B").subList(1, 8)).allMatch(PartyBoardView.Gift::drawn);

        assertThat(open().boardView().gifts().get("B")).extracting(PartyBoardView.Gift::name).isEqualTo(drawn);
        game.hideGifts();
        assertThat(game.boardView().phase()).isEqualTo("END");
        assertThat(game.boardView().gifts()).isEmpty();
        game.backToWait();
        game.end();
        game.showGifts();
        assertThat(gifts("B")).isEqualTo(drawn);
    }

    @Test
    @DisplayName("[예외] 선물 순서 화면에서는 출제·점수판·판 수·점수·명단 변경을 거부한다")
    void giftPhaseIsReadOnly() {
        quiz("포카칩");
        game.setRosters("가", "나");
        escape(PartyTeam.A, "가");
        game.end();
        game.showGifts();

        assertThatThrownBy(() -> game.pick(PartyCategory.QUIZ, null)).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.showScores()).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.setBestOf(3)).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.adjustScore(PartyTeam.A, 1)).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.end()).isInstanceOf(PartyGameException.class);
        assertThatThrownBy(() -> game.setRosters("가", "")).isInstanceOf(PartyGameException.class);
    }

    // ---------- 복구 ----------

    @Test
    @DisplayName("[정상] 앱을 다시 켜도 명단·탈출 순서·승수·판 수가 이어진다")
    void restoresAfterRestart() {
        game.setRosters("가\n나", "다");
        game.setBestOf(3);
        escape(PartyTeam.B, "다");
        game.end();
        game.nextSet();
        escape(PartyTeam.A, "나");

        game = open();

        assertThat(order("A", "나")).isEqualTo(1);
        assertThat(game.boardView().match().wins()).containsEntry("B", 1);
        assertThat(game.boardView().match().setNumber()).isEqualTo(2);
        assertThat(game.boardView().match().bestOf()).isEqualTo(3);
    }

    @Test
    @DisplayName("[경계] 명단이 없던 옛 상태 파일도 그대로 이어진다")
    void readsOldSnapshot() throws IOException {
        Files.writeString(file, "{\"version\":5,\"phase\":\"END\",\"round\":3,"
                + "\"teamNames\":{\"A\":\"남팀\",\"B\":\"여팀\"},\"scores\":{\"A\":2,\"B\":1}}");

        game = open();

        assertThat(names("A")).isEmpty();
        assertThat(game.boardView().match().bestOf()).isEqualTo(1);
        game.backToWait();
        assertThat(game.boardView().scores()).containsEntry("A", 2);
    }

    @Test
    @DisplayName("[합침] 인원·승수를 숫자로 두던 옛 상태 파일도 읽는다 — 승수는 끝난 판이 되고 두 번 세지 않는다")
    void readsOldWinsSnapshot() throws IOException {
        Files.writeString(file, "{\"version\":5,\"phase\":\"WAIT\",\"round\":3,"
                + "\"scores\":{\"A\":2,\"B\":1},\"teamSizes\":{\"A\":8,\"B\":8},\"wins\":{\"A\":1,\"B\":0},"
                + "\"chooser\":\"B\",\"usedItemIds\":[7]}");

        game = open();

        assertThat(game.boardView().match().bestOf()).isEqualTo(3);
        assertThat(game.boardView().match().wins()).containsEntry("A", 1).containsEntry("B", 0);
        assertThat(game.boardView().match().setNumber()).isEqualTo(2);
        assertThat(game.boardView().scores()).containsEntry("A", 2);
        assertThat(game.boardView().chooser()).isEqualTo("B");
        game.adjustScore(PartyTeam.A, 1);
        assertThat(open().boardView().match().wins()).as("새 형식으로 저장한 뒤 다시 읽어도").containsEntry("A", 1);
        game = open();
        game.end();
        assertThat(game.boardView().match().over()).isTrue();
        assertThat(game.boardView().match().wins()).containsEntry("A", 2);
    }
}
