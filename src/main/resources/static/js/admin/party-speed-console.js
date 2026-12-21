/**
 * 스피드퀴즈 콘솔(MC) — /admin/party/speed
 *
 * 서버 계약(docs/party-status.md "서버 계약"):
 * - 1초마다 GET /admin/party/speed/console/state. 스피드퀴즈는 시간이 흐르면 버전이 그대로여도
 *   phase·remainingSeconds 가 바뀌므로 버전과 무관하게 매번 다시 그린다.
 * - 타이머는 서버의 remainingSeconds 로만 그린다. 화면 시계로 0 을 계산해 /finish 를 보내지 않는다(서버가 끝낸다).
 * - 조작은 POST /admin/party/speed/<동작> + version, 응답까지 잠금. 공통 fetch 래퍼가 {success:false} 를
 *   200 으로 바꾸므로 본문으로 판단하고, 실패하면 상태를 다시 받는다.
 * - 주제별 남은 수(/topics)는 DB 를 읽으므로 열 때와 조작 응답에서만 받는다.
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
    const MODE_LABEL = { TALK: '말로', BODY: '몸으로' };
    const PHASE_LABEL = { WAIT: '대기', RUN: '진행 중', OVER: '턴 끝', RESULT: '두 팀 결과' };

    let state = null;
    let topics = null;
    let names = { A: '남팀', B: '여팀' };
    let busy = false;
    let loggedOut = false;
    let namesAt = 0;
    let noticeTimer = null;
    let topicsKey = null;     // 지금 그려진 주제 칩
    let audio = null;
    // 설정 초안 — 고치는 중이면 폴링이 덮어쓰지 않는다
    let draft = null;
    let dirty = false;
    // 초안을 고치기 시작할 때의 서버 설정 — 그 사이 다른 창이 바꿨으면 낡은 초안으로 덮어쓰지 않는다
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
        if (!topics) loadTopics();
    }

    async function loadTopics() {
        const data = await request('GET', BASE + 'topics');
        if (!data || data.success === false) return;
        topics = data;
        renderSetup();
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
                if (data.topics) topics = data.topics;
                renderSetup();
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

    /** 턴이 끝나는 순간 소리를 낸다 — 맞히는 사람은 TV 를 등지고 있어 끝난 줄 모른다. */
    function setState(next, cancelled) {
        const wasRunning = !!state && state.board.phase === 'RUN';
        const running = next.board.phase === 'RUN';
        // "콘솔에만" 이면 출제자가 노트북을 보므로 턴이 시작되면 크게 연다. 턴이 끝나면 닫아 결과·버튼을 보인다
        if (!wasRunning && running && !next.setup.wordOnBoard) bigOpen = true;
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
        if (!dirty) draft = draftFrom(state.setup);
        renderSetup();
        setBusy(busy);
    }

    function renderTurn(board, phase) {
        const running = phase === 'RUN';
        const turnTeam = board.turnTeam;
        $('spTurnCard').hidden = phase === 'RESULT';

        const tv = state.setup.wordOnBoard ? 'TV 에 제시어 보임' : 'TV 에 제시어 숨김';
        $('spTurnTitle').textContent = phase === 'WAIT' ? (board.pickedTeam ? name(board.pickedTeam) + ' 차례 · ' : '턴 — 시작할 팀을 고르세요 · ') + topicLabel() + ' · ' + tv
            : running ? name(turnTeam) + ' 진행 중 · ' + (board.wordTopic ? board.wordTopic + ' · ' : '') + MODE_LABEL[board.mode] + ' 설명 · ' + tv
                : phase === 'OVER' ? name(turnTeam) + ' 턴 끝 · 다음 ' + topicLabel() : '턴';

        ['A', 'B'].forEach((team) => {
            const button = $('spStart' + team);
            const done = board.results[team].done;
            button.textContent = done ? name(team) + ' 끝남' : '▶ ' + name(team) + ' 시작 (' + board.limits[team] + '초)';
            // 보드에서 고른 주제는 고른 팀만 시작한다(서버도 거부한다)
            setEnabled(button, !running && !done && state.setup.topics.length > 0
                && (!state.topicTeam || state.topicTeam === team));
        });
        root.querySelectorAll('[data-cancel]').forEach((button) => {
            button.textContent = '↶ ' + name(turnTeam) + ' 턴 취소·다시';
        });
        $('spStartRow').hidden = running;

        const showRun = running || phase === 'OVER';
        $('spRun').hidden = !showRun;
        $('spBig').hidden = !(bigOpen && running);
        if (!showRun) return;

        const remaining = board.remainingSeconds || 0;
        $('spTimer').textContent = formatSeconds(remaining);
        $('spTimer').classList.toggle('warn', remaining <= 10);
        $('spWord').textContent = board.countdown ? '준비 ' + board.countdown : running ? (state.word || '—') : '턴 끝';
        $('spWord').classList.toggle('over', !running);
        $('spOverLine').hidden = running;

        setEnabled($('spCorrect'), running && !board.countdown);
        setEnabled($('spPass'), running && !board.countdown);
        setEnabled($('spUndo'), state.canUndo);
        setEnabled($('spBigCorrect'), running && !board.countdown);
        setEnabled($('spBigPass'), running && !board.countdown);
        setEnabled($('spBigUndo'), state.canUndo);
        $('spBigOpen').hidden = !running;
        setEnabled($('spFinish'), running);

        const result = board.results[turnTeam];
        renderBig(board, running, remaining, result);
        $('spCountCorrect').textContent = result.correct;
        $('spCountPass').textContent = result.pass;
        $('spCountTotal').textContent = result.correct + result.pass;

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
        $('spBigInfo').textContent = name(board.turnTeam) + ' · ' + (board.wordTopic ? board.wordTopic + ' · ' : '') + MODE_LABEL[board.mode];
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
        setEnabled($('spResultUndo'), state.canUndo);
        ['A', 'B'].forEach((team) => {
            $('spResName' + team).textContent = name(team) + ' · ' + board.limits[team] + '초';
            $('spResCorrect' + team).textContent = board.results[team].correct;
            $('spResPass' + team).textContent = '패스 ' + board.results[team].pass;
        });
        $('spFirstPick').textContent = board.firstPick
            ? '첫 유형 선택권: ' + name(board.firstPick)
            : '동점 — MC 재량(재대결 가능)';
    }

    /** 바뀐 것이 있을 때만 다시 만든다 — 누르는 사이에 버튼이 바뀌면 눌림이 사라진다. */
    function renderTopics(locked) {
        const entries = topics ? Object.entries(topics) : [];
        const key = JSON.stringify([entries, [...draft.topics].sort(), locked]);
        if (key === topicsKey) return;
        topicsKey = key;
        const box = $('spTopics');
        box.replaceChildren();
        entries.forEach(([topic, count]) => {
            const on = draft.topics.has(topic);
            const chip = document.createElement('button');
            chip.type = 'button';
            chip.className = 'pc-chip' + (on ? ' on' : '');
            chip.textContent = topic + ' ' + count;
            chip.disabled = locked || (count === 0 && !on);
            chip.addEventListener('click', () => {
                if (draft.topics.has(topic)) {
                    draft.topics.delete(topic);
                } else {
                    draft.topics.add(topic);
                }
                draft.topicsChosen = true;
                markDirty();
            });
            box.append(chip);
        });
    }

    function renderSetup() {
        if (!state || !draft) return;
        const locked = state.board.phase === 'RUN';
        $('spSetupLock').textContent = locked ? '(턴 진행 중엔 못 바꿈)' : '';

        renderTopics(locked);

        ['A', 'B'].forEach((team) => {
            $('spLimitName' + team).textContent = name(team);
            const input = $('spLimit' + team);
            if (document.activeElement !== input) input.value = draft.limits[team];
            input.disabled = locked;
        });
        root.querySelectorAll('[data-mode]').forEach((chip) => {
            chip.classList.toggle('on', chip.dataset.mode === draft.mode);
            chip.disabled = locked;
        });
        root.querySelectorAll('[data-board]').forEach((chip) => {
            chip.classList.toggle('on', chip.dataset.board === String(draft.wordOnBoard));
            chip.disabled = locked;
        });
        $('spSave').disabled = locked || busy;
        $('spDirty').textContent = dirty ? '저장 안 됨' : '';
    }

    function topicLabel() {
        const chosen = state.setup.topics.join(', ');
        if (!chosen || (!state.board.pickedTopic && state.topicTeam)) return '주제를 먼저 고르세요 (TV 에서)';
        return state.board.pickedTopic ? '주제: ' + chosen : '주제: ' + chosen + ' (설정에서 고른 그대로)';
    }

    function draftFrom(setup) {
        return {
            topics: new Set(setup.topics || []),
            topicsChosen: false, // 주제 칩을 눌렀다 — 같은 주제여도 다시 고른 것으로 저장한다
            limits: { A: setup.limitSeconds.A, B: setup.limitSeconds.B },
            mode: setup.mode,
            wordOnBoard: setup.wordOnBoard
        };
    }

    /** 설정 비교용. 주제 순서는 재시작 뒤 바뀔 수 있어 정렬한다. */
    function setupKey(setup) {
        return JSON.stringify(Object.assign({}, setup, { topics: draft && draft.topicsChosen ? [...(setup.topics || [])].sort() : null }));
    }

    function markDirty() {
        if (!dirty) draftBase = state.setup;
        dirty = true;
        renderSetup();
    }

    /** @returns 저장됐거나 바꾼 것이 없으면 true */
    async function saveSetup() {
        if (!dirty) {
            showNotice('바꾼 설정이 없습니다');
            return true;
        }
        if (setupKey(state.setup) !== setupKey(draftBase)) {
            dirty = false;
            draft = draftFrom(state.setup);
            renderSetup();
            showNotice('다른 창에서 설정이 바뀌었습니다 — 바뀐 설정을 확인하고 다시 고르세요');
            return false;
        }
        const body = new URLSearchParams();
        // 주제를 안 건드렸으면 지금 주제 그대로 — 그 사이 TV 에서 고른 주제를 지우지 않는다
        (draft.topicsChosen ? [...draft.topics] : state.setup.topics).forEach((topic) => body.append('topic', topic));
        body.set('topicsChosen', String(draft.topicsChosen));
        body.set('limitA', $('spLimitA').value);
        body.set('limitB', $('spLimitB').value);
        body.set('mode', draft.mode);
        body.set('wordOnBoard', String(draft.wordOnBoard));
        if (await act('setup', body)) {
            dirty = false;
            draft = draftFrom(state.setup);
            renderSetup();
            showNotice('설정을 저장했습니다');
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
        if (state) $('spSave').disabled = busy || state.board.phase === 'RUN';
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
        // 서버는 저장된 설정으로 턴을 돌린다 — 저장 안 한 "콘솔에만" 으로 시작하면 제시어가 TV 에 뜬다
        if (button.dataset.act === 'start' && dirty) {
            if (!window.confirm('저장 안 된 설정이 있습니다. 저장하고 시작할까요?\n(취소하면 시작하지 않습니다)')) return;
            if (!(await saveSetup())) return;
        }
        const params = {};
        if (button.dataset.team) params.team = button.dataset.team;
        act(button.dataset.act, params).then((applied) => {
            if (applied && button.dataset.act === 'reset') {
                dirty = false;
                draft = draftFrom(state.setup);
                renderSetup();
                loadTopics();
            }
        });
    });
    root.querySelectorAll('[data-mode]').forEach((chip) => {
        chip.addEventListener('click', () => {
            draft.mode = chip.dataset.mode;
            markDirty();
        });
    });
    root.querySelectorAll('[data-board]').forEach((chip) => {
        chip.addEventListener('click', () => {
            draft.wordOnBoard = chip.dataset.board === 'true';
            markDirty();
        });
    });
    ['A', 'B'].forEach((team) => {
        $('spLimit' + team).addEventListener('input', () => {
            draft.limits[team] = $('spLimit' + team).value;
            markDirty();
        });
    });
    $('spSave').addEventListener('click', saveSetup);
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
