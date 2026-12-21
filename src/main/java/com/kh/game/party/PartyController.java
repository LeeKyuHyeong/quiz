package com.kh.game.party;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 파티 본게임 경로. /admin/** 라 관리자만 들어온다(SecurityConfig 무변경).
 * 조작(POST)은 화면이 본 버전(version)을 함께 보내고, 성공하면 바뀐 콘솔 상태를 돌려받는다.
 */
@Slf4j
@RestController
@RequestMapping("/admin/party")
@RequiredArgsConstructor
public class PartyController {

    private final PartyGameService gameService;

    // ---------- 조회 (보드·플레이어 창·콘솔이 1초마다 부른다) ----------

    @GetMapping("/state")
    public PartyBoardView state() {
        return gameService.boardView();
    }

    @GetMapping("/console/state")
    public PartyConsoleView consoleState() {
        return gameService.consoleView();
    }

    /** 대분류 → 중분류 → 남은 문제 수. DB 를 읽으므로 폴링하지 않는다. */
    @GetMapping("/remaining")
    public Map<String, Map<String, Integer>> remaining() {
        return gameService.remaining();
    }

    /** 보드에서 고를 유형과 남은 문제 수. DB 를 읽으므로 폴링하지 않는다. */
    @GetMapping("/board/types")
    public Map<String, Map<String, Integer>> boardTypes() {
        return gameService.boardTypes();
    }

    // ---------- 조작 ----------

    @PostMapping("/pick")
    public Map<String, Object> pick(@RequestParam long version, @RequestParam String category,
                                    @RequestParam(required = false) String subCategory) {
        return act(version, pickAction(category, subCategory));
    }

    /** 보드(TV)에서 유형을 고른다. 뽑힌 문제는 콘솔에만 뜬다 — 응답은 보드 상태라 정답이 없다. */
    @PostMapping("/board/pick")
    public Map<String, Object> pickFromBoard(@RequestParam long version, @RequestParam String category,
                                             @RequestParam(required = false) String subCategory) {
        PartyConsoleView state = gameService.apply(version, pickAction(category, subCategory));
        return Map.of("success", true, "state", state.board());
    }

    @PostMapping("/show")
    public Map<String, Object> show(@RequestParam long version) {
        return act(version, gameService::show);
    }

    @PostMapping("/play")
    public Map<String, Object> play(@RequestParam long version) {
        return act(version, gameService::play);
    }

    @PostMapping("/pause")
    public Map<String, Object> pause(@RequestParam long version) {
        return act(version, gameService::pause);
    }

    @PostMapping("/restart")
    public Map<String, Object> restart(@RequestParam long version) {
        return act(version, gameService::restart);
    }

    @PostMapping("/hint")
    public Map<String, Object> hint(@RequestParam long version) {
        return act(version, gameService::openHint);
    }

    @PostMapping("/wrong")
    public Map<String, Object> wrong(@RequestParam long version, @RequestParam PartyTeam team) {
        return act(version, () -> gameService.wrong(team));
    }

    @PostMapping("/correct")
    public Map<String, Object> correct(@RequestParam long version, @RequestParam PartyTeam team) {
        return act(version, () -> gameService.correct(team));
    }

    @PostMapping("/miss")
    public Map<String, Object> miss(@RequestParam long version) {
        return act(version, gameService::miss);
    }

    @PostMapping("/score")
    public Map<String, Object> score(@RequestParam long version, @RequestParam PartyTeam team,
                                     @RequestParam int delta) {
        return act(version, () -> gameService.adjustScore(team, delta));
    }

    /** 유형을 고를 팀을 정한다(처음 한 번, 또는 잘못됐을 때). */
    @PostMapping("/chooser")
    public Map<String, Object> chooser(@RequestParam long version, @RequestParam PartyTeam team) {
        return act(version, () -> gameService.setChooser(team));
    }

    /** 직전 판정·점수 조작 하나를 취소한다. 여러 번 누르면 차례로 거슬러 간다. */
    @PostMapping("/undo")
    public Map<String, Object> undo(@RequestParam long version) {
        return act(version, gameService::undo);
    }

