package com.example.data.host

import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedQuestionJson
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object ExamHtmlGenerator {

    private data class HtmlQuestionItem(
        val index: Int,
        val question: String,
        val description: String,
        val type: String,
        val typeLabel: String,
        val choices: List<String>,
        val answers: List<String>,
        val feedback: String,
    )

    private data class HtmlExamPayload(
        val examId: Long,
        val title: String,
        val description: String,
        val liveHost: Boolean,
        val totalQuestions: Int,
        val questions: List<HtmlQuestionItem>,
    )

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val payloadAdapter = moshi.adapter(HtmlExamPayload::class.java)

    fun suggestedHtmlFileName(title: String): String {
        val cleaned = title
            .trim()
            .replace(Regex("""[^\p{L}\p{N}\s_-]+"""), "")
            .replace(Regex("""\s+"""), "_")
            .take(48)
            .ifBlank { "Recall_Exam" }
        return "${cleaned}.html"
    }

    /**
     * Generates a self-contained, responsive HTML5 exam that adapts smoothly to
     * portrait and landscape phones, tablets, and desktops, supports Arabic/RTL
     * per question and choice, includes Light/Dark/OLED themes, and optionally
     * syncs live device progress back to Recall's local Wi-Fi/hotspot server.
     */
    fun generate(
        payload: ExtractedFormJson,
        examId: Long = 0L,
        liveHostMode: Boolean = false,
    ): String {
        val examPayload = HtmlExamPayload(
            examId = examId,
            title = payload.title,
            description = payload.description ?: "",
            liveHost = liveHostMode,
            totalQuestions = payload.questions.size,
            questions = payload.questions.map { q -> questionToDto(q) },
        )
        // Prevent embedded JSON from prematurely closing the <script> tag
        val safeEmbeddedJson = payloadAdapter.toJson(examPayload)
            .replace("</", "<\\/")
            .replace("\u2028", "\\u2028")
            .replace("\u2029", "\\u2029")

        val safeTitle = escapeHtml(payload.title)

        return buildString(capacity = 32_000) {
            append("""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover" />
<title>$safeTitle — Recall</title>
<style>
  :root {
    --bg: #F6F4EF;
    --surface: #FFFFFF;
    --surface-2: #ECE8DF;
    --border: #E0DAD0;
    --text: #161510;
    --muted: #646056;
    --primary: #5B3DF5;
    --primary-soft: #EBE6FE;
    --primary-ink: #3419C4;
    --lime: #C9F269;
    --lime-soft: #EBFAC6;
    --lime-ink: #243C04;
    --coral: #FF7A66;
    --coral-soft: #FFE4DE;
    --coral-ink: #7A1F10;
    --shadow: 0 10px 30px rgba(22, 21, 16, 0.06);
  }
  [data-theme="dark"] {
    --bg: #121216;
    --surface: #1B1B22;
    --surface-2: #262630;
    --border: #323240;
    --text: #F5F4F0;
    --muted: #A4A0B0;
    --primary: #7B63FF;
    --primary-soft: #2A2254;
    --primary-ink: #D8D0FF;
    --lime: #BFE85F;
    --lime-soft: #243310;
    --lime-ink: #D5F585;
    --coral: #FF8A78;
    --coral-soft: #3D1D18;
    --coral-ink: #FFB7AC;
    --shadow: 0 10px 30px rgba(0, 0, 0, 0.35);
  }
  [data-theme="oled"] {
    --bg: #000000;
    --surface: #0B0B0D;
    --surface-2: #17171B;
    --border: #25252C;
    --text: #FFFFFF;
    --muted: #9D9DA6;
    --primary: #7B63FF;
    --primary-soft: #221B46;
    --primary-ink: #DDD6FF;
    --lime: #C9F269;
    --lime-soft: #1D2B08;
    --lime-ink: #D8F78A;
    --coral: #FF8470;
    --coral-soft: #361712;
    --coral-ink: #FFC0B5;
    --shadow: none;
  }

  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  html, body {
    margin: 0;
    padding: 0;
    min-height: 100%;
    background: var(--bg);
    color: var(--text);
    font-family: system-ui, -apple-system, "Segoe UI", Roboto, "Noto Sans Arabic", "Helvetica Neue", Arial, sans-serif;
    line-height: 1.45;
  }
  body {
    padding: env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left);
  }

  .app {
    width: 100%;
    max-width: 1180px;
    margin: 0 auto;
    padding: 16px;
    display: flex;
    flex-direction: column;
    gap: 16px;
    min-height: 100dvh;
  }

  .topbar {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 22px;
    padding: 12px 16px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    flex-wrap: wrap;
    box-shadow: var(--shadow);
  }
  .brand {
    display: flex;
    align-items: center;
    gap: 10px;
    min-width: 0;
    flex: 1 1 220px;
  }
  .logo-badge {
    width: 38px;
    height: 38px;
    border-radius: 12px;
    background: #161510;
    color: #C9F269;
    display: grid;
    place-items: center;
    font-weight: 800;
    font-size: 18px;
    flex-shrink: 0;
  }
  .brand-text { min-width: 0; }
  .exam-title {
    font-size: 16px;
    font-weight: 800;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .exam-sub {
    font-size: 12px;
    color: var(--muted);
    display: flex;
    align-items: center;
    gap: 6px;
    flex-wrap: wrap;
  }
  .live-dot {
    width: 8px;
    height: 8px;
    border-radius: 50%;
    background: #5EB814;
    display: inline-block;
    box-shadow: 0 0 0 4px rgba(154, 224, 52, 0.28);
  }
  .live-dot.off { background: var(--coral); box-shadow: none; }

  .topbar-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-wrap: wrap;
  }
  .icon-btn {
    border: 1px solid var(--border);
    background: var(--surface-2);
    color: var(--text);
    border-radius: 999px;
    padding: 8px 14px;
    min-height: 40px;
    font-size: 13px;
    font-weight: 600;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    gap: 6px;
  }
  .icon-btn:hover { border-color: var(--primary); }

  .progress-wrap {
    width: 100%;
    height: 8px;
    background: var(--surface-2);
    border-radius: 999px;
    overflow: hidden;
  }
  .progress-fill {
    height: 100%;
    width: 0%;
    background: linear-gradient(90deg, var(--primary), #9D86FF);
    border-radius: 999px;
    transition: width 260ms cubic-bezier(0.22, 1, 0.36, 1);
  }

  .workspace {
    display: grid;
    grid-template-columns: 1fr;
    gap: 16px;
    flex: 1;
    align-items: start;
  }

  /* Landscape / wide screens: responsive split view */
  @media (orientation: landscape) and (min-width: 720px), (min-width: 960px) {
    .workspace {
      grid-template-columns: minmax(240px, 290px) 1fr;
    }
    .sidebar {
      position: sticky;
      top: 16px;
    }
  }

  .card {
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: 26px;
    padding: 20px;
    box-shadow: var(--shadow);
  }
  .sidebar {
    display: flex;
    flex-direction: column;
    gap: 14px;
  }

  .stat-row {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 8px;
  }
  .stat-pill {
    background: var(--surface-2);
    border-radius: 16px;
    padding: 10px 8px;
    text-align: center;
  }
  .stat-val { font-size: 18px; font-weight: 800; }
  .stat-lbl { font-size: 11px; color: var(--muted); font-weight: 600; }
  .stat-pill.good { background: var(--lime-soft); color: var(--lime-ink); }
  .stat-pill.bad { background: var(--coral-soft); color: var(--coral-ink); }

  .palette {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(40px, 1fr));
    gap: 7px;
    max-height: 300px;
    overflow-y: auto;
    padding-right: 2px;
  }
  .q-dot {
    height: 40px;
    border-radius: 12px;
    border: 1px solid var(--border);
    background: var(--surface-2);
    color: var(--text);
    font-weight: 700;
    font-size: 13px;
    cursor: pointer;
    transition: transform 120ms ease, border-color 120ms ease;
  }
  .q-dot:active { transform: scale(0.94); }
  .q-dot.current {
    border: 2px solid var(--primary);
    background: var(--primary-soft);
    color: var(--primary-ink);
  }
  .q-dot.right { background: var(--lime-soft); color: var(--lime-ink); border-color: transparent; }
  .q-dot.wrong { background: var(--coral-soft); color: var(--coral-ink); border-color: transparent; }
  .q-dot.seen { background: var(--primary-soft); color: var(--primary-ink); border-color: transparent; }

  .q-meta {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 14px;
    flex-wrap: wrap;
  }
  .chips { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .chip {
    padding: 5px 11px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    background: var(--primary-soft);
    color: var(--primary-ink);
  }
  .chip.neutral { background: var(--surface-2); color: var(--muted); }
  .chip.good { background: var(--lime-soft); color: var(--lime-ink); }
  .chip.bad { background: var(--coral-soft); color: var(--coral-ink); }

  .q-title {
    font-size: clamp(19px, 2.8vw, 25px);
    font-weight: 800;
    margin: 0 0 8px 0;
    letter-spacing: -0.015em;
  }
  .q-desc {
    color: var(--muted);
    font-size: 14px;
    margin: 0 0 18px 0;
  }

  .choices {
    display: flex;
    flex-direction: column;
    gap: 10px;
    margin-top: 10px;
  }
  .choice-btn {
    width: 100%;
    min-height: 56px;
    border-radius: 18px;
    border: 1.5px solid var(--border);
    background: var(--surface);
    color: var(--text);
    padding: 12px 14px;
    display: flex;
    align-items: center;
    gap: 12px;
    font-size: 16px;
    font-weight: 600;
    cursor: pointer;
    text-align: start;
    transition: transform 110ms ease, background 150ms ease, border-color 150ms ease;
  }
  .choice-btn:active { transform: scale(0.985); }
  .choice-btn.selected {
    border-color: var(--primary);
    background: var(--primary);
    color: #FFFFFF;
  }
  .choice-btn.correct {
    border-color: var(--lime-ink);
    background: var(--lime-soft);
    color: var(--lime-ink);
  }
  .choice-btn.wrong {
    border-color: var(--coral);
    background: var(--coral-soft);
    color: var(--coral-ink);
  }
  .choice-letter {
    width: 34px;
    height: 34px;
    border-radius: 11px;
    background: var(--surface-2);
    color: var(--text);
    display: grid;
    place-items: center;
    font-size: 14px;
    font-weight: 800;
    flex-shrink: 0;
  }
  .choice-btn.selected .choice-letter { background: rgba(255,255,255,0.22); color: #fff; }
  .choice-btn.correct .choice-letter { background: var(--lime); color: #1F3005; }
  .choice-btn.wrong .choice-letter { background: var(--coral); color: #fff; }
  .choice-label { flex: 1; }
  .choice-badge {
    font-size: 11px;
    font-weight: 800;
    text-transform: uppercase;
    padding: 4px 8px;
    border-radius: 999px;
    background: rgba(0,0,0,0.08);
  }

  .text-input {
    width: 100%;
    min-height: 52px;
    padding: 12px 16px;
    border-radius: 16px;
    border: 1.5px solid var(--border);
    background: var(--surface);
    color: var(--text);
    font-size: 16px;
    font-family: inherit;
    outline: none;
  }
  .text-input:focus { border-color: var(--primary); }

  .feedback-box {
    margin-top: 16px;
    padding: 14px 16px;
    border-radius: 18px;
    background: var(--surface-2);
    border: 1px solid var(--border);
    font-size: 14px;
  }
  .feedback-box.good { background: var(--lime-soft); border-color: transparent; color: var(--lime-ink); }
  .feedback-box.bad { background: var(--coral-soft); border-color: transparent; color: var(--coral-ink); }
  .feedback-title { font-weight: 800; margin-bottom: 4px; }

  .actions-row {
    margin-top: 20px;
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
    align-items: center;
  }
  .btn {
    min-height: 52px;
    border-radius: 999px;
    padding: 0 22px;
    font-size: 15px;
    font-weight: 800;
    border: none;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    transition: transform 110ms ease, opacity 120ms ease;
  }
  .btn:active { transform: scale(0.97); }
  .btn:disabled { opacity: 0.48; cursor: not-allowed; }
  .btn-primary {
    background: var(--primary);
    color: #FFFFFF;
    flex: 1 1 180px;
  }
  .btn-secondary {
    background: var(--surface-2);
    color: var(--text);
    border: 1px solid var(--border);
    flex: 0 1 auto;
  }

  .hero {
    background: linear-gradient(135deg, #5B3DF5, #7E62FF);
    color: #FFFFFF;
    border-radius: 26px;
    padding: 24px;
    display: flex;
    flex-direction: column;
    gap: 10px;
  }
  .hero h1 { margin: 0; font-size: clamp(26px, 4vw, 38px); line-height: 1.1; }
  .hero p { margin: 0; opacity: 0.9; font-size: 15px; }
  .name-row {
    display: flex;
    gap: 10px;
    flex-wrap: wrap;
    align-items: center;
    margin-top: 6px;
  }
  .name-row input {
    flex: 1 1 200px;
    min-height: 48px;
    border-radius: 14px;
    border: 1px solid var(--border);
    background: var(--surface);
    color: var(--text);
    padding: 0 14px;
    font-size: 15px;
  }

  .summary-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
    margin-top: 14px;
  }
  .missed-card {
    background: var(--surface-2);
    border-radius: 18px;
    padding: 14px;
    display: flex;
    flex-direction: column;
    gap: 6px;
  }

  .hidden { display: none !important; }
  @media (max-width: 719px) and (orientation: portrait) {
    .palette-card { order: 2; }
    .question-card { order: 1; }
  }
</style>
</head>
<body>
<div class="app">
  <header class="topbar">
    <div class="brand">
      <div class="logo-badge">⚡</div>
      <div class="brand-text">
        <div class="exam-title" id="hdr-title" dir="auto">$safeTitle</div>
        <div class="exam-sub">
          <span id="hdr-count">0 questions</span>
          <span id="live-indicator" class="hidden"><span class="live-dot" id="live-dot"></span> <span id="live-text">Live</span></span>
        </div>
      </div>
    </div>
    <div class="topbar-actions">
      <button type="button" class="icon-btn" id="btn-name" title="Change your name">👤 <span id="btn-name-text">Device</span></button>
      <button type="button" class="icon-btn" id="btn-theme" title="Switch theme">◐ <span id="btn-theme-text">Light</span></button>
    </div>
    <div class="progress-wrap"><div class="progress-fill" id="progress-fill"></div></div>
  </header>

  <main id="screen-start" class="card">
    <div class="hero">
      <div style="font-size:12px;font-weight:800;letter-spacing:.08em;opacity:.85;">RECALL INTERACTIVE EXAM</div>
      <h1 dir="auto" id="start-title">$safeTitle</h1>
      <p id="start-desc" dir="auto"></p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:4px;">
        <span class="chip" style="background:rgba(255,255,255,0.2);color:#fff;" id="start-qcount">0 questions</span>
        <span class="chip" style="background:#C9F269;color:#1F3005;">Landscape &amp; Portrait</span>
      </div>
    </div>
    <div style="margin-top:18px;">
      <label for="player-name-input" style="font-size:13px;font-weight:700;color:var(--muted);display:block;margin-bottom:6px;">
        Your name (optional — host can rename your device anytime)
      </label>
      <div class="name-row">
        <input id="player-name-input" type="text" maxlength="40" placeholder="e.g. Ahmed's Phone" />
        <button type="button" class="btn btn-primary" id="btn-start">Start quiz →</button>
      </div>
    </div>
  </main>

  <section id="screen-quiz" class="workspace hidden">
    <aside class="sidebar card palette-card">
      <div class="stat-row">
        <div class="stat-pill"><div class="stat-val" id="stat-pos">1/1</div><div class="stat-lbl">Question</div></div>
        <div class="stat-pill good"><div class="stat-val" id="stat-right">0</div><div class="stat-lbl">Right</div></div>
        <div class="stat-pill bad"><div class="stat-val" id="stat-wrong">0</div><div class="stat-lbl">Missed</div></div>
      </div>
      <div style="font-size:12px;font-weight:800;color:var(--muted);letter-spacing:.06em;text-transform:uppercase;">Jump to question</div>
      <div class="palette" id="q-palette"></div>
    </aside>

    <article class="card question-card">
      <div class="q-meta">
        <div class="chips">
          <span class="chip" id="q-num-chip">Question 1</span>
          <span class="chip neutral" id="q-type-chip">Multiple choice</span>
        </div>
        <span class="chip good" id="q-score-chip">Score: 0%</span>
      </div>
      <h2 class="q-title" id="q-title" dir="auto"></h2>
      <p class="q-desc hidden" id="q-desc" dir="auto"></p>
      <div id="q-body"></div>
      <div id="q-feedback" class="feedback-box hidden"></div>
      <div class="actions-row">
        <button type="button" class="btn btn-secondary" id="btn-prev">← Back</button>
        <button type="button" class="btn btn-secondary" id="btn-skip">I don't know</button>
        <button type="button" class="btn btn-primary" id="btn-action">Check answer →</button>
      </div>
    </article>
  </section>

  <section id="screen-results" class="card hidden">
    <div class="hero">
      <div style="font-size:12px;font-weight:800;letter-spacing:.08em;opacity:.85;">EXAM COMPLETE</div>
      <h1 id="res-pct">0%</h1>
      <p id="res-sub">0 of 0 correct</p>
    </div>
    <div class="actions-row">
      <button type="button" class="btn btn-primary" id="btn-retry-missed">Retry missed</button>
      <button type="button" class="btn btn-secondary" id="btn-restart">Restart full quiz</button>
    </div>
    <div id="res-missed-wrap" class="hidden" style="margin-top:18px;">
      <div style="font-size:14px;font-weight:800;margin-bottom:8px;">Missed questions</div>
      <div class="summary-list" id="res-missed-list"></div>
    </div>
  </section>
</div>

<script id="exam-data" type="application/json">$safeEmbeddedJson</script>
<script>
(function() {
  const DATA = JSON.parse(document.getElementById('exam-data').textContent);
  const AR_LETTERS = ['أ','ب','ج','د','هـ','و','ز','ح'];
  const EN_LETTERS = ['A','B','C','D','E','F','G','H'];
  const THEMES = ['light', 'dark', 'oled'];
  const STORAGE_KEY_ID = 'recall_device_id';
  const STORAGE_KEY_NAME = 'recall_device_name';
  const STORAGE_KEY_THEME = 'recall_theme';
  const STORAGE_KEY_PROGRESS = 'recall_prog_' + (DATA.examId || 0) + '_' + DATA.title.slice(0, 24);

  function isRtlText(s) {
    return /[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF\uFB50-\uFDFF\uFE70-\uFEFF]/.test(s || '');
  }

  function norm(s) {
    return (s || '').toString().trim().toLowerCase().replace(/\s+/g, ' ');
  }

  function detectDeviceLabel() {
    const ua = navigator.userAgent || '';
    if (/ipad/i.test(ua)) return 'iPad';
    if (/iphone/i.test(ua)) return 'iPhone';
    if (/android/i.test(ua)) return /mobile/i.test(ua) ? 'Android Phone' : 'Android Tablet';
    if (/macintosh|mac os/i.test(ua)) return 'Mac';
    if (/windows/i.test(ua)) return 'Windows PC';
    if (/linux/i.test(ua)) return 'Linux Device';
    return 'Browser Device';
  }

  function getDeviceId() {
    try {
      let id = localStorage.getItem(STORAGE_KEY_ID);
      if (!id) {
        id = 'dev_' + Math.random().toString(36).slice(2, 10) + '_' + Date.now().toString(36).slice(-4);
        localStorage.setItem(STORAGE_KEY_ID, id);
      }
      return id;
    } catch (_) {
      return 'dev_' + Math.random().toString(36).slice(2, 10);
    }
  }

  const deviceId = getDeviceId();
  let defaultLabel = detectDeviceLabel() + ' · ' + deviceId.slice(-4).toUpperCase();
  let displayName = '';
  try { displayName = localStorage.getItem(STORAGE_KEY_NAME) || ''; } catch (_) {}
  if (!displayName) displayName = defaultLabel;

  let hostRenamed = false;
  let themeIdx = 0;
  try {
    const savedTheme = localStorage.getItem(STORAGE_KEY_THEME);
    if (savedTheme && THEMES.includes(savedTheme)) themeIdx = THEMES.indexOf(savedTheme);
  } catch (_) {}

  function applyTheme() {
    const t = THEMES[themeIdx];
    document.documentElement.setAttribute('data-theme', t);
    document.getElementById('btn-theme-text').textContent = t === 'oled' ? 'True black' : (t.charAt(0).toUpperCase() + t.slice(1));
    try { localStorage.setItem(STORAGE_KEY_THEME, t); } catch (_) {}
  }
  applyTheme();

  let state = {
    started: false,
    finished: false,
    activeIndices: DATA.questions.map((_, i) => i),
    cursor: 0,
    answers: {}
  };

  function restoreLocalState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY_PROGRESS);
      if (!raw) return;
      const saved = JSON.parse(raw);
      if (saved && saved.answers && Array.isArray(saved.activeIndices) && saved.activeIndices.length) {
        state = saved;
      }
    } catch (_) {}
  }
  function saveLocalState() {
    try { localStorage.setItem(STORAGE_KEY_PROGRESS, JSON.stringify(state)); } catch (_) {}
  }
  restoreLocalState();

  const els = {
    hdrCount: document.getElementById('hdr-count'),
    liveInd: document.getElementById('live-indicator'),
    liveDot: document.getElementById('live-dot'),
    liveText: document.getElementById('live-text'),
    btnNameText: document.getElementById('btn-name-text'),
    progressFill: document.getElementById('progress-fill'),
    startDesc: document.getElementById('start-desc'),
    startQCount: document.getElementById('start-qcount'),
    nameInput: document.getElementById('player-name-input'),
    sStart: document.getElementById('screen-start'),
    sQuiz: document.getElementById('screen-quiz'),
    sResults: document.getElementById('screen-results'),
    statPos: document.getElementById('stat-pos'),
    statRight: document.getElementById('stat-right'),
    statWrong: document.getElementById('stat-wrong'),
    palette: document.getElementById('q-palette'),
    qNumChip: document.getElementById('q-num-chip'),
    qTypeChip: document.getElementById('q-type-chip'),
    qScoreChip: document.getElementById('q-score-chip'),
    qTitle: document.getElementById('q-title'),
    qDesc: document.getElementById('q-desc'),
    qBody: document.getElementById('q-body'),
    qFeedback: document.getElementById('q-feedback'),
    btnPrev: document.getElementById('btn-prev'),
    btnSkip: document.getElementById('btn-skip'),
    btnAction: document.getElementById('btn-action'),
    resPct: document.getElementById('res-pct'),
    resSub: document.getElementById('res-sub'),
    resMissedWrap: document.getElementById('res-missed-wrap'),
    resMissedList: document.getElementById('res-missed-list'),
    btnRetryMissed: document.getElementById('btn-retry-missed')
  };

  els.hdrCount.textContent = DATA.questions.length + ' questions';
  els.startQCount.textContent = DATA.questions.length + ' questions';
  els.startDesc.textContent = DATA.description || 'Adaptive quiz built for phones, tablets, and desktops.';
  els.btnNameText.textContent = displayName;
  els.nameInput.value = displayName;
  if (DATA.liveHost) {
    els.liveInd.classList.remove('hidden');
  }

  function computeStats() {
    let answered = 0, right = 0, wrong = 0, totalGradable = 0;
    state.activeIndices.forEach(idx => {
      const q = DATA.questions[idx];
      const gradable = Array.isArray(q.answers) && q.answers.length > 0;
      if (gradable) totalGradable++;
      const rec = state.answers[idx];
      if (rec && rec.checked) {
        answered++;
        if (gradable) {
          if (rec.correct === true) right++;
          else if (rec.correct === false) wrong++;
        }
      }
    });
    const pct = totalGradable > 0 ? Math.round((right / totalGradable) * 100) : (answered > 0 ? 100 : 0);
    return { answered, right, wrong, totalGradable, pct };
  }

  function sendProgress() {
    if (!DATA.liveHost) return;
    const stats = computeStats();
    const curGlobal = state.activeIndices[state.cursor] ?? 0;
    const payload = {
      deviceId: deviceId,
      examId: DATA.examId || 0,
      examTitle: DATA.title,
      displayName: displayName,
      deviceInfo: detectDeviceLabel(),
      currentQuestion: state.finished ? state.activeIndices.length : (state.cursor + 1),
      questionIndex: curGlobal + 1,
      totalQuestions: state.activeIndices.length,
      answeredCount: stats.answered,
      correctCount: stats.right,
      wrongCount: stats.wrong,
      totalGradable: stats.totalGradable,
      scorePct: stats.pct,
      isFinished: !!state.finished
    };
    fetch('/api/progress', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    }).then(r => r.json()).then(res => {
      els.liveDot.classList.remove('off');
      els.liveText.textContent = 'Live synced';
      if (res && res.displayName && res.displayName !== displayName) {
        displayName = res.displayName;
        hostRenamed = true;
        els.btnNameText.textContent = displayName;
        els.nameInput.value = displayName;
        try { localStorage.setItem(STORAGE_KEY_NAME, displayName); } catch (_) {}
      }
    }).catch(() => {
      els.liveDot.classList.add('off');
      els.liveText.textContent = 'Offline';
    });
  }

  function pollHostRename() {
    if (!DATA.liveHost) return;
    fetch('/api/me?deviceId=' + encodeURIComponent(deviceId) + '&examId=' + encodeURIComponent(DATA.examId || 0))
      .then(r => r.json())
      .then(res => {
        els.liveDot.classList.remove('off');
        if (res && res.displayName && res.displayName !== displayName) {
          displayName = res.displayName;
          els.btnNameText.textContent = displayName;
          els.nameInput.value = displayName;
          try { localStorage.setItem(STORAGE_KEY_NAME, displayName); } catch (_) {}
        }
      }).catch(() => {});
  }

  function evaluateQuestion(q, rec) {
    const correctList = (q.answers || []).map(norm).filter(Boolean);
    if (!correctList.length) return null;
    if (q.type === 'checkboxes') {
      const picked = new Set((rec.selected || []).map(norm));
      const target = new Set(correctList);
      if (picked.size !== target.size) return false;
      for (const item of target) if (!picked.has(item)) return false;
      return true;
    }
    if (q.choices && q.choices.length > 0) {
      const chosen = norm((rec.selected || [])[0] || '');
      if (!chosen) return false;
      return correctList.includes(chosen);
    }
    const typed = norm(rec.text || '');
    if (!typed) return false;
    return correctList.includes(typed);
  }

  function renderPalette() {
    els.palette.textContent = '';
    state.activeIndices.forEach((globalIdx, pos) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'q-dot';
      const rec = state.answers[globalIdx];
      if (pos === state.cursor) btn.classList.add('current');
      else if (rec && rec.checked) {
        if (rec.correct === true) btn.classList.add('right');
        else if (rec.correct === false) btn.classList.add('wrong');
        else btn.classList.add('seen');
      }
      btn.textContent = String(pos + 1);
      btn.addEventListener('click', () => {
        state.cursor = pos;
        saveLocalState();
        render();
        sendProgress();
      });
      els.palette.appendChild(btn);
    });
  }

  function renderQuiz() {
    const stats = computeStats();
    const total = state.activeIndices.length;
    const globalIdx = state.activeIndices[state.cursor];
    const q = DATA.questions[globalIdx];
    const rec = state.answers[globalIdx] || (state.answers[globalIdx] = { selected: [], text: '', checked: false, correct: null });
    const qRtl = isRtlText(q.question);
    const letters = qRtl ? AR_LETTERS : EN_LETTERS;

    els.statPos.textContent = (state.cursor + 1) + '/' + total;
    els.statRight.textContent = String(stats.right);
    els.statWrong.textContent = String(stats.wrong);
    els.qScoreChip.textContent = 'Score: ' + stats.pct + '%';
    els.progressFill.style.width = Math.round(((state.cursor + 1) / Math.max(1, total)) * 100) + '%';

    els.qNumChip.textContent = 'Question ' + (state.cursor + 1) + ' of ' + total;
    els.qTypeChip.textContent = q.typeLabel || q.type;
    els.qTitle.textContent = q.question;
    els.qTitle.dir = qRtl ? 'rtl' : 'ltr';

    if (q.description) {
      els.qDesc.textContent = q.description;
      els.qDesc.classList.remove('hidden');
    } else {
      els.qDesc.classList.add('hidden');
    }

    els.qBody.textContent = '';
    const isMulti = q.type === 'checkboxes';
    const hasChoices = Array.isArray(q.choices) && q.choices.length > 0;
    const correctNormSet = new Set((q.answers || []).map(norm));

    if (hasChoices) {
      const wrap = document.createElement('div');
      wrap.className = 'choices';
      q.choices.forEach((choice, cIdx) => {
        const btn = document.createElement('button');
        btn.type = 'button';
        btn.className = 'choice-btn';
        const cRtl = isRtlText(choice);
        btn.dir = cRtl ? 'rtl' : 'ltr';

        const isPicked = rec.selected.includes(choice);
        const isCorrectChoice = correctNormSet.has(norm(choice));

        if (rec.checked) {
          if (correctNormSet.size > 0 && isCorrectChoice) btn.classList.add('correct');
          else if (isPicked && !isCorrectChoice) btn.classList.add('wrong');
        } else if (isPicked) {
          btn.classList.add('selected');
        }

        const badgeLetter = document.createElement('span');
        badgeLetter.className = 'choice-letter';
        badgeLetter.textContent = letters[cIdx] || String(cIdx + 1);
        btn.appendChild(badgeLetter);

        const lbl = document.createElement('span');
        lbl.className = 'choice-label';
        lbl.dir = 'auto';
        lbl.textContent = choice;
        btn.appendChild(lbl);

        if (rec.checked && correctNormSet.size > 0) {
          if (isCorrectChoice) {
            const b = document.createElement('span');
            b.className = 'choice-badge';
            b.textContent = '✓ Correct';
            btn.appendChild(b);
          } else if (isPicked) {
            const b = document.createElement('span');
            b.className = 'choice-badge';
            b.textContent = '✕ Yours';
            btn.appendChild(b);
          }
        }

        btn.disabled = rec.checked;
        btn.addEventListener('click', () => {
          if (rec.checked) return;
          if (isMulti) {
            if (rec.selected.includes(choice)) rec.selected = rec.selected.filter(x => x !== choice);
            else rec.selected = rec.selected.concat([choice]);
          } else {
            rec.selected = [choice];
          }
          saveLocalState();
          renderQuiz();
        });
        wrap.appendChild(btn);
      });
      els.qBody.appendChild(wrap);
    } else {
      const inp = document.createElement(q.type === 'paragraph' ? 'textarea' : 'input');
      inp.className = 'text-input';
      if (q.type === 'paragraph') inp.rows = 3;
      inp.placeholder = 'Type your answer…';
      inp.dir = 'auto';
      inp.value = rec.text || '';
      inp.disabled = rec.checked;
      inp.addEventListener('input', () => {
        rec.text = inp.value;
        saveLocalState();
      });
      els.qBody.appendChild(inp);
    }

    if (rec.checked) {
      els.qFeedback.classList.remove('hidden', 'good', 'bad');
      const titleEl = document.createElement('div');
      titleEl.className = 'feedback-title';
      const detailEl = document.createElement('div');
      detailEl.dir = 'auto';
      els.qFeedback.textContent = '';

      if (correctNormSet.size === 0) {
        titleEl.textContent = 'Saved (no answer key set for this question)';
        detailEl.textContent = q.feedback || '';
      } else if (rec.correct) {
        els.qFeedback.classList.add('good');
        titleEl.textContent = 'Correct!';
        detailEl.textContent = q.feedback || '';
      } else {
        els.qFeedback.classList.add('bad');
        titleEl.textContent = 'Correct answer: ' + (q.answers || []).join(', ');
        detailEl.textContent = q.feedback || '';
      }
      els.qFeedback.appendChild(titleEl);
      if (detailEl.textContent) els.qFeedback.appendChild(detailEl);
    } else {
      els.qFeedback.classList.add('hidden');
    }

    els.btnPrev.disabled = state.cursor === 0;
    els.btnSkip.classList.toggle('hidden', rec.checked);
    els.btnAction.textContent = rec.checked
      ? (state.cursor + 1 >= total ? 'Finish exam →' : 'Next question →')
      : 'Check answer →';

    renderPalette();
  }

  function renderResults() {
    const stats = computeStats();
    els.progressFill.style.width = '100%';
    els.resPct.textContent = stats.totalGradable > 0 ? (stats.pct + '%') : 'Done!';
    els.resSub.textContent = stats.totalGradable > 0
      ? (stats.right + ' of ' + stats.totalGradable + ' correct · ' + stats.wrong + ' missed')
      : (stats.answered + ' questions completed');

    const missed = state.activeIndices.filter(idx => state.answers[idx] && state.answers[idx].correct === false);
    els.btnRetryMissed.classList.toggle('hidden', missed.length === 0);
    els.btnRetryMissed.textContent = 'Retry ' + missed.length + ' missed';

    if (missed.length > 0) {
      els.resMissedWrap.classList.remove('hidden');
      els.resMissedList.textContent = '';
      missed.forEach(idx => {
        const q = DATA.questions[idx];
        const rec = state.answers[idx];
        const box = document.createElement('div');
        box.className = 'missed-card';
        const qt = document.createElement('div');
        qt.style.fontWeight = '800';
        qt.dir = 'auto';
        qt.textContent = 'Q' + q.index + ': ' + q.question;
        const yours = document.createElement('div');
        yours.style.fontSize = '13px';
        yours.style.color = 'var(--coral-ink)';
        yours.dir = 'auto';
        yours.textContent = 'You: ' + ((rec.selected && rec.selected.length ? rec.selected.join(', ') : rec.text) || 'Skipped');
        const right = document.createElement('div');
        right.style.fontSize = '13px';
        right.style.color = 'var(--lime-ink)';
        right.style.fontWeight = '700';
        right.dir = 'auto';
        right.textContent = 'Correct: ' + (q.answers || []).join(', ');
        box.appendChild(qt);
        box.appendChild(yours);
        box.appendChild(right);
        els.resMissedList.appendChild(box);
      });
    } else {
      els.resMissedWrap.classList.add('hidden');
    }
  }

  function render() {
    els.sStart.classList.toggle('hidden', state.started);
    els.sQuiz.classList.toggle('hidden', !state.started || state.finished);
    els.sResults.classList.toggle('hidden', !state.finished);
    if (state.started && !state.finished) renderQuiz();
    else if (state.finished) renderResults();
  }

  document.getElementById('btn-theme').addEventListener('click', () => {
    themeIdx = (themeIdx + 1) % THEMES.length;
    applyTheme();
  });

  document.getElementById('btn-name').addEventListener('click', () => {
    const next = prompt('Enter a display name for this device:', displayName);
    if (next && next.trim()) {
      displayName = next.trim().slice(0, 40);
      els.btnNameText.textContent = displayName;
      els.nameInput.value = displayName;
      try { localStorage.setItem(STORAGE_KEY_NAME, displayName); } catch (_) {}
      sendProgress();
    }
  });

  document.getElementById('btn-start').addEventListener('click', () => {
    const typed = els.nameInput.value.trim();
    if (typed) {
      displayName = typed.slice(0, 40);
      els.btnNameText.textContent = displayName;
      try { localStorage.setItem(STORAGE_KEY_NAME, displayName); } catch (_) {}
    }
    state.started = true;
    saveLocalState();
    render();
    sendProgress();
  });

  els.btnPrev.addEventListener('click', () => {
    if (state.cursor > 0) {
      state.cursor--;
      saveLocalState();
      renderQuiz();
      sendProgress();
    }
  });

  els.btnSkip.addEventListener('click', () => {
    const globalIdx = state.activeIndices[state.cursor];
    const q = DATA.questions[globalIdx];
    const rec = state.answers[globalIdx] || (state.answers[globalIdx] = { selected: [], text: '', checked: false, correct: null });
    rec.checked = true;
    rec.correct = (q.answers && q.answers.length > 0) ? false : null;
    saveLocalState();
    renderQuiz();
    sendProgress();
  });

  els.btnAction.addEventListener('click', () => {
    const globalIdx = state.activeIndices[state.cursor];
    const q = DATA.questions[globalIdx];
    const rec = state.answers[globalIdx] || (state.answers[globalIdx] = { selected: [], text: '', checked: false, correct: null });
    if (!rec.checked) {
      rec.checked = true;
      rec.correct = evaluateQuestion(q, rec);
      saveLocalState();
      renderQuiz();
      sendProgress();
    } else {
      if (state.cursor + 1 >= state.activeIndices.length) {
        state.finished = true;
      } else {
        state.cursor++;
      }
      saveLocalState();
      render();
      sendProgress();
    }
  });

  els.btnRetryMissed.addEventListener('click', () => {
    const missed = state.activeIndices.filter(idx => state.answers[idx] && state.answers[idx].correct === false);
    if (!missed.length) return;
    missed.forEach(idx => { delete state.answers[idx]; });
    state = { started: true, finished: false, activeIndices: missed, cursor: 0, answers: {} };
    saveLocalState();
    render();
    sendProgress();
  });

  document.getElementById('btn-restart').addEventListener('click', () => {
    state = { started: true, finished: false, activeIndices: DATA.questions.map((_, i) => i), cursor: 0, answers: {} };
    saveLocalState();
    render();
    sendProgress();
  });

  render();
  if (DATA.liveHost) {
    // Register device immediately on open so host phone sees it right away
    sendProgress();
    setInterval(pollHostRename, 5000);
  }
})();
</script>
</body>
</html>""")
        }
    }

    private fun questionToDto(q: ExtractedQuestionJson): HtmlQuestionItem = HtmlQuestionItem(
        index = q.index,
        question = q.question,
        description = q.description ?: "",
        type = q.type,
        typeLabel = typeLabel(q.type),
        choices = q.choices,
        answers = q.answers,
        feedback = q.feedback ?: "",
    )

    private fun typeLabel(type: String): String = when (type) {
        "multiple_choice" -> "Multiple choice"
        "checkboxes" -> "Checkboxes"
        "dropdown" -> "Dropdown"
        "true_false" -> "True / false"
        "short_answer" -> "Short answer"
        "paragraph" -> "Paragraph"
        "linear_scale" -> "Scale"
        else -> type.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
}
