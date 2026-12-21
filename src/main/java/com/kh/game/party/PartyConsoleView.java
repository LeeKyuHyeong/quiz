package com.kh.game.party;

import java.util.List;

/**
 * 콘솔(MC)이 받는 상태. 문제를 뽑은 순간부터 정답 카드가 실린다.
 * phase 는 실제 단계(READY 포함), board 는 TV 에 보이는 그대로.
 * item 은 뽑은 순간부터 실린다(보드에는 띄운 뒤에만) — 콘솔이 띄우기 전에 영상·사진을 미리 확인할 수 있게.
 * 1초마다 폴링되므로 DB 를 읽지 않는 값만 담는다 — 남은 문제 수는 PartyGameService#remaining.
 * leader 는 지금 판을 끝내면 이기는 팀(무승부면 null).
 * undo 는 [되돌리기] 가 취소할 조작의 이름(예: "남팀 정답"), 없으면 null.
 * saveFailed 면 마지막 저장이 실패한 것 — 이대로 앱이 꺼지면 이어 할 수 없다.
 */
public record PartyConsoleView(String phase, PartyBoardView board, Card card, PartyBoardView.Item item,
                               List<PartyGameState.HistoryEntry> history, String leader, String undo,
                               boolean saveFailed) {

    /**
     * subCategory 는 나온 문제의 중분류, pickedSub 는 고른 것(전체·묶음일 수 있음) — 다시 뽑기는 pickedSub 로.
     * difficulty 는 1(하)·2(중)·3(상), 없으면 null.
     */
    public record Card(String category, String subCategory, String pickedSub, String presentation,
                       String answer, String aliases, String detail, String source,
                       List<String> hints, int hintsOpened, Integer difficulty) {
    }
}
