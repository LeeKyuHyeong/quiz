package com.kh.game.party;

/**
 * 보드(TV)에 보일 중분류 이름. 원래 중분류가 정답을 너무 좁혀 주는 것은 묶거나 숨긴다.
 * 콘솔에는 원래 중분류가 그대로 있다. 이미 묶은 이름을 다시 넣어도 같은 이름이 나온다.
 */
final class PartyBoardSub {

    private static final String GAME_TITLE = "게임 맞히기";
    private static final String GAME_CHARACTER = "캐릭터 맞히기";

    private PartyBoardSub() {
    }

    /** 숨기는 중분류(인물)와 중분류 없음은 null. */
    static String of(String category, String subCategory) {
        if (subCategory == null || PartyGameService.ALL.equals(subCategory)) {
            return subCategory;
        }
        if (PartyCategory.PERSON.name().equals(category)) {
            return null;
        }
        if (PartyCategory.GAME.name().equals(category)) {
            return GAME_TITLE.equals(subCategory) ? GAME_TITLE : GAME_CHARACTER;
        }
        if (PartyCategory.ANIME.name().equals(category)) {
            return subCategory.split(" · ", 2)[0];
        }
        return subCategory;
    }
}
