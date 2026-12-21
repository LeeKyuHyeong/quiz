package com.kh.game.party;

/**
 * 본게임 단계.
 * READY 는 MC 가 문제를 뽑았지만 아직 띄우지 않은 상태 — 보드에는 WAIT 로 보인다.
 * GIFT 는 모든 판이 끝난 뒤의 선물 순서 화면.
 */
public enum PartyPhase {
    WAIT, READY, SHOW, REVEAL, SCORES, END, GIFT
}
