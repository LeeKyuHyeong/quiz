/**
 * 파티 콘솔(MC) — /admin/party/console
 *
 * 서버 계약(docs/party-status.md "서버 계약"):
 * - 1초마다 GET /admin/party/console/state. 버전이 같으면 다시 그리지 않는다(본게임은 타이머를 안 그린다).
 * - 조작은 POST /admin/party/<동작> + version. 응답이 올 때까지 버튼을 잠근다.
 *   공통 fetch 래퍼가 {success:false} 오류를 200 으로 바꾸므로 상태 코드가 아니라 본문으로 판단한다.
 *   실패하면(낡은 화면 stale 포함) 상태를 다시 받는다.
 * - 남은 문제 수(/remaining)는 DB 를 읽으므로 폴링하지 않는다 — 화면을 열 때, 조작 응답,
 *   다른 창이 상태를 바꾼 것을 폴링이 알아챘을 때, 이 창으로 돌아왔을 때(문제 관리 탭에서 숨기기)만 받는다.
 * - 응답이 JSON 이 아니면(로그인 화면으로 넘어감) "로그아웃됨".
 * 사용자 입력·문제 내용은 전부 textContent 로만 넣는다.
 */
(function () {
    'use strict';

    const POLL_MS = 1000;
    const CLIP_CHECK_MS = 50;
    const BASE = '/admin/party/';
    const ALL = '전체';
    const PLAYER_MODE_KEY = 'party-player-mode';

    const CATEGORIES = [
        ['SONG', '노래'], ['SCREEN', '드라마·영화'], ['ANIME', '애니'], ['GAME', '게임'],
        ['PERSON', '인물'], ['QUIZ', '초성·이모지'], ['SOUND', '시그널·CM']
    ];
    const CATEGORY_LABEL = Object.fromEntries(CATEGORIES);

    // docs/party-content/README.md "MC 판정 규칙"
    const RULES = {
        SONG: '제목만 맞히면 정답. 가수 불필요. 인정 답안(음역 등) 인정',
        SCREEN: '작품명. 시즌·부제 없어도 인정. 줄임말은 인정 답안',
        ANIME: '한국판·일본판 제목 모두 인정. 극장판·TV판 구분 안 함',
        GAME: '중분류가 게임명이면 캐릭터·유닛·맵 이름, "게임 맞히기"면 게임 이름. 줄임말 인정',
        PERSON: '예명·본명·별명 모두 인정',
        QUIZ: '초성은 정확한 단어. 속담은 뜻이 같으면 어미 차이 인정',
        SOUND: '프로그램명·브랜드명. 줄임말 인정. CM송은 제품명·회사명 모두 인정'
    };
    const COMMON_RULE = '모르는 줄임말이면 "정식 이름?" 한 번 묻고, 카드의 정답을 대면 정답';

    const PHASE_LABEL = {
        WAIT: '대기', READY: '뽑음 · 아직 안 띄움', SHOW: '문제 표시 중',
        REVEAL: '정답 공개', SCORES: '점수판', END: '종료', GIFT: '선물 순서'
    };
    const BOARD_LABEL = {
        WAIT: '대기 화면', SHOW: '문제 표시', REVEAL: '정답 공개', SCORES: '점수판', END: '종료 화면', GIFT: '선물 순서'
    };
    const DIFFICULTY = { 1: '난이도 하', 2: '난이도 중', 3: '난이도 상' };
    const PICKABLE = ['WAIT', 'READY', 'SCORES'];
    // 단계가 바뀐 직후 [data-guard] 버튼을 잠그는 시간 — 정답을 두 번 누르면 같은 자리에 나온 [다음 라운드] 가 눌린다
    const GUARD_MS = 800;
    const REQUEST_TIMEOUT_MS = 5000;
    const NOTICE_MS = 4000;
    const YOUTUBE_RETRY_MS = 10000;
    const VOLUME_KEY = 'party-volume';
    // 보드에서 고를 때 보이는 묶음 이름(PartyBoardSub). 나머지 중분류는 콘솔에만 있는 세부 유형
    const GAME_GROUPS = ['게임 맞히기', '캐릭터 맞히기'];

    let state = null;
    let remaining = null;
    let remainingFailed = false;
    let pickKey = null;       // 유형 칸을 마지막으로 그린 내용 — 같으면 다시 만들지 않는다(누르는 중에 버튼이 바뀌지 않게)
    let noticeTimer = null;
    let selected = { category: null, sub: ALL };
    let busy = false;
    let guardUntil = 0;
    let hintUntil = 0;        // [다음 힌트] 를 두 번 눌러 두 개가 열리지 않게 — 연 힌트는 되돌릴 수 없다
    let loggedOut = false;
    let lastPlayerSeq = null;
    let playerMode = loadPlayerMode();
    let namesDirty = false;  // 팀 이름 칸을 고치는 중이면 폴링이 덮어쓰지 않는다
    let membersDirty = false;  // 참가자 칸도 같다

    // YouTube 플레이어 — 처음 필요할 때 만든다
    let ytStarted = false;
    let ytReady = false;
    let cuedKey = null;
    let ytTriedAt = 0;

    const $ = (id) => document.getElementById(id);
    const root = $('partyConsole');

    // ---------- 통신 ----------

    async function request(method, path, params) {
        const init = { method, headers: { Accept: 'application/json' }, signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS) };
        if (params) {
            init.headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
            init.body = new URLSearchParams(params);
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
        if (!loggedOut) hideBanner();
        return response.json();
    }

    async function refreshState() {
        const data = await request('GET', BASE + 'console/state');
        if (!data || data.success === false) return;
        const changedElsewhere = state && data.board.version > state.board.version;
        applyState(data);
        if (changedElsewhere || remainingFailed) loadRemaining();
    }

    async function loadRemaining() {
        const data = await request('GET', BASE + 'remaining');
        remainingFailed = !data || data.success === false; // 다음 폴링이 다시 받는다
        if (remainingFailed) return;
        remaining = data;
        renderPick();
    }

    /** @returns 적용됐으면 true */
    async function act(action, params) {
        if (busy || !state || loggedOut) return false;
        setBusy(true);
        try {
            const data = await request('POST', BASE + action,
                Object.assign({ version: state.board.version }, params || {}));
            if (!data) return false;
            if (data.success) {
                hideNotice();
                if (data.remaining) remaining = data.remaining;
                else remainingFailed = true;
                // 단계가 바뀌면 같은 자리에 다른 버튼이 온다 — 재생·힌트처럼 그대로인 조작 뒤에는 안 잠근다
                // 이름은 한 번 더 누르면 취소라 두 번 누름도 막는다
                if (data.state.phase !== state.phase || action.startsWith('escape')) guardUntil = Date.now() + GUARD_MS;
                if (action === 'hint') hintUntil = Date.now() + GUARD_MS;
                setTimeout(() => setBusy(busy), GUARD_MS + 20);
                applyState(data.state);
                renderPick();
                return true;
            } else {
                showNotice(data.stale
                    ? '다른 창에서 먼저 바뀌었습니다 — 최신 상태로 다시 그렸습니다. 필요하면 다시 누르세요.'
                    : (data.message || '처리하지 못했습니다'));
                await refreshState();
                return false;
            }
        } finally {
            setBusy(false);
        }
    }

    // ---------- 상태 반영 ----------

    function applyState(next) {
        const previous = state;
        $('pcSaveWarn').hidden = !next.saveFailed;
        // 늦게 도착한 옛 응답이 화면과 소리를 되돌리지 않게 버린다(버전은 줄지 않는다)
        // 첫 팀은 스피드퀴즈 결과에서 와서 본게임 버전이 그대로여도 바뀐다
        if (previous && (next.board.version < previous.board.version
            || (next.board.version === previous.board.version && next.board.chooser === previous.board.chooser))) return;
        state = next;
        // 보드에서 고른 유형을 따라간다 — [다시 뽑기] 가 같은 유형에서 뽑도록
        if (next.phase === 'READY' && next.card) {
            selected = { category: next.card.category, sub: next.card.pickedSub || ALL };
        }
        render();
        followPlayer();
    }

    function render() {
        const phase = state.phase;
        const board = state.board;

        $('pcPracticeChip').hidden = !board.practice;
        $('pcRound').textContent = (isSeries(board) ? board.match.setNumber + '판 · ' : '') + '라운드 ' + board.round;
        $('pcPhase').textContent = PHASE_LABEL[phase] || phase;
        ['A', 'B'].forEach((team) => {
            $('pcTeamName' + team).textContent = teamName(team);
            $('pcScore' + team).textContent = board.scores[team];
            $('pcScoreNote' + team).textContent = '점' + (board.left[team] === null ? '' : ' · 남은 ' + board.left[team] + '명');
            $('pcWins' + team).hidden = !isSeries(board);
            $('pcWins' + team).textContent = board.match.wins[team] + '승';
            $('pcCorrect' + team).textContent = teamName(team) + ' 정답';
            $('pcWrong' + team).textContent = teamName(team) + ' 오답';
            if (!namesDirty) $('pcName' + team).value = teamName(team);
            if (!membersDirty) $('pcMembers' + team).value = membersText(team);
            $('pcMembers' + team).placeholder = teamName(team) + ' 참가자';
        });

        ['A', 'B'].forEach((team) => {
            $('pcChooser' + team).textContent = teamName(team);
            $('pcChooser' + team).classList.toggle('on', board.chooser === team);
        });

        $('pcPick').hidden = !PICKABLE.includes(phase);
        renderPick();
        renderCard(phase);
        renderPresent(phase);
        renderDock(phase);
        renderEnd(phase);
        renderSide(phase);
        renderMatch(phase);
        renderRoster(phase);
        setBusy(busy);
    }

    function renderPick() {
        if (!state) return;
        renderPickButton();
        const key = JSON.stringify([remaining, selected]);
        if (key === pickKey) return;
        pickKey = key;
        const categoryBox = $('pcCategories');
        categoryBox.replaceChildren();
        CATEGORIES.forEach(([key, label]) => {
            const count = countOf(key, ALL);
            const button = el('button', 'pc-cat' + (selected.category === key ? ' on' : ''));
            button.type = 'button';
            button.disabled = count === 0;
            button.append(el('b', '', key), el('small', '', label + ' · ' + formatCount(count)));
            button.addEventListener('click', () => {
                selected = { category: key, sub: ALL };
                renderPick();
            });
            categoryBox.append(button);
        });

        const subBox = $('pcSubCategories');
        subBox.replaceChildren();
        if (selected.category && remaining && remaining[selected.category]) {
            const entries = Object.entries(remaining[selected.category]);
            const details = entries.filter(([sub]) => !isGroup(selected.category, sub));
            const groups = entries.filter(([sub]) => isGroup(selected.category, sub));
            [...groups, ...(groups.length > 1 && details.length > 0 ? [null] : []), ...details].forEach((entry) => {
                if (!entry) {
                    subBox.append(el('span', 'pc-sub-break', '세부 유형 (위 묶음에 포함 · TV 에는 안 보임)'));
                    return;
                }
                const [sub, count] = entry;
                const chip = el('button', 'pc-chip' + (selected.sub === sub ? ' on' : ''), sub + ' ' + formatCount(count));
                chip.type = 'button';
                chip.disabled = count === 0;
                chip.addEventListener('click', () => {
                    selected.sub = sub;
                    renderPick();
                });
                subBox.append(chip);
            });
        }
    }

    /** 보드에서도 고를 수 있는 이름인가. 묶음이 없는 대분류는 전부 그렇다. */
    function isGroup(category, sub) {
        if (sub === ALL) return true;
        if (category === 'GAME') return GAME_GROUPS.includes(sub);
        if (category === 'ANIME') return !sub.includes(' · ');
        return true;
    }

    function renderPickButton() {
        const pickButton = $('pcPickBtn');
        const available = selected.category ? countOf(selected.category, selected.sub) : 0;
        pickButton.textContent = state.phase === 'READY' ? '다시 뽑기' : '랜덤 뽑기';
        setEnabled(pickButton, PICKABLE.includes(state.phase) && available > 0);
        $('pcPickHint').textContent = !remaining ? '남은 문제 수를 불러오는 중'
            : !selected.category ? '대분류를 고르세요'
                : CATEGORY_LABEL[selected.category] + ' · ' + selected.sub + ' · 남은 ' + formatCount(available)
                + (available === 0 ? ' — 다른 중분류를 고르세요' : '');
    }

    function renderCard(phase) {
        const card = state.card;
        const visible = !!card && ['READY', 'SHOW', 'REVEAL'].includes(phase);
        $('pcCard').hidden = !visible;
        if (!visible) return;

        const chips = $('pcCardChips');
        chips.replaceChildren(
            el('span', 'pc-chip on', card.category),
            el('span', 'pc-chip', card.subCategory || ALL),
            el('span', 'pc-chip', card.presentation + ' · ' + patternOf(card)));
        if (DIFFICULTY[card.difficulty]) chips.append(el('span', 'pc-chip', DIFFICULTY[card.difficulty]));

        $('pcAnswer').textContent = card.answer;
        $('pcAliases').textContent = card.aliases || '—';
        $('pcDetail').textContent = card.detail || '—';
        $('pcSource').textContent = card.source || '—';
        const item = state.item;
        const isAudio = item && item.presentation === 'AUDIO';
        $('pcClipLabel').hidden = !isAudio;
        $('pcClip').hidden = !isAudio;
        if (isAudio) {
            $('pcClip').textContent = formatSeconds(item.startTime || 0) + ' 부터'
                + (item.duration ? ' ' + item.duration + '초' + (clipEnd(item) ? ' (자동 정지)' : '') : '');
        }
        $('pcRule').textContent = '판정 규칙 · ' + card.category + ': ' + (RULES[card.category] || '')
            + ' / 공통: ' + COMMON_RULE;
        $('pcReadyActions').hidden = phase !== 'READY';
    }

    function renderPresent(phase) {
        const item = state.item;
        const visible = !!item && ['READY', 'SHOW', 'REVEAL'].includes(phase);
        $('pcPresent').hidden = !visible;
        if (!visible) {
            stopPlayer();
            return;
        }
        $('pcPresentTitle').textContent = phase === 'READY' ? '미리보기 — 참가자에겐 아직 안 보임' : '제시';

        const isAudio = item.presentation === 'AUDIO';
        $('pcAudio').hidden = !isAudio;
        $('pcImage').hidden = item.presentation !== 'IMAGE';
        $('pcText').hidden = item.presentation !== 'TEXT';

        if (isAudio) {
            $('pcPreviewControls').hidden = phase !== 'READY';
            if (!item.videoId) {
                showPlayerWarn('영상 정보가 없습니다 — 띄우기 전이면 다시 뽑으세요');
            } else {
                cueCurrent();
            }
        } else {
            stopPlayer();
        }

        if (item.presentation === 'IMAGE') {
            const img = $('pcImg');
            if (img.getAttribute('src') !== item.imageUrl) {
                $('pcImageWarn').hidden = true;
                img.src = item.imageUrl;
            }
        }
        if (item.presentation === 'TEXT') {
            $('pcText').textContent = item.questionText || '';
        }
        renderHints();
    }

    function renderHints() {
        const card = state.card;
        const box = $('pcHints');
        const hints = card && card.hints ? card.hints : [];
        box.hidden = hints.length === 0;
        box.replaceChildren();
        if (hints.length === 0) return;
        hints.forEach((hint, index) => {
            const opened = index < card.hintsOpened;
            const row = el('div', 'pc-hint' + (opened ? ' open' : ''));
            row.append(el('span', 'pc-hint-k', '힌트 ' + (index + 1)), el('span', 'pc-hint-v', hint),
                el('span', 'pc-hint-s', opened ? '보드에 보임' : '안 열림'));
            box.append(row);
        });
    }

    /** 아래에 붙는 조작 줄: 정답 · 재생 · 판정(문제 표시 중) 또는 이름·다음(정답 공개), 이 판 끝내기(전원 탈출) · 되돌리기. */
    function renderDock(phase) {
        const onBoard = phase === 'SHOW' || phase === 'REVEAL';
        const canEnd = phase !== 'SHOW' && !!state.board.setWinner;
        $('pcDock').hidden = !onBoard && !canEnd && !state.undo;
        $('pcDockHead').hidden = !onBoard;
        $('pcDockAnswer').textContent = onBoard && state.card ? state.card.answer : '';
        $('pcPlayControls').hidden = !onBoard || !state.item || state.item.presentation !== 'AUDIO';
        const hintCount = onBoard && state.card ? state.card.hints.length : 0;
        $('pcHintBtn').hidden = phase !== 'SHOW' || hintCount === 0;
        if (hintCount > 0) {
            $('pcHintBtn').textContent = '다음 힌트 (' + state.card.hintsOpened + '/' + hintCount + ')';
            setEnabled($('pcHintBtn'), state.card.hintsOpened < hintCount);
        }
        $('pcJudge').hidden = phase !== 'SHOW';
        $('pcReveal').hidden = phase !== 'REVEAL' && !canEnd;
        $('pcNextBtn').hidden = phase !== 'REVEAL';
        $('pcDockEnd').hidden = !canEnd;
        renderWho(phase);
        $('pcCancel').hidden = phase !== 'SHOW';
        $('pcUndo').hidden = !state.undo;
        $('pcUndo').textContent = '↶ 되돌리기: ' + state.undo;
        const status = $('pcDockStatus');
        status.className = 'pc-status';
        status.hidden = phase !== 'SHOW' && phase !== 'REVEAL' && !canEnd;
        if (phase === 'SHOW') renderJudge(status);
        else renderReveal(status);
    }

    function renderJudge(status) {
        const board = state.board;
        if (board.freeChallenge) {
            status.classList.add('free');
            status.textContent = '양 팀 모두 오답 → 자유 도전 (보드에 표시됨) · 먼저 맞히는 팀이 득점, 끝까지 안 나오면 [못 맞힘]';
        } else if (board.bothWrong) {
            status.textContent = '양 팀 모두 오답 → [못 맞힘] 으로 정답 공개 (정지형은 자유 도전 없음)';
        } else if (board.wrongTeam) {
            status.textContent = teamName(board.wrongTeam) + ' 오답 → ' + teamName(otherTeam(board.wrongTeam))
                + ' 기회 (보드에 표시됨 · 점수 그대로)';
        } else {
            status.textContent = state.item && state.item.presentation === 'AUDIO'
                ? '재생 중 "정답!" 외치면 [일시정지] → 답을 듣고 판정'
                : '먼저 손 든 사람의 답을 듣고 판정';
        }
    }

    function renderReveal(status) {
        const board = state.board;
        const reveal = board.reveal;
        const parts = [];
        if (reveal) {
            parts.push(!reveal.scoringTeam ? '못 맞힘' : teamName(reveal.scoringTeam) + ' 정답'
                + (reveal.escapee ? ' · ' + reveal.escapee + ' 탈출(' + reveal.escapeOrder + '번째)' : ''));
        }
        if (board.setWinner) {
            const other = otherTeam(board.setWinner);
            parts.push(teamName(board.setWinner) + ' 전원 탈출, 승리 확정 — '
                + (board.left[other] ? teamName(other) + ' ' + board.left[other] + '명이 다 나올 때까지 더 내거나 [이 판 끝내기]' : '[이 판 끝내기]'));
        }
        // 앱을 다시 켜면 되돌리기 기록이 없다
        if (reveal) {
            parts.push('판정을 잘못 눌렀으면 ' + (state.undo ? '[되돌리기] 후 다시 판정' : '점수 ± 와 이름·고르는 팀으로 고치기'));
        }
        status.textContent = parts.join(' · ');
    }

    /** 맞힌 사람 고르기: 아직 안 나간 사람 + 이번에 나간 사람(다시 누르면 취소). */
    function renderWho(phase) {
        const reveal = phase === 'REVEAL' ? state.board.reveal : null;
        const team = reveal && reveal.scoringTeam;
        const members = team ? state.board.rosters[team].filter((member) => member.order === null
            || member.name === reveal.escapee) : [];
        $('pcWho').hidden = members.length === 0;
        if (members.length === 0) return;
        $('pcWhoTitle').textContent = reveal.escapee ? '잘못 눌렀으면 이름을 다시 누르세요' : '누가 맞혔나요? 이름을 누르면 탈출';
        $('pcWhoNames').replaceChildren(...members.map((member) => memberButton(team, member, 'big')));
    }

    function renderEnd(phase) {
        const ended = phase === 'END' || phase === 'GIFT';
        $('pcEnd').hidden = !ended;
        if (!ended) return;
        const board = state.board;
        const match = board.match;
        const more = !board.practice && !match.over;
        const hasRoster = board.rosters.A.length + board.rosters.B.length > 0;
        $('pcEndTitle').textContent = phase === 'GIFT' ? '선물 순서 — 보드에 보임'
            : board.practice ? '연습경기 종료' : match.over ? '모든 판 종료' : match.setNumber + '번째 판 종료';
        $('pcEndStatus').textContent = (match.winner ? teamName(match.winner) + ' 승리' : '무승부')
            + ' · 점수 ' + teamName('A') + ' ' + board.scores.A + ' : ' + board.scores.B + ' ' + teamName('B')
            + (match.bestOf > 1 && !board.practice ? ' · 승수 ' + match.wins.A + ' : ' + match.wins.B : '')
            + (board.practice ? ' — 오른쪽 [본게임 시작]'
                : more ? '' : hasRoster ? '' : ' — 참가자를 저장하면 선물 순서를 볼 수 있음');
        $('pcNextSet').hidden = !more;
        $('pcGifts').hidden = phase !== 'END' || !match.over || !hasRoster;
        $('pcGiftsHide').hidden = phase !== 'GIFT';
        $('pcEndUndo').hidden = phase !== 'END';
    }

    function renderMatch(phase) {
        const board = state.board;
        const match = board.match;
        const ended = phase === 'END' || phase === 'GIFT';
        $('pcMatchStatus').textContent = (board.practice ? '연습경기 — 승수에 안 들어감'
            : match.bestOf === 1 ? '1판'
                : '3판 2선 · ' + match.setNumber + '번째 판 · ' + teamName('A') + ' ' + match.wins.A + '승 : '
                    + match.wins.B + '승 ' + teamName('B'))
            + (board.setWinner ? ' · ' + teamName(board.setWinner) + ' 전원 탈출 → [이 판 끝내기]' : '');
        $('pcMatchStatus').classList.toggle('free', !!board.setWinner);
        $('pcBestOf1').classList.toggle('primary', match.bestOf === 1);
        $('pcBestOf3').classList.toggle('primary', match.bestOf === 3);
        setEnabled($('pcBestOf1'), phase !== 'GIFT');
        setEnabled($('pcBestOf3'), phase !== 'GIFT');
        const confirm = '이 판을 끝낼까요? 결과: '
            + (state.leader ? teamName(state.leader) + ' 승리' : '무승부')
            + (board.setWinner ? ' (먼저 전원 탈출)' : ' (점수 기준 — 아직 전원 탈출한 팀이 없음)');
        $('pcEndSet').dataset.confirm = confirm;
        $('pcDockEnd').dataset.confirm = confirm;
        setEnabled($('pcEndSet'), !ended && phase !== 'SHOW');
    }

    function renderRoster(phase) {
        const board = state.board;
        const teams = ['A', 'B'].filter((team) => board.rosters[team].length > 0);
        $('pcRosterCard').hidden = teams.length === 0;
        const mismatches = [];
        ['A', 'B'].forEach((team) => {
            const members = board.rosters[team];
            const escaped = members.filter((member) => member.order !== null).length;
            $('pcRosterTitle' + team).textContent = teamName(team) + ' ' + escaped + '/' + members.length;
            $('pcRoster' + team).replaceChildren(...members.map((member) => memberButton(team, member, 'sm')));
            if (members.length > 0 && escaped !== board.scores[team]) {
                mismatches.push(teamName(team) + ' ' + board.scores[team] + '점, 탈출 ' + escaped + '명');
            }
        });
        // 정답을 누른 직후에는 이름을 고르기 전이라 다른 게 당연하다 — 정답 공개 카드가 이미 묻고 있다
        $('pcRosterWarn').hidden = mismatches.length === 0 || phase === 'REVEAL';
        $('pcRosterWarn').textContent = '점수와 탈출 수가 다릅니다: ' + mismatches.join(' · ');
    }

    /** 이름 버튼. 안 나갔으면 탈출, 나갔으면 취소. */
    function memberButton(team, member, size) {
        const escaped = member.order !== null;
        const button = el('button', 'pc-btn ' + size + ' ' + (escaped ? 'team-' : 'ghost-') + team.toLowerCase(),
            (escaped ? member.order + ' · ' : '') + member.name);
        button.type = 'button';
        button.dataset.act = escaped ? 'escape-cancel' : 'escape';
        button.dataset.team = team;
        button.dataset.name = member.name;
        setEnabled(button, state.phase !== 'END' && state.phase !== 'GIFT');
        return button;
    }

    function renderSide(phase) {
        const boardPhase = state.board.phase;
        $('pcBoardStatus').textContent = (BOARD_LABEL[boardPhase] || boardPhase)
            + (phase === 'READY' ? ' (고른 유형만 보임 · 문제는 아직 안 보임)' : '');
        setEnabled($('pcScoresBtn'), !['SHOW', 'END', 'SCORES', 'GIFT'].includes(phase));
        setEnabled($('pcWaitBtn'), phase === 'SCORES' || phase === 'END');
        // 본게임 도중에 눌러 승수·탈출을 날리지 않게 — 첫 판의 첫 문제 전이나 모든 판이 끝난 뒤에만
        const match = state.board.match;
        setEnabled($('pcPracticeStart'), phase !== 'SHOW'
            && (match.over || (match.setNumber === 1 && state.board.round === 0 && phase !== 'END')));

        const practice = state.board.practice;
        $('pcPracticeStatus').textContent = practice
            ? '연습경기 중 — 보드에 표시됨. 규칙·조작은 본게임과 같음'
            : '본게임 중 — 연습 때 낸 문제는 본게임에 안 나옴';
        $('pcPracticeStart').hidden = practice;
        $('pcPracticeEnd').hidden = !practice;

        const list = $('pcHistory');
        list.replaceChildren();
        const history = state.history || [];
        if (history.length === 0) {
            list.append(el('li', 'pc-muted', '아직 없음'));
        }
        let set = null;
        history.slice().reverse().forEach((entry) => {
            if (entry.set && entry.set !== set) {
                set = entry.set;
                list.append(el('li', 'pc-hist-set', set + '판'));
            }
            const li = el('li');
            li.append(el('span', '', entry.round + ' · ' + (CATEGORY_LABEL[entry.category] || entry.category)
                + ' · ' + (entry.subCategory || ALL) + ' · ' + entry.answer));
            li.append(entry.scoringTeam
                ? el('span', 'pc-chip team-' + entry.scoringTeam.toLowerCase(), teamName(entry.scoringTeam))
                : el('span', 'pc-chip', '못 맞힘'));
            list.append(li);
        });
    }

    // ---------- 재생 ----------

    function ensurePlayer() {
        if (ytStarted) return;
        ytStarted = true;
        ytTriedAt = Date.now();
        YouTubePlayerManager.init('pcYoutube', {
            width: '480',
            height: '270',
            onError: (event, error) => {
                showPlayerWarn('재생 불가: ' + error.message + ' — 띄우기 전이면 다시 뽑고, 띄운 뒤면 [거두기]');
            }
        }).then(() => {
            ytReady = true;
            cuedKey = null;
            hidePlayerWarn();
            YouTubePlayerManager.setVolume(Number($('pcVolume').value));
            if (state) cueCurrent();
        });
    }

    /** 유튜브를 못 불러왔으면(인터넷 끊김) 알리고 다시 부른다 — 새로고침하지 않아도 되게. */
    function retryPlayer() {
        if (!ytStarted || ytReady || Date.now() - ytTriedAt < YOUTUBE_RETRY_MS) return;
        if (window.YT && window.YT.Player) { // 라이브러리는 왔고 플레이어가 안 떴다
            showPlayerWarn('유튜브 플레이어가 아직 안 떴습니다 — 인터넷을 확인하고, 계속 안 되면 이 창을 새로고침(F5)하세요.');
            return;
        }
        showPlayerWarn('유튜브에 연결하지 못했습니다 — 인터넷을 확인하세요. 자동으로 다시 시도합니다. 인터넷이 되는데도 계속 이러면 이 창을 새로고침(F5)하세요.');
        const tag = document.querySelector('script[src*="youtube.com/iframe_api"]');
        if (tag) tag.remove();
        ytStarted = false;
        ensurePlayer();
    }

    /** 문제가 바뀌거나 띄운 순간(라운드가 오름) 시작 위치로 다시 건다 — 미리 듣기 흔적을 지운다. 공개·되돌리기는 이어 듣는다. */
    function cueCurrent() {
        ensurePlayer();
        const item = state.item;
        if (!ytReady || !item || item.presentation !== 'AUDIO' || !item.videoId) return;
        const key = item.videoId + ':' + (item.startTime || 0) + ':' + state.board.round + (state.phase === 'READY' ? ':READY' : '');
        if (key === cuedKey) return;
        cuedKey = key;
        hidePlayerWarn();
        YouTubePlayerManager.loadVideo(item.videoId, item.startTime || 0);
    }

    /** 정답이 들리기 직전 위치(초). 길이를 적은 문제만 — 노래의 길이는 곡 전체 길이라 쓰지 않는다. */
    function clipEnd(item) {
        return item.duration && item.category !== 'SONG' ? (item.startTime || 0) + item.duration : null;
    }

    /** 적어 둔 길이에서 멈추고 처음 위치로 다시 건다 — 다시 재생해도 같은 구간만 나온다. 정답 공개 뒤에는 끝까지 나온다. */
    function stopAtClipEnd() {
        if (!ytReady || !cuedKey || !state || !state.item || state.phase === 'REVEAL') return;
        const end = clipEnd(state.item);
        if (end === null || !YouTubePlayerManager.isPlaying() || YouTubePlayerManager.getCurrentTime() < end) return;
        YouTubePlayerManager.pause();
        cuedKey = null;
        cueCurrent();
    }

    function stopPlayer() {
        if (ytReady) YouTubePlayerManager.stop();
        cuedKey = null;
        hidePlayerWarn();
    }

    /** 서버의 재생 명령(seq 가 바뀔 때 한 번)을 이 창이 실행한다. 처음 받은 명령은 실행하지 않는다(새로고침). */
    function followPlayer() {
        const player = state.board.player;
        if (lastPlayerSeq === null) {
            lastPlayerSeq = player.seq;
            return;
        }
        if (player.seq === lastPlayerSeq) return;
        lastPlayerSeq = player.seq;
        if (playerMode !== 'here' || !soundHere || !player.cmd || !state.item || state.item.presentation !== 'AUDIO') return;
        if (!ytReady) {
            showPlayerWarn('플레이어가 아직 준비되지 않았습니다 — 잠시 뒤 다시 누르세요');
            return;
        }
        const start = state.item.startTime || 0;
        if (player.cmd === 'PLAY') {
            YouTubePlayerManager.play();
        } else if (player.cmd === 'PAUSE') {
            YouTubePlayerManager.pause();
        } else if (player.cmd === 'RESTART') {
            YouTubePlayerManager.seekTo(start);
            YouTubePlayerManager.play();
        }
    }

    // 콘솔을 두 개 열면 소리가 겹친다 — 마지막으로 재생을 누른 콘솔만 소리를 낸다
    let soundHere = true;
    const soundChannel = 'BroadcastChannel' in window ? new BroadcastChannel('party-console-sound') : null;
    if (soundChannel) {
        soundChannel.onmessage = (event) => {
            if (event.data === 'hello' && soundHere) {
                soundChannel.postMessage('taken');
            } else if (event.data === 'claim' || event.data === 'taken') {
                soundHere = false;
                if (event.data === 'claim' && ytReady) YouTubePlayerManager.pause();
                showSoundElsewhere();
            }
        };
        soundChannel.postMessage('hello');
    }

    /** 이 창이 소리를 내면 실제 플레이어를 본다 — 새로고침했거나 클립이 끝났으면 명령은 PLAY 여도 멈춰 있다. */
    function isPlaying() {
        if (playerMode === 'here' && soundHere && ytReady) {
            return [YT.PlayerState.PLAYING, YT.PlayerState.BUFFERING].includes(YouTubePlayerManager.getPlayerState());
        }
        return ['PLAY', 'RESTART'].includes(state.board.player.cmd);
    }

    function claimSound() {
        if (soundHere) return;
        soundHere = true;
        showSoundElsewhere();
        if (soundChannel) soundChannel.postMessage('claim');
    }

    function showSoundElsewhere() {
        $('pcSoundElsewhere').hidden = soundHere;
    }

    function previewPlay() {
        if (!ytReady || !state || !state.item) return;
        YouTubePlayerManager.seekTo(state.item.startTime || 0);
        YouTubePlayerManager.play();
    }

    function previewStop() {
        if (!ytReady || !state || !state.item) return;
        // 처음 위치로 옮기기(seekTo)는 멈춘 영상을 다시 틀 수 있다 — 영상을 새로 걸어 둔다
        YouTubePlayerManager.pause();
        cuedKey = null;
        cueCurrent();
    }

    function showPlayerWarn(message) {
        $('pcPlayerWarn').textContent = message;
        $('pcPlayerWarn').hidden = false;
    }

    function hidePlayerWarn() {
        $('pcPlayerWarn').hidden = true;
    }

    function loadPlayerMode() {
        try {
            return localStorage.getItem(PLAYER_MODE_KEY) === 'window' ? 'window' : 'here';
        } catch (e) {
            return 'here';
        }
    }

    // ---------- 화면 도우미 ----------

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text !== undefined) node.textContent = text;
        return node;
    }

    function setEnabled(button, enabled) {
        button.dataset.off = enabled ? '' : '1';
        button.disabled = busy || !enabled;
    }

    function setBusy(value) {
        busy = value;
        root.classList.toggle('is-busy', value);
        root.querySelectorAll('[data-act]').forEach((button) => {
            button.disabled = busy || loggedOut || button.dataset.off === '1'
                || (Date.now() < guardUntil && !!button.closest('[data-guard]'))
                || (Date.now() < hintUntil && button.id === 'pcHintBtn');
        });
        $('pcNamesSave').disabled = busy || loggedOut;
        $('pcMembersSave').disabled = busy || loggedOut;
    }

    function countOf(category, sub) {
        if (!remaining || !remaining[category]) return 0;
        return remaining[category][sub] || 0;
    }

    function formatCount(count) {
        return Number(count).toLocaleString('ko-KR');
    }

    function formatSeconds(total) {
        const minutes = Math.floor(total / 60);
        const seconds = String(total % 60).padStart(2, '0');
        return minutes + ':' + seconds;
    }

    function patternOf(card) {
        if (card.presentation !== 'AUDIO') return '정지형';
        return card.hints && card.hints.length > 0 ? '재생형+힌트' : '재생형';
    }

    /** 승수를 세는 3판 2선인가. 연습경기는 승수가 없다. */
    function isSeries(board) {
        return board.match.bestOf > 1 && !board.practice;
    }

    function teamName(team) {
        return (state && state.board.teamNames[team]) || team;
    }

    function membersText(team) {
        return state.board.rosters[team].map((member) => member.name).join('\n');
    }

    function otherTeam(team) {
        return team === 'A' ? 'B' : 'A';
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

    function hideBanner() {
        $('pcBanner').hidden = true;
    }

    function showLoggedOut() {
        if (loggedOut) return;
        loggedOut = true;
        const banner = $('pcBanner');
        banner.replaceChildren(el('span', '', '로그아웃됨 (세션 만료 또는 앱 재시작) — '));
        const link = el('a', '', '다시 로그인');
        link.href = '/auth/login?redirect=/admin/party/console';
        banner.append(link);
        banner.hidden = false;
        setBusy(false);
    }

    // ---------- 시작 ----------

    root.addEventListener('click', (event) => {
        const button = event.target.closest('[data-act]');
        if (!button || button.disabled) return;
        if (button.dataset.confirm && !window.confirm(button.dataset.confirm)) return;
        const action = button.dataset.act;
        if (action === 'pick') {
            act('pick', { category: selected.category, subCategory: selected.sub });
            return;
        }
        if (action === 'play' || action === 'restart') claimSound();
        const params = {};
        if (button.dataset.team) params.team = button.dataset.team;
        if (button.dataset.delta) params.delta = button.dataset.delta;
        if (button.dataset.keepUsed) params.keepUsed = button.dataset.keepUsed;
        if (button.dataset.practice) params.practice = button.dataset.practice;
        if (button.dataset.name) params.name = button.dataset.name;
        if (button.dataset.bestOf) params.bestOf = button.dataset.bestOf;
        act(action, params);
    });

    ['pcNameA', 'pcNameB'].forEach((id) => {
        $(id).addEventListener('input', () => {
            // 원래 이름으로 되돌리면 다시 다른 창의 변경을 따라간다
            namesDirty = !state || ['A', 'B'].some((team) => $('pcName' + team).value !== teamName(team));
        });
    });
    $('pcNamesSave').addEventListener('click', async () => {
        const saved = await act('teams', { nameA: $('pcNameA').value, nameB: $('pcNameB').value });
        if (saved) {
            namesDirty = false;
            render();
            showNotice('팀 이름을 저장했습니다 — 보드에 바로 반영됩니다');
        }
    });

    ['A', 'B'].forEach((team) => {
        $('pcMembers' + team).addEventListener('input', () => {
            membersDirty = !state || ['A', 'B'].some((each) => $('pcMembers' + each).value !== membersText(each));
        });
    });
    $('pcMembersSave').addEventListener('click', async () => {
        const saved = await act('rosters', { namesA: $('pcMembersA').value, namesB: $('pcMembersB').value });
        if (saved) {
            membersDirty = false;
            render();
            showNotice('참가자를 저장했습니다 — 보드에 바로 반영됩니다');
        }
    });

    // 스페이스 = 재생·일시정지. 방금 누른 버튼에 포커스가 남아 있어도 그 버튼이 눌리지 않게 막는다
    document.addEventListener('keydown', (event) => {
        if (event.code !== 'Space' || event.ctrlKey || event.altKey || event.metaKey
            || event.target.closest('input:not([type="range"]), select, textarea') || !state || $('pcDock').hidden || $('pcPlayControls').hidden) return;
        event.preventDefault();
        if (event.repeat) return;
        const playing = isPlaying();
        if (!playing) claimSound();
        act(playing ? 'pause' : 'play');
    });

    // 영상이나 선택 상자를 누른 뒤에도 스페이스가 먹게 포커스를 돌려받는다
    window.addEventListener('blur', () => setTimeout(() => {
        if (document.activeElement && document.activeElement.tagName === 'IFRAME') document.activeElement.blur();
    }));
    root.addEventListener('change', (event) => {
        if (event.target.tagName === 'SELECT') event.target.blur();
    });

    const volume = $('pcVolume');
    try {
        volume.value = localStorage.getItem(VOLUME_KEY) || '100';
    } catch (e) {
        // 저장된 값을 못 읽으면 기본 크기
    }
    volume.addEventListener('input', () => {
        YouTubePlayerManager.setVolume(Number(volume.value));
        try {
            localStorage.setItem(VOLUME_KEY, volume.value);
        } catch (e) {
            // 저장 못 해도 이번 화면에서는 적용된다
        }
    });

    // 왼쪽 메뉴로 나가면 소리가 끊기고, 로그아웃이면 TV 도 멈춘다
    document.querySelectorAll('.sidebar a').forEach((link) => {
        link.addEventListener('click', (event) => {
            const logout = link.classList.contains('logout-btn');
            if (!window.confirm(logout ? '로그아웃할까요? 콘솔과 TV 화면이 함께 멈춥니다.'
                : '콘솔을 떠날까요? 재생 중인 소리가 끊깁니다.')) event.preventDefault();
        });
    });
    // 로그인이 끝나도 로그인 화면으로 옮기지 않는다 — 위쪽 안내(로그아웃됨)로 알린다
    SessionManager.handleSessionInvalidated = showLoggedOut;

    $('pcPreviewPlay').addEventListener('click', previewPlay);
    $('pcPreviewStop').addEventListener('click', previewStop);
    $('pcImg').addEventListener('error', () => {
        $('pcImageWarn').hidden = false;
    });

    const modeSelect = $('pcPlayerMode');
    modeSelect.value = playerMode;
    modeSelect.addEventListener('change', () => {
        playerMode = modeSelect.value;
        try {
            localStorage.setItem(PLAYER_MODE_KEY, playerMode);
        } catch (e) {
            // 저장 못 해도 이번 화면에서는 적용된다
        }
        if (playerMode !== 'here' && ytReady) YouTubePlayerManager.pause();
    });

    // 문제 관리 탭에서 숨기거나 켠 것을 남은 수에 반영 — 폴링은 DB 를 읽지 않으므로 돌아올 때 한 번
    document.addEventListener('visibilitychange', () => {
        if (!document.hidden && state && !loggedOut) loadRemaining();
    });
    window.addEventListener('focus', () => {
        if (state && !loggedOut) loadRemaining();
    });

    refreshState().then(loadRemaining);
    setInterval(() => {
        if (!busy && !loggedOut) refreshState();
        retryPlayer();
    }, POLL_MS);
    setInterval(stopAtClipEnd, CLIP_CHECK_MS);
})();
