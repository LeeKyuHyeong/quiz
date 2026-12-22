/**
 * 스피드퀴즈 보드(TV) — /admin/party/speed/board
 *
 * 1초마다 GET /admin/party/speed/state 를 읽고 버전과 무관하게 매번 다시 그린다
 * (시간이 흐르면 조작 없이도 phase·remainingSeconds·word 가 바뀐다). 타이머는 서버의 remainingSeconds 로만.
 * 제시어는 "보드 표시" 설정일 때만 서버가 싣는다 — 맞히는 사람은 TV 에 등을 돌린다.
 * 시작 전에는 먼저 할 팀 → 주제, 첫 팀이 끝난 뒤에는 남은 팀이 주제를 고른다(POST /admin/party/speed/board/pick) — 시작은 콘솔에서.
 * 주제별 남은 수(/topics)는 DB 를 읽으므로 폴링하지 않고 버전이 바뀐 고르기 화면에서만 받는다.
 * 팀 이름은 본게임 상태(/admin/party/state)에서 — 열 때와 10초마다. 연결 끊김은 구석에 작게. 전부 textContent.
 */
(function () {
    'use strict';

    const POLL_MS = 1000;
    const RUN_POLL_MS = 250;    // 진행 중에는 다음 제시어가 바로 보이게 자주 읽는다
    const REQUEST_TIMEOUT_MS = 5000;
    const CURSOR_HIDE_MS = 3000;
    const NAMES_MS = 10000;
    const MODE_LABEL = { TALK: '말로 설명', BODY: '몸으로 설명' };

    let names = { A: '남팀', B: '여팀' };
    let loggedOut = false;
    let namesAt = 0;
    let current = null;         // 마지막으로 그린 상태
    let topicsVersion = null;   // 주제 목록을 받은 상태 버전
    let nextTeamOpen = false;   // 첫 팀이 끝난 뒤 [다음 팀 유형 고르기] 를 눌렀다
    let rechoosing = false;     // 고른 뒤 [다시 고르기] 를 눌렀다
    let firstTeam = null;       // 시작 전에 먼저 할 팀으로 누른 팀
    let picking = false;
    let revealed = false;       // 결과 화면에서 선택권을 열었다

    const $ = (id) => document.getElementById(id);
    const root = $('partySpeedBoard');

    async function getJson(path, init) {
        let response;
        try {
            response = await fetch(path, Object.assign({ signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS) },
                init || { headers: { Accept: 'application/json' } }));
        } catch (e) {
            showConn('연결 끊김 · 다시 연결 중');
            return null;
        }
        const type = response.headers.get('content-type') || '';
        if (response.redirected || response.status === 401 || !type.includes('application/json')) {
            loggedOut = true;
            showConn('로그아웃됨 · 노트북에서 다시 로그인');
            return null;
        }
        const data = await response.json();
        if (data.success === false && !init) {
            showConn('서버 오류 · 다시 시도 중');
            return null;
        }
        if (loggedOut) {
            window.location.reload(); // 다시 로그인됐다 — 보안 토큰이 바뀌어 화면을 새로 받는다
            return null;
        }
        $('sbConn').hidden = true;
        return data;
    }

    // 로그아웃돼도 계속 묻는다 — 노트북에서 다시 로그인하면 TV 를 안 건드려도 돌아온다
    async function poll() {
        if (Date.now() - namesAt >= NAMES_MS) {
            namesAt = Date.now();
            const game = await getJson('/admin/party/state');
            if (game && game.teamNames) names = game.teamNames;
        }
        const state = await getJson('/admin/party/speed/state');
        if (!state || state.success === false) return;
        if (current && state.version < current.version) return; // 늦게 도착한 옛 응답
        render(state);
    }

    function render(state) {
        const phase = state.phase;
        root.dataset.phase = phase;
        current = state;
        const team = state.turnTeam;
        if (phase === 'RUN' || phase === 'RESULT') {
            nextTeamOpen = false;
            rechoosing = false;
            firstTeam = null;
        }
        const choosing = phase === 'WAIT' || (phase === 'OVER' && (nextTeamOpen || !!state.pickedTopic));
        const showRun = phase === 'RUN' || (phase === 'OVER' && !choosing);

        $('sbWait').hidden = !choosing;
        $('sbNextTeam').hidden = phase !== 'OVER';
        $('sbRun').hidden = !showRun;
        $('sbResult').hidden = phase !== 'RESULT';
        $('sbScore').hidden = !showRun;

        $('sbCat').textContent = showRun
            ? '스피드퀴즈 · ' + name(team) + ' · ' + (state.wordTopic ? state.wordTopic + ' · ' : '') + (MODE_LABEL[state.mode] || '')
            : phase === 'RESULT' ? '스피드퀴즈 결과' : '스피드퀴즈';

        if (choosing) renderChoose(state);

        if (showRun) {
            const result = state.results[team];
            const remaining = state.remainingSeconds || 0;
            $('sbTime').textContent = Math.floor(remaining / 60) + ':' + String(remaining % 60).padStart(2, '0');
            $('sbTime').classList.toggle('warn', phase === 'OVER' || remaining <= 10);
            const word = $('sbWord');
            // "콘솔에만" 이면 지금 제시어 대신 방금 맞히거나 패스한 제시어를 보여 준다(지나간 것이라 봐도 된다)
            const showLast = phase === 'RUN' && !state.countdown && !state.word && !!state.lastWord;
            word.classList.toggle('muted', phase === 'OVER' || (!state.word && !state.countdown && !showLast));
            word.classList.toggle('passed', showLast && !state.lastCorrect);
            word.textContent = phase === 'OVER' ? '끝!' : state.countdown ? '준비 ' + state.countdown
                : state.word || (showLast ? state.lastWord : '제시어는 출제자만');
            const last = $('sbLast');
            last.hidden = !showLast && !(phase === 'OVER' && state.lastWord);
            last.classList.toggle('passed', !state.lastCorrect);
            last.textContent = phase === 'OVER' ? '마지막 · ' + state.lastWord + (state.lastCorrect ? ' ✔' : ' (패스)')
                : state.lastCorrect ? '✔ 정답' : '패스';
            $('sbCorrect').textContent = result.correct;
            $('sbPass').textContent = result.pass;
            $('sbScoreCorrect').textContent = result.correct;
            $('sbScoreTeam').className = 'pb-team ' + (team === 'A' ? 'a' : 'b');
        }

        if (phase === 'RESULT') {
            ['A', 'B'].forEach((t) => {
                $('sbBigName' + t).textContent = name(t) + '\n' + state.limits[t] + '초 · 패스 ' + state.results[t].pass;
                $('sbBigCorrect' + t).textContent = state.results[t].correct;
            });
            renderFirstPick(state);
        } else {
            revealed = false;
        }

        $('sbFooter').textContent = showRun
            ? (state.word ? '맞히는 사람은 TV 에 등 돌리기' : '')
            : '';
    }

    // 선택권은 MC 가 발표할 때 결과 화면을 눌러 연다
    function renderFirstPick(state) {
        ['A', 'B'].forEach((t) => {
            $('sbBig' + t).classList.toggle('win', revealed && state.firstPick === t);
        });
        $('sbFirstPick').textContent = !revealed ? '선택권은?'
            : state.firstPick ? '첫 유형 선택권 → ' + name(state.firstPick) : '동점';
    }

    /** (먼저 할 팀) → 주제 목록 → 고른 주제(콘솔이 시작할 때까지). 제목 앞에 고르는 팀 이름표를 붙인다. */
    function renderChoose(state) {
        const picked = !!state.pickedTopic && !rechoosing;
        const next = state.phase === 'OVER' ? (state.results.A.done ? 'B' : 'A') : null;
        const team = next || (picked ? state.pickedTeam : firstTeam);
        const needsTeam = !picked && !team;
        const title = $('sbWaitTitle');
        title.replaceChildren(picked ? state.pickedTopic : needsTeam ? '먼저 할 팀은?' : '유형을 고르세요');
        if (team) {
            const chip = document.createElement('span');
            chip.className = 'pb-chooser ' + team.toLowerCase();
            chip.textContent = name(team);
            title.prepend(chip);
        }
        $('sbPickTeams').hidden = !needsTeam;
        $('sbPickTeams').querySelectorAll('[data-team]').forEach((node) => {
            node.textContent = name(node.dataset.team);
        });
        $('sbWaitSub').textContent = picked ? '선택 완료 · 곧 시작합니다' : '';
        $('sbTopicBox').hidden = picked || needsTeam || topicsVersion === null;
        $('sbBack').hidden = needsTeam && !rechoosing;
        $('sbBack').textContent = picked ? '다시 고르기' : '← 뒤로';
        if (!picked && topicsVersion !== state.version) loadTopics(state.version);
    }

    async function loadTopics(version) {
        const topics = await getJson('/admin/party/speed/topics');
        if (!topics || topics.success === false || !current || current.version !== version) return;
        topicsVersion = version;
        $('sbTopics').replaceChildren(...Object.entries(topics).map(([topic, count]) => {
            const option = document.createElement('button');
            option.type = 'button';
            option.className = 'pb-option';
            option.disabled = count === 0;
            const label = document.createElement('span');
            label.textContent = topic;
            const left = document.createElement('b');
            left.textContent = count;
            option.append(label, left);
            option.addEventListener('click', () => pick(topic));
            return option;
        }));
        render(current);
    }

    async function pick(topic) {
        if (picking || loggedOut) return;
        const team = current.phase === 'OVER' ? (current.results.A.done ? 'B' : 'A') : firstTeam;
        picking = true;
        try {
            const data = await getJson('/admin/party/speed/board/pick', {
                method: 'POST',
                headers: { Accept: 'application/json', 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                body: new URLSearchParams({ version: current.version, team, topic })
            });
            if (data && data.success) {
                rechoosing = false;
                render(data.state);
            } else if (data) {
                topicsVersion = null; // 낡은 화면이거나 남은 제시어가 없음 — 상태와 남은 수를 다시 받는다
                await poll();
            }
        } finally {
            picking = false;
        }
    }

    function name(team) {
        return (team && names[team]) || team || '';
    }

    function showConn(message) {
        $('sbConn').textContent = message;
        $('sbConn').hidden = false;
    }

    $('sbResult').addEventListener('click', () => {
        revealed = true;
        renderFirstPick(current);
    });
    $('sbNextTeam').addEventListener('click', () => {
        nextTeamOpen = true;
        render(current);
    });
    $('sbPickTeams').addEventListener('click', (event) => {
        if (!event.target.dataset.team) return;
        firstTeam = event.target.dataset.team;
        render(current);
    });
    $('sbBack').addEventListener('click', () => {
        if (current.pickedTopic && !rechoosing) {
            rechoosing = true;
            firstTeam = current.pickedTeam;
        } else if (current.phase === 'WAIT' && firstTeam) {
            firstTeam = null; // 팀부터 다시
        } else if (rechoosing) {
            rechoosing = false;
        } else {
            nextTeamOpen = false;
        }
        render(current);
    });
    $('sbFullscreen').addEventListener('click', () => {
        if (document.documentElement.requestFullscreen) {
            document.documentElement.requestFullscreen().catch(() => {
                // 브라우저가 막으면 F11 로
            });
        }
    });
    function syncFullscreen() {
        $('sbFullscreen').hidden = !!document.fullscreenElement || window.innerHeight >= window.screen.height;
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

    (async function loop() {
        try {
            await poll();
        } finally {
            setTimeout(loop, current && current.phase === 'RUN' ? RUN_POLL_MS : POLL_MS);
        }
    })();
})();
