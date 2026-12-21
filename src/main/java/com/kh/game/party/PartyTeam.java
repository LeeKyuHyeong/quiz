package com.kh.game.party;

/** 팀. 이름(남팀·여팀)은 상태의 teamNames 에 있다. */
public enum PartyTeam {
    A, B;

    public PartyTeam other() {
        return this == A ? B : A;
    }
}
