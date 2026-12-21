/**
 * 파티 보드(TV) — /admin/party/board
 *
 * 1초마다 GET /admin/party/state(보드 상태)만 읽는다. 콘솔 상태는 읽지 않으므로 정답은 공개(REVEAL) 뒤에만 보인다.
 * 대기 화면은 지금 고르는 팀(chooser)을 제목 앞에 보인다. 아직 모르면 팀부터 고른다 → POST /admin/party/chooser.
 * 대기 화면에서 유형을 고른다: 대분류 카드 → 상세 유형·전체 → POST /admin/party/board/pick.
 * 뽑힌 문제는 콘솔에만 뜨고 보드는 고른 유형만 보여 준다(응답에도 정답이 없다). 띄우기는 콘솔에서 한다.
 * 버전이 같으면 다시 그리지 않는다(본게임은 타이머를 그리지 않는다 — 10-06 규칙).
 * 소리는 내지 않는다 — 노래 뮤직비디오가 정답을 보여 주므로 플레이어도 두지 않는다(재생은 콘솔·플레이어 창).
 * 참가자가 보는 화면이라 연결 끊김·로그아웃은 구석에 작게만 표시한다. 문제 내용은 전부 textContent.
 */
(function () {
    'use strict';

    const POLL_MS = 1000;
    const REQUEST_TIMEOUT_MS = 5000;
    const CURSOR_HIDE_MS = 3000;
    const BROKEN_IMAGE = '사진을 불러오지 못했습니다 · 잠시만 기다려 주세요';

    const CATEGORY_LABEL = {
        SONG: '노래', SCREEN: '드라마·영화', ANIME: '애니', GAME: '게임',
        PERSON: '인물', QUIZ: '초성·이모지', SOUND: '시그널·CM'
    };
    const CATEGORY_GUIDE = {
        SONG: '노래를 듣고 제목을 맞히세요',
        SCREEN: '장면 사진을 보고 드라마·영화 제목을 맞히세요',
        ANIME: '장면이나 주제가로 애니 제목을 맞히세요',
        GAME: '소리와 힌트로 캐릭터나 게임 이름을 맞히세요',
        PERSON: '사진을 보고 누구인지 맞히세요',
        QUIZ: '초성이나 이모지를 보고 정답을 맞히세요',
        SOUND: '시그널·CM송을 듣고 프로그램이나 브랜드를 맞히세요'
    };
    const GAME_TITLE_SUB = '게임 맞히기';
    const ALL = '전체';

    let version = null;
    let chooser = null;       // 유형을 고를 팀
    let names = {};
    let types = null;         // 대분류 → 전체·상세 → 남은 수
    let typesVersion = null;  // types 를 받은 상태 버전
    let openCategory = null;  // 상세 화면을 연 대분류
    let picking = false;
    let picked = null;        // 뽑았고 아직 안 띄운 유형
    let wonText = null;       // 전원 탈출했고 아직 다음 판으로 안 넘어갔다
    let wonNote = '';
    let loggedOut = false;
    let brokenImage = null;   // 불러오지 못한 사진 주소

    const $ = (id) => document.getElementById(id);
    const root = $('partyBoard');

    // 로그아웃돼도 계속 묻는다 — 노트북에서 다시 로그인하면 TV 를 안 건드려도 돌아온다
    async function poll() {
        let response;
        try {
            response = await fetch('/admin/party/state', {
                headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS)
            });
        } catch (e) {
            showConn('연결 끊김 · 다시 연결 중');
            return;
        }
        const type = response.headers.get('content-type') || '';
        if (response.redirected || response.status === 401 || !type.includes('application/json')) {
            loggedOut = true;
            showConn('로그아웃됨 · 노트북에서 다시 로그인');
            return;
        }
        const state = await response.json();
        if (state.success === false) {
            showConn('서버 오류 · 다시 시도 중');
            return;
        }
        if (loggedOut) {
            window.location.reload(); // 다시 로그인됐다 — 보안 토큰이 바뀌어 화면을 새로 받는다
            return;
        }
        hideConn();
        // 첫 팀은 스피드퀴즈 결과에서 와서 본게임 버전이 그대로여도 바뀐다
        if (state.version === version && state.chooser === chooser) {
            // 유형 목록을 못 받았으면 다시 받는다
            if (state.phase === 'WAIT' && !state.pick && typesVersion !== version) loadTypes(version);
            return;
        }
        if (version !== null && state.version < version) return; // 늦게 도착한 옛 응답
        version = state.version;
        render(state);
    }

    function render(state) {
        const phase = state.phase;
        root.dataset.phase = phase;
        names = state.teamNames;
        chooser = state.chooser;
        const onBoard = phase === 'SHOW' || phase === 'REVEAL';

        ['A', 'B'].forEach((team) => {
            $('pbTeamName' + team).textContent = names[team];
            $('pbScore' + team).textContent = state.left[team];
            $('pbBigName' + team).textContent = names[team];
            $('pbWins' + team).textContent = state.wins[team] + '승';
            // 종료 화면은 승수가 주인공, 남은 인원은 작게
            $('pbBigScore' + team).textContent = phase === 'END' ? state.wins[team] : state.left[team];
            $('pbBigNote' + team).textContent = phase === 'END' ? '승 · ' + state.left[team] + '명 남음'
                : '명 남음 · ' + state.wins[team] + '승';
            $('pbTeam' + team).classList.toggle('dim',
                phase === 'SHOW' && !state.freeChallenge && (state.bothWrong || state.wrongTeam === team));
        });

        $('pbCat').replaceChildren(headerOf(state),
            ...(onBoard ? [el('small', 'pb-round', setNumber(state) + '판 · 라운드 ' + state.round)] : []));
        $('pbPractice').hidden = !state.practice;
        $('pbWait').hidden = phase !== 'WAIT';
        picked = state.pick;
        wonText = state.setWinner ? wonTextOf(state) : null;
        wonNote = state.setWinner ? wonNoteOf(state) : '';
        if (phase !== 'WAIT' || picked) openCategory = null;
        renderWait();
        if (phase === 'WAIT' && !picked) loadTypes(state.version);
        $('pbQuestion').hidden = phase !== 'SHOW';
        $('pbReveal').hidden = phase !== 'REVEAL';
        $('pbScoreboard').hidden = phase !== 'SCORES' && phase !== 'END';

        if (phase === 'SHOW' && state.item) renderQuestion(state);
        if (phase === 'REVEAL' && state.reveal) renderReveal(state);
        if (phase === 'SCORES' || phase === 'END') renderScoreboard(state);
        if (!onBoard) $('pbImg').removeAttribute('src');

        $('pbFooter').textContent = footerOf(state);
    }

    /** 유형별 남은 문제 수. DB 를 읽으므로 폴링하지 않고 상태가 바뀐 대기 화면에서만 받는다. */
    async function loadTypes(forVersion) {
        let data;
        try {
            const response = await fetch('/admin/party/board/types', {
                headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS)
            });
            const type = response.headers.get('content-type') || '';
            if (response.redirected || !type.includes('application/json')) return;
            data = await response.json();
        } catch (e) {
            return; // 연결 끊김은 poll 이 표시한다
        }
        if (data.success === false || forVersion !== version) return;
        types = data;
        typesVersion = forVersion;
        renderWait();
    }

    /** 대기 화면: (고를 팀 정하기) → 대분류 고르기 → 상세 고르기 → 고른 유형(콘솔이 띄울 때까지). */
    function renderWait() {
        const needsTeam = !wonText && !picked && !chooser;
        const choosing = !wonText && !picked && !needsTeam && !!types;
        $('pbPickTeams').hidden = !needsTeam;
        $('pbTypes').hidden = !choosing || !!openCategory;
        $('pbSubs').hidden = !choosing || !openCategory;
        const title = $('pbWaitTitle');
        const sub = $('pbWaitSub');
        if (wonText) {
            title.textContent = wonText;
            sub.textContent = wonNote;
        } else if (picked) {
            setTitle(CATEGORY_LABEL[picked.category]
                + (picked.subCategory && picked.subCategory !== ALL ? ' · ' + picked.subCategory : ''));
            sub.textContent = '선택 완료 · 곧 문제가 나옵니다';
        } else if (needsTeam) {
            title.textContent = '유형을 고를 팀은?';
            sub.textContent = '';
            $('pbPickTeams').querySelectorAll('[data-team]').forEach((node) => {
                node.textContent = names[node.dataset.team];
            });
        } else if (!types) {
            title.textContent = '준비 중';
            sub.textContent = '';
        } else if (openCategory) {
            setTitle(CATEGORY_LABEL[openCategory]);
            sub.textContent = CATEGORY_GUIDE[openCategory];
            renderSubs();
        } else {
            setTitle('유형을 고르세요');
            sub.textContent = '';
            renderTypes();
        }
        sub.hidden = !sub.textContent;
    }

    /** 제목 앞에 고르는 팀 이름표를 붙인다. */
    function setTitle(text) {
        $('pbWaitTitle').replaceChildren(
            ...(chooser ? [el('span', 'pb-chooser ' + chooser.toLowerCase(), names[chooser])] : []), text);
    }

    function renderTypes() {
        $('pbTypes').replaceChildren(...Object.keys(CATEGORY_LABEL).map((category) => {
            const total = countOf(category, ALL);
            const card = button('pb-type' + (category === 'SONG' ? ' wide' : ''), total === 0, () => {
                if (subNames(category).length === 0) {
                    pick(category, ALL); // 상세가 없으면(인물) 바로 뽑는다
                    return;
                }
                openCategory = category;
                renderWait();
            });
            const head = el('span', 'pb-type-head');
            head.append(el('span', '', CATEGORY_LABEL[category]), el('b', '', formatCount(total)));
            // 안내 문구와 상세 유형은 같은 자리 — 마우스를 올리면 바뀐다(css)
            const body = el('span', 'pb-type-body');
            body.append(el('span', 'pb-type-guide', CATEGORY_GUIDE[category]));
            const subs = subNames(category);
            if (subs.length > 0) {
                card.classList.add('has-subs');
                const list = el('span', 'pb-type-subs');
                subs.forEach((name) => {
                    const chip = el('span', countOf(category, name) === 0 ? 'empty' : '', name + ' ');
                    chip.append(el('b', '', formatCount(countOf(category, name))));
                    list.append(chip);
                });
                body.append(list);
            }
            card.append(head, body);
            return card;
        }));
    }

    function renderSubs() {
        $('pbOptions').replaceChildren(...[ALL, ...subNames(openCategory)].map((name) => {
            const count = countOf(openCategory, name);
            const option = button('pb-option' + (name === ALL ? ' all' : ''), count === 0,
                () => pick(openCategory, name));
            option.append(el('span', '', name), el('b', '', formatCount(count)));
            return option;
        }));
    }

    function pick(category, subCategory) {
        return post('/admin/party/board/pick', { category, subCategory });
    }

    async function post(path, params) {
        if (picking || loggedOut) return;
        picking = true;
        try {
            const response = await fetch(path, {
                method: 'POST',
                signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS),
                headers: { Accept: 'application/json', 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                body: new URLSearchParams(Object.assign({ version }, params))
            });
            const type = response.headers.get('content-type') || '';
            if (response.redirected || !type.includes('application/json')) return; // 로그아웃은 poll 이 표시한다
            const data = await response.json();
            if (data.success) {
                const state = data.state.board || data.state; // chooser 는 콘솔 상태를 돌려준다
                version = state.version;
                render(state);
            } else {
                version = null; // 낡은 화면이거나 남은 문제가 없음 — 상태와 남은 수를 다시 받는다
                await poll();
            }
        } catch (e) {
            showConn('연결 끊김 · 다시 연결 중');
        } finally {
            picking = false;
        }
    }

    function subNames(category) {
        return Object.keys(types[category] || {}).filter((name) => name !== ALL);
    }

    function countOf(category, sub) {
        return (types[category] || {})[sub] || 0;
    }

    function formatCount(count) {
        return count.toLocaleString('ko-KR');
    }

    function button(className, disabled, onClick) {
        const node = el('button', className);
        node.type = 'button';
        node.disabled = disabled;
        node.addEventListener('click', onClick);
        return node;
    }

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined) node.textContent = text;
        return node;
    }

    function renderQuestion(state) {
        const item = state.item;
        const img = $('pbImg');
        const broken = item.presentation === 'IMAGE' && item.imageUrl === brokenImage;
        img.hidden = item.presentation !== 'IMAGE' || broken;
        if (item.presentation === 'IMAGE' && img.getAttribute('src') !== item.imageUrl) {
            img.src = item.imageUrl;
        }
        $('pbText').hidden = item.presentation !== 'TEXT';
        $('pbText').textContent = item.presentation === 'TEXT' ? withoutLabel(item.questionText) : '';
        $('pbListen').hidden = item.presentation !== 'AUDIO';
        const cmd = state.player.cmd;
        $('pbListenTitle').textContent = !cmd ? '🎧 곧 소리가 나옵니다'
            : cmd === 'PAUSE' ? '⏸ 멈춤 — 정답은?' : '🎧 듣고 맞히세요';
        $('pbListenSub').textContent = item.presentation === 'AUDIO' ? whatToSay(item) : '';
        $('pbSay').hidden = item.presentation !== 'IMAGE';
        $('pbSay').textContent = broken ? BROKEN_IMAGE : item.presentation === 'IMAGE' ? whatToSay(item) : '';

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

    /** 문제 앞의 분류 "[아이스크림] " 는 힌트가 되므로 보드에서는 뺀다(콘솔에는 그대로). */
    function withoutLabel(text) {
        return (text || '').replace(/^\[[^\]]*\]\s*/, '');
    }

    function renderReveal(state) {
        const reveal = state.reveal;
        $('pbAnswer').textContent = reveal.answer;
        const parts = [];
        if (reveal.detail) parts.push(reveal.detail);
        if (reveal.source && reveal.source !== '—') parts.push('출처: ' + reveal.source);
        $('pbDetail').textContent = parts.join('  |  ');
        // 왜 그 답인지 볼 수 있게 문제를 작게 남긴다
        const item = state.item;
        const isImage = !!item && item.presentation === 'IMAGE';
        $('pbRecapImg').hidden = !isImage || !!state.setWinner; // 이긴 순간은 승리가 주인공
        if (isImage && $('pbRecapImg').getAttribute('src') !== item.imageUrl) $('pbRecapImg').src = item.imageUrl;
        const isText = !!item && item.presentation === 'TEXT';
        $('pbRecapText').hidden = !isText;
        $('pbRecapText').textContent = isText ? item.questionText || '' : '';
        const who = $('pbWho');
        who.className = 'pb-who';
        $('pbWonNote').hidden = !state.setWinner;
        if (state.setWinner) {
            who.classList.add(state.setWinner.toLowerCase(), 'won');
            who.textContent = wonTextOf(state);
            $('pbWonNote').textContent = wonNoteOf(state);
        } else if (reveal.scoringTeam) {
            who.classList.add(reveal.scoringTeam.toLowerCase());
            who.textContent = state.teamNames[reveal.scoringTeam]
                + ' 1명 탈출 · 남은 ' + state.left[reveal.scoringTeam] + '명';
        } else {
            who.textContent = '못 맞힘';
        }
    }

    /** 이긴 판은 다음으로 넘어갈 때 wins 에 더해진다 — 화면에는 더한 값으로. */
    function wonTextOf(state) {
        return setNumber(state) + '판 ' + state.teamNames[state.setWinner] + ' 승리!';
    }

    function wonNoteOf(state) {
        const other = state.setWinner === 'A' ? 'B' : 'A';
        return '전원 탈출 · ' + Math.min(state.winsNeeded, state.wins[state.setWinner] + 1) + '승  |  '
            + state.teamNames[other] + ' ' + state.left[other] + '명 남음';
    }

    function renderScoreboard(state) {
        const winner = state.phase === 'END' ? winnerOf(state) : null;
        $('pbBigA').classList.toggle('win', winner === 'A');
        $('pbBigB').classList.toggle('win', winner === 'B');
        $('pbFinalTitle').textContent = state.setWinner ? wonTextOf(state) : state.phase !== 'END'
            ? setNumber(state) + '판 진행 중 · 먼저 ' + state.winsNeeded + '승 하면 승리'
            : !winner ? resultTitle(state) + ' · 무승부'
                : resultTitle(state) + ' · ' + state.teamNames[winner] + ' 최종 승리!'
                    + (state.wins.A === state.wins.B ? ' (더 많이 탈출)' : '');
    }

    /** 승수가 많은 팀, 같으면 더 많이 탈출한 팀(두 팀 인원이 달라도 공평하게), 그것도 같으면 null. */
    function winnerOf(state) {
        const lead = (state.wins.A - state.wins.B) || (state.scores.A - state.scores.B);
        return lead === 0 ? null : lead > 0 ? 'A' : 'B';
    }

    /** 지금 몇 판째인가. */
    function setNumber(state) {
        return state.wins.A + state.wins.B + 1;
    }

    function resultTitle(state) {
        return state.practice ? '연습경기 결과' : '최종 결과';
    }

    function headerOf(state) {
        switch (state.phase) {
            case 'SHOW':
            case 'REVEAL': {
                const item = state.item;
                if (!item) return '라운드 ' + state.round;
                // 상세 유형은 정답을 좁혀 주므로 안 보인다. 게임만 무엇을 맞히는지(캐릭터·게임) 알려 준다
                return (CATEGORY_LABEL[item.category] || item.category)
                    + (item.category === 'GAME' && item.subCategory ? ' · ' + item.subCategory : '');
            }
            case 'SCORES':
                return '남은 인원';
            case 'END':
                return resultTitle(state);
            default:
                return state.round > 0 ? setNumber(state) + '판 · 라운드 ' + state.round : '파티 퀴즈';
        }
    }

    function footerOf(state) {
        switch (state.phase) {
            case 'SHOW':
                return state.freeChallenge ? '자유 도전 — 먼저 맞히는 팀이 득점'
                    : state.bothWrong ? '곧 정답 공개'
                        : '먼저 손 든 사람만 · 오답이면 상대 팀 기회';
            case 'REVEAL':
                if (state.setWinner) {
                    const team = state.setWinner;
                    return state.wins[team] + 1 >= state.winsNeeded ? '곧 결과 발표!'
                        : '인원을 다시 채우고 ' + (setNumber(state) + 1) + '판 시작 · 다음 유형 선택 → ' + state.teamNames[team];
                }
                // 이긴 팀이 이어서 고른다, 못 맞힌 라운드는 직전에 안 고른 팀 (plan §4-5)
            case 'SCORES': {
                const next = state.setWinner || state.chooser;
                return next ? '다음 유형 선택 → ' + state.teamNames[next] : '';
            }
            case 'END':
                return state.practice ? '곧 본게임을 시작합니다' : '수고하셨습니다!';
            default:
                return state.practice ? '연습경기 결과는 본게임에 들어가지 않습니다' : '';
        }
    }

    /** 무엇을 말해야 정답인지 — docs/party-content/README.md "MC 판정 규칙" 의 참가자용 요약. */
    function whatToSay(item) {
        switch (item.category) {
            case 'SCREEN':
                return '드라마·영화 제목을 말하면 정답 (배우 이름 아님)';
            case 'PERSON':
                return '이름을 말하면 정답';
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

    $('pbPickTeams').addEventListener('click', (event) => {
        const team = event.target.dataset.team;
        if (team) post('/admin/party/chooser', { team });
    });
    $('pbBack').addEventListener('click', () => {
        openCategory = null;
        renderWait();
    });
    $('pbFullscreen').addEventListener('click', () => {
        if (document.documentElement.requestFullscreen) {
            document.documentElement.requestFullscreen().catch(() => {
                // 브라우저가 막으면 F11 로
            });
        }
    });
    // F11 로 키운 것은 fullscreenElement 에 안 잡히므로 창 높이로도 본다
    function syncFullscreen() {
        $('pbFullscreen').hidden = !!document.fullscreenElement || window.innerHeight >= window.screen.height;
    }
    document.addEventListener('fullscreenchange', syncFullscreen);
    window.addEventListener('resize', syncFullscreen);
    syncFullscreen();

    let cursorTimer = null;
    document.addEventListener('mousemove', () => {
        root.classList.remove('idle');
        clearTimeout(cursorTimer);
        cursorTimer = setTimeout(() => root.classList.add('idle'), CURSOR_HIDE_MS);
    });
    // 로그인이 끝나도 TV 를 로그인 화면으로 옮기지 않는다 — 구석의 안내로 알린다
    SessionManager.handleSessionInvalidated = () => {
        loggedOut = true;
        showConn('로그아웃됨 · 노트북에서 다시 로그인');
    };
    $('pbImg').addEventListener('error', () => {
        brokenImage = $('pbImg').getAttribute('src');
        $('pbImg').hidden = true;
        $('pbSay').textContent = BROKEN_IMAGE;
    });
    $('pbRecapImg').addEventListener('error', () => {
        $('pbRecapImg').hidden = true;
    });

    poll();
    setInterval(poll, POLL_MS);
})();
