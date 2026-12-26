/**
 * 스피드퀴즈 콘솔(MC) — /admin/party/speed
 *
 * 서버 계약(docs/party-status.md "서버 계약"):
 * - 1초마다 GET /admin/party/speed/console/state. 스피드퀴즈는 시간이 흐르면 버전이 그대로여도
 *   phase·remainingSeconds 가 바뀌므로 버전과 무관하게 매번 다시 그린다.
 * - 타이머는 서버의 remainingSeconds 로만 그린다. 화면 시계로 0 을 계산해 /finish 를 보내지 않는다(서버가 끝낸다).
 * - 조작은 POST /admin/party/speed/<동작> + version, 응답까지 잠금. 공통 fetch 래퍼가 {success:false} 를
 *   200 으로 바꾸므로 본문으로 판단하고, 실패하면 상태를 다시 받는다.
 * - 먼저 할 팀과 주제는 TV(보드)에서 고른다. 콘솔에는 고른 팀의 [시작] 하나만 나온다.
 * - 팀 이름은 본게임 상태(/admin/party/state)에 있다 — 열 때와 10초마다.
 * 제시어·로그는 전부 textContent.
 */
(function () {
    'use strict';

    const POLL_MS = 1000;
    const RUN_POLL_MS = 250;
    const NAMES_MS = 10000;
    const REQUEST_TIMEOUT_MS = 5000;
    const NOTICE_MS = 4000;
    const BASE = '/admin/party/speed/';
    const PHASE_LABEL = { WAIT: '대기', RUN: '진행 중', OVER: '턴 끝', RESULT: '두 팀 결과' };

    let state = null;
    let names = { A: '남팀', B: '여팀' };
    let busy = false;
    let loggedOut = false;
    let namesAt = 0;
    let noticeTimer = null;
    let audio = null;
    // 고치는 중인 제한 시간 { A, B } — 있으면 폴링이 덮어쓰지 않는다
    let draft = null;
    // 고치기 시작할 때의 서버 값 — 그 사이 다른 창이 바꿨으면 낡은 값으로 덮어쓰지 않는다
    let draftBase = null;
    let bigOpen = false;      // 출제자 화면(제시어만 크게)

    const $ = (id) => document.getElementById(id);
    const root = $('partySpeedConsole');

    // ---------- 통신 ----------

    async function request(method, path, body) {
        const init = { method, headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS) };
        if (body) {
            init.headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
            init.body = body;
        }
        let response;
        try {
            response = await fetch(path, init);
        } catch (e) {
            showBanner('서버 응답 없음 — 앱이 켜져 있는지 확인하세요. 자동으로 다시 연결합니다.');
            return null;
        }
        const type = response.headers.get('content-type') || '';
        if (response.redirected || response.status === 401 || !type.includes('application/json')) {
            showLoggedOut();
            return null;
        }
        if (!loggedOut) $('pcBanner').hidden = true;
        return response.json();
    }

    async function refreshState() {
        const data = await request('GET', BASE + 'console/state');
        if (!data || data.success === false) return;
        if (state && data.board.version < state.board.version) return; // 늦게 도착한 옛 응답
        setState(data);
    }

    async function loadNames() {
        const data = await request('GET', '/admin/party/state');
        if (!data || !data.teamNames) return;
        names = data.teamNames;
        if (state) render();
    }

    /** @returns 적용됐으면 true */
    async function act(action, params) {
        if (busy || !state || loggedOut) return false;
        setBusy(true);
        try {
            const body = params instanceof URLSearchParams ? params : new URLSearchParams(params || {});
            body.set('version', state.board.version);
            const data = await request('POST', BASE + action, body);
            if (!data) return false;
            if (data.success) {
                hideNotice();
                setState(data.state, action === 'cancel');
                return true;
            }
            showNotice(data.stale
                ? '다른 창에서 먼저 바뀌었습니다 — 최신 상태로 다시 그렸습니다. 필요하면 다시 누르세요.'
                : (data.message || '처리하지 못했습니다'));
            await refreshState();
            return false;
        } finally {
            setBusy(false);
        }
    }

    /** 턴이 끝나는 순간 소리를 낸다 — 설명하느라 화면을 안 보는 사람도 끝난 줄 알게. */
    function setState(next, cancelled) {
        const wasRunning = !!state && state.board.phase === 'RUN';
        const running = next.board.phase === 'RUN';
        // 출제자가 노트북을 보므로 턴이 시작되면 크게 연다. 턴이 끝나면 닫아 다음 할 일을 보인다
        if (!wasRunning && running) bigOpen = true;
        if (!running) bigOpen = false;
        state = next;
        render();
        if (wasRunning && !cancelled && ['OVER', 'RESULT'].includes(next.board.phase)) beep();
    }

    function beep() {
        if (!audio) return;
        [0, 0.3, 0.6].forEach((delay) => {
            const tone = audio.createOscillator();
            const gain = audio.createGain();
            tone.type = 'square';
            tone.frequency.value = 880;
            gain.gain.value = 0.3;
            tone.connect(gain).connect(audio.destination);
            tone.start(audio.currentTime + delay);
            tone.stop(audio.currentTime + delay + 0.2);
        });
    }

    // ---------- 그리기 ----------

    function render() {
        const board = state.board;
        const phase = board.phase;
        $('pcSaveWarn').hidden = !state.saveFailed;
        $('spPhase').textContent = PHASE_LABEL[phase] || phase;

        renderTurn(board, phase);
        renderResult(board, phase);
        renderLimits(phase);
        renderFixes(board, phase);
        setBusy(busy);
    }

    function renderTurn(board, phase) {
        const running = phase === 'RUN';
        const picked = !running && board.pickedTopic ? board.pickedTeam : null; // 다음에 시작할 팀
        $('spTurnCard').hidden = phase === 'RESULT';

        const done = board.results[board.turnTeam];
        if (running) {
            step(name(board.turnTeam) + ' · ' + board.wordTopic, '단축키: → 정답 · ↓ 패스');
        } else if (picked) {
            step(name(picked) + ' · ' + board.pickedTopic, '출제자가 준비되면 시작을 누르세요. 3초 뒤 제시어가 크게 뜹니다.');
        } else if (phase === 'OVER') {
            step(name(board.turnTeam) + ' 끝! 정답 ' + done.correct + ' · 패스 ' + done.pass,
                '다음은 ' + name(board.turnTeam === 'A' ? 'B' : 'A') + ' — TV 화면에서 유형을 고르세요.');
        } else {
            step('TV 화면에서 팀과 유형을 고르세요', '고르면 여기에 시작 버튼이 나옵니다.');
        }

        $('spStartRow').hidden = !picked;
        if (picked) {
            const start = $('spStart');
            start.dataset.team = picked;
            start.classList.toggle('team-a', picked === 'A');
            start.classList.toggle('team-b', picked === 'B');
            start.textContent = '▶ ' + name(picked) + ' 시작 (' + limits()[picked] + '초)';
        }

        $('spRun').hidden = !running;
        $('spBig').hidden = !(bigOpen && running);
        if (!running) return;

        const remaining = board.remainingSeconds || 0;
        $('spTimer').textContent = formatSeconds(remaining);
        $('spTimer').classList.toggle('warn', remaining <= 10);
        $('spWord').textContent = board.countdown ? '준비 ' + board.countdown : (state.word || '—');
        ['spCorrect', 'spPass', 'spBigCorrect', 'spBigPass'].forEach((id) => setEnabled($(id), !board.countdown));
        setEnabled($('spBigUndo'), state.canUndo);

        const result = board.results[board.turnTeam];
        renderBig(board, running, remaining, result);
        $('spCountCorrect').textContent = result.correct;
        $('spCountPass').textContent = result.pass;
    }

    function step(title, sub) {
        $('spStep').textContent = title;
        $('spStepSub').textContent = sub;
    }

    /** 접어 둔 "잘못 눌렀을 때" — 지금 쓸 수 있는 것만 보인다. */
    function renderFixes(board, phase) {
        $('spUndoRow').hidden = !state.canUndo;
        $('spFinishRow').hidden = phase !== 'RUN';
        $('spCancelRow').hidden = !board.turnTeam;
        $('spCancel').textContent = '↶ ' + name(board.turnTeam) + ' 턴 취소·다시';
        $('spRematchRow').hidden = phase !== 'RESULT';

        const list = $('spLog');
        list.replaceChildren();
        state.log.forEach((entry) => {
            const li = document.createElement('li');
            li.textContent = entry.word;
            if (!entry.correct) li.className = 'pass';
            list.append(li);
        });
    }

    function renderBig(board, running, remaining, result) {
        $('spBig').hidden = !(bigOpen && running);
        if ($('spBig').hidden) return;
        $('spBigInfo').textContent = name(board.turnTeam) + ' · ' + board.wordTopic;
        $('spBigTimer').textContent = formatSeconds(remaining);
        $('spBigTimer').classList.toggle('warn', remaining <= 10);
        const word = $('spBigWord');
        word.textContent = board.countdown ? '준비 ' + board.countdown : (state.word || '—');
        word.classList.toggle('muted', !!board.countdown);
        $('spBigCount').textContent = '정답 ' + result.correct + ' · 패스 ' + result.pass;
    }

    function renderResult(board, phase) {
        $('spResultCard').hidden = phase !== 'RESULT';
        if (phase !== 'RESULT') return;
        ['A', 'B'].forEach((team) => {
            $('spResName' + team).textContent = name(team) + ' · ' + board.limits[team] + '초';
            $('spResCorrect' + team).textContent = board.results[team].correct;
            $('spResPass' + team).textContent = '패스 ' + board.results[team].pass;
        });
        $('spFirstPick').textContent = board.firstPick
            ? '첫 유형 선택권: ' + name(board.firstPick)
            : '동점 — 아래에서 재대결할 수 있습니다';
    }

    /** 화면에 보일 제한 시간 — 고치는 중이면 그 값. */
    function limits() {
        return draft || state.setup.limitSeconds;
    }

    function renderLimits(phase) {
        $('spLimitCard').hidden = phase === 'RUN' || phase === 'RESULT';
        ['A', 'B'].forEach((team) => {
            $('spLimitName' + team).textContent = name(team);
            const input = $('spLimit' + team);
            if (document.activeElement !== input) input.value = limits()[team];
        });
        $('spSave').hidden = !draft;
    }

    /** @returns 저장됐거나 바꾼 것이 없으면 true */
    async function saveLimits() {
        if (!draft) return true;
        const now = state.setup.limitSeconds;
        if (now.A !== draftBase.A || now.B !== draftBase.B) {
            draft = null;
            render();
            showNotice('다른 창에서 제한 시간이 바뀌었습니다 — 확인하고 다시 고치세요');
            return false;
        }
        if (await act('setup', { limitA: draft.A, limitB: draft.B })) {
            draft = null;
            render();
            showNotice('제한 시간을 저장했습니다');
            return true;
        }
        return false;
    }

    // ---------- 도우미 ----------

    function name(team) {
        return (team && names[team]) || team || '';
    }

    function formatSeconds(total) {
        return Math.floor(total / 60) + ':' + String(total % 60).padStart(2, '0');
    }

    function setEnabled(button, enabled) {
        button.dataset.off = enabled ? '' : '1';
        button.disabled = busy || loggedOut || !enabled;
    }

    function setBusy(value) {
        busy = value;
        root.querySelectorAll('[data-act]').forEach((button) => {
            button.disabled = busy || loggedOut || button.dataset.off === '1';
        });
        $('spSave').disabled = busy || loggedOut;
    }

    function showNotice(message) {
        $('pcNotice').textContent = message;
        $('pcNotice').hidden = false;
        clearTimeout(noticeTimer);
        noticeTimer = setTimeout(hideNotice, NOTICE_MS);
    }

    function hideNotice() {
        $('pcNotice').hidden = true;
    }

    function showBanner(message) {
        $('pcBanner').textContent = message;
        $('pcBanner').hidden = false;
    }

    function showLoggedOut() {
        if (loggedOut) return;
        loggedOut = true;
        const banner = $('pcBanner');
        const text = document.createElement('span');
        text.textContent = '로그아웃됨 (세션 만료 또는 앱 재시작) — ';
        const link = document.createElement('a');
        link.textContent = '다시 로그인';
        link.href = '/auth/login?redirect=/admin/party/speed';
        banner.replaceChildren(text, link);
        banner.hidden = false;
        setBusy(false);
    }

    // ---------- 시작 ----------

    root.addEventListener('click', async (event) => {
        const button = event.target.closest('[data-act]');
        if (!button || button.disabled) return;
        if (button.dataset.confirm && !window.confirm(button.dataset.confirm)) return;
        // 화면에 보이는 시간으로 시작한다 — 고치고 저장을 안 눌렀으면 먼저 저장한다
        if (button.dataset.act === 'start' && !(await saveLimits())) return;
        const params = {};
        if (button.dataset.team) params.team = button.dataset.team;
        if (await act(button.dataset.act, params) && button.dataset.act === 'reset') {
            draft = null;
            render();
        }
    });
    ['A', 'B'].forEach((team) => {
        $('spLimit' + team).addEventListener('input', () => {
            if (!draft) {
                draftBase = state.setup.limitSeconds;
                draft = Object.assign({}, draftBase);
            }
            draft[team] = $('spLimit' + team).value;
            render();
        });
    });
    $('spSave').addEventListener('click', saveLimits);
    $('spBigOpen').addEventListener('click', () => {
        bigOpen = true;
        render();
    });
    $('spBigClose').addEventListener('click', () => {
        bigOpen = false;
        render();
    });

    // 소리는 이 창을 한 번 누른 뒤에만 낼 수 있다(브라우저 규칙)
    document.addEventListener('pointerdown', () => {
        if (!audio && window.AudioContext) audio = new AudioContext();
        if (audio && audio.state === 'suspended') audio.resume();
    });
    // → 정답 · ↓ 패스 · Esc 출제자 화면 닫기
    document.addEventListener('keydown', (event) => {
        if (event.code === 'Escape' && bigOpen) {
            bigOpen = false;
            render();
            return;
        }
        const button = event.code === 'ArrowRight' ? $('spCorrect') : event.code === 'ArrowDown' ? $('spPass') : null;
        if (!button || event.target.closest('input, select, textarea') || !state || state.board.phase !== 'RUN') return;
        event.preventDefault();
        if (!event.repeat && !button.disabled) button.click();
    });
    document.querySelectorAll('.sidebar a').forEach((link) => {
        link.addEventListener('click', (event) => {
            const logout = link.classList.contains('logout-btn');
            if (!window.confirm(logout ? '로그아웃할까요? 콘솔과 TV 화면이 함께 멈춥니다.' : '콘솔을 떠날까요?')) event.preventDefault();
        });
    });
    // 로그인이 끝나도 로그인 화면으로 옮기지 않는다 — 위쪽 안내(로그아웃됨)로 알린다
    SessionManager.handleSessionInvalidated = showLoggedOut;

    (async function loop() {
        try {
            if (!busy && !loggedOut) {
                if (Date.now() - namesAt >= NAMES_MS) {
                    namesAt = Date.now();
                    loadNames();
                }
                await refreshState();
            }
        } finally {
            setTimeout(loop, state && state.board.phase === 'RUN' ? RUN_POLL_MS : POLL_MS);
        }
    })();
})();
