const API = ""; // same origin: http://localhost:8080

// Must include cookies for session-based auth
async function apiFetch(path, opts = {}) {
  const res = await fetch(API + path, {
    ...opts,
    headers: {
      "Content-Type": "application/json",
      ...(opts.headers || {}),
    },
    credentials: "include",
  });

  const ct = res.headers.get("content-type") || "";
  let body = null;
  if (ct.includes("application/json")) body = await res.json().catch(() => null);
  else body = await res.text().catch(() => "");

  if (!res.ok) {
    const msg = (body && body.message) || (typeof body === "string" ? body : "") || `HTTP ${res.status}`;
    throw new Error(msg);
  }
  return body;
}

// UI state
let mode = "login";
let user = null;        // {username,...}
let session = null;     // session object from /session/start
let initialBalance = 700;

// actionCodes from your GameService switch
const ACTIONS = [
  { code: "TRAIN_TICKET", label: "Train Ticket", hint: "travel (expense)" },
  { code: "CHEAP_FOOD", label: "Cheap Food", hint: "food (expense)" },
  { code: "FANCY_MEAL", label: "Fancy Meal", hint: "food (expense)" },
  { code: "HOSTEL", label: "Hostel", hint: "accommodation (expense)" },
  { code: "AIRBNB", label: "Airbnb", hint: "accommodation (expense)" },
  { code: "GAMBLE_SMALL", label: "Gamble Small", hint: "risk (income/expense)" },
  { code: "GAMBLE_BIG", label: "Gamble Big", hint: "risk (income/expense)" },
];

// Elements
const apiDot = document.querySelector("#apiDot");
const apiText = document.querySelector("#apiText");

const tabLogin = document.querySelector("#tabLogin");
const tabRegister = document.querySelector("#tabRegister");
const authForm = document.querySelector("#authForm");
const authBtn = document.querySelector("#authBtn");
const emailWrap = document.querySelector("#emailWrap");
const authToast = document.querySelector("#authToast");

const btnStart = document.querySelector("#btnStart");
const btnRefreshTxns = document.querySelector("#btnRefreshTxns");
const btnReport = document.querySelector("#btnReport");
const sessionToast = document.querySelector("#sessionToast");

const uiUser = document.querySelector("#uiUser");
const uiSession = document.querySelector("#uiSession");
const uiScenario = document.querySelector("#uiScenario");
const uiBalance = document.querySelector("#uiBalance");
const balanceFill = document.querySelector("#balanceFill");
const uiTurn = document.querySelector("#uiTurn");
const uiRisk = document.querySelector("#uiRisk");
const uiStart = document.querySelector("#uiStart");

const actionsEl = document.querySelector("#actions");
const actionToast = document.querySelector("#actionToast");

const txBody = document.querySelector("#txBody");
const reportBox = document.querySelector("#reportBox");

// Build action buttons
actionsEl.innerHTML = ACTIONS.map(a => `
  <button class="actionBtn" data-code="${a.code}">
    <b>${a.label}</b>
    <small>${a.code} • ${a.hint}</small>
  </button>
`).join("");

actionsEl.addEventListener("click", async (e) => {
  const btn = e.target.closest("button[data-code]");
  if (!btn) return;
  if (!session?.id) return toast(actionToast, "Start a session first.");

  const code = btn.getAttribute("data-code");
  await chooseTurn(code);
});

// Tabs
tabLogin.addEventListener("click", () => setMode("login"));
tabRegister.addEventListener("click", () => setMode("register"));

function setMode(m) {
  mode = m;
  tabLogin.classList.toggle("active", m === "login");
  tabRegister.classList.toggle("active", m === "register");
  emailWrap.classList.toggle("hidden", m === "login");
  authBtn.textContent = m === "login" ? "Login" : "Register";
  toast(authToast, "");
}

function toast(el, msg) {
  el.textContent = msg || "";
}

// Health ping
async function pingHealth() {
  try {
    await apiFetch("/actuator/health", { method: "GET" });
    apiDot.style.background = "#57f287";
    apiText.textContent = "API: UP";
  } catch {
    apiDot.style.background = "#f04747";
    apiText.textContent = "API: DOWN";
  }
}
setInterval(pingHealth, 2500);
pingHealth();

