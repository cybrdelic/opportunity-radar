const state = {
  leads: [],
  benchmarks: null,
  taste: null,
  scan: null,
  userState: { userStartYear: 2021, saved: {}, viewed: {}, hidden: {}, notes: {}, appliedAt: {}, offers: [], skills: [] },
  view: "feed", // "daily" | "feed" | "viewed" | "saved" | "offers" | "insights"
  mode: "foryou", // "foryou" | "justposted" | "bounty" | "all"
  expandedCos: new Set(),
  dailySkipped: new Set(),
  dailyTriagedCount: 0,
  cat: "all",
  track: "core_swe",
  toggles: { fresh14: false, usOnly: false, remoteOnly: false, fullTime: false, partTime: false, equityBonus: false, paidOnly: false },
  level: "all",
  minPay: 0,
  sort: "score",
  query: "",
  limit: 100,
  selectedId: null
};

const descCache = new Map();
const linkCheckCache = new Map();
const safeUrl = (u) => {
  if (typeof u !== "string") return "#";
  let s = u.trim();
  if (!/^https?:\/\//i.test(s)) return "#";
  if (/^http:\/\//i.test(s)) s = "https://" + s.slice(7);
  return s;
};

// Verified Levels.fyi company slugs; any unlisted company falls back to Levels.fyi live SWE search (never 404s)
const LEVELS_SLUGS = {
  "stripe": "stripe", "openai": "openai", "anthropic": "anthropic", "databricks": "databricks",
  "cloudflare": "cloudflare", "anduril": "anduril-industries", "anduril industries": "anduril-industries",
  "roblox": "roblox", "waymo": "waymo", "zscaler": "zscaler", "zoox": "zoox",
  "okta": "okta", "verkada": "verkada", "mongodb": "mongodb", "gitlab": "gitlab",
  "elastic": "elastic", "coinbase": "coinbase", "datadog": "datadog", "palantir": "palantir",
  "nuro": "nuro", "scale ai": "scale-ai", "scale": "scale-ai", "pinterest": "pinterest",
  "grafana labs": "grafana-labs", "grafana": "grafana-labs", "riot games": "riot-games",
  "reddit": "reddit", "amazon": "amazon", "affirm": "affirm", "perplexity": "perplexity-ai",
  "perplexity ai": "perplexity-ai", "figma": "figma", "airbnb": "airbnb", "doordash": "doordash",
  "lyft": "lyft", "instacart": "instacart", "dropbox": "dropbox", "twilio": "twilio",
  "asana": "asana", "duolingo": "duolingo", "hubspot": "hubspot", "zendesk": "zendesk",
  "docusign": "docusign", "notion": "notion", "rippling": "rippling", "crowdstrike": "crowdstrike",
  "rivian": "rivian", "microsoft": "microsoft", "netflix": "netflix", "nvidia": "nvidia",
  "salesforce": "salesforce", "adobe": "adobe", "google": "google", "alphabet": "google",
  "apple": "apple", "meta": "facebook", "facebook": "facebook", "uber": "uber",
  "spotify": "spotify", "robinhood": "robinhood", "plaid": "plaid", "brex": "brex",
  "ramp": "ramp", "gusto": "gusto", "chime": "chime", "sofi": "sofi",
  "klaviyo": "klaviyo", "samsara": "samsara", "rubrik": "rubrik", "fivetran": "fivetran",
  "toast": "toast", "squarespace": "squarespace", "fastly": "fastly", "workato": "workato",
  "cockroach labs": "cockroach-labs", "circleci": "circleci", "hex": "hex", "linear": "linear",
  "vercel": "vercel", "canva": "canva", "vanta": "vanta", "character.ai": "characterai",
  "characterai": "characterai", "elevenlabs": "elevenlabs", "wealthfront": "wealthfront",
  "discord": "discord", "cribl": "cribl", "crusoe": "crusoe-energy", "block": "block",
  "square": "block", "x": "twitter", "twitter": "twitter", "snap": "snap", "snowflake": "snowflake",
  "confluent": "confluent", "hashicorp": "hashicorp", "servicenow": "servicenow", "splunk": "splunk",
  "workday": "workday", "intuit": "intuit", "paypal": "paypal", "linkedin": "linkedin",
  "shopify": "shopify", "atlassian": "atlassian", "slack": "slack", "zoom": "zoom",
  "box": "box", "sentry": "sentry", "retool": "retool", "deel": "deel", "glean": "glean",
  "cohere": "cohere", "applied intuition": "applied-intuition", "flexport": "flexport",
  "benchling": "benchling", "netlify": "netlify", "whoop": "whoop"
};

function cleanCompanyName(name) {
  return String(name || "").replace(/\b(inc\.?|llc\.?|corp\.?|ltd\.?|co\.?|technologies|technology)\b/gi, "").replace(/\s+/g, " ").trim();
}

function buildLevelsUrl(company) {
  const raw = String(company || "").trim();
  const key = raw.toLowerCase();
  const cleanKey = cleanCompanyName(raw).toLowerCase();
  const slug = LEVELS_SLUGS[key] || LEVELS_SLUGS[cleanKey];
  if (slug) return `https://www.levels.fyi/companies/${slug}/salaries/software-engineer`;
  return `https://www.levels.fyi/t/software-engineer?search=${encodeURIComponent(cleanCompanyName(raw) || raw)}`;
}

function buildH1bUrl(company) {
  const q = cleanCompanyName(company) || String(company || "").trim();
  return `https://h1bdata.info/index.php?em=${encodeURIComponent(q)}&job=&city=&year=All+Years`;
}

async function loadDescription(id) {
  if (descCache.has(id)) return descCache.get(id);
  try {
    const res = await fetch(`/api/job/${encodeURIComponent(id)}`);
    if (!res.ok) return "";
    const d = await res.json();
    descCache.set(id, d.description || "");
    return d.description || "";
  } catch { return ""; }
}
const $ = (id) => document.getElementById(id);
const fmtK = (n) => (!n || n <= 0) ? "—" : (n >= 1000 ? `$${Math.round(n / 1000)}k` : `$${n}`);
const esc = (s) => String(s ?? "").replace(/[&<>"']/g, m => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[m]));

function timeAgo(ts) {
  if (!ts) return "";
  const s = Math.max(0, Math.floor((Date.now() - ts) / 1000));
  if (s < 3600) return `${Math.max(1, Math.floor(s / 60))}m ago`;
  if (s < 86400) return `${Math.floor(s / 3600)}h ago`;
  const d = Math.floor(s / 86400);
  if (d < 30) return `${d}d ago`;
  return `${Math.floor(d / 30)}mo ago`;
}

function initTheme() {
  const saved = localStorage.getItem("radar-theme") || "dark";
  document.documentElement.setAttribute("data-theme", saved);
  $("themeBtn").textContent = saved === "light" ? "☾" : "☀";
}

function toggleTheme() {
  const cur = document.documentElement.getAttribute("data-theme") || "dark";
  const next = cur === "dark" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", next);
  localStorage.setItem("radar-theme", next);
  $("themeBtn").textContent = next === "light" ? "☾" : "☀";
}

async function fetchData() {
  const res = await fetch("/api/jobs");
  const data = await res.json();
  state.leads = data.leads || [];
  state.benchmarks = data.benchmarks || null;
  state.taste = data.taste || null;
  state.scan = data.scan || null;
  state.userState = data.userState || state.userState;
  renderAll();
  if (state.scan?.scanning) {
    setTimeout(fetchData, 2000);
  }
}

async function persistUserState() {
  await fetch("/api/state", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(state.userState)
  });
}

async function markViewed(id, rerender = false) {
  if (!id) return;
  if (!state.userState.viewed) state.userState.viewed = {};
  if (!state.userState.viewed[id]) {
    state.userState.viewed[id] = Date.now();
    await persistUserState();
    if (rerender) renderAll();
  }
}

const COMPANY_DOMAINS = {
  "stripe": "stripe.com", "anthropic": "anthropic.com", "openai": "openai.com",
  "figma": "figma.com", "discord": "discord.com", "cloudflare": "cloudflare.com",
  "databricks": "databricks.com", "coinbase": "coinbase.com", "scale ai": "scale.com",
  "airbnb": "airbnb.com", "brex": "brex.com", "doordash": "doordash.com",
  "robinhood": "robinhood.com", "vercel": "vercel.com", "instacart": "instacart.com",
  "lyft": "lyft.com", "pinterest": "pinterest.com", "reddit": "reddit.com",
  "roblox": "roblox.com", "airtable": "airtable.com", "dropbox": "dropbox.com",
  "gitlab": "gitlab.com", "gusto": "gusto.com", "chime": "chime.com",
  "samsara": "samsara.com", "datadog": "datadoghq.com", "okta": "okta.com",
  "mongodb": "mongodb.com", "elastic": "elastic.co", "cockroach labs": "cockroachlabs.com",
  "confluent": "confluent.io", "hashicorp": "hashicorp.com", "twilio": "twilio.com",
  "asana": "asana.com", "duolingo": "duolingo.com", "affirm": "affirm.com",
  "sofi": "sofi.com", "block": "block.xyz", "intercom": "intercom.com",
  "crowdstrike": "crowdstrike.com", "zscaler": "zscaler.com", "rubrik": "rubrik.com",
  "anduril": "anduril.com", "waymo": "waymo.com", "rivian": "rivian.com",
  "toast": "pos.toasttab.com", "klaviyo": "klaviyo.com", "hubspot": "hubspot.com",
  "canva": "canva.com", "linear": "linear.app", "ramp": "ramp.com",
  "notion": "notion.so", "retool": "retool.com", "elevenlabs": "elevenlabs.io",
  "perplexity": "perplexity.ai", "modal": "modal.com", "posthog": "posthog.com",
  "supabase": "supabase.com", "deel": "deel.com", "vanta": "vanta.com",
  "cursor": "cursor.com", "cohere": "cohere.com", "hex": "hex.tech",
  "plaid": "plaid.com", "palantir": "palantir.com", "spotify": "spotify.com",
  "sentry": "sentry.io", "grafana labs": "grafana.com", "tailscale": "tailscale.com",
  "replit": "replit.com", "wiz": "wiz.io", "snyk": "snyk.io",
  "rippling": "rippling.com", "webflow": "webflow.com", "mercury": "mercury.com",
  "netflix": "netflix.com", "betterhelp": "betterhelp.com", "quora": "quora.com",
  "langchain": "langchain.com", "pinecone": "pinecone.io", "together ai": "together.ai",
  "weights & biases": "wandb.ai", "mistral ai": "mistral.ai", "zoox": "zoox.com",
  "dbt labs": "getdbt.com", "temporal": "temporal.io", "planetscale": "planetscale.com",
  "amazon": "amazon.com", "microsoft": "microsoft.com",
  "nvidia": "nvidia.com", "salesforce": "salesforce.com", "adobe": "adobe.com"
};

function companyLogoUrl(company) {
  if (!company) return "";
  const low = company.trim().toLowerCase();
  const domain = COMPANY_DOMAINS[low] || (low.replace(/[^a-z0-9]/g, "") + ".com");
  return `https://www.google.com/s2/favicons?domain=${encodeURIComponent(domain)}&sz=64`;
}

function logoImg(company, cls = "co-logo") {
  const url = companyLogoUrl(company);
  if (!url) return "";
  return `<img class="${cls}" src="${url}" alt="" loading="lazy" onerror="this.style.display='none'" />`;
}

function getFilteredLeads() {
  const q = state.query.trim().toLowerCase();
  const list = state.leads.filter(l => {
    if (state.userState.hidden?.[l.id]) return false;
    const isViewed = !!state.userState.viewed?.[l.id];
    const viewingViewed = state.view === "feed" && state.mode === "viewed";
    if (state.view === "feed" && !viewingViewed && isViewed && l.id !== state.selectedId) return false;
    if (viewingViewed && !isViewed) return false;
    if (state.view === "saved" && !state.userState.saved?.[l.id]) return false;
    if (state.view === "feed") {
      if (state.mode === "foryou") {
        if (!l.forYou) return false;
      } else if (state.mode === "justposted") {
        if (!l.isJustPosted) return false;
        if (l.type === "gig" && (l.roleTrack || "core") === "excluded") return false;
      } else if (state.mode === "bounty") {
        if (l.type !== "bounty" && l.type !== "oss") return false;
      }
    }
    if (l.type === "gig") {
      const tr = l.roleTrack || "core";
      if (state.track === "core_swe" && tr === "excluded") return false;
      if (state.track !== "all" && state.track !== "core_swe" && tr !== state.track) return false;
    }
    if (state.level !== "all" && (l.roleLevel || "regular") !== state.level) return false;
    if (state.toggles.fresh14 && (!l.postedAt || (Date.now() - l.postedAt) > 14 * 86400000)) return false;
    if (state.toggles.usOnly && !l.usExplicit) return false;
    if (state.toggles.remoteOnly && !l.isRemote) return false;
    if (state.toggles.fullTime && l.employmentType !== "full") return false;
    if (state.toggles.partTime && l.employmentType !== "part") return false;
    if (state.toggles.equityBonus && !(l.annualBonus || l.signOnBonus || l.equityInfo)) return false;
    if (state.toggles.paidOnly && l.baseMid < 30000) return false;
    if (state.minPay > 0 && l.baseMid < state.minPay) return false;
    if (q) {
      const hay = `${l.title} ${l.company} ${l.source} ${l.meta} ${(l.techStack || []).join(" ")} ${l.snippet}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  list.sort((a, b) => {
    if (state.sort === "tc") return (b.totalCompEst || b.baseMid) - (a.totalCompEst || a.baseMid);
    if (state.sort === "base") return b.baseMid - a.baseMid;
    if (state.sort === "recent") return (b.postedAt || 0) - (a.postedAt || 0);
    return (b.score - a.score) || ((b.totalCompEst || 0) - (a.totalCompEst || 0));
  });

  // Company Diversity Interleaving: max 2 consecutive rows per company when not searching
  if (!q && state.view === "feed" && list.length > 4) {
    return diversifyByCompany(list, 2);
  }
  return list;
}

function diversifyByCompany(list, maxRun) {
  const out = [];
  const deferred = [];
  let lastCo = "";
  let run = 0;
  for (const item of list) {
    const co = (item.company || item.source || "").toLowerCase();
    if (co && co === lastCo && run >= maxRun) {
      deferred.push(item);
    } else {
      out.push(item);
      if (co === lastCo) run++;
      else { lastCo = co; run = 1; }
    }
  }
  // Interleave deferred items cleanly at the end in round-robin passes
  const byCo = new Map();
  for (const d of deferred) {
    const k = (d.company || d.source || "").toLowerCase();
    if (!byCo.has(k)) byCo.set(k, []);
    byCo.get(k).push(d);
  }
  let added = true;
  while (added) {
    added = false;
    for (const arr of byCo.values()) {
      if (arr.length > 0) { out.push(arr.shift()); added = true; }
    }
  }
  return out;
}

function resumeGapFor(l) {
  const res = (state.userState.resumeText || "").toLowerCase();
  if (!res.trim() || !l.techStack?.length) return null;
  const have = [], missing = [];
  for (const sk of l.techStack) {
    if (res.includes(sk.toLowerCase())) have.push(sk);
    else missing.push(sk);
  }
  const pct = Math.round((have.length * 100) / l.techStack.length);
  return { have, missing, pct };
}

function getUserBench() {
  if (!state.benchmarks) return { medianBase: 185000, medianTc: 235000, p25Base: 150000, p75Base: 220000, nBase: 0, nTc: 0, userYoe: 5, userStartYear: 2021 };
  const b = state.benchmarks;
  const st = b.yoeStats[b.userBucket] || b.yoeStats[1];
  return { ...st, userYoe: b.userYoe, userStartYear: b.userStartYear };
}

function renderAll() {
  // Status & scan bar
  const s = state.scan;
  $("scanBar").classList.toggle("hidden", !s?.scanning);
  const savedCnt = Object.keys(state.userState.saved || {}).length;
  const viewedCnt = Object.keys(state.userState.viewed || {}).length;
  const dailyQ = getDailyQueue();
  $("savedCount").textContent = String(savedCnt);
  $("viewedCount").textContent = String(viewedCnt);
  if ($("dailyCount")) $("dailyCount").textContent = String(dailyQ.length);
  const tasteNote = (state.taste && (state.taste.saves + state.taste.passes) > 0)
    ? ` · ✦ Taste Engine (${state.taste.saves} saves, ${state.taste.passes} passes)`
    : "";
  $("statusText").textContent = s?.scanning
    ? `${state.leads.length.toLocaleString()} live USD leads · scanning (${s.completedPacks}/${s.totalPacks})…`
    : `${state.leads.length.toLocaleString()} live USD leads${tasteNote}`;

  const isDaily = state.view === "daily";
  const isInsights = state.view === "insights";
  const isOffers = state.view === "offers";
  $("dailyView").classList.toggle("hidden", !isDaily);
  $("splitView").classList.toggle("hidden", isDaily || isInsights || isOffers);
  $("filterBar").classList.toggle("hidden", isDaily || isInsights || isOffers);
  $("insightsView").classList.toggle("hidden", !isInsights);
  $("offersView").classList.toggle("hidden", !isOffers);

  if (isDaily) renderDaily(dailyQ);
  else if (isInsights) renderInsights();
  else if (isOffers) renderOffers();
  else renderFeed();
}

function getDailyQueue() {
  const target = Math.max(0, 15 - state.dailyTriagedCount);
  if (target === 0) return [];
  const pool = state.leads.filter(l =>
    !state.userState.hidden?.[l.id]
    && !state.userState.viewed?.[l.id]
    && !state.userState.saved?.[l.id]
    && !state.dailySkipped.has(l.id)
    && l.type === "gig"
    && (l.roleTrack || "core") !== "excluded"
    && l.roleLevel !== "management"
    && l.roleLevel !== "junior"
    && !l.isStale
  );
  // Prioritize fresh + high comp + taste-boosted, max 1 per company so every card is distinct
  pool.sort((a, b) => {
    const aFresh = a.postedAt && (Date.now() - a.postedAt) <= 14 * 86400000 ? 12 : 0;
    const bFresh = b.postedAt && (Date.now() - b.postedAt) <= 14 * 86400000 ? 12 : 0;
    const aPay = a.baseMid >= 180000 ? 10 : (a.baseMid >= 140000 ? 5 : 0);
    const bPay = b.baseMid >= 180000 ? 10 : (b.baseMid >= 140000 ? 5 : 0);
    return ((b.score + bFresh + bPay) - (a.score + aFresh + aPay)) || ((b.totalCompEst || 0) - (a.totalCompEst || 0));
  });
  const out = [];
  const seenCo = new Set();
  for (const l of pool) {
    const co = (l.company || l.source || "").toLowerCase();
    if (seenCo.has(co)) continue;
    seenCo.add(co);
    out.push(l);
    if (out.length >= target) break;
  }
  return out;
}

function renderDaily(queue) {
  const done = Math.min(15, state.dailyTriagedCount);
  const pct = Math.round((done / 15) * 100);
  const tasteTxt = (state.taste && (state.taste.saves + state.taste.passes) > 0)
    ? `✦ Taste Engine: boosting ${(state.taste.topLiked || []).join(", ") || "your saves"}`
    : "Save or Pass roles — the Taste Engine learns your preferences automatically";

  if (!queue.length) {
    $("dailyView").innerHTML = `
      <div class="triage-head">
        <div class="eyebrow">DAILY 15 · TRIAGE COMPLETE</div>
        <div class="muted">${done} / 15 triaged</div>
      </div>
      <div class="triage-progress"><div class="triage-progress-fill" style="width:100%"></div></div>
      <div class="inbox-zero">
        <div class="eyebrow" style="color:var(--green)">✦ INBOX ZERO</div>
        <h2>You cleared today's 15 drops.</h2>
        <p class="muted" style="margin-bottom:18px">${esc(tasteTxt)}</p>
        <div style="display:flex;gap:10px;justify-content:center">
          <button id="dailyResetBtn" class="btn-primary">Load 15 More Drops</button>
          <button id="dailyToPipeBtn" class="btn-ghost">Open Pipeline</button>
        </div>
      </div>
    `;
    $("dailyResetBtn").onclick = () => { state.dailyTriagedCount = 0; state.dailySkipped.clear(); renderAll(); };
    $("dailyToPipeBtn").onclick = () => {
      state.view = "saved";
      document.querySelectorAll(".nav-tab").forEach(t => t.classList.toggle("active", t.dataset.view === "saved"));
      renderAll();
    };
    return;
  }

  const l = queue[0];
  const bench = getUserBench();
  const baseDiff = l.baseMid >= 45000 ? Math.round(((l.baseMid - bench.medianBase) * 100) / bench.medianBase) : null;
  const pills = [
    ...(l.highlights || []).map(h => `<span class="signal-pill">✦ ${esc(h)}</span>`),
    ...(l.tasteDelta > 0 ? [`<span class="taste-pill">✦ Taste +${l.tasteDelta}</span>`] : []),
    ...(l.redFlags || []).map(f => `<span class="flag-pill">⚠ ${esc(f)}</span>`)
  ].join("");

  $("dailyView").innerHTML = `
    <div class="triage-head">
      <div class="eyebrow">DAILY 15 · DROP ${done + 1} OF 15</div>
      <div class="muted">${esc(tasteTxt)}</div>
    </div>
    <div class="triage-progress"><div class="triage-progress-fill" style="width:${pct}%"></div></div>
    <div class="triage-card">
      <div class="detail-head-row">
        ${logoImg(l.company || l.source, "co-logo-lg")}
        <div class="eyebrow">${esc((l.company || l.source).toUpperCase())}${l.postedAt ? ` · ${timeAgo(l.postedAt).toUpperCase()}` : ""} · MATCH ${l.score}%</div>
      </div>
      <h1 class="detail-title" style="margin-top:6px">${esc(l.title)}</h1>
      <div class="detail-loc">${esc(l.meta || (l.isRemote ? "Remote" : ""))}</div>

      <div class="hero-strip" style="margin-top:14px">
        <div class="hero-cell">
          <span class="eyebrow">BASE SALARY</span>
          <span class="hero-val">${esc(l.payText || (l.baseMid ? fmtK(l.baseMid) : "Not listed"))}</span>
        </div>
        <div class="hero-cell">
          <span class="eyebrow">EST. TOTAL COMP</span>
          <span class="hero-val amber">${l.totalCompEst >= 50000 ? `~${fmtK(l.totalCompEst)}/yr` : "—"}</span>
        </div>
        ${baseDiff !== null ? `
          <div class="hero-cell">
            <span class="eyebrow">VS ${bench.userYoe}Y MEDIAN</span>
            <span class="hero-val ${baseDiff >= 5 ? "green" : baseDiff <= -10 ? "red" : ""}">${baseDiff >= 0 ? "+" : ""}${baseDiff}%</span>
          </div>
        ` : ""}
      </div>

      ${pills ? `<div class="pill-row">${pills}</div>` : ""}

      <div class="real-talk-box">
        <div class="eyebrow" style="margin-bottom:4px">WHAT YOU'LL BUILD (REAL TALK)</div>
        ${esc(l.realTalk || l.snippet || "Open posting for full details.")}
      </div>

      ${l.techStack?.length ? `<div class="muted" style="font-size:12px">Stack: ${esc(l.techStack.join(" · "))}</div>` : ""}

      <div class="triage-actions">
        <button id="triPassBtn" class="triage-btn pass">✕ Pass (X)</button>
        <button id="triSaveBtn" class="triage-btn save">★ Save (S)</button>
        <a id="triApplyBtn" class="triage-btn apply" href="${esc(safeUrl(l.url))}" target="_blank" rel="noopener">↗ Open &amp; Apply (O)</a>
        <button id="triSkipBtn" class="triage-btn">Skip →</button>
      </div>
      <div class="verify-links" style="margin-top:14px">
        <a class="verify-link" href="${buildLevelsUrl(l.company)}" target="_blank" rel="noopener">Levels.fyi ↗</a>
        <a class="verify-link" href="${buildH1bUrl(l.company)}" target="_blank" rel="noopener">H-1B Wages ↗</a>
      </div>
    </div>
  `;

  $("triPassBtn").onclick = async () => {
    state.userState.hidden[l.id] = true;
    state.dailyTriagedCount++;
    await persistUserState();
    fetchData();
  };
  $("triSaveBtn").onclick = async () => {
    state.userState.saved[l.id] = "saved";
    state.dailyTriagedCount++;
    await persistUserState();
    fetchData();
  };
  $("triApplyBtn").onclick = async () => {
    state.userState.saved[l.id] = "applied";
    if (!state.userState.appliedAt) state.userState.appliedAt = {};
    state.userState.appliedAt[l.id] = Date.now();
    state.dailyTriagedCount++;
    await persistUserState();
    fetchData();
  };
  $("triSkipBtn").onclick = () => {
    state.dailySkipped.add(l.id);
    renderAll();
  };
}

function renderFeed() {
  // Momentum Pipeline Strip when in Pipeline (Saved) view
  const momEl = $("momentumStrip");
  if (momEl) {
    if (state.view === "saved") {
      const stages = Object.entries(state.userState.saved || {});
      const nSaved = stages.filter(([, s]) => s === "saved").length;
      const nApplied = stages.filter(([, s]) => s === "applied").length;
      const nInt = stages.filter(([, s]) => s === "interview").length;
      const weekAgo = Date.now() - 7 * 86400000;
      const appEntries = Object.entries(state.userState.appliedAt || {});
      const weekApps = appEntries.filter(([, ts]) => ts >= weekAgo).length;
      const dueFollow = stages.filter(([id, s]) => s === "applied" && state.userState.appliedAt?.[id] && (Date.now() - state.userState.appliedAt[id]) >= 7 * 86400000).length;
      momEl.classList.remove("hidden");
      momEl.innerHTML = `
        <div class="mom-cell"><div class="mom-val">${nSaved}</div><div class="mom-lbl">Saved</div></div>
        <div class="mom-cell"><div class="mom-val amber">${nApplied}</div><div class="mom-lbl">Applied</div></div>
        <div class="mom-cell"><div class="mom-val green">${nInt}</div><div class="mom-lbl">Interviews</div></div>
        <div class="mom-cell" style="display:flex;align-items:center;justify-content:flex-end;gap:8px">
          <button id="openOffersBtn" class="btn-ghost" style="padding:5px 10px;font-size:12px">Offers</button>
          <a class="btn-ghost" href="/api/export.csv" style="padding:5px 10px;font-size:12px;text-decoration:none">CSV</a>
        </div>
      `;
      if ($("openOffersBtn")) {
        $("openOffersBtn").onclick = () => {
          state.view = "offers";
          renderAll();
        };
      }
    } else {
      momEl.classList.add("hidden");
    }
  }

  const filtered = getFilteredLeads();
  const bench = getUserBench();

  // Group into Company Accordions in feed mode (zero repeated companies!)
  const useAccordion = state.view === "feed" && state.mode !== "bounty" && state.mode !== "viewed";
  const renderRowHtml = (l) => {
    const baseStr = l.baseMid >= 30000
      ? (l.payMin && l.payMax > l.payMin ? `$${Math.round(l.payMin / 1000)}k–${Math.round(l.payMax / 1000)}k` : fmtK(l.baseMid))
      : (l.payText || "—");
    const stage = state.userState.saved?.[l.id];
    const stageBadge = stage ? `<span class="stage-tag">${esc(stage)}</span>` : "";
    const subBits = [
      l.isRemote ? "Remote" : (l.usExplicit ? "US" : ""),
      l.postedAt ? timeAgo(l.postedAt) : "",
      ...(l.techStack || []).slice(0, 3)
    ].filter(Boolean).join(" · ");

    return `
      <div class="job-row ${l.id === state.selectedId ? "selected" : ""}" data-id="${esc(l.id)}">
        <div>
          <div class="row-meta">
            ${logoImg(l.company || l.source, "co-logo")}
            <span>${esc(l.company || l.source)}</span>
            ${stageBadge}
          </div>
          <div class="row-title">${esc(l.title)}</div>
          <div class="row-sub">${esc(subBits)}</div>
        </div>
        <div class="row-pay">${esc(baseStr)}</div>
        <div class="row-score">${l.score}%</div>
      </div>
    `;
  };

  if (!state.selectedId && filtered.length > 0) state.selectedId = filtered[0].id;
  const selectedLead = filtered.find(l => l.id === state.selectedId) || filtered[0] || null;
  if (selectedLead) state.selectedId = selectedLead.id;

  if (filtered.length === 0) {
    $("jobList").innerHTML = `<div class="empty-detail"><div class="eyebrow">NO MATCHES</div><p class="muted">Try switching to All or clearing search.</p></div>`;
    $("showingCount").textContent = "0 matching opportunities";
    $("loadMoreBtn").classList.add("hidden");
  } else if (useAccordion) {
    const groups = new Map();
    for (const l of filtered) {
      const co = l.company || l.source || "Other";
      const k = co.toLowerCase();
      if (!groups.has(k)) groups.set(k, { key: k, name: co, items: [] });
      groups.get(k).items.push(l);
    }
    const groupArr = [...groups.values()];
    const gSlice = groupArr.slice(0, state.limit);
    $("jobList").innerHTML = gSlice.map(g => {
      if (g.items.length === 1) return renderRowHtml(g.items[0]);
      const isOpen = state.expandedCos.has(g.key);
      const maxBase = Math.max(...g.items.map(x => x.baseMid || 0));
      const newCnt = g.items.filter(x => x.isJustPosted).length;
      const topScore = Math.max(...g.items.map(x => x.score || 0));
      const previewTitles = g.items.slice(0, 2).map(x => x.title).join(" · ");
      return `
        <div class="co-group">
          <div class="co-acc-head ${isOpen ? "open" : ""}" data-co="${esc(g.key)}">
            <div>
              <div class="co-acc-title">
                <span class="co-acc-chev">▸</span>
                ${logoImg(g.name, "co-logo")}
                <span>${esc(g.name)}</span>
                <span class="co-acc-count">${g.items.length}${newCnt > 0 ? ` · ${newCnt} new` : ""}</span>
              </div>
              <div class="row-sub" style="margin-top:3px;padding-left:20px">${esc(previewTitles)}</div>
            </div>
            <div class="row-pay">${maxBase >= 45000 ? `≤ ${fmtK(maxBase)}` : "—"}</div>
            <div class="row-score">${topScore}%</div>
          </div>
          ${isOpen ? `<div class="co-acc-children">${g.items.map(renderRowHtml).join("")}</div>` : ""}
        </div>
      `;
    }).join("");

    $("showingCount").textContent = `${groupArr.length.toLocaleString()} companies (${filtered.length.toLocaleString()} matching roles)`;
    $("loadMoreBtn").classList.toggle("hidden", groupArr.length <= state.limit);

    document.querySelectorAll(".co-acc-head").forEach(el => {
      el.addEventListener("click", () => {
        const k = el.dataset.co;
        if (state.expandedCos.has(k)) state.expandedCos.delete(k);
        else state.expandedCos.add(k);
        renderFeed();
      });
    });
  } else {
    const slice = filtered.slice(0, state.limit);
    $("jobList").innerHTML = slice.map(renderRowHtml).join("");
    $("showingCount").textContent = `Showing ${slice.length} of ${filtered.length.toLocaleString()} matching opportunities`;
    $("loadMoreBtn").classList.toggle("hidden", filtered.length <= state.limit);
  }

  document.querySelectorAll(".job-row").forEach(el => {
    el.addEventListener("click", async () => {
      const prevId = state.selectedId;
      const nextId = el.dataset.id;
      if (state.view === "feed" && prevId && prevId !== nextId) {
        await markViewed(prevId, false);
      }
      state.selectedId = nextId;
      renderAll();
    });
  });

  renderDetail(selectedLead);
}

function renderDetail(l) {
  if (!l) {
    $("detailPane").innerHTML = `<div class="empty-detail"><div class="eyebrow">SELECT AN OPPORTUNITY</div></div>`;
    return;
  }
  const b = state.benchmarks;
  const bench = getUserBench();
  const y = l.minYoe >= 0 ? l.minYoe : 3;
  const roleBucket = y <= 2 ? 0 : y <= 5 ? 1 : y <= 8 ? 2 : 3;
  const rStat = b?.yoeStats?.[roleBucket] || bench;
  const stage = state.userState.saved?.[l.id] || "";
  const note = state.userState.notes?.[l.id] || "";

  const baseDiff = l.baseMid >= 40000 ? Math.round(((l.baseMid - bench.medianBase) * 100) / bench.medianBase) : null;
  const tcDiff = l.totalCompEst >= 50000 ? Math.round(((l.totalCompEst - bench.medianTc) * 100) / bench.medianTc) : null;

  const levelsUrl = buildLevelsUrl(l.company);
  const h1bUrl = buildH1bUrl(l.company);

  const yoeFit = (() => {
    const u = bench.userYoe;
    if (l.minYoe < 0) return `Mid-Senior fit (You: ${u} yrs since ${bench.userStartYear})`;
    if (u >= l.minYoe && u <= Math.max(l.maxYoe, l.minYoe + 2)) return `Strong fit · Asks ${l.minYoe}–${Math.max(l.maxYoe, l.minYoe + 2)} yrs (You: ${u} yrs)`;
    if (u < l.minYoe) return `${l.minYoe - u <= 2 ? "Slight stretch" : "Stretch"} · Asks ${l.minYoe}+ yrs (You: ${u} yrs)`;
    return `Overqualified · Asks ${l.minYoe}–${l.maxYoe} yrs (You: ${u} yrs)`;
  })();

  const workArr = [
    l.isRemote ? "Remote" : "On-site / Hybrid",
    l.usExplicit ? "US" : (l.usEligible ? "US-Eligible" : ""),
    l.employmentType === "full" ? "Full-Time" : (l.employmentType === "part" ? "Part-Time / Contract" : "")
  ].filter(Boolean).join(" · ");

  $("detailPane").innerHTML = `
    <div class="detail-head-row">
      ${logoImg(l.company || l.source, "co-logo-lg")}
      <div class="eyebrow">${esc((l.company || l.source).toUpperCase())}${l.postedAt ? ` · ${timeAgo(l.postedAt).toUpperCase()}` : ""} · MATCH ${l.score}%</div>
    </div>
    <h1 class="detail-title">${esc(l.title)}</h1>
    <div class="detail-loc">${esc(l.meta || workArr)}</div>

    <div class="hero-strip">
      <div class="hero-cell">
        <span class="eyebrow">BASE SALARY</span>
        <span class="hero-val">${esc(l.payText || (l.baseMid ? fmtK(l.baseMid) : "Not listed"))}</span>
      </div>
      <div class="hero-cell">
        <span class="eyebrow">EST. TOTAL COMP</span>
        <span class="hero-val amber">${l.totalCompEst >= 50000 ? `~${fmtK(l.totalCompEst)}/yr` : "—"}</span>
      </div>
      ${baseDiff !== null ? `
        <div class="hero-cell">
          <span class="eyebrow">VS ${bench.userYoe}Y MEDIAN</span>
          <span class="hero-val ${baseDiff >= 5 ? "green" : baseDiff <= -10 ? "red" : ""}">${baseDiff >= 0 ? "+" : ""}${baseDiff}%</span>
        </div>
      ` : ""}
    </div>

    ${(() => {
      const pills = [
        ...(l.highlights || []).map(h => `<span class="signal-pill">${esc(h)}</span>`),
        ...(l.tasteDelta > 0 ? [`<span class="taste-pill">Taste +${l.tasteDelta}</span>`] : []),
        ...(l.redFlags || []).map(f => `<span class="flag-pill">${esc(f)}</span>`)
      ].join("");
      return pills ? `<div class="pill-row">${pills}</div>` : "";
    })()}

    ${l.realTalk ? `
      <div class="real-talk-box">
        <div class="eyebrow" style="margin-bottom:4px">WHAT YOU'LL BUILD</div>
        ${esc(l.realTalk)}
      </div>
    ` : ""}

    <div class="detail-actions">
      <a id="openOppLink" class="btn-primary" href="${esc(safeUrl(l.url))}" target="_blank" rel="noopener">Apply ↗</a>
      ${state.userState.viewed?.[l.id]
        ? `<button id="toggleViewBtn" class="btn-ghost">Restore</button>`
        : `<button id="toggleViewBtn" class="btn-ghost">Viewed (v)</button>`}
      <button id="copyUrlBtn" class="btn-ghost">Copy</button>
      <button id="hideLeadBtn" class="btn-ghost">Pass (x)</button>
    </div>

    <div class="stage-bar">
      ${["saved", "applied", "interview"].map(st => `
        <button class="stage-btn ${stage === st ? "active" : ""}" data-stage="${st}">
          ${st[0].toUpperCase() + st.slice(1)}
        </button>
      `).join("")}
    </div>

    <details class="detail-drawer">
      <summary>Comp Details &amp; ${bench.userYoe}y Benchmark</summary>
      <div class="detail-drawer-body">
        <div class="spec-table">
          ${l.annualBonus ? `<div class="spec-row"><span class="spec-k">Bonus</span><span class="spec-v">${esc(l.annualBonus)}</span></div>` : ""}
          ${l.signOnBonus ? `<div class="spec-row"><span class="spec-k">Sign-On</span><span class="spec-v">${esc(l.signOnBonus)}</span></div>` : ""}
          ${l.equityInfo ? `<div class="spec-row"><span class="spec-k">Equity / RSUs</span><span class="spec-v">${esc(l.equityInfo)}</span></div>` : ""}
          ${l.perksInfo ? `<div class="spec-row"><span class="spec-k">Perks</span><span class="spec-v muted">${esc(l.perksInfo)}</span></div>` : ""}
          <div class="spec-row"><span class="spec-k">Experience Fit</span><span class="spec-v">${esc(yoeFit)}</span></div>
          <div class="spec-row"><span class="spec-k">Tier P25–P75 (${esc(rStat.label)}, n=${rStat.nBase})</span><span class="spec-v muted">${fmtK(rStat.p25Base)}–${fmtK(rStat.p75Base)} · med ${fmtK(rStat.medianBase)}</span></div>
          ${l.techStack?.length ? `<div class="spec-row"><span class="spec-k">Stack</span><span class="spec-v muted">${esc(l.techStack.join(" · "))}</span></div>` : ""}
          ${(() => {
            const gap = resumeGapFor(l);
            if (!gap) return "";
            const missStr = gap.missing.length ? `Missing: ${gap.missing.join(", ")}` : "All stack keywords matched";
            return `<div class="spec-row"><span class="spec-k">Resume Match (${gap.pct}%)</span><span class="spec-v ${gap.missing.length ? "amber" : "green"}">${esc(missStr)}</span></div>`;
          })()}
        </div>
        ${l.company ? `
          <div class="verify-links" style="margin-top:10px">
            <a class="verify-link" href="${levelsUrl}" target="_blank" rel="noopener">Levels.fyi ↗</a>
            <a class="verify-link" href="${h1bUrl}" target="_blank" rel="noopener">H-1B Filings ↗</a>
          </div>
        ` : ""}
      </div>
    </details>

    <details class="detail-drawer">
      <summary>AI Resume Tailor &amp; Recruiter DM</summary>
      <div class="detail-drawer-body">
        <div class="verify-links">
          <button id="aiBulletsBtn" class="verify-link">Tailor 3 Resume Bullets</button>
          <button id="aiDmBtn" class="verify-link">Draft Recruiter DM</button>
          <button id="aiCopyBtn" class="verify-link hidden">Copy Draft</button>
        </div>
        <div id="aiOutBox" class="ai-output hidden"></div>
      </div>
    </details>

    <details class="detail-drawer" ${note ? "open" : ""}>
      <summary>Notes</summary>
      <div class="detail-drawer-body">
        <textarea id="noteInput" class="notes-box" placeholder="Add referral, follow-up date, or interview notes…">${esc(note)}</textarea>
      </div>
    </details>

    <details class="detail-drawer" open>
      <summary>Full Description</summary>
      <div class="detail-drawer-body">
        <div id="descBody" class="desc-body">${esc(descCache.get(l.id) || l.snippet || "Loading…")}</div>
      </div>
    </details>
  `;

  if (!descCache.has(l.id)) {
    const targetId = l.id;
    loadDescription(targetId).then(full => {
      if (state.selectedId === targetId && full) {
        const el = $("descBody");
        if (el) el.textContent = full;
      }
    });
  }

  // Non-blocking live link check: auto-purges confirmed 404/410 postings
  const applyLiveStatus = (res) => {
    const linkEl = $("openOppLink");
    if (!linkEl || state.selectedId !== l.id) return;
    if (res && res.dead) {
      linkEl.textContent = "✕ Posting Closed (404) — Removed";
      linkEl.style.opacity = "0.6";
      state.leads = state.leads.filter(x => x.id !== l.id);
    }
  };
  if (linkCheckCache.has(l.id)) {
    applyLiveStatus(linkCheckCache.get(l.id));
  } else {
    const checkId = l.id;
    fetch(`/api/check-url?id=${encodeURIComponent(checkId)}&url=${encodeURIComponent(safeUrl(l.url))}`)
      .then(r => r.json())
      .then(d => { linkCheckCache.set(checkId, d); applyLiveStatus(d); })
      .catch(() => {});
  }

  $("openOppLink").onclick = () => { markViewed(l.id, false); };
  $("toggleViewBtn").onclick = async () => {
    if (!state.userState.viewed) state.userState.viewed = {};
    if (state.userState.viewed[l.id]) {
      delete state.userState.viewed[l.id];
    } else {
      state.userState.viewed[l.id] = Date.now();
      state.selectedId = null;
    }
    await persistUserState();
    renderAll();
  };
  $("copyUrlBtn").onclick = async () => {
    await navigator.clipboard?.writeText(safeUrl(l.url));
    $("copyUrlBtn").textContent = "Copied ✓";
    setTimeout(() => { if ($("copyUrlBtn")) $("copyUrlBtn").textContent = "Copy Link"; }, 1400);
  };
  $("hideLeadBtn").onclick = async () => {
    state.userState.hidden[l.id] = true;
    await persistUserState();
    state.selectedId = null;
    renderAll();
  };
  const runAiTailor = async (mode) => {
    const out = $("aiOutBox");
    out.classList.remove("hidden");
    out.textContent = mode === "dm" ? "Drafting recruiter note…" : "Tailoring 3 resume bullets…";
    try {
      const res = await fetch("/api/ai-tailor", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ id: l.id, mode })
      });
      const d = await res.json();
      out.textContent = d.text || d.error || "Could not generate draft.";
      $("aiCopyBtn").classList.remove("hidden");
    } catch { out.textContent = "Error generating draft."; }
  };
  $("aiBulletsBtn").onclick = () => runAiTailor("bullets");
  $("aiDmBtn").onclick = () => runAiTailor("dm");
  $("aiCopyBtn").onclick = async () => {
    await navigator.clipboard?.writeText($("aiOutBox").textContent);
    $("aiCopyBtn").textContent = "Copied ✓";
    setTimeout(() => { if ($("aiCopyBtn")) $("aiCopyBtn").textContent = "Copy Draft"; }, 1400);
  };

  document.querySelectorAll(".stage-btn").forEach(btn => {
    btn.onclick = async () => {
      const st = btn.dataset.stage;
      if (!state.userState.appliedAt) state.userState.appliedAt = {};
      if (state.userState.saved[l.id] === st) delete state.userState.saved[l.id];
      else {
        state.userState.saved[l.id] = st;
        if (st === "applied" && !state.userState.appliedAt[l.id]) {
          state.userState.appliedAt[l.id] = Date.now();
        }
      }
      await persistUserState();
      renderAll();
    };
  });
  let noteTimer = null;
  $("noteInput").oninput = (e) => {
    clearTimeout(noteTimer);
    noteTimer = setTimeout(async () => {
      const v = e.target.value.trim();
      if (v) state.userState.notes[l.id] = v;
      else delete state.userState.notes[l.id];
      await persistUserState();
    }, 400);
  };
}

function renderInsights() {
  const b = state.benchmarks;
  if (!b) return;
  const me = b.yoeStats[b.userBucket] || b.yoeStats[1];
  const eqPct = b.totalLeads ? Math.round((b.equityCount * 100) / b.totalLeads) : 0;

  // Company & stack counts
  const coCounts = new Map();
  const skCounts = new Map();
  for (const l of state.leads) {
    if (l.company) coCounts.set(l.company, (coCounts.get(l.company) || 0) + 1);
    for (const sk of (l.techStack || [])) skCounts.set(sk, (skCounts.get(sk) || 0) + 1);
  }
  const topCos = [...coCounts.entries()].sort((a, c) => c[1] - a[1]).slice(0, 12);
  const topSks = [...skCounts.entries()].sort((a, c) => c[1] - a[1]).slice(0, 12);
  const maxCo = topCos[0]?.[1] || 1;
  const maxSk = topSks[0]?.[1] || 1;

  $("insightsView").innerHTML = `
    <div class="eyebrow">YOUR BENCHMARK · SWE SINCE ${b.userStartYear} (${b.userYoe} YRS EXP)</div>
    <div class="insights-hero">
      <div>
        <div class="insights-big">${fmtK(me.medianBase)}</div>
        <div class="muted">${b.userYoe}y median base (P25–P75: ${fmtK(me.p25Base)}–${fmtK(me.p75Base)}, n=${me.nBase})</div>
      </div>
      <div>
        <div class="insights-big amber">~${fmtK(me.medianTc)}</div>
        <div class="muted">${b.userYoe}y median Est. TC (roles w/ equity or bonus, n=${me.nTc})</div>
      </div>
    </div>

    <div class="kpi-ledger">
      <div><div class="kpi-val">${b.totalLeads.toLocaleString()}</div><div class="faint">Live USD leads</div></div>
      <div><div class="kpi-val">${fmtK(b.medianBase)}</div><div class="faint">Overall median base</div></div>
      <div><div class="kpi-val amber">~${fmtK(b.medianTc)}</div><div class="faint">Overall median TC</div></div>
      <div><div class="kpi-val">${eqPct}%</div><div class="faint">Mention equity (${b.equityCount})</div></div>
    </div>

    <div class="spec-section">
      <div class="eyebrow">MEDIAN BASE / EST. TC BY YEARS OF EXPERIENCE (LIVE SAMPLE SIZES)</div>
      <div class="bar-list">
        ${b.yoeStats.map(y => `
          <div class="bar-row">
            <div class="bar-label">${esc(y.label)}${y.bucket === b.userBucket ? " ★ You" : ""} (n=${y.nBase})</div>
            <div class="bar-track"><div class="bar-fill ${y.bucket === b.userBucket ? "you" : ""}" style="width:${Math.min(100, Math.round((y.medianBase / 290000) * 100))}%"></div></div>
            <div class="bar-val">${fmtK(y.medianBase)} / ${fmtK(y.medianTc)}</div>
          </div>
        `).join("")}
      </div>
      <div class="meth-note">
        <strong>Verification &amp; Methodology:</strong> Base medians and P25–P75 quartiles are computed directly from live scraped USD salary ranges on official Greenhouse, Ashby HQ, Lever, Amazon, Microsoft, Netflix &amp; Workday ATS boards. Est. TC medians are computed strictly across roles reporting equity or bonus (<code>n=${me.nTc}</code> for 3–5y).
      </div>
    </div>

    ${(b.skillLift || []).length ? `
      <div class="spec-section">
        <div class="eyebrow">MARKET SIGNAL · SKILLS THAT LIFT BASE SALARY (VS ${fmtK(b.medianBase)} MEDIAN)</div>
        <div class="bar-list">
          ${b.skillLift.map(s => `
            <div class="bar-row clickable" data-jump="${esc(s.skill)}">
              <div class="bar-label">${esc(s.skill)} (n=${s.n})</div>
              <div class="bar-track"><div class="bar-fill ${s.lift > 0 ? "you" : ""}" style="width:${Math.min(100, Math.max(15, Math.round((s.medianBase / 270000) * 100)))}%"></div></div>
              <div class="bar-val ${s.lift >= 0 ? "green" : "red"}">${s.lift >= 0 ? "+" : "-"}${fmtK(Math.abs(s.lift))} (${fmtK(s.medianBase)})</div>
            </div>
          `).join("")}
        </div>
      </div>
    ` : ""}

    ${(b.hiringSurge || []).length ? `
      <div class="spec-section">
        <div class="eyebrow">MARKET SIGNAL · HIRING SURGE (MOST FRESH ROLES IN LAST 14 DAYS)</div>
        <div class="bar-list">
          ${b.hiringSurge.map(c => `
            <div class="bar-row clickable" data-jump="${esc(c.company)}">
              <div class="bar-label">${esc(c.company)}</div>
              <div class="bar-track"><div class="bar-fill" style="width:${Math.min(100, Math.round((c.fresh14 / (b.hiringSurge[0]?.fresh14 || 1)) * 100))}%"></div></div>
              <div class="bar-val">+${c.fresh14} new${c.medianBase ? ` · ${fmtK(c.medianBase)}` : ""}</div>
            </div>
          `).join("")}
        </div>
      </div>
    ` : ""}

    ${(b.outliers48h || []).length ? `
      <div class="spec-section">
        <div class="eyebrow">MARKET SIGNAL · FRESH COMP OUTLIERS (POSTED THIS WEEK)</div>
        <div class="bar-list">
          ${b.outliers48h.map(o => `
            <div class="bar-row clickable" data-jump="${esc(o.company)}">
              <div class="bar-label">${esc(o.company)} · ${esc(o.title.slice(0, 32))}</div>
              <div class="bar-track"><div class="bar-fill you" style="width:${Math.min(100, Math.round(((o.totalCompEst || o.baseMid) / 450000) * 100))}%"></div></div>
              <div class="bar-val amber">${fmtK(o.baseMid)} / ~${fmtK(o.totalCompEst || o.baseMid)}</div>
            </div>
          `).join("")}
        </div>
      </div>
    ` : ""}

    <div class="spec-section">
      <div class="eyebrow">MY RESUME (KEYWORD GAP ANALYZER)</div>
      <textarea id="resumeBox" class="notes-box" style="min-height:90px" placeholder="Paste your resume text or key skills here — every job detail view will highlight missing stack keywords automatically…">${esc(state.userState.resumeText || "")}</textarea>
    </div>

    <div class="spec-section">
      <div class="eyebrow">TOP HIRING COMPANIES (CLICK TO FILTER)</div>
      <div class="bar-list">
        ${topCos.map(([name, cnt]) => `
          <div class="bar-row clickable" data-jump="${esc(name)}">
            <div class="bar-label">${esc(name)}</div>
            <div class="bar-track"><div class="bar-fill" style="width:${Math.round((cnt / maxCo) * 100)}%"></div></div>
            <div class="bar-val">${cnt} roles</div>
          </div>
        `).join("")}
      </div>
    </div>

    <div class="spec-section">
      <div class="eyebrow">IN-DEMAND TECH STACK (CLICK TO FILTER)</div>
      <div class="bar-list">
        ${topSks.map(([sk, cnt]) => `
          <div class="bar-row clickable" data-jump="${esc(sk)}">
            <div class="bar-label">${esc(sk)}</div>
            <div class="bar-track"><div class="bar-fill" style="width:${Math.round((cnt / maxSk) * 100)}%"></div></div>
            <div class="bar-val">${cnt} roles</div>
          </div>
        `).join("")}
      </div>
    </div>
  `;

  const rBox = $("resumeBox");
  if (rBox) {
    let rt = null;
    rBox.oninput = (e) => {
      clearTimeout(rt);
      rt = setTimeout(async () => {
        state.userState.resumeText = e.target.value;
        await persistUserState();
      }, 450);
    };
  }
  document.querySelectorAll("[data-jump]").forEach(el => {
    el.onclick = () => {
      state.query = el.dataset.jump;
      $("searchInput").value = state.query;
      state.view = "feed";
      state.mode = "all";
      state.expandedCos.add(state.query.toLowerCase());
      document.querySelectorAll(".nav-tab").forEach(t => t.classList.toggle("active", t.dataset.view === "feed"));
      document.querySelectorAll(".chip[data-mode]").forEach(c => c.classList.toggle("active", c.dataset.mode === "all"));
      renderAll();
    };
  });
}

function renderOffers() {
  const offers = state.userState.offers || [];
  const calc = (o) => {
    const base = Number(o.base || 0);
    const bonus = Math.round(base * (Number(o.bonusPct || 0) / 100));
    const signOn = Number(o.signOn || 0);
    const eqYr = Math.round(Number(o.equity4yr || 0) / 4);
    return { base, bonus, signOn, eqYr, yr1: base + bonus + signOn + eqYr, avg: base + bonus + eqYr };
  };
  const bestAvg = offers.reduce((m, o) => Math.max(m, calc(o).avg), 0);

  $("offersView").innerHTML = `
    <div class="eyebrow">SIDE-BY-SIDE OFFER COMPARATOR (USD)</div>
    <p class="muted">Compare Base + Annual Bonus % + Sign-On + 4-Year RSU/Equity grant across offers.</p>
    <form id="offerForm" class="offer-form">
      <input id="ofCo" placeholder="Company & Level (e.g. Stripe L4)" required />
      <input id="ofBase" type="number" placeholder="Base ($)" required />
      <input id="ofBonus" type="number" placeholder="Bonus (%)" value="15" />
      <input id="ofSign" type="number" placeholder="Sign-On ($)" value="25000" />
      <input id="ofEq" type="number" placeholder="4-Yr Equity ($)" value="240000" />
      <button class="btn-primary" type="submit">Add Offer</button>
    </form>
    <div class="offer-grid">
      ${offers.length === 0
        ? `<div class="muted" style="padding:28px 0">No offers added yet — add 2+ offers above to compare Year 1 TC and 4-Year Annualized TC side-by-side.</div>`
        : offers.map((o, i) => {
          const c = calc(o);
          const isBest = offers.length > 1 && c.avg === bestAvg;
          return `
            <div class="offer-card">
              <div style="display:flex;justify-content:space-between;align-items:center">
                <strong>${esc(o.company)}</strong>
                ${isBest ? `<span class="stage-tag green">Top TC</span>` : ""}
              </div>
              <div class="insights-big amber" style="font-size:26px;margin:8px 0">${fmtK(c.avg)}<span class="faint" style="font-size:13px">/yr avg</span></div>
              <div class="spec-row"><span class="spec-k">Year 1 Total Comp</span><span class="spec-v green">${fmtK(c.yr1)}</span></div>
              <div class="spec-row"><span class="spec-k">Base Salary</span><span class="spec-v">${fmtK(c.base)}</span></div>
              <div class="spec-row"><span class="spec-k">Annual Bonus (${o.bonusPct || 0}%)</span><span class="spec-v">${fmtK(c.bonus)}</span></div>
              <div class="spec-row"><span class="spec-k">Sign-On (Yr 1)</span><span class="spec-v">${fmtK(c.signOn)}</span></div>
              <div class="spec-row"><span class="spec-k">Equity / Yr (4-yr)</span><span class="spec-v">${fmtK(c.eqYr)}</span></div>
              <button class="btn-ghost" data-del-offer="${i}" style="margin-top:10px;width:100%">Remove</button>
            </div>
          `;
        }).join("")}
    </div>
  `;

  $("offerForm").onsubmit = async (e) => {
    e.preventDefault();
    if (!Array.isArray(state.userState.offers)) state.userState.offers = [];
    state.userState.offers.push({
      company: $("ofCo").value.trim(),
      base: Number($("ofBase").value || 0),
      bonusPct: Number($("ofBonus").value || 0),
      signOn: Number($("ofSign").value || 0),
      equity4yr: Number($("ofEq").value || 0)
    });
    await persistUserState();
    renderOffers();
  };
  document.querySelectorAll("[data-del-offer]").forEach(b => {
    b.onclick = async () => {
      state.userState.offers.splice(Number(b.dataset.delOffer), 1);
      await persistUserState();
      renderOffers();
    };
  });
}

if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("/sw.js").catch(() => {});
}

// Wire controls
initTheme();
$("themeBtn").onclick = toggleTheme;
$("refreshBtn").onclick = async () => {
  await fetch("/api/refresh", { method: "POST" });
  fetchData();
};
$("searchInput").oninput = (e) => { state.query = e.target.value; state.limit = 100; renderFeed(); };
if ($("trackSelect")) $("trackSelect").onchange = (e) => { state.track = e.target.value; state.limit = 100; renderFeed(); };
$("levelSelect").onchange = (e) => { state.level = e.target.value; state.limit = 100; renderFeed(); };
$("minPaySelect").onchange = (e) => { state.minPay = Number(e.target.value); state.limit = 100; renderFeed(); };
$("sortSelect").onchange = (e) => { state.sort = e.target.value; renderFeed(); };
$("loadMoreBtn").onclick = () => { state.limit += 100; renderFeed(); };

document.querySelectorAll(".nav-tab").forEach(tab => {
  tab.onclick = () => {
    state.view = tab.dataset.view;
    state.selectedId = null;
    state.limit = 100;
    document.querySelectorAll(".nav-tab").forEach(t => t.classList.toggle("active", t === tab));
    renderAll();
  };
});

document.querySelectorAll(".chip[data-mode]").forEach(c => {
  c.onclick = () => {
    state.mode = c.dataset.mode;
    state.limit = 100;
    document.querySelectorAll(".chip[data-mode]").forEach(x => x.classList.toggle("active", x === c));
    renderFeed();
  };
});

if ($("moreFiltersBtn")) {
  $("moreFiltersBtn").onclick = () => {
    const adv = $("advFilterBar");
    if (!adv) return;
    const isHidden = adv.classList.toggle("hidden");
    $("moreFiltersBtn").textContent = isHidden ? "Filters ▾" : "Filters ▴";
  };
}

document.querySelectorAll(".toggle[data-toggle]").forEach(t => {
  t.onclick = () => {
    const k = t.dataset.toggle;
    state.toggles[k] = !state.toggles[k];
    t.classList.toggle("active", state.toggles[k]);
    state.limit = 100;
    renderFeed();
  };
});

// Keyboard triage shortcuts (j / k / s / x / o / /)
document.addEventListener("keydown", async (e) => {
  if (e.target.tagName === "INPUT" || e.target.tagName === "TEXTAREA" || e.target.tagName === "SELECT") {
    if (e.key === "Escape") e.target.blur();
    return;
  }
  if (e.key === "/") { e.preventDefault(); $("searchInput").focus(); return; }
  if (state.view === "daily") {
    if (e.key === "x") $("triPassBtn")?.click();
    else if (e.key === "s") $("triSaveBtn")?.click();
    else if (e.key === "o") $("triApplyBtn")?.click();
    else if (e.key === "j" || e.key === "ArrowRight") $("triSkipBtn")?.click();
    return;
  }
  if (state.view === "insights" || state.view === "offers") return;
  const filtered = getFilteredLeads();
  const idx = filtered.findIndex(l => l.id === state.selectedId);
  if (e.key === "j" && idx < filtered.length - 1) {
    const nextLead = filtered[idx + 1];
    if (state.view === "feed" && idx >= 0) await markViewed(filtered[idx].id, false);
    if (nextLead.company) state.expandedCos.add(nextLead.company.toLowerCase());
    state.selectedId = nextLead.id;
    renderAll();
    document.querySelector(`.job-row[data-id="${state.selectedId}"]`)?.scrollIntoView({ block: "nearest" });
  } else if (e.key === "k" && idx > 0) {
    const prevLead = filtered[idx - 1];
    if (state.view === "feed" && idx >= 0) await markViewed(filtered[idx].id, false);
    if (prevLead.company) state.expandedCos.add(prevLead.company.toLowerCase());
    state.selectedId = prevLead.id;
    renderAll();
    document.querySelector(`.job-row[data-id="${state.selectedId}"]`)?.scrollIntoView({ block: "nearest" });
  } else if (e.key === "v" && idx >= 0) {
    const nextId = filtered[idx + 1]?.id || null;
    await markViewed(filtered[idx].id, false);
    state.selectedId = nextId;
    renderAll();
  } else if (e.key === "s" && idx >= 0) {
    const id = filtered[idx].id;
    if (state.userState.saved[id]) delete state.userState.saved[id];
    else state.userState.saved[id] = "saved";
    await persistUserState();
    renderAll();
  } else if (e.key === "x" && idx >= 0) {
    state.userState.hidden[filtered[idx].id] = true;
    await persistUserState();
    state.selectedId = filtered[idx + 1]?.id || null;
    renderAll();
  } else if (e.key === "o" && idx >= 0) {
    window.open(filtered[idx].url, "_blank", "noopener");
  }
});

fetchData();
window.addEventListener("focus", () => { if (!state.scan?.scanning) fetchData(); });
