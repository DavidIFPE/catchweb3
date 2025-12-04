
/* app.js — Cliente WebSocket nativo (Jakarta) para o jogo Catch 8×8 */

let ws = null;
let connected = false;
let role = null;         // "H" ou "V"
let currentTurn = null;  // "H" ou "V"
let gameStatus = "WAITING";
let lastVersion = 0;

const $ = (sel) => document.querySelector(sel);
const boardEl = $("#board");
const statusTextEl = $("#status-text");
const turnTextEl = $("#turn-text");
const msgEl = $("#message-text");
const scoreHEl = $("#score-h");
const scoreVEl = $("#score-v");
const btnJoinH = $("#btn-join-h");
const btnJoinV = $("#btn-join-v");
const btnReset = $("#btn-reset");

// ----- Inicialização -----
document.addEventListener("DOMContentLoaded", () => {
    attachUIHandlers();
    setupBoardClickHandlers();
    connectWs();
});

// ----- Conexão WebSocket -----
function connectWs() {
    const proto = location.protocol === 'https:' ? 'wss' : 'ws';
    ws = new WebSocket(`${proto}://${location.host}/ws/echo`);

    ws.onopen = () => {
        connected = true;
        showMessage("Conectado. Escolha seu papel: H ou V.");
    };

    ws.onmessage = (ev) => {
        const msg = safeParse(ev.data);
        if (!msg) return;
        onIncoming(msg);
    };

    ws.onerror = () => showMessage("Erro de WebSocket.");
    ws.onclose = () => {
        connected = false;
        showMessage("Conexão encerrada.");
    };
}

function attachUIHandlers() {
    btnJoinH.addEventListener("click", () => {
        if (!connected) return showMessage("Não conectado. Aguarde ou recarregue.");
        role = "H";
        send({ type: "JOIN", desiredRole: "H" });
    });

    btnJoinV.addEventListener("click", () => {
        if (!connected) return showMessage("Não conectado. Aguarde ou recarregue.");
        role = "V";
        send({ type: "JOIN", desiredRole: "V" });
    });

    btnReset.addEventListener("click", () => {
        if (!connected) return showMessage("Não conectado. Aguarde ou recarregue.");
        send({ type: "RESET" });
    });
}

function setupBoardClickHandlers() {
    const cells = boardEl.querySelectorAll(".cell");
    cells.forEach((cell) => {
        cell.addEventListener("click", () => {
            const r = parseInt(cell.getAttribute("data-r"), 10);
            const c = parseInt(cell.getAttribute("data-c"), 10);
            tryPlace(r, c);
        });
    });
}

function tryPlace(r, c) {
    if (!connected) return showMessage("Não conectado.");
    if (!role) return showMessage("Escolha seu papel (Entrar como H/V).");
    if (gameStatus !== "RUNNING") return showMessage("Partida não está em andamento.");
    if (currentTurn !== role) return showMessage(`Não é sua vez. Vez de ${currentTurn}.`);

    send({
        type: "PLACE_BLOCK",
        role,
        cell: { r, c },
        clientMsgId: cryptoRandomId()
    });
}

function send(obj) {
    if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(JSON.stringify(obj));
    } else {
        showMessage("Conexão não está aberta.");
    }
}

function onIncoming(msg) {
    switch (msg.type) {
        case "STATE_UPDATE":
            applyState(msg);
            break;
        case "EVENT":
            if (msg.message) showMessage(msg.message);
            break;
        case "ERROR":
            showMessage(`Erro: ${msg.message}`);
            break;
        default:
            console.warn("Mensagem desconhecida:", msg);
    }
}

function applyState(msg) {
    if (typeof msg.version === "number" && msg.version < lastVersion) return;
    lastVersion = msg.version ?? lastVersion;

    gameStatus = msg.status || gameStatus;
    currentTurn = msg.turn || currentTurn;

    setStatusText(gameStatus);
    setTurnText(currentTurn);

    if (msg.scores) {
        scoreHEl.textContent = msg.scores.H ?? 0;
        scoreVEl.textContent = msg.scores.V ?? 0;
    }

    if (Array.isArray(msg.board)) {
        renderBoard(msg.board);
    }

    if (gameStatus === "FINISHED") {
        if (msg.winner) {
            showMessage(`Fim de jogo. Vencedor: ${msg.winner}. (H: ${scoreHEl.textContent} | V: ${scoreVEl.textContent})`);
        } else {
            showMessage(`Fim de jogo. Empate. (H: ${scoreHEl.textContent} | V: ${scoreVEl.textContent})`);
        }
    }
}

function renderBoard(boardState) {
    if (boardState.length !== 8) return;
    const cells = boardEl.querySelectorAll(".cell");
    cells.forEach((cell) => {
        const r = parseInt(cell.getAttribute("data-r"), 10);
        const c = parseInt(cell.getAttribute("data-c"), 10);
        const val = boardState?.[r]?.[c];
        cell.classList.remove("h", "v", "xh", "xv");
        switch (val) {
            case "H":  cell.classList.add("h");  break;
            case "V":  cell.classList.add("v");  break;
            case "HX": cell.classList.add("xh"); break;
            case "VX": cell.classList.add("xv"); break;
            default:   break; // "E"
        }
    });
}

// ----- UI helpers -----
function setStatusText(status) {
    const map = {
        WAITING: "Aguardando jogadores…",
        RUNNING: "Partida em andamento",
        FINISHED: "Partida finalizada"
    };
    statusTextEl.textContent = map[status] || status || "—";
}

function setTurnText(turn) {
    const map = { H: "Jogador 1 (H)", V: "Jogador 2 (V)" };
    turnTextEl.textContent = map[turn] || "—";
}

function showMessage(text) { msgEl.textContent = text; }

// ----- Utilidades -----
function safeParse(str) {
    try { return JSON.parse(str); } catch { return null; }
}

function cryptoRandomId() {
    const arr = new Uint8Array(8);
    (window.crypto || { getRandomValues: (a) => a.forEach((_,i)=>a[i]=Math.random()*256|0) })
        .getRandomValues(arr);
    return Array.from(arr, b => b.toString(16).padStart(2, "0")).join("");
}