// Auth submit
authForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const username = document.querySelector("#username").value.trim();
  const password = document.querySelector("#password").value.trim();
  const email = document.querySelector("#email").value.trim();

  try {
    if (mode === "register") {
      await apiFetch("/auth/register", {
        method: "POST",
        body: JSON.stringify({ username, email, password }),
      });
      toast(authToast, "Registered ✅ Now log in.");
      setMode("login");
      return;
    }

    // login
    await apiFetch("/auth/login", {
      method: "POST",
      body: JSON.stringify({ username, password }),
    });

    user = { username };
    toast(authToast, "Logged in ✅");
    renderState();

  } catch (err) {
    toast(authToast, "Auth error: " + err.message);
  }
});

// Start session
btnStart.addEventListener("click", async () => {
  try {
    const body = await apiFetch("/session/start", {
      method: "POST",
      body: JSON.stringify({ scenarioId: 1 }),
    });
    // expect SessionView (matches your record)
    session = body;
    initialBalance = session?.scenario?.initialBalance ?? initialBalance;

    toast(sessionToast, "Session started ✅");
    renderState();
    await loadTxns();

  } catch (err) {
    toast(sessionToast, "Start session error: " + err.message);
  }
});

// Refresh txns
btnRefreshTxns.addEventListener("click", loadTxns);

// Report
btnReport.addEventListener("click", async () => {
  if (!session?.id) return toast(sessionToast, "Start a session first.");
  try {
    const rep = await apiFetch(`/reports/session/${session.id}`, { method: "GET" });
    reportBox.classList.remove("muted");
    reportBox.textContent = `Persona: ${rep.personaType}\n\n${rep.summaryText || ""}`;
  } catch (err) {
    reportBox.classList.add("muted");
    reportBox.textContent = "Report error: " + err.message;
  }
});

async function chooseTurn(actionCode) {
  try {
    const outcome = await apiFetch("/turn/choose", {
      method: "POST",
      body: JSON.stringify({ sessionId: session.id, actionCode }),
    });

    toast(actionToast, `Turn processed ✅ ${actionCode}`);
    // outcome likely includes updated balance / turnIndex etc depending on your TurnOutcome
    // safest: refresh txns and re-fetch session by just using what we have:
    await loadTxns();

    // If your TurnOutcome includes these fields, update UI:
    if (outcome?.currentBalance != null) session.currentBalance = outcome.currentBalance;
    if (outcome?.turnIndex != null) session.turnIndex = outcome.turnIndex;
    if (outcome?.riskLevel != null) session.riskLevel = outcome.riskLevel;

    renderState();
  } catch (err) {
    toast(actionToast, "Choose error: " + err.message);
  }
}

async function loadTxns() {
  if (!session?.id) return;

  try {
    const list = await apiFetch(`/transactions?sessionId=${session.id}`, { method: "GET" });
    renderTxns(Array.isArray(list) ? list : []);
  } catch (err) {
    txBody.innerHTML = `<tr><td colspan="4" class="muted">Txns error: ${err.message}</td></tr>`;
  }
}

function renderTxns(list) {
  if (!list.length) {
    txBody.innerHTML = `<tr><td colspan="4" class="muted">No transactions yet.</td></tr>`;
    return;
  }

  txBody.innerHTML = list.map(t => {
    const amount = Number(t.amount ?? 0);
    const time = t.time ? new Date(t.time).toLocaleString() : "—";
    return `
      <tr>
        <td>${time}</td>
        <td>${escapeHtml(t.categoryName ?? t.category ?? "—")}</td>
        <td>${escapeHtml(t.description ?? "—")}</td>
        <td class="num">${amount}</td>
      </tr>
    `;
  }).join("");
}

function renderState() {
  uiUser.textContent = user?.username ?? "—";

  uiSession.textContent = session?.id ?? "—";
  uiScenario.textContent = session?.scenario?.name ?? "—";

  const bal = session?.currentBalance ?? null;
  uiBalance.textContent = bal == null ? "—" : `${bal}`;

  const pct = bal == null ? 0 : Math.max(0, Math.min(100, (bal / (initialBalance || 1)) * 100));
  balanceFill.style.width = `${pct}%`;

  uiTurn.textContent = session?.turnIndex ?? "—";
  uiRisk.textContent = session?.riskLevel ?? "—";
  uiStart.textContent = session?.startTime ? new Date(session.startTime).toLocaleString() : "—";
}

function escapeHtml(s) {
  return String(s).replace(/[&<>"']/g, c => ({
    "&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#039;"
  }[c]));
}