    @PostMapping("/next")
    public Map<String, Object> next(@RequestParam long version) {
        return act(version, gameService::next);
    }

    @PostMapping("/scores")
    public Map<String, Object> scores(@RequestParam long version) {
        return act(version, gameService::showScores);
    }

    @PostMapping("/wait")
    public Map<String, Object> backToWait(@RequestParam long version) {
        return act(version, gameService::backToWait);
    }

    /**
     * keepUsed=true 는 다음 판(이미 낸 문제는 다시 안 나옴), false 는 전부 비움. 빠지면 거부한다.
     * practice=true 면 연습경기(보드에 표시), 없으면 본게임.
     */
    @PostMapping("/new")
    public Map<String, Object> newGame(@RequestParam long version, @RequestParam boolean keepUsed,
                                       @RequestParam(defaultValue = "false") boolean practice) {
        return act(version, () -> gameService.newGame(keepUsed, practice));
    }

    @PostMapping("/teams")
    public Map<String, Object> renameTeams(@RequestParam long version, @RequestParam String nameA,
                                           @RequestParam String nameB) {
        return act(version, () -> gameService.renameTeams(nameA, nameB));
    }

    /** 팀별 참가자 이름. 줄바꿈이나 쉼표로 나눈다. */
    @PostMapping("/rosters")
    public Map<String, Object> rosters(@RequestParam long version, @RequestParam String namesA,
                                       @RequestParam String namesB) {
        return act(version, () -> gameService.setRosters(namesA, namesB));
    }

    @PostMapping("/escape")
    public Map<String, Object> escape(@RequestParam long version, @RequestParam PartyTeam team,
                                      @RequestParam String name) {
        return act(version, () -> gameService.escape(team, name));
    }

    @PostMapping("/escape-cancel")
    public Map<String, Object> cancelEscape(@RequestParam long version, @RequestParam PartyTeam team,
                                            @RequestParam String name) {
        return act(version, () -> gameService.cancelEscape(team, name));
    }

    /** 1 = 1판, 3 = 3판 2선. */
    @PostMapping("/best-of")
    public Map<String, Object> bestOf(@RequestParam long version, @RequestParam int bestOf) {
        return act(version, () -> gameService.setBestOf(bestOf));
    }

    @PostMapping("/next-set")
    public Map<String, Object> nextSet(@RequestParam long version) {
        return act(version, gameService::nextSet);
    }

    @PostMapping("/gifts")
    public Map<String, Object> gifts(@RequestParam long version) {
        return act(version, gameService::showGifts);
    }

    @PostMapping("/gifts-hide")
    public Map<String, Object> hideGifts(@RequestParam long version) {
        return act(version, gameService::hideGifts);
    }

    /** 띄운 문제를 정답 공개 없이 거둔다(죽은 영상·깨진 사진). */
    @PostMapping("/cancel")
    public Map<String, Object> cancel(@RequestParam long version) {
        return act(version, gameService::cancelShow);
    }

    @PostMapping("/end")
    public Map<String, Object> end(@RequestParam long version) {
        return act(version, gameService::end);
    }

    private Map<String, Object> act(long version, Runnable action) {
        PartyConsoleView state = gameService.apply(version, action);
        Map<String, Object> body = new LinkedHashMap<>(Map.of("success", true, "state", state));
        try {
            body.put("remaining", gameService.remaining());
        } catch (DataAccessException e) {
            // 조작은 이미 적용됐다 — 남은 수를 못 읽었다고 실패로 답하면 MC 가 한 번 더 누른다
            log.warn("Party remaining counts not loaded after action: cause={}", e.getMessage());
        }
        return body;
    }

    private Runnable pickAction(String category, String subCategory) {
        if (PartyGameService.SONG.equals(category)) {
            return () -> gameService.pickSong(subCategory);
        }
        PartyCategory parsed = parseCategory(category);
        return () -> gameService.pick(parsed, subCategory);
    }

    private static PartyCategory parseCategory(String category) {
        try {
            return PartyCategory.valueOf(category);
        } catch (IllegalArgumentException e) {
            throw new PartyInputException("대분류를 알 수 없습니다: '" + category + "'");
        }
    }
}
