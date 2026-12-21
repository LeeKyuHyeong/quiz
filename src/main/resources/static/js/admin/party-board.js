/**
 * 파티 보드(TV) — /admin/party/board
 *
 * 1초마다 GET /admin/party/state(보드 상태)만 읽는다. 콘솔 상태는 읽지 않으므로 정답은 공개(REVEAL) 뒤에만 보인다.
 * 버전이 같으면 다시 그리지 않는다(본게임은 타이머를 그리지 않는다 — 10-06 규칙).
 * 소리는 내지 않는다 — 노래 뮤직비디오가 정답을 보여 주므로 플레이어도 두지 않는다(재생은 콘솔·플레이어 창).
 * 참가자가 보는 화면이라 연결 끊김·로그아웃은 구석에 작게만 표시한다. 문제 내용은 전부 textContent.
 */
(function () {
    'use strict';

    const POLL_MS = 1000;

    const CATEGORY_LABEL = {
        SONG: '노래', SCREEN: '드라마·영화', ANIME: '애니', GAME: '게임',
        PERSON: '인물', QUIZ: '초성·이모지', SOUND: '시그널·CM'
    };
    const GAME_TITLE_SUB = '게임 맞히기';

    let version = null;
    let loggedOut = false;
    let seenEscapes = null;  // 앞서 그린 탈출자 — 새로 나간 사람만 강조한다(새로고침 직후에는 강조 없음)

    const $ = (id) => document.getElementById(id);
    const root = $('partyBoard');

    async function poll() {
        if (loggedOut) return;
        let response;
        try {
            response = await fetch('/admin/party/state', { headers: { Accept: 'application/json' } });
        } catch (e) {
            showConn('연결 끊김 · 다시 연결 중');
            return;
        }
        const type = response.headers.get('content-type') || '';
        if (response.redirected || !type.includes('application/json')) {
            loggedOut = true;
            showConn('로그아웃됨 · 노트북에서 다시 로그인');
            return;
        }
        const state = await response.json();
        if (state.success === false) return;
        hideConn();
        if (state.version === version) return;
        version = state.version;
        render(state);
    }

    function render(state) {
        const phase = state.phase;
        root.dataset.phase = phase;
        const names = state.teamNames;
        const onBoard = phase === 'SHOW' || phase === 'REVEAL';

        ['A', 'B'].forEach((team) => {
            $('pbTeamName' + team).textContent = names[team];
            $('pbScore' + team).textContent = state.scores[team];
            $('pbBigName' + team).textContent = names[team];
            $('pbBigScore' + team).textContent = state.scores[team];
            $('pbTeam' + team).classList.toggle('dim',
                phase === 'SHOW' && !state.freeChallenge && (state.bothWrong || state.wrongTeam === team));
        });

        $('pbCat').textContent = headerOf(state);
        $('pbPractice').hidden = !state.practice;
        $('pbWait').hidden = phase !== 'WAIT';
        $('pbWaitTitle').textContent = state.practice ? '연습경기' : '준비 중';
        $('pbWaitSub').textContent = state.round > 0
            ? '라운드 ' + state.round + ' 끝 · 다음 문제를 기다리는 중'
            : '다음 문제를 기다리는 중';
        $('pbQuestion').hidden = phase !== 'SHOW';
        $('pbReveal').hidden = phase !== 'REVEAL';
        $('pbScoreboard').hidden = phase !== 'SCORES' && phase !== 'END';
        $('pbGift').hidden = phase !== 'GIFT';
        renderMatch(state);
        renderRosters(state);

        if (phase === 'SHOW' && state.item) renderQuestion(state);
        if (phase === 'REVEAL' && state.reveal) renderReveal(state);
        if (phase === 'SCORES' || phase === 'END') renderScoreboard(state);
        if (phase === 'GIFT') renderGifts(state);
        if (!onBoard) $('pbImg').removeAttribute('src');

        $('pbFooter').textContent = footerOf(state);
    }

    /** 3판 2선일 때만: 몇 번째 판인지와 승수. */
    function renderMatch(state) {
        const match = state.match;
        const box = $('pbMatch');
        box.hidden = match.bestOf === 1 || state.practice || state.phase === 'END' || state.phase === 'GIFT';
        box.textContent = match.setNumber + '번째 판 · ' + state.teamNames.A + ' ' + match.wins.A + '승 : '
            + match.wins.B + '승 ' + state.teamNames.B;
    }

    /** 양옆 명단. 평소엔 입력한 순서, 점수판·종료 화면에서는 탈출한 순서로 정렬한다. 명단이 없으면 옆 칸도 없다. */
    function renderRosters(state) {
        const teams = ['A', 'B'];
        const hasRoster = teams.some((team) => state.rosters[team].length > 0);
        root.classList.toggle('has-roster', hasRoster && state.phase !== 'GIFT');
        const sorted = state.phase === 'SCORES' || state.phase === 'END';
        const escapes = new Set();
        teams.forEach((team) => {
            const members = state.rosters[team].slice();
            if (sorted) members.sort((x, y) => (x.order || Infinity) - (y.order || Infinity) || 0);
            $('pbMembers' + team).replaceChildren(...members.map((member) => {
                const li = document.createElement('li');
                const number = document.createElement('b');
                const name = document.createElement('span');
                number.textContent = member.order === null ? '' : member.order;
                name.textContent = member.name;
                li.classList.toggle('long', member.name.length > 5);
                li.append(number, name);
                if (member.order !== null) {
                    const key = team + ':' + member.name;
                    escapes.add(key);
                    li.classList.add('out');
                    if (seenEscapes && !seenEscapes.has(key)) li.classList.add('new');
                }
                return li;
            }));
            const left = members.filter((member) => member.order === null).length;
            $('pbLeft' + team).textContent = members.length === 0 ? ''
                : left === 0 ? '전원 탈출!' : '남은 ' + left + '명';
        });
        seenEscapes = escapes;
    }

    function renderGifts(state) {
        const winner = state.match.seriesWinner;
        ['A', 'B'].forEach((team) => {
            $('pbGiftTitle' + team).textContent = state.teamNames[team]
                + (winner ? (winner === team ? ' · 이긴 팀' : ' · 진 팀') : '');
            $('pbGift' + team).replaceChildren(...state.gifts[team].map((gift, index) => {
                const li = document.createElement('li');
                const number = document.createElement('b');
                const name = document.createElement('span');
                const why = document.createElement('small');
                number.textContent = index + 1;
                name.textContent = gift.name;
                why.textContent = (gift.numbers.length > 1 ? gift.numbers.join(' + ') + ' = ' + gift.total : '')
                    + (gift.drawn ? (gift.numbers.length > 1 ? ' · ' : '') + '추첨' : '');
                li.append(number, name, why);
                return li;
            }));
        });
    }

    function renderQuestion(state) {
        const item = state.item;
        const img = $('pbImg');
        img.hidden = item.presentation !== 'IMAGE';
        if (item.presentation === 'IMAGE' && img.getAttribute('src') !== item.imageUrl) {
            img.src = item.imageUrl;
        }
        $('pbText').hidden = item.presentation !== 'TEXT';
        $('pbText').textContent = item.presentation === 'TEXT' ? (item.questionText || '') : '';
        $('pbListen').hidden = item.presentation !== 'AUDIO';
        $('pbListenSub').textContent = item.presentation === 'AUDIO' ? whatToSay(item) : '';

        const turn = $('pbTurn');
        turn.className = 'pb-turn';
        if (state.freeChallenge) {
            turn.hidden = false;
            turn.classList.add('free');
            turn.textContent = '양 팀 오답 — 자유 도전!';
        } else if (state.bothWrong) {
            // 정지형은 자유 도전 없음 — MC 가 [못 맞힘]으로 정답 공개
            turn.hidden = false;
            turn.textContent = '양 팀 오답';
        } else if (state.wrongTeam) {
            const other = state.wrongTeam === 'A' ? 'B' : 'A';
            turn.hidden = false;
            turn.classList.add(other.toLowerCase());
            turn.textContent = state.teamNames[state.wrongTeam] + ' 오답 → ' + state.teamNames[other] + ' 기회';
        } else {
            turn.hidden = true;
        }

        const hints = $('pbHints');
        hints.replaceChildren();
        hints.hidden = state.hints.length === 0;
        state.hints.forEach((hint, index) => {
            const li = document.createElement('li');
            li.textContent = '힌트 ' + (index + 1) + ' · ' + hint;
            hints.append(li);
        });
    }

    function renderReveal(state) {
        const reveal = state.reveal;
        $('pbAnswer').textContent = reveal.answer;
        const parts = [];
        if (reveal.detail) parts.push(reveal.detail);
        if (reveal.source) parts.push('출처: ' + reveal.source);
        $('pbDetail').textContent = parts.join('  |  ');
        const who = $('pbWho');
        who.className = 'pb-who';
        if (reveal.scoringTeam) {
            who.classList.add(reveal.scoringTeam.toLowerCase());
            who.textContent = state.teamNames[reveal.scoringTeam] + ' +1';
        } else {
            who.textContent = '못 맞힘';
        }
        $('pbEscape').hidden = !reveal.escapee;
        $('pbEscape').textContent = reveal.escapee
            ? '🎉 ' + reveal.escapee + ' 탈출! (' + reveal.escapeOrder + '번째)' : '';
    }

    function renderScoreboard(state) {
        const match = state.match;
        const ended = state.phase === 'END';
        // 다 끝났으면 시리즈를 이긴 팀, 아니면 이 판을 이긴 팀(먼저 전원 탈출 — 점수가 아니라 서버가 정한다)
        const winner = match.over ? match.seriesWinner : match.winner;
        $('pbBigA').classList.toggle('win', ended && winner === 'A');
        $('pbBigB').classList.toggle('win', ended && winner === 'B');
        $('pbFinalTitle').textContent = !ended ? ''
            : resultTitle(state) + ' · ' + (!winner ? '무승부'
                : state.teamNames[winner] + (match.over && match.bestOf > 1 ? ' 우승!' : ' 승리!'));
        $('pbWins').hidden = !ended || state.practice || match.bestOf === 1;
        $('pbWins').textContent = '승수 ' + state.teamNames.A + ' ' + match.wins.A + ' : ' + match.wins.B + ' ' + state.teamNames.B;
    }

    function resultTitle(state) {
        return state.practice ? '연습경기 결과'
            : state.match.over ? '최종 결과' : state.match.setNumber + '번째 판';
    }

    function headerOf(state) {
        switch (state.phase) {
            case 'SHOW':
            case 'REVEAL': {
                const item = state.item;
                if (!item) return '라운드 ' + state.round;
                return (CATEGORY_LABEL[item.category] || item.category)
                    + (item.subCategory ? ' · ' + item.subCategory : '');
            }
            case 'SCORES':
                return '점수판';
            case 'END':
                return resultTitle(state);
            case 'GIFT':
                return '🎁 선물 고르는 순서';
            default:
                return state.round > 0 ? '라운드 ' + state.round : '제 1회 연말파티';
        }
    }

    function footerOf(state) {
        switch (state.phase) {
            case 'SHOW':
                return state.freeChallenge ? '자유 도전 — 먼저 맞히는 팀이 득점'
                    : state.bothWrong ? '곧 정답 공개'
                        : '먼저 손 든 사람만 · 오답이면 상대 팀 기회';
            case 'REVEAL':
                // 이긴 팀이 이어서 고른다, 못 맞힌 라운드는 직전에 안 고른 팀 (plan §4-5)
                return state.reveal && state.reveal.scoringTeam
                    ? '다음 대분류 선택 → ' + state.teamNames[state.reveal.scoringTeam]
                    : '다음 대분류 선택 → 이번에 안 고른 팀';
            case 'SCORES':
                return '이긴 팀이 다음 대분류 선택';
            case 'END':
                return state.practice ? '곧 본게임을 시작합니다'
                    : state.match.over ? '수고하셨습니다!' : '곧 다음 판을 시작합니다';
            case 'GIFT':
                return state.match.bestOf > 1 && Object.values(state.gifts).some((list) => list.some((gift) => gift.numbers.length > 1))
                    ? '판마다 탈출 번호를 더해 작은 사람부터 · 같으면 마지막 판에서 먼저 나간 사람'
                    : '먼저 탈출한 사람부터 · 못 나간 사람끼리는 추첨';
            default:
                return state.practice ? '연습 점수는 본게임에 들어가지 않습니다' : '🔊 소리는 노트북 → HDMI → TV';
        }
    }

    /** 무엇을 말해야 정답인지 — docs/party-content/README.md "MC 판정 규칙" 의 참가자용 요약. */
    function whatToSay(item) {
        switch (item.category) {
            case 'SONG':
                return '노래 제목을 말하면 정답';
            case 'ANIME':
                return '애니 제목을 말하면 정답';
            case 'SOUND':
                return '프로그램·브랜드 이름을 말하면 정답';
            case 'GAME':
                return item.subCategory === GAME_TITLE_SUB
                    ? '게임 이름을 말하면 정답'
                    : '캐릭터·유닛·맵 이름을 말하면 정답';
            default:
                return '';
        }
    }

    function showConn(message) {
        $('pbConn').textContent = message;
        $('pbConn').hidden = false;
    }

    function hideConn() {
        $('pbConn').hidden = true;
    }

    $('pbFullscreen').addEventListener('click', () => {
        if (document.documentElement.requestFullscreen) {
            document.documentElement.requestFullscreen().catch(() => {
                // 브라우저가 막으면 F11 로
            });
        }
    });
    document.addEventListener('fullscreenchange', () => {
        $('pbFullscreen').hidden = !!document.fullscreenElement;
    });
    $('pbImg').addEventListener('error', () => {
        $('pbImg').hidden = true;
    });

    poll();
    setInterval(poll, POLL_MS);
})();
