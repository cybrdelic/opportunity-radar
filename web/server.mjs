import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";
import zlib from "node:zlib";
import { loadMegaCache, getMegaJobs, runMegaCrawl, isSweTitle } from "./mega-crawler.mjs";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = path.join(__dirname, "public");
const CACHE_FILE = path.join(__dirname, "leads-cache.json");
const STATE_FILE = path.join(__dirname, "user-state.json");
const PORT = Number(process.env.PORT || 4321);
const CURRENT_YEAR = 2026;

const DEFAULT_SKILLS = [
  "software engineer", "full-stack", "frontend", "react", "typescript", "python",
  "rust", "sql", "postgres", "node", "django", "flask", "analytics", "auth",
  "ai", "llm", "tooling", "automation", "webgpu", "graphics"
];

const TIER1_COMPANIES = new Set([
  "stripe", "anthropic", "openai", "databricks", "airbnb", "coinbase", "figma",
  "doordash", "robinhood", "roblox", "reddit", "pinterest", "lyft", "instacart",
  "dropbox", "gitlab", "cloudflare", "palantir", "spotify", "scale ai", "cursor",
  "perplexity", "ramp", "brex", "vercel", "notion", "linear", "datadog", "okta",
  "mongodb", "confluent", "crowdstrike", "waymo", "anduril", "rivian", "block",
  "affirm", "duolingo", "canva", "rippling", "plaid", "wiz"
]);

const GREENHOUSE_BOARDS = [
  ["stripe", "Stripe"], ["anthropic", "Anthropic"], ["figma", "Figma"],
  ["discord", "Discord"], ["cloudflare", "Cloudflare"], ["databricks", "Databricks"],
  ["coinbase", "Coinbase"], ["scaleai", "Scale AI"], ["airbnb", "Airbnb"],
  ["brex", "Brex"], ["doordashusa", "DoorDash"], ["robinhood", "Robinhood"],
  ["xai", "xAI"], ["algolia", "Algolia"], ["descript", "Descript"],
  ["vercel", "Vercel"], ["instacart", "Instacart"], ["lyft", "Lyft"],
  ["pinterest", "Pinterest"], ["reddit", "Reddit"], ["roblox", "Roblox"],
  ["airtable", "Airtable"], ["dropbox", "Dropbox"], ["gitlab", "GitLab"],
  ["gusto", "Gusto"], ["chime", "Chime"], ["samsara", "Samsara"],
  ["datadog", "Datadog"], ["okta", "Okta"], ["mongodb", "MongoDB"],
  ["elastic", "Elastic"], ["cockroachlabs", "Cockroach Labs"], ["confluent", "Confluent"],
  ["hashicorp", "HashiCorp"], ["twilio", "Twilio"], ["asana", "Asana"],
  ["duolingo", "Duolingo"], ["affirm", "Affirm"], ["sofi", "SoFi"],
  ["block", "Block"], ["squarespace", "Squarespace"], ["intercom", "Intercom"],
  ["amplitude", "Amplitude"], ["crowdstrike", "CrowdStrike"], ["zscaler", "Zscaler"],
  ["rubrik", "Rubrik"], ["nuro", "Nuro"], ["andurilindustries", "Anduril"],
  ["waymo", "Waymo"], ["rivian", "Rivian"], ["toast", "Toast"],
  ["klaviyo", "Klaviyo"], ["hubspot", "HubSpot"], ["zendesk", "Zendesk"],
  ["docusign", "DocuSign"], ["box", "Box"], ["grammarly", "Grammarly"],
  ["canva", "Canva"], ["udemy", "Udemy"], ["coursera", "Coursera"],
  ["twitch", "Twitch"], ["niantic", "Niantic"], ["mixpanel", "Mixpanel"],
  ["mercury", "Mercury"], ["benchling", "Benchling"], ["lattice", "Lattice"],
  ["carta", "Carta"], ["checkr", "Checkr"], ["gong", "Gong"],
  ["braze", "Braze"], ["fivetran", "Fivetran"], ["dbtlabsinc", "dbt Labs"],
  ["temporaltechnologies", "Temporal"], ["planetscale", "PlanetScale"],
  ["launchdarkly", "LaunchDarkly"], ["pagerduty", "PagerDuty"], ["snyk", "Snyk"],
  ["wiz", "Wiz"], ["verkada", "Verkada"], ["flexport", "Flexport"],
  ["webflow", "Webflow"], ["rippling", "Rippling"], ["plaid", "Plaid"],
  ["sentry", "Sentry"], ["grafanalabs", "Grafana Labs"], ["postman", "Postman"],
  ["docker", "Docker"], ["circleci", "CircleCI"], ["sourcegraph", "Sourcegraph"],
  ["fastly", "Fastly"], ["newrelic", "New Relic"], ["redis", "Redis"],
  ["airbyte", "Airbyte"], ["honeycomb", "Honeycomb"], ["cribl", "Cribl"],
  ["tailscale", "Tailscale"], ["replit", "Replit"], ["anyscale", "Anyscale"],
  ["groq", "Groq"], ["cerebras", "Cerebras"], ["aurora", "Aurora"],
  ["rocketlab", "Rocket Lab"], ["planet", "Planet"], ["turo", "Turo"],
  ["marqeta", "Marqeta"], ["adyen", "Adyen"], ["chainalysis", "Chainalysis"],
  ["alchemy", "Alchemy"], ["consensys", "Consensys"], ["zillow", "Zillow"],
  ["redfin", "Redfin"], ["compass", "Compass"], ["calendly", "Calendly"],
  ["miro", "Miro"], ["clickup", "ClickUp"], ["zapier", "Zapier"],
  ["workato", "Workato"], ["drata", "Drata"], ["sentinelone", "SentinelOne"],
  ["outreach", "Outreach"], ["clari", "Clari"], ["highspot", "Highspot"],
  ["bungie", "Bungie"], ["riotgames", "Riot Games"], ["quizlet", "Quizlet"],
  ["carvana", "Carvana"], ["tripactions", "Navan"], ["oscar", "Oscar Health"],
  ["scopely", "Scopely"], ["epicgames", "Epic Games"], ["ripple", "Ripple"],
  ["chainguard", "Chainguard"], ["abnormalsecurity", "Abnormal Security"],
  ["faire", "Faire"], ["bitgo", "BitGo"], ["monzo", "Monzo"],
  ["contentful", "Contentful"], ["singlestore", "SingleStore"], ["bitwarden", "Bitwarden"],
  ["peloton", "Peloton"], ["fireblocks", "Fireblocks"], ["starburst", "Starburst"],
  ["mavenclinic", "Maven Clinic"], ["upgrade", "Upgrade"], ["bandwidth", "Bandwidth"],
  ["cultureamp", "Culture Amp"], ["stockx", "StockX"], ["nextdoor", "Nextdoor"],
  ["greenhouse", "Greenhouse"], ["gemini", "Gemini"], ["customerio", "Customer.io"],
  ["komodohealth", "Komodo Health"], ["flatironhealth", "Flatiron Health"],
  ["pendo", "Pendo"], ["wise", "Wise"], ["tripadvisor", "Tripadvisor"],
  ["project44", "project44"], ["taskrabbit", "TaskRabbit"], ["buildkite", "Buildkite"],
  ["storyblok", "Storyblok"], ["doximity", "Doximity"], ["descope", "Descope"],
  ["imply", "Imply"]
];

const ASHBY_BOARDS = [
  ["openai", "OpenAI"], ["linear", "Linear"], ["ramp", "Ramp"],
  ["notion", "Notion"], ["retool", "Retool"], ["elevenlabs", "ElevenLabs"],
  ["perplexity", "Perplexity"], ["modal", "Modal"], ["posthog", "PostHog"],
  ["supabase", "Supabase"], ["deel", "Deel"], ["vanta", "Vanta"],
  ["anysphere", "Cursor"], ["cohere", "Cohere"], ["harvey", "Harvey"],
  ["glean", "Glean"], ["character", "Character.AI"], ["runway", "Runway"],
  ["watershed", "Watershed"], ["ironclad", "Ironclad"], ["zip", "Zip"],
  ["clay", "Clay"], ["ashby", "Ashby"], ["hex", "Hex"],
  ["baseten", "Baseten"], ["langchain", "LangChain"], ["pinecone", "Pinecone"],
  ["weaviate", "Weaviate"], ["replicate", "Replicate"], ["together", "Together AI"],
  ["wandb", "Weights & Biases"], ["crusoe", "Crusoe"], ["quora", "Quora"],
  ["stytch", "Stytch"], ["mercor", "Mercor"], ["neon", "Neon"],
  ["clickhouse", "ClickHouse"], ["sierra", "Sierra"], ["cognition", "Cognition"],
  ["decagon", "Decagon"], ["temporal", "Temporal"], ["cursor", "Cursor"],
  ["suno", "Suno"], ["writer", "Writer"], ["sentry", "Sentry"],
  ["render", "Render"], ["replit", "Replit"], ["abridge", "Abridge"],
  ["drata", "Drata"], ["multiverse", "Multiverse"], ["pika", "Pika"],
  ["elicit", "Elicit"], ["miro", "Miro"], ["resend", "Resend"],
  ["railway", "Railway"], ["poolside", "Poolside"], ["plaid", "Plaid"],
  ["apollo", "Apollo"], ["kalshi", "Kalshi"], ["deepgram", "Deepgram"],
  ["plane", "Plane"], ["dust", "Dust"], ["braintrust", "Braintrust"],
  ["polymarket", "Polymarket"], ["norm", "Norm AI"], ["sanity", "Sanity"],
  ["livekit", "LiveKit"], ["workos", "WorkOS"], ["column", "Column"],
  ["attio", "Attio"], ["cartesia", "Cartesia"], ["warp", "Warp"],
  ["alchemy", "Alchemy"], ["midjourney", "Midjourney"], ["e2b", "E2B"],
  ["phantom", "Phantom"], ["krea", "Krea"], ["magic", "Magic"],
  ["moderntreasury", "Modern Treasury"], ["nomic", "Nomic"],
  ["llamaindex", "LlamaIndex"], ["motherduck", "MotherDuck"],
  ["monarchmoney", "Monarch Money"]
];

const SMARTRECRUITERS_BOARDS = [
  ["ServiceNow", "ServiceNow"], ["Wix2", "Wix"], ["Canva", "Canva"]
];

const LEVER_BOARDS = [
  ["palantir", "Palantir"], ["netlify", "Netlify"],
  ["spotify", "Spotify"], ["wealthfront", "Wealthfront"],
  ["whoop", "WHOOP"], ["mistral", "Mistral AI"], ["zoox", "Zoox"],
  ["shieldai", "Shield AI"], ["appliedintuition", "Applied Intuition"],
  ["kodiak", "Kodiak"], ["relativity", "Relativity Space"],
  ["joby", "Joby Aviation"], ["ro", "Ro"], ["hinge", "Hinge"],
  ["color", "Color"]
];

const STACK_DICT = [
  ["react", "React"], ["typescript", "TypeScript"], ["next.js", "Next.js"],
  ["python", "Python"], ["rust", "Rust"], ["golang", "Go"], ["node.js", "Node.js"],
  ["postgres", "Postgres"], ["graphql", "GraphQL"], ["kotlin", "Kotlin"],
  ["swift", "Swift"], ["android", "Android"], ["aws", "AWS"],
  ["kubernetes", "K8s"], ["docker", "Docker"], ["pytorch", "PyTorch"],
  ["llm", "LLM"], ["webgpu", "WebGPU"], ["c++", "C++"], ["java", "Java"],
  ["redis", "Redis"], ["django", "Django"], ["terraform", "Terraform"], ["sql", "SQL"]
];

let allLeads = [];
let scanState = {
  scanning: false,
  completedPacks: 0,
  totalPacks: 0,
  lastScanAt: 0,
  sourceCounts: {}
};

let userState = loadUserState();

function normalizeSyncUrl(u) {
  if (!u || typeof u !== "string") return "";
  try {
    const parsed = new URL(u.trim());
    const host = parsed.host.toLowerCase();
    const pathClean = parsed.pathname.replace(/\/+$/, "");
    // Keep essential query params (like ?id= or ?gh_jid=), strip utm_* tracking params
    const kept = [];
    for (const [k, v] of parsed.searchParams.entries()) {
      if (!/^utm_|^ref$|^source$/i.test(k)) kept.push(`${k}=${v}`);
    }
    kept.sort();
    return `${parsed.protocol.toLowerCase()}//${host}${pathClean}${kept.length ? "?" + kept.join("&") : ""}`;
  } catch {
    return u.trim().toLowerCase().replace(/\/+$/, "");
  }
}

function loadUserState() {
  try {
    if (fs.existsSync(STATE_FILE)) {
      const parsed = JSON.parse(fs.readFileSync(STATE_FILE, "utf8"));
      return {
        userStartYear: parsed.userStartYear || 2021,
        skills: Array.isArray(parsed.skills) && parsed.skills.length ? parsed.skills : DEFAULT_SKILLS,
        saved: parsed.saved || {},      // id -> "saved" | "applied" | "interview"
        viewed: parsed.viewed || {},    // id -> timestamp
        hidden: parsed.hidden || {},    // id -> true
        notes: parsed.notes || {},      // id -> string
        savedByUrl: parsed.savedByUrl || {},
        viewedByUrl: parsed.viewedByUrl || {},
        hiddenByUrl: parsed.hiddenByUrl || {},
        notesByUrl: parsed.notesByUrl || {},
        appliedAt: parsed.appliedAt || {},
        offers: Array.isArray(parsed.offers) ? parsed.offers : [],
        geminiApiKey: parsed.geminiApiKey || "",
        resumeText: parsed.resumeText || ""
      };
    }
  } catch {}
  return {
    userStartYear: 2021, skills: [...DEFAULT_SKILLS],
    saved: {}, viewed: {}, hidden: {}, notes: {},
    savedByUrl: {}, viewedByUrl: {}, hiddenByUrl: {}, notesByUrl: {},
    appliedAt: {}, offers: [], geminiApiKey: "",
    resumeText: ""
  };
}

function syncIdAndUrlMaps() {
  const idToUrl = new Map();
  const urlToId = new Map();
  for (const l of allLeads) {
    const nu = normalizeSyncUrl(l.url);
    if (!nu) continue;
    idToUrl.set(l.id, nu);
    urlToId.set(nu, l.id);
  }
  // Propagate ID -> URL
  for (const [id, st] of Object.entries(userState.saved || {})) {
    const nu = idToUrl.get(id); if (nu) userState.savedByUrl[nu] = st;
  }
  for (const [id, ts] of Object.entries(userState.viewed || {})) {
    const nu = idToUrl.get(id); if (nu) userState.viewedByUrl[nu] = ts;
  }
  for (const [id, v] of Object.entries(userState.hidden || {})) {
    const nu = idToUrl.get(id); if (nu && v) userState.hiddenByUrl[nu] = true;
  }
  for (const [id, n] of Object.entries(userState.notes || {})) {
    const nu = idToUrl.get(id); if (nu && n) userState.notesByUrl[nu] = n;
  }
  // Propagate URL -> ID
  for (const [nu, st] of Object.entries(userState.savedByUrl || {})) {
    const id = urlToId.get(nu); if (id && st) userState.saved[id] = st;
  }
  for (const [nu, ts] of Object.entries(userState.viewedByUrl || {})) {
    const id = urlToId.get(nu); if (id && ts) userState.viewed[id] = ts;
  }
  for (const [nu, v] of Object.entries(userState.hiddenByUrl || {})) {
    const id = urlToId.get(nu); if (id && v) userState.hidden[id] = true;
  }
  for (const [nu, n] of Object.entries(userState.notesByUrl || {})) {
    const id = urlToId.get(nu); if (id && n) userState.notes[id] = n;
  }
}

function saveUserState() {
  try {
    fs.writeFileSync(STATE_FILE, JSON.stringify(userState, null, 2), "utf8");
  } catch {}
}

function loadCache() {
  try {
    if (fs.existsSync(CACHE_FILE)) {
      const data = JSON.parse(fs.readFileSync(CACHE_FILE, "utf8"));
      if (Array.isArray(data.leads)) {
        allLeads = data.leads
          .filter(l => l && l.url && !/jobs\.lever\.co\/levelai\//i.test(l.url))
          .filter(l => l.type !== "gig" || isTechTitle(l.title))
          .filter(l => !/no longer taking applications|positions? filled|roles? filled/i.test(`${l.company || ""} ${l.title || ""}`))
          .map(l => {
            l.url = safeHttpUrl(l.url);
            return enrichLead(l);
          })
          .filter(l => l.url && !l.nonUsdCurrency);
        scanState.lastScanAt = data.lastScanAt || 0;
        console.log(`Loaded ${allLeads.length} cached leads.`);
      }
    }
  } catch (e) {
    console.warn("Cache load failed:", e.message);
  }
}

function saveCache() {
  try {
    const trimmed = allLeads.slice(0, 14000).map(l => ({
      ...l,
      description: l.description && l.description.length > 2400 ? l.description.slice(0, 2400) : l.description
    }));
    fs.writeFileSync(CACHE_FILE, JSON.stringify({ lastScanAt: Date.now(), leads: trimmed }), "utf8");
  } catch (e) {
    console.warn("Cache save failed:", e.message);
  }
}

function decodeEntities(s) {
  if (!s) return "";
  return s
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"')
    .replace(/&apos;|&#39;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&#x([0-9a-f]+);/gi, (_, h) => String.fromCodePoint(parseInt(h, 16)))
    .replace(/&#(\d+);/g, (_, d) => String.fromCodePoint(parseInt(d, 10)));
}

function htmlToPlainText(html) {
  if (!html) return "";
  let s = html.includes("&lt;") ? decodeEntities(html) : html;
  s = s.replace(/<br\s*\/?>/gi, "\n")
    .replace(/<\/p>/gi, "\n\n")
    .replace(/<\/h[1-6]>/gi, "\n\n")
    .replace(/<li[^>]*>/gi, "\n- ")
    .replace(/<\/?(ul|ol|div|section|article)[^>]*>/gi, "\n")
    .replace(/<[^>]+>/g, " ");
  s = decodeEntities(s);
  return s.replace(/\r\n/g, "\n").replace(/[ \t]+/g, " ").replace(/ *\n */g, "\n").replace(/\n{3,}/g, "\n\n").trim();
}

function clean(s) {
  if (!s) return "";
  return decodeEntities(String(s).replace(/<[^>]+>/g, " ")).replace(/\s+/g, " ").trim();
}

function fmtK(n) {
  if (!n || n <= 0) return "0";
  return n >= 1000 ? `${Math.round(n / 1000)}k` : String(Math.round(n));
}

function parseScaledMoney(numStr, suffix) {
  const v = parseFloat(String(numStr).replace(/,/g, ""));
  if (!Number.isFinite(v)) return 0;
  if (suffix && suffix.toLowerCase() === "k") return Math.round(v * 1000);
  if (suffix && suffix.toLowerCase() === "m") return Math.round(v * 1000000);
  return Math.round(v);
}

function extractPayText(text) {
  if (!text) return "";
  const cleaned = clean(text);
  const low = cleaned.toLowerCase();
  const re = /(?:usd|us\$)?\s*\$\s*([0-9][0-9,]*(?:\.\d+)?)\s*([kKmM]?)\s*(?:(?:-|to|–|—)\s*\$?\s*([0-9][0-9,]*(?:\.\d+)?)\s*([kKmM]?))?\s*(?:\/\s*(?:hr|hour|year|yr|mo|month)|per\s+(?:hour|year|month))?/gi;
  const anti = ["billion", "valuation", "funding", "raised", "market cap", "arr", "revenue", "seed round", "series a", "series b", "budget", "tvl"];
  const pro = ["salary", "compensation", "base", "pay", "range", "/yr", "/year", "per year", "/hr", "annually", "annual", "ote"];
  let best = "";
  let bestScore = -999;
  let m;
  while ((m = re.exec(cleaned)) !== null) {
    const raw = clean(m[0]);
    const v1 = parseScaledMoney(m[1], m[2]);
    const v2 = m[3] ? parseScaledMoney(m[3], m[4]) : 0;
    const hi = Math.max(v1, v2);
    const isHr = /\/hr|\/hour|per hour/i.test(raw);
    const ann = isHr ? hi * 2000 : hi;
    if (ann < 30000 || ann > 1500000) continue;
    const ctx = low.slice(Math.max(0, m.index - 70), Math.min(low.length, m.index + raw.length + 70));
    let sc = 0;
    for (const w of anti) if (ctx.includes(w)) sc -= 50;
    for (const w of pro) if (ctx.includes(w)) sc += 12;
    if (v2 > 0) sc += 10;
    if (sc > bestScore) { bestScore = sc; best = raw; }
  }
  return bestScore >= 0 ? best : "";
}

function hasNonUsdCurrency(l) {
  const check = `${l.payText || ""} ${l.title || ""}`.trim();
  if (!check) return false;
  const hasUsd = /\bUSD\b|\bUS\$/i.test(check);
  const hasForeign = /[€£₹¥₩]|\b(?:EUR|GBP|CAD|AUD|CHF|INR|JPY|PLN|SEK|NOK|DKK|BRL|SGD|NZD|MXN|ZAR|KRW|HKD)\b|C\$|A\$|R\$/i.test(check);
  return hasForeign && !hasUsd;
}

function usefulSnippet(s) {
  if (!s) return "";
  const plain = (s.includes("<") && s.includes(">")) ? htmlToPlainText(s) : s;
  const paras = plain.replace(/\r\n/g, "\n").split(/\n\s*\n|\n/);
  const fluff = [
    "who are we", "about us", "about the company", "is on a mission", "our mission",
    "headquarters:", "ready to do", "founded in", "equal opportunity", "why join us", "company overview"
  ];
  let out = "";
  for (const rawP of paras) {
    const p = rawP.replace(/\s+/g, " ").trim();
    if (p.length < 36) continue;
    const low = p.toLowerCase();
    if (fluff.some(f => low.includes(f))) continue;
    out += (out ? " " : "") + p;
    if (out.length >= 210) break;
  }
  const finalStr = out.length >= 36 ? out : plain.replace(/\s+/g, " ").trim();
  return finalStr.length > 220 ? finalStr.slice(0, 217).replace(/[\s,;:.\\-]+$/, "") + "…" : finalStr;
}

function extractRealTalk(desc) {
  if (!desc) return "";
  const plain = (desc.includes("<") && desc.includes(">")) ? htmlToPlainText(desc) : desc;
  const lines = plain.replace(/\r\n/g, "\n").split(/\n+/).map(x => x.replace(/^[•\-*▪–—\s]+/, "").replace(/\s+/g, " ").trim());
  const actionRx = /\b(you will|you'll|build|design|architect|develop|own|scale|ship|implement|optimize|work on|partner with engineers|create|maintain|improve)\b/i;
  const fluffRx = /\b(equal opportunity|affirmative action|reasonable accommodation|about us|our mission|founded in|headquartered|compensation:|salary range|pay range|benefits include|401\(k\)|medical, dental)\b/i;
  const picked = [];
  let totalLen = 0;
  for (const ln of lines) {
    if (ln.length < 35 || ln.length > 360) continue;
    if (fluffRx.test(ln)) continue;
    if (actionRx.test(ln)) {
      if (picked.length > 0 && totalLen + ln.length > 520) break;
      const cleanLn = ln.replace(/[.!?]+$/, "") + ".";
      picked.push(cleanLn);
      totalLen += cleanLn.length;
      if (picked.length >= 3) break;
    }
  }
  if (!picked.length) return usefulSnippet(plain);
  return picked.join(" ");
}

function extractRedFlags(low, locText, isStale) {
  const flags = [];
  if (/(?:5\s*days|five days)\s*(?:a|per)\s*week\s*(?:in[- ]?office|on[- ]?site)|on[- ]?site only|in[- ]?office only/i.test(low)) {
    flags.push("5x/wk On-site");
  }
  if (/\bon[- ]?call\b|pagerduty/i.test(low)) {
    flags.push("On-call");
  }
  if (/active\s+(?:ts\/sci|top secret|secret)\s+clearance|security clearance required|us citizenship required|must be a u\.s\. citizen/i.test(low)) {
    flags.push("Clearance / Citizen req.");
  }
  if (/(?:25|30|40|50|75)%\s*travel|frequent travel required/i.test(low)) {
    flags.push("Travel req.");
  }
  if (isStale) {
    flags.push("Stale 60d+");
  }
  return flags;
}

function enrichLead(l) {
  const raw = `${l.title || ""} ${l.meta || ""} ${l.description || ""}`;
  const low = raw.toLowerCase();
  const coLow = `${l.company || ""} ${l.source || ""}`.toLowerCase();
  const titleLow = (l.title || "").toLowerCase();

  // Base salary min/max/mid with strict sanity bounds ($45k - $650k/yr)
  let payMin = (l.payMin >= 45000 && l.payMin <= 650000) ? l.payMin : 0;
  let payMax = (l.payMax >= 45000 && l.payMax <= 650000) ? l.payMax : 0;
  let payText = l.payText || "";
  if ((l.payMin > 650000 || l.payMax > 650000) && payMin === 0 && payMax === 0) {
    payText = "";
  }
  if (!payMin && payText) {
    const isHr = /\/hr|\/hour|per hour/i.test(payText);
    const isMo = /\/mo|\/month|per month/i.test(payText);
    const nums = [];
    const re = /(?<![a-zA-Z])([0-9][0-9,]*(?:\.\d+)?)\s*([kKmM]?)(?!\s*%)/g;
    let m;
    while ((m = re.exec(payText.replace(/,/g, ""))) !== null) {
      let v = parseScaledMoney(m[1], m[2]);
      if (isHr) v *= 2000;
      else if (isMo) v *= 12;
      if (v >= 45000 && v <= 650000) nums.push(v);
    }
    if (nums.length >= 2) { payMin = Math.min(nums[0], nums[1]); payMax = Math.max(nums[0], nums[1]); }
    else if (nums.length === 1) { payMin = nums[0]; payMax = nums[0]; }
    else if (/[0-9]/.test(payText) && !/prize|bounty/i.test(payText)) { payText = ""; }
  }
  const baseMid = payMin && payMax ? Math.round((payMin + payMax) / 2) : (payMax || payMin || 0);
  const isTier1 = [...TIER1_COMPANIES].some(c => coLow.includes(c));

  // Bonus
  let annualBonus = l.annualBonus || "";
  let bonusEst = l.bonusEst || 0;
  let bonusIsEst = false;
  if (!annualBonus) {
    const pctM = raw.match(/(?:up to\s+)?(\d{1,2}(?:\.\d)?)%\s*(?:annual|performance|target|cash|discretionary)?\s*bonus/i);
    const dolM = raw.match(/\$([0-9,]+(?:\.\d+)?)(k?)\s*(?:annual|performance|target|cash)?\s*bonus/i);
    if (pctM) {
      const pct = parseFloat(pctM[1]);
      if (pct > 0 && pct <= 50) {
        if (baseMid > 0) {
          bonusEst = Math.round(baseMid * (pct / 100));
          annualBonus = `${pctM[1]}% (~$${fmtK(bonusEst)}/yr)`;
        } else annualBonus = `${pctM[1]}% bonus`;
      }
    } else if (dolM) {
      const amt = parseScaledMoney(dolM[1], dolM[2]);
      if (amt >= 1000 && amt <= 250000) { bonusEst = amt; annualBonus = `$${fmtK(amt)} bonus`; }
    } else if (/annual bonus|performance bonus|target bonus|quarterly bonus|cash bonus/i.test(low)) {
      const lbl = low.includes("performance bonus") ? "Perf bonus" : "Annual bonus";
      if (baseMid >= 50000) {
        const pct = isTier1 ? 15 : 10;
        bonusEst = Math.round(baseMid * (pct / 100));
        bonusIsEst = true;
        annualBonus = `${lbl} (Est. ${pct}% · ~$${fmtK(bonusEst)})`;
      } else annualBonus = lbl;
    }
  }

  // Sign-on
  let signOnBonus = "";
  let signOnEst = 0;
  let signOnIsEst = false;
  const signM = raw.match(/\$([0-9,]+(?:\.\d+)?)(k?)\s*(?:sign[- ]?on|signing)\s*bonus/i);
  if (signM) {
    const amt = parseScaledMoney(signM[1], signM[2]);
    if (amt >= 1000 && amt <= 250000) { signOnEst = amt; signOnBonus = `$${fmtK(amt)} sign-on`; }
  } else if (/sign[- ]?on bonus|signing bonus/i.test(low)) {
    signOnEst = isTier1 ? 25000 : 10000;
    signOnIsEst = true;
    signOnBonus = `Sign-on (Est. ~$${fmtK(signOnEst)})`;
  }

  // Equity / RSUs
  let equityInfo = l.equityInfo || "";
  let equityEst = l.equityEst || 0;
  let equityIsEst = false;
  if (!equityInfo) {
    const eqDol = raw.match(/\$([0-9,]+(?:\.\d+)?)(k?)\s*(?:in\s+)?(?:equity|rsu|rsus|stock options?|stock grant)/i);
    const eqPct = raw.match(/(\d+(?:\.\d+)?%\s*(?:-|to|–)?\s*(?:\d+(?:\.\d+)?%)?)\s*(?:equity|stock options?|options?)/i);
    if (eqDol) {
      const amt = parseScaledMoney(eqDol[1], eqDol[2]);
      if (amt >= 2000 && amt <= 2000000) {
        const fourYr = /4[- ]?year|over 4 year/i.test(low) || amt >= 180000;
        equityEst = fourYr ? Math.round(amt / 4) : amt;
        equityInfo = fourYr ? `$${fmtK(amt)}/4yr (~$${fmtK(equityEst)}/yr)` : `$${fmtK(equityEst)}/yr equity`;
      }
    } else if (eqPct) {
      equityInfo = `${clean(eqPct[1])} equity`;
      if (baseMid >= 50000) { equityEst = Math.round(baseMid * (isTier1 ? 0.28 : 0.15)); equityIsEst = true; }
    } else if (/stock option|\brsu\b|\brsus\b|\besop\b|equity package|equity grant|offers equity|\bequity\b/i.test(low)) {
      const kind = low.includes("rsu") ? "RSUs" : (low.includes("stock option") ? "Options" : "Equity");
      if (baseMid >= 50000) {
        const mult = isTier1 ? (baseMid >= 165000 ? 0.32 : 0.24) : 0.15;
        equityEst = Math.round(baseMid * mult);
        equityIsEst = true;
        equityInfo = `${kind} (Est. ~$${fmtK(equityEst)}/yr)`;
      } else equityInfo = kind;
    }
  }

  if (equityEst > 800000) equityEst = 0;
  const totalCompEst = baseMid >= 45000 ? Math.min(1500000, baseMid + bonusEst + equityEst) : 0;

  // Perks
  const perks = [];
  const k401 = raw.match(/(\d{1,2}%\s*401\(?k\)?\s*match|401\(?k\)?\s*match(?:ing)?\s*(?:up to\s+)?\d{1,2}%)/i);
  if (k401) perks.push(clean(k401[1]));
  else if (/401\(?k\)?/i.test(low)) perks.push("401(k) match");
  if (/profit[- ]?sharing/i.test(low)) perks.push("Profit sharing");
  if (low.includes("relocation")) perks.push("Relocation");

  // Remote & US (trust location header/title FIRST so foreign roles aren't misclassified by EEO body text!)
  const locText = `${l.meta || ""} ${l.title || ""}`.toLowerCase();
  const nonUs = /eu only|europe only|uk only|emea only|germany only|canada only|india only|apac only|latam only|australia only|outside the us|non-us/i.test(locText);
  const foreignLoc = /\b(india|bangalore|bengaluru|hyderabad|gurgaon|gurugram|pune|mumbai|delhi|israel|tel aviv|yokneam|uk|united kingdom|london|dublin|ireland|germany|berlin|munich|france|paris|spain|madrid|barcelona|netherlands|amsterdam|poland|warsaw|krakow|canada|toronto|vancouver|montreal|australia|sydney|melbourne|singapore|japan|tokyo|korea|seoul|brazil|mexico|argentina|colombia|emea|apac|latam|sea|oce|europe|switzerland|zurich|sweden|stockholm|czech|prague|romania|bucharest|taiwan|china|shanghai|beijing)\b/i.test(locText);
  const usLocHeader = /(?<![a-z])(us|u\.s\.|usa|united states|us-only|us only|north america|san francisco|new york|nyc|austin|seattle|boston|chicago|los angeles|denver|atlanta|miami|washington,?\s*dc|palo alto|mountain view|menlo park|sunnyvale|san jose|redmond|bellevue|cambridge,?\s*ma)(?![a-z])|,\s*(ca|ny|tx|wa|ma|co|il|va|nc|ga|fl|pa|nj|oh|az|ut|or)\b/i.test(locText);
  const foreignOnly = nonUs || (foreignLoc && !usLocHeader);
  const usMatch = !foreignOnly && (usLocHeader || (!foreignLoc && /us-based|us based|united states/i.test(low)));
  const worldwide = !foreignOnly && /worldwide|anywhere|global/i.test(locText);
  const isRemote = !(/on-site only|onsite only|in-office only/i.test(low) && !low.includes("remote"))
    && (l.isRemote || /remote|work from home|wfh|anywhere/i.test(low) || /remotive|remoteok|jobicy|weworkremotely|himalayas/i.test(coLow));

  // Employment type
  let employmentType = "";
  if (l.type === "gig") {
    const tm = `${l.title || ""} ${l.meta || ""}`.toLowerCase();
    const isPart = /part-time|part time|contract|freelance|hourly/i.test(tm) || (baseMid < 50000 && /part-time|part time|20 hrs/i.test(low));
    const isFull = /full-time|full time|salaried|permanent/i.test(tm) || baseMid >= 50000 || /full-time|full time/i.test(low);
    employmentType = (isPart && !/full[- ]?time/i.test(tm)) ? "part" : (isFull ? "full" : "");
  }

  // Tech stack
  const foundStack = [];
  for (const [k, label] of STACK_DICT) {
    if (foundStack.length >= 6) break;
    if (k.includes(".") || k.includes("+")) {
      if (low.includes(k)) foundStack.push(label);
    } else if (new RegExp(`(?<![a-z0-9])${k}(?![a-z0-9])`, "i").test(low)) {
      foundStack.push(label);
    }
  }

  // Role Level classification: management | junior | principal | staff | senior | regular
  const isMgmtTitle = /\b(director|head of|vp|vice president|chief|cto|ciso|cio|cpo|ceo|evp|svp|avp|general manager|manager|mgr|partner|president)\b/i.test(titleLow);
  const isInternOrJunior = /\b(intern|internship|co-op|coop|new grad|new graduate|university grad|campus|apprentice|student|early career|junior|jr\.?|entry[- ]level|associate|swe i)\b/i.test(titleLow);
  let roleLevel = "regular";
  if (isMgmtTitle) roleLevel = "management";
  else if (isInternOrJunior) roleLevel = "junior";
  else if (/\b(principal|distinguished|fellow)\b/i.test(titleLow)) roleLevel = "principal";
  else if (/\b(staff|architect)\b/i.test(titleLow)) roleLevel = "staff";
  else if (/\b(senior|sr\.?|lead|iii|iv)\b/i.test(titleLow)) roleLevel = "senior";

  // YoE bucketing (interns/grads always 0-2y; reject >15y boilerplate like "70 years in business")
  let minYoe = -1, maxYoe = -1, expLevel = "";
  const yRange = raw.match(/(\d{1,2})\s*(?:-|to|–)\s*(\d{1,2})\+?\s*(?:years?|yrs?)\s+(?:of\s+)?(?:experience|exp|engineering|software|development|professional)/i);
  const ySingle = raw.match(/(\d{1,2})\s*\+?\s*(?:years?|yrs?)\s+(?:of\s+)?(?:experience|exp|engineering|software|development|professional)/i);
  if (isInternOrJunior) {
    minYoe = 0; maxYoe = 2; expLevel = "0–2 yrs";
  } else if (yRange && parseInt(yRange[1], 10) <= 15) {
    minYoe = parseInt(yRange[1], 10); maxYoe = Math.min(18, Math.max(minYoe, parseInt(yRange[2], 10)));
    expLevel = `${minYoe}–${maxYoe} yrs`;
  } else if (ySingle && parseInt(ySingle[1], 10) <= 15) {
    minYoe = parseInt(ySingle[1], 10); maxYoe = Math.min(18, minYoe + 2);
    expLevel = `${minYoe}+ yrs`;
  } else if (/principal|distinguished|fellow/i.test(titleLow)) {
    minYoe = 9; maxYoe = 14; expLevel = "9+ yrs";
  } else if (/staff|architect|director|vp|head of/i.test(titleLow)) {
    minYoe = 7; maxYoe = 10; expLevel = "7+ yrs";
  } else if (/senior|sr\.|sr |lead/i.test(titleLow)) {
    minYoe = 5; maxYoe = 8; expLevel = "5–8 yrs";
  } else if (l.type === "gig") {
    minYoe = 3; maxYoe = 5;
  }

  // Match score against user skills
  const hay = `${l.title || ""} ${l.company || ""} ${l.meta || ""} ${l.description || ""}`.toLowerCase();
  const matched = [];
  for (const sk of userState.skills) {
    const s = sk.toLowerCase().trim();
    if (s.length > 1 && hay.includes(s)) matched.push(s);
  }
  let score = 20 + Math.min(48, matched.length * 9);
  if (baseMid >= 160000) score += 10;
  else if (baseMid >= 100000) score += 6;
  if (bonusEst > 0 || equityEst > 0) score += 5;
  if (isRemote) score += 4;
  if (!nonUs && usMatch) score += 4;
  const ageDays = l.postedAt ? (Date.now() - l.postedAt) / 86400000 : 30;
  const isStale = l.postedAt > 0 && ageDays >= 60;
  if (ageDays <= 3) score += 6;
  else if (ageDays <= 14) score += 3;
  else if (isStale) score -= 10; // Down-rank stale/ghost reqs open 60+ days
  score = Math.max(15, Math.min(97, score));

  const nonUsdCurrency = l.nonUsdCurrency || hasNonUsdCurrency(l);
  const redFlags = extractRedFlags(low, locText, isStale);
  const highlights = [];
  if (l.postedAt && ageDays <= 2) highlights.push("Fresh ≤48h");
  if (baseMid >= 230000) highlights.push("Top 10% Base");
  else if (baseMid >= 200000) highlights.push("$200k+ Base");
  if (isRemote && baseMid >= 180000) highlights.push("High-Pay Remote");
  if (equityInfo && (annualBonus || signOnBonus)) highlights.push("Equity + Bonus");

  // Role Track classification: core | fullstack | backend | frontend | ai | excluded
  const isExcludedTrack = /\b(security|infosec|appsec|devsecops|secops|cyber|penetration|pentest|vulnerability|threat|detection & response|soc analyst|hardware|embedded|firmware|asic|fpga|silicon|pcb|electrical|mechanical|aerospace|propulsion|avionics|instrumentation|controls engineer|robotics|mechatronics|\bqa\b|quality|sdet|test engineer|testing|verification|validation|salesforce|workday|sap|netsuite|erp|mulesoft|oracle|dynamics|servicenow|it engineer|helpdesk|network engineer|field engineer|support engineer|site reliability|\bsre\b|devops|release engineer|build engineer|forward deployed|solutions engineer|customer engineer|defense|clearance|technician|specialist|coordinator|administrator|admin|advisor|consultant|trainer|annotator|labeling|clinical|bio|chem|physic|manufacturing|factory|supply|logistics|compliance|audit|risk|privacy|trust|policy|patent|editorial|content|curriculum|instructor|coach|evangelist|advocate|cad|cnc|rf engineer|optical|thermal|structural|civil|environmental|industrial|process engineer|reliability engineer|installation|commissioning|analyst|data scientist)\b/i.test(titleLow);
  let roleTrack = "core";
  if (l.type === "bounty" || l.type === "oss") roleTrack = "bounty";
  else if (isExcludedTrack) roleTrack = "excluded";
  else if (/\b(ai|ml|machine learning|llm|applied ai|research engineer|inference|post-training|genai|nlp|computer vision)\b/i.test(titleLow)) roleTrack = "ai";
  else if (/\b(full[- ]?stack|product engineer|founding engineer)\b/i.test(titleLow)) roleTrack = "fullstack";
  else if (/\b(front[- ]?end|ui engineer|web engineer|react|design engineer|ios|android|mobile)\b/i.test(titleLow)) roleTrack = "frontend";
  else if (/\b(back[- ]?end|distributed|api|payments|storage|database|platform|systems|infra)\b/i.test(titleLow)) roleTrack = "backend";

  const firstSeenAt = l.firstSeenAt || l.postedAt || Date.now();
  const isJustPosted = (l.postedAt > 0 && (Date.now() - l.postedAt) <= 24 * 3600000)
    || (l.firstSeenAt > 0 && (Date.now() - l.firstSeenAt) <= 6 * 3600000);
  // Auto-matched "For You" flag: 5 YoE (Regular/Senior IC), Core SWE (zero QA/Sec/HW/ERP/Weird), US or Remote, non-stale
  const forYou = l.type === "gig"
    && roleTrack !== "excluded"
    && (roleLevel === "regular" || roleLevel === "senior")
    && (!foreignOnly && (usMatch || isRemote))
    && !isStale;

  return {
    ...l,
    firstSeenAt,
    isJustPosted,
    forYou,
    roleTrack,
    payText,
    payMin,
    payMax,
    baseMid,
    annualBonus,
    bonusEst,
    bonusIsEst,
    signOnBonus,
    signOnEst,
    signOnIsEst,
    equityInfo,
    equityEst,
    equityIsEst,
    totalCompEst,
    perksInfo: perks.join(" · "),
    isRemote,
    usExplicit: !foreignOnly && usMatch,
    usEligible: !foreignOnly && (usMatch || worldwide),
    employmentType,
    techStack: foundStack,
    roleLevel,
    minYoe,
    maxYoe,
    expLevel,
    snippet: usefulSnippet(l.description),
    realTalk: extractRealTalk(l.description),
    redFlags,
    highlights,
    matchedSkills: matched.slice(0, 6),
    isStale,
    score,
    nonUsdCurrency
  };
}

function makeId(url, title) {
  return crypto.createHash("sha1").update(`${url || ""}|${title || ""}`).digest("hex").slice(0, 14);
}

function isTechTitle(title) {
  const t = title || "";
  if (!/engineer|developer|software|frontend|backend|full[- ]?stack|research|security|data|android|ios|\bai\b|\bml\b|platform|infra|devops|sre|architect|systems|scientist|technical staff/i.test(t)) {
    return false;
  }
  // Reject non-engineering functions (PM, TPM, Designer, Sales/GTM, Ops, Support, HR, Finance, Solutions/Pre-Sales)
  const nonEng = /\b(product manager|program manager|project manager|product designer|ux designer|ui designer|ux research|graphic designer|account executive|client partner|partnerships|sales engineer|solutions? architect|solutions? engineer|pre-sales|presales|sales|gtm|go-to-market|marketing|ads ops|recruiter|recruiting|talent|people ops|people systems|human resources|\bhr\b|legal|counsel|attorney|finance|accounting|accountant|payroll|controller|customer success|customer support|support specialist|helpdesk|it support|tool admin|developer relations|developer engagement|operations supervisor|operations manager|business analyst|data analyst|supply chain|procurement|produktspezialist)\b/i;
  if (nonEng.test(t) && !/\bsoftware engineer\b/i.test(t)) return false;
  return true;
}

async function fetchJson(url, timeoutMs = 12000) {
  const ctrl = new AbortController();
  const t = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const res = await fetch(url, {
      signal: ctrl.signal,
      headers: { "User-Agent": "OpportunityRadar/5.3 (+https://localhost)" }
    });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  } finally {
    clearTimeout(t);
  }
}

async function fetchGreenhouseBoard([slug, name], out) {
  try {
    const json = await fetchJson(`https://boards-api.greenhouse.io/v1/boards/${slug}/jobs?content=true`, 14000);
    const jobs = json.jobs || [];
    let taken = 0;
    for (const j of jobs) {
      if (taken >= 250) break;
      const title = clean(j.title);
      if (!isTechTitle(title)) continue;
      const desc = htmlToPlainText(decodeEntities(j.content || ""));
      const payText = extractPayText(desc);
      const lead = enrichLead({
        id: makeId(j.absolute_url, title),
        type: "gig",
        source: name,
        company: name,
        title,
        url: j.absolute_url || "",
        meta: clean(j.location?.name || ""),
        description: desc,
        payText,
        postedAt: Date.parse(j.updated_at || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) { out.push(lead); taken++; }
    }
  } catch {}
}

async function fetchAshbyBoard([slug, name], out) {
  try {
    const json = await fetchJson(`https://api.ashbyhq.com/posting-api/job-board/${slug}?includeCompensation=true`, 14000);
    const jobs = json.jobs || [];
    let taken = 0;
    for (const j of jobs) {
      if (taken >= 200) break;
      const title = clean(j.title);
      if (!isTechTitle(title)) continue;
      let desc = j.descriptionHtml ? htmlToPlainText(j.descriptionHtml) : clean(j.descriptionPlain || "");
      let payText = "", payMin = 0, payMax = 0, annualBonus = "", bonusEst = 0, equityInfo = "", equityEst = 0, nonUsdCurrency = false;
      const comp = j.compensation;
      if (comp) {
        const sum = clean(comp.compensationTierSummary || "");
        if (sum && !desc.includes(sum)) desc = `Compensation: ${sum}\n\n${desc}`;
        const comps = comp.compensationTiers?.[0]?.components || [];
        for (const c of comps) {
          const ct = String(c.compensationType || "").toLowerCase();
          const cur = String(c.currencyCode || "USD").toUpperCase();
          if (cur && cur !== "USD" && cur !== "$") { nonUsdCurrency = true; continue; }
          const loRaw = Math.round(Number(c.minValue || 0));
          const hiRaw = Math.round(Number(c.maxValue || 0));
          const isHr = /hour/i.test(String(c.interval || ""));
          const lo = isHr ? loRaw * 2000 : loRaw;
          const hi = isHr ? hiRaw * 2000 : hiRaw;
          if ((ct.includes("salary") || ct.includes("base")) && (lo > 0 || hi > 0)) {
            payMin = lo || hi; payMax = hi || lo;
            payText = lo && hi && lo !== hi ? `$${fmtK(lo)} - $${fmtK(hi)}/yr` : `$${fmtK(hi || lo)}/yr`;
          } else if (ct.includes("bonus") && (lo > 0 || hi > 0)) {
            bonusEst = hi || lo; annualBonus = `$${fmtK(bonusEst)} bonus`;
          } else if (ct.includes("equity") && (lo > 0 || hi > 0)) {
            const val = hi || lo;
            equityEst = val >= 250000 ? Math.round(val / 4) : val;
            equityInfo = val <= 10 ? `${val}% equity` : `$${fmtK(equityEst)}/yr equity`;
          }
        }
      }
      if (!payText) payText = extractPayText(desc);
      const url = j.jobUrl || j.applyUrl || "";
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: name,
        company: name,
        title,
        url,
        meta: [clean(j.location || ""), j.isRemote ? "Remote" : "", clean(j.employmentType || "")].filter(Boolean).join(" | "),
        description: desc,
        payText, payMin, payMax, annualBonus, bonusEst, equityInfo, equityEst, nonUsdCurrency,
        isRemote: !!j.isRemote,
        postedAt: Date.parse(j.publishedAt || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) { out.push(lead); taken++; }
    }
  } catch {}
}

async function fetchLeverBoard([slug, name], out) {
  try {
    const jobs = await fetchJson(`https://api.lever.co/v0/postings/${slug}?mode=json`, 14000);
    if (!Array.isArray(jobs)) return;
    let taken = 0;
    for (const j of jobs) {
      if (taken >= 200) break;
      const title = clean(j.text);
      if (!isTechTitle(title)) continue;
      const parts = [clean(j.descriptionPlain || "")];
      for (const sec of (j.lists || [])) {
        if (sec.text) parts.push(`\n${clean(sec.text)}\n${htmlToPlainText(sec.content || "")}`);
      }
      if (j.additionalPlain) parts.push(clean(j.additionalPlain));
      const desc = parts.filter(Boolean).join("\n\n");
      let payText = "", payMin = 0, payMax = 0, nonUsdCurrency = false;
      if (j.salaryRange) {
        const cur = String(j.salaryRange.currency || "USD").toUpperCase();
        if (cur && cur !== "USD" && cur !== "$") nonUsdCurrency = true;
        else {
          payMin = Math.round(Number(j.salaryRange.min || 0));
          payMax = Math.round(Number(j.salaryRange.max || 0));
          if (payMin || payMax) payText = payMin && payMax && payMin !== payMax ? `$${fmtK(payMin)} - $${fmtK(payMax)}/yr` : `$${fmtK(payMax || payMin)}/yr`;
        }
      }
      if (!payText) payText = extractPayText(desc);
      const url = j.hostedUrl || "";
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: name,
        company: name,
        title,
        url,
        meta: [clean(j.categories?.location || ""), clean(j.workplaceType || ""), clean(j.categories?.commitment || "")].filter(Boolean).join(" | "),
        description: desc,
        payText, payMin, payMax, nonUsdCurrency,
        postedAt: Number(j.createdAt || 0)
      });
      if (!lead.nonUsdCurrency && lead.url) { out.push(lead); taken++; }
    }
  } catch {}
}

async function fetchJobicy(out) {
  for (const ind of ["dev", "data-science", "sysadmin"]) {
    try {
      const json = await fetchJson(`https://jobicy.com/api/v2/remote-jobs?count=100&industry=${ind}`, 12000);
      for (const j of (json.jobs || [])) {
        const cur = String(j.salaryCurrency || "USD").toUpperCase();
        if (cur && cur !== "USD" && cur !== "$") continue;
        const lo = Math.round(Number(j.salaryMin || 0));
        const hi = Math.round(Number(j.salaryMax || 0));
        const desc = htmlToPlainText(j.jobDescription || j.jobExcerpt || "");
        const payText = (lo || hi) ? (lo && hi && lo !== hi ? `$${fmtK(lo)} - $${fmtK(hi)}/yr` : `$${fmtK(hi || lo)}/yr`) : extractPayText(desc);
        const lead = enrichLead({
          id: makeId(j.url, j.jobTitle),
          type: "gig",
          source: "Jobicy",
          company: clean(j.companyName),
          title: clean(j.jobTitle),
          url: j.url || "",
          meta: [clean(j.jobGeo), clean(j.jobLevel)].filter(Boolean).join(" | "),
          description: desc,
          payText, payMin: lo, payMax: hi,
          postedAt: Date.parse(j.pubDate || "") || 0
        });
        if (!lead.nonUsdCurrency && lead.url) out.push(lead);
      }
    } catch {}
  }
}

async function fetchRemotive(out) {
  for (const cat of ["software-dev", "data", "devops-sysadmin"]) {
    try {
      const json = await fetchJson(`https://remotive.com/api/remote-jobs?category=${cat}`, 12000);
      for (const j of (json.jobs || [])) {
        const desc = htmlToPlainText(j.description || "");
        const payText = clean(j.salary || "") || extractPayText(desc);
        const lead = enrichLead({
          id: makeId(j.url, j.title),
          type: "gig",
          source: "Remotive",
          company: clean(j.company_name),
          title: clean(j.title),
          url: j.url || "",
          meta: clean(j.candidate_required_location || "Remote"),
          description: desc,
          payText,
          postedAt: Date.parse(j.publication_date || "") || 0
        });
        if (!lead.nonUsdCurrency && lead.url) out.push(lead);
      }
    } catch {}
  }
}

async function fetchHimalayas(out) {
  for (const offset of [0, 100, 200]) {
    try {
      const json = await fetchJson(`https://himalayas.app/jobs/api?limit=100&offset=${offset}`, 12000);
      for (const j of (json.jobs || [])) {
        const cur = String(j.currency || "USD").toUpperCase();
        if (cur && cur !== "USD" && cur !== "$") continue;
        const lo = Math.round(Number(j.minSalary || 0));
        const hi = Math.round(Number(j.maxSalary || 0));
        const desc = htmlToPlainText(j.description || j.excerpt || "");
        const payText = (lo || hi) ? (lo && hi && lo !== hi ? `$${fmtK(lo)} - $${fmtK(hi)}/yr` : `$${fmtK(hi || lo)}/yr`) : extractPayText(desc);
        const url = j.applicationLink || (j.companySlug ? `https://himalayas.app/companies/${j.companySlug}` : "");
        const lead = enrichLead({
          id: makeId(url, j.title),
          type: "gig",
          source: "Himalayas",
          company: clean(j.companyName),
          title: clean(j.title),
          url,
          meta: [(j.locationRestrictions?.[0] || "Remote"), clean(j.seniority || "")].filter(Boolean).join(" | "),
          description: desc,
          payText, payMin: lo, payMax: hi,
          postedAt: Date.parse(j.pubDate || "") || 0
        });
        if (!lead.nonUsdCurrency && lead.url) out.push(lead);
      }
    } catch {}
  }
}

async function fetchTheMuse(out) {
  for (let page = 1; page <= 10; page++) {
    try {
      const json = await fetchJson(`https://www.themuse.com/api/public/jobs?category=Software%20Engineering&page=${page}`, 12000);
      for (const j of (json.results || [])) {
        const desc = htmlToPlainText(j.contents || "");
        const payText = extractPayText(desc);
        const url = j.refs?.landing_page || "";
        const lead = enrichLead({
          id: makeId(url, j.name),
          type: "gig",
          source: "The Muse",
          company: clean(j.company?.name || ""),
          title: clean(j.name),
          url,
          meta: [clean(j.locations?.[0]?.name || ""), clean(j.levels?.[0]?.name || "")].filter(Boolean).join(" | "),
          description: desc,
          payText,
          postedAt: Date.parse(j.publication_date || "") || 0
        });
        if (!lead.nonUsdCurrency && lead.url) out.push(lead);
      }
    } catch {}
  }
}

async function fetchRemoteOk(out) {
  try {
    const arr = await fetchJson("https://remoteok.com/api", 12000);
    if (!Array.isArray(arr)) return;
    for (const j of arr) {
      if (!j || !j.position) continue;
      const desc = htmlToPlainText(j.description || "");
      const lo = Number(j.salary_min || 0), hi = Number(j.salary_max || 0);
      const payText = hi > 0 ? `$${fmtK(lo || hi)} - $${fmtK(hi)}/yr` : extractPayText(desc);
      const lead = enrichLead({
        id: makeId(j.url, j.position),
        type: "gig",
        source: "RemoteOK",
        company: clean(j.company),
        title: clean(j.position),
        url: j.url || "",
        meta: Array.isArray(j.tags) ? j.tags.slice(0, 5).join(", ") : "Remote",
        description: desc,
        payText, payMin: lo, payMax: hi, isRemote: true,
        postedAt: Date.parse(j.date || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchWorkingNomads(out) {
  try {
    const arr = await fetchJson("https://www.workingnomads.com/api/exposed_jobs/", 12000);
    if (!Array.isArray(arr)) return;
    for (const j of arr.slice(0, 300)) {
      const cat = String(j.category_name || "").toLowerCase();
      if (cat && !/develop|engineer|program|software|data|devops/.test(cat)) continue;
      const desc = htmlToPlainText(j.description || "");
      const lead = enrichLead({
        id: makeId(j.url, j.title),
        type: "gig",
        source: "Working Nomads",
        company: clean(j.company_name),
        title: clean(j.title),
        url: j.url || "",
        meta: clean(j.location || "Remote"),
        description: desc,
        payText: extractPayText(desc),
        isRemote: true,
        postedAt: Date.parse(j.pub_date || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchHackerNews(out) {
  try {
    const s = await fetchJson("https://hn.algolia.com/api/v1/search_by_date?tags=story,author_whoishiring&hitsPerPage=10", 12000);
    const hit = (s.hits || []).find(h => /who is hiring/i.test(h.title || ""));
    if (!hit) return;
    const item = await fetchJson(`https://hn.algolia.com/api/v1/items/${hit.objectID}`, 14000);
    for (const c of (item.children || [])) {
      if (!c?.text) continue;
      const plain = htmlToPlainText(c.text);
      const header = plain.split("\n")[0].trim();
      if (/no longer taking applications|positions? filled|roles? filled|hiring paused/i.test(plain.slice(0, 220))) continue;
      const seg = header.split(/\s*\|\s*/);
      if (seg.length < 3) continue;
      let company = clean(seg[0]).replace(/\(?https?:\/\/\S+\)?/g, "").replace(/\([^)]*\)/g, "").trim();
      if (company.length > 38) company = company.slice(0, 38).trim();
      if (!company) continue;
      const urlM = c.text.match(/href="(https?:\/\/[^"]+)"/i);
      const url = (urlM && !urlM[1].includes("news.ycombinator.com")) ? urlM[1] : `https://news.ycombinator.com/item?id=${c.id}`;
      const lead = enrichLead({
        id: makeId(url, header),
        type: "gig",
        source: "HN Who's Hiring",
        company,
        title: clean(header.slice(0, 120)),
        url,
        meta: clean(seg[1] || ""),
        description: plain,
        payText: extractPayText(plain),
        postedAt: Number(c.created_at_i || 0) * 1000
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchAmazon(out) {
  try {
    const json = await fetchJson("https://www.amazon.jobs/en/search.json?normalized_country_code[]=USA&category[]=software-development&offset=0&result_limit=100", 14000);
    for (const j of (json.jobs || [])) {
      const title = clean(j.title);
      if (!isTechTitle(title)) continue;
      const desc = clean(`${j.description || ""}\n\n${j.basic_qualifications || ""}\n\n${j.preferred_qualifications || ""}`);
      const url = j.job_path ? `https://www.amazon.jobs${j.job_path}` : "";
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: "Amazon",
        company: "Amazon",
        title,
        url,
        meta: clean(j.normalized_location || j.location || "USA"),
        description: desc,
        payText: extractPayText(desc),
        postedAt: Date.parse(j.posted_date || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchMicrosoft(out) {
  try {
    const json = await fetchJson("https://gcsservices.careers.microsoft.com/search/api/v1/search?l=en_us&pg=1&pgSz=50&o=Relevance&flt=true&q=software%20engineer&lc=United%20States", 14000);
    const jobs = json.operationResult?.result?.jobs || [];
    for (const j of jobs) {
      const title = clean(j.title);
      if (!isTechTitle(title)) continue;
      const desc = htmlToPlainText(j.properties?.description || "");
      const url = j.jobId ? `https://jobs.careers.microsoft.com/global/en/job/${j.jobId}` : "";
      const locs = Array.isArray(j.properties?.locations) ? j.properties.locations.join(", ") : "United States";
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: "Microsoft",
        company: "Microsoft",
        title,
        url,
        meta: clean(locs),
        description: desc,
        payText: extractPayText(desc),
        postedAt: Date.parse(j.postingDate || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchNetflix(out) {
  try {
    const json = await fetchJson("https://explore.jobs.netflix.net/api/apply/v2/jobs?domain=netflix.com&query=software+engineer&location=United+States&start=0&num=60&sort_by=new", 14000);
    for (const j of (json.positions || [])) {
      const title = clean(j.name);
      if (!isTechTitle(title)) continue;
      const desc = htmlToPlainText(j.job_description || "");
      const url = j.canonicalPositionUrl || "";
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: "Netflix",
        company: "Netflix",
        title,
        url,
        meta: clean(j.location || "United States"),
        description: desc,
        payText: extractPayText(desc),
        postedAt: Number(j.t_create || 0) * 1000
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchWorkdayBoard([company, host, tenant, site], out) {
  try {
    const ctrl = new AbortController();
    const t = setTimeout(() => ctrl.abort(), 14000);
    const res = await fetch(`https://${host}/wday/cxs/${tenant}/${site}/jobs`, {
      method: "POST",
      signal: ctrl.signal,
      headers: { "Content-Type": "application/json", "User-Agent": "OpportunityRadar/4.0" },
      body: JSON.stringify({ appliedFacets: {}, limit: 20, offset: 0, searchText: "Software Engineer" })
    });
    clearTimeout(t);
    if (!res.ok) return;
    const json = await res.json();
    for (const j of (json.jobPostings || [])) {
      const title = clean(j.title);
      if (!isTechTitle(title)) continue;
      const url = j.externalPath ? `https://${host}/en-US/${site}${j.externalPath}` : "";
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: company,
        company,
        title,
        url,
        meta: clean(j.locationsText || "United States"),
        description: `${company} — ${title} (${clean(j.locationsText || "")}). Posted ${clean(j.postedOn || "")}.`,
        payText: "",
        postedAt: Date.now() - 86400000
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchGitHubBounties(out) {
  try {
    const q = encodeURIComponent("is:issue is:open label:bounty");
    const json = await fetchJson(`https://api.github.com/search/issues?q=${q}&sort=created&order=desc&per_page=50`, 12000);
    for (const j of (json.items || [])) {
      const desc = clean(j.body || "");
      const repo = String(j.repository_url || "").split("/").slice(-2).join("/");
      const payText = extractPayText(`${j.title} ${desc}`) || "Open bounty";
      const lead = enrichLead({
        id: makeId(j.html_url, j.title),
        type: "oss",
        source: "GitHub Bounty",
        company: repo,
        title: clean(j.title),
        url: j.html_url || "",
        meta: "Claimable OSS bounty",
        description: desc,
        payText,
        postedAt: Date.parse(j.created_at || "") || 0
      });
      if (lead.url) out.push(lead);
    }
  } catch {}
}

async function runPool(tasks, concurrency = 16, onProgress) {
  let idx = 0;
  async function worker() {
    while (idx < tasks.length) {
      const i = idx++;
      await tasks[i]();
      if (onProgress) onProgress(i + 1, tasks.length);
    }
  }
  await Promise.all(Array.from({ length: Math.min(concurrency, tasks.length) }, worker));
}

function safeHttpUrl(u) {
  if (typeof u !== "string") return "";
  let s = u.trim();
  if (!/^https?:\/\//i.test(s)) return "";
  // Upgrade plain http:// job URLs (e.g. Squarespace, CircleCI) to https://
  if (/^http:\/\//i.test(s)) s = "https://" + s.slice(7);
  // PostHog disabled its hosted Ashby portal (returns 404); route to its live careers page
  if (/^https:\/\/jobs\.ashbyhq\.com\/PostHog\//i.test(s)) return "https://posthog.com/careers";
  return s;
}

function dedupeLeads(list) {
  const byId = new Map();
  const byKey = new Map();
  for (const l of list) {
    const cleanUrl = safeHttpUrl(l.url);
    if (!cleanUrl) continue;
    l.url = cleanUrl;
    const prevId = byId.get(l.id);
    if (prevId) {
      if ((l.baseMid || 0) > (prevId.baseMid || 0) || (l.description || "").length > (prevId.description || "").length) {
        byId.set(l.id, l);
      }
      continue;
    }
    // Cross-source dedupe by normalized (company + title) so Greenhouse & Jobicy don't duplicate
    const co = (l.company || "").toLowerCase().replace(/[^a-z0-9]/g, "");
    const ti = (l.title || "").toLowerCase().replace(/[^a-z0-9]/g, "");
    const key = co.length >= 2 && ti.length >= 6 ? `${co}|${ti}` : "";
    if (key && byKey.has(key)) {
      const existing = byKey.get(key);
      const lRich = (l.baseMid > 0 ? 2 : 0) + (l.equityEst > 0 ? 1 : 0) + ((l.description || "").length > 500 ? 1 : 0);
      const eRich = (existing.baseMid > 0 ? 2 : 0) + (existing.equityEst > 0 ? 1 : 0) + ((existing.description || "").length > 500 ? 1 : 0);
      if (lRich > eRich || (lRich === eRich && l.baseMid > existing.baseMid)) {
        byId.delete(existing.id);
        byId.set(l.id, l);
        byKey.set(key, l);
      }
      continue;
    }
    byId.set(l.id, l);
    if (key) byKey.set(key, l);
  }
  return Array.from(byId.values());
}

async function fetchSmartRecruitersBoard([slug, name], out) {
  try {
    const json = await fetchJson(`https://api.smartrecruiters.com/v1/companies/${slug}/postings?limit=100`, 12000);
    for (const j of (json.content || [])) {
      const title = clean(j.name);
      if (!isTechTitle(title)) continue;
      const loc = [j.location?.city, j.location?.region, j.location?.country].filter(Boolean).join(", ");
      const url = `https://jobs.smartrecruiters.com/${slug}/${j.id}`;
      const lead = enrichLead({
        id: makeId(url, title),
        type: "gig",
        source: name,
        company: name,
        title,
        url,
        meta: loc || (j.location?.remote ? "Remote" : ""),
        description: `${title} at ${name} (${loc}). ${j.department?.label || ""}`,
        payText: "",
        isRemote: !!j.location?.remote,
        postedAt: Date.parse(j.releasedDate || "") || 0
      });
      if (!lead.nonUsdCurrency && lead.url) out.push(lead);
    }
  } catch {}
}

async function fetchBugBounties(out) {
  // 1. Live Bugcrowd paid programs (max_payout > 0)
  try {
    const bc = await fetchJson("https://raw.githubusercontent.com/arkadiyt/bounty-targets-data/main/data/bugcrowd_data.json", 14000);
    const paid = (Array.isArray(bc) ? bc : [])
      .filter(x => x && x.max_payout > 0 && x.url)
      .sort((a, b) => (b.max_payout || 0) - (a.max_payout || 0))
      .slice(0, 120);
    for (const x of paid) {
      const maxP = Math.round(Number(x.max_payout) || 0);
      const scopes = (x.targets?.in_scope || []).slice(0, 5).map(s => s.target || s.name).filter(Boolean).join(", ");
      const title = `${clean(x.name)} — Bug Bounty (Up to $${maxP.toLocaleString()})`;
      const lead = enrichLead({
        id: makeId(x.url, title),
        type: "bounty",
        source: "Bugcrowd",
        company: clean(x.name),
        title,
        url: x.url,
        meta: `Bugcrowd · Paid Bounty · Safe Harbor: ${x.safe_harbor || "standard"}`,
        description: `Live Bugcrowd paid bounty program for ${clean(x.name)}. Max payout: $${maxP.toLocaleString()}.\nIn-scope targets: ${scopes || "See program page"}`,
        payText: `Up to $${maxP.toLocaleString()} bounty`,
        payMin: maxP,
        payMax: maxP,
        isRemote: true,
        postedAt: Date.now()
      });
      out.push(lead);
    }
  } catch {}

  // 2. Live HackerOne paid open programs
  try {
    const h1 = await fetchJson("https://raw.githubusercontent.com/arkadiyt/bounty-targets-data/main/data/hackerone_data.json", 14000);
    const paid = (Array.isArray(h1) ? h1 : [])
      .filter(x => x && x.offers_bounties && x.submission_state === "open" && (x.url || x.handle))
      .slice(0, 120);
    for (const x of paid) {
      const url = x.url || `https://hackerone.com/${x.handle}`;
      const scopes = (x.targets?.in_scope || []).slice(0, 5).map(s => s.asset_identifier).filter(Boolean).join(", ");
      const title = `${clean(x.name)} — Paid Bug Bounty Program`;
      const lead = enrichLead({
        id: makeId(url, title),
        type: "bounty",
        source: "HackerOne",
        company: clean(x.name),
        title,
        url,
        meta: `HackerOne · Paid Bounty${x.response_efficiency_percentage ? ` · ${x.response_efficiency_percentage}% response` : ""}`,
        description: `Active HackerOne paid bug bounty program for ${clean(x.name)}.\nIn-scope assets: ${scopes || "See program page"}`,
        payText: "Paid Bounty",
        isRemote: true,
        postedAt: Date.now()
      });
      out.push(lead);
    }
  } catch {}

  // 3. Live Algora Paid Open-Source Code Bounties (GitHub PR cash rewards)
  try {
    const gh = await fetchJson("https://api.github.com/search/issues?q=is:open+is:issue+label:%22%F0%9F%92%8E+Bounty%22&sort=updated&per_page=30", 12000);
    for (const it of (gh.items || [])) {
      const repo = (it.repository_url || "").split("/").slice(-2).join("/");
      const body = clean(it.body || "");
      const amtM = `${it.title || ""} ${body}`.match(/\$([0-9,]{2,6})/);
      const amt = amtM ? parseInt(amtM[1].replace(/,/g, ""), 10) : 0;
      const lead = enrichLead({
        id: makeId(it.html_url, it.title),
        type: "bounty",
        source: "Algora Code Bounty",
        company: repo || "Open Source",
        title: clean(it.title),
        url: it.html_url,
        meta: `Paid OSS PR Bounty · ${repo}`,
        description: body.slice(0, 2000),
        payText: amt >= 50 ? `$${amt.toLocaleString()} PR bounty` : "Paid PR bounty",
        isRemote: true,
        postedAt: Date.parse(it.updated_at || it.created_at || "") || Date.now()
      });
      if (lead.url) out.push(lead);
    }
  } catch {}
}

async function startLiveScan() {
  if (scanState.scanning) return;
  scanState.scanning = true;
  const prevFirstSeen = new Map(allLeads.map(l => [l.id, l.firstSeenAt || l.postedAt || 0]));
  const collected = [];
  const tasks = [
    ...GREENHOUSE_BOARDS.map(b => () => fetchGreenhouseBoard(b, collected)),
    ...ASHBY_BOARDS.map(b => () => fetchAshbyBoard(b, collected)),
    ...LEVER_BOARDS.map(b => () => fetchLeverBoard(b, collected)),
    ...SMARTRECRUITERS_BOARDS.map(b => () => fetchSmartRecruitersBoard(b, collected)),
    () => fetchAmazon(collected),
    () => fetchMicrosoft(collected),
    () => fetchNetflix(collected),
    () => fetchWorkdayBoard(["Nvidia", "nvidia.wd5.myworkdayjobs.com", "nvidia", "NVIDIAExternalCareerSite"], collected),
    () => fetchWorkdayBoard(["Salesforce", "salesforce.wd12.myworkdayjobs.com", "salesforce", "External_Career_Site"], collected),
    () => fetchWorkdayBoard(["Adobe", "adobe.wd5.myworkdayjobs.com", "adobe", "external_experienced"], collected),
    () => fetchBugBounties(collected),
    () => fetchJobicy(collected),
    () => fetchRemotive(collected),
    () => fetchHimalayas(collected),
    () => fetchTheMuse(collected),
    () => fetchRemoteOk(collected),
    () => fetchWorkingNomads(collected),
    () => fetchHackerNews(collected),
    () => fetchGitHubBounties(collected)
  ];
  scanState.totalPacks = tasks.length;
  scanState.completedPacks = 0;
  let lastFlush = 0;

  await runPool(tasks, 18, (done) => {
    scanState.completedPacks = done;
    const now = Date.now();
    if (now - lastFlush > 1500 && collected.length > 50) {
      lastFlush = now;
      const merged = dedupeLeads([...collected, ...allLeads]);
      allLeads = merged;
    }
  });

  // Only replace cache if we actually fetched a healthy live set (never wipe cache when offline!)
  if (collected.length >= 30 || allLeads.length === 0) {
    const scanNow = Date.now();
    const deduped = dedupeLeads(collected);
    let newlyDetected = 0;
    for (const l of deduped) {
      const prev = prevFirstSeen.get(l.id);
      if (prev && prev > 0) {
        l.firstSeenAt = prev;
      } else {
        l.firstSeenAt = prevFirstSeen.size > 0 ? scanNow : (l.postedAt || scanNow);
        if (prevFirstSeen.size > 0) newlyDetected++;
      }
      l.isJustPosted = (l.postedAt > 0 && (scanNow - l.postedAt) <= 24 * 3600000)
        || (prevFirstSeen.size > 0 && (scanNow - l.firstSeenAt) <= 6 * 3600000);
    }
    allLeads = deduped;
    scanState.newlyDetected = newlyDetected;
    saveCache();
  }
  scanState.scanning = false;
  scanState.lastScanAt = Date.now();
  console.log(`Live scan complete: ${allLeads.length} USD leads & bounties (${scanState.newlyDetected || 0} brand-new) across ${tasks.length} boards/feeds.`);
}

// Real-time background poller: checks all boards every 10 minutes to catch brand-new postings immediately
setInterval(() => {
  if (!scanState.scanning) startLiveScan();
}, 10 * 60 * 1000);

function yoeBucket(l) {
  const y = l.minYoe >= 0 ? l.minYoe : 3;
  if (y <= 2) return 0;
  if (y <= 5) return 1;
  if (y <= 8) return 2;
  return 3;
}

function computeBenchmarks(leads) {
  const buckets = [
    { key: 0, label: "0–2 yrs", baseVals: [], tcVals: [] },
    { key: 1, label: "3–5 yrs", baseVals: [], tcVals: [] },
    { key: 2, label: "6–8 yrs", baseVals: [], tcVals: [] },
    { key: 3, label: "9+ yrs", baseVals: [], tcVals: [] }
  ];
  const fallbackBase = [130000, 175000, 205000, 235000];
  const fallbackTc = [165000, 235000, 295000, 370000];

  const allBase = [];
  const allTc = [];
  let equityCount = 0, bonusCount = 0, todayCount = 0;
  const now = Date.now();

  for (const l of leads) {
    if (l.nonUsdCurrency) continue;
    if (l.equityInfo) equityCount++;
    if (l.annualBonus || l.signOnBonus) bonusCount++;
    if (l.postedAt && now - l.postedAt < 86400000) todayCount++;
    const b = buckets[yoeBucket(l)];
    if (l.baseMid >= 40000) {
      b.baseVals.push(l.baseMid);
      allBase.push(l.baseMid);
    }
    if (l.baseMid >= 40000 && l.totalCompEst > l.baseMid) {
      b.tcVals.push(l.totalCompEst);
      allTc.push(l.totalCompEst);
    }
  }

  const quantile = (arr, q) => arr.length ? arr[Math.min(arr.length - 1, Math.floor(arr.length * q))] : 0;
  allBase.sort((a, b) => a - b);
  allTc.sort((a, b) => a - b);

  const yoeStats = buckets.map((b, i) => {
    b.baseVals.sort((a, c) => a - c);
    b.tcVals.sort((a, c) => a - c);
    const liveBase = b.baseVals.length >= 5;
    const liveTc = b.tcVals.length >= 5;
    return {
      bucket: i,
      label: b.label,
      nBase: b.baseVals.length,
      nTc: b.tcVals.length,
      p25Base: liveBase ? quantile(b.baseVals, 0.25) : Math.round(fallbackBase[i] * 0.85),
      medianBase: liveBase ? quantile(b.baseVals, 0.5) : fallbackBase[i],
      p75Base: liveBase ? quantile(b.baseVals, 0.75) : Math.round(fallbackBase[i] * 1.18),
      medianTc: liveTc ? quantile(b.tcVals, 0.5) : fallbackTc[i]
    };
  });

  const userYoe = Math.max(0, CURRENT_YEAR - (userState.userStartYear || 2021));
  const userBucket = userYoe <= 2 ? 0 : userYoe <= 5 ? 1 : userYoe <= 8 ? 2 : 3;
  const overallMedBase = quantile(allBase, 0.5) || 175000;

  // Market Signal 1: Skill Comp Lift (which skills add the highest +$k/yr over overall median)
  const skillBuckets = new Map();
  const coSurge = new Map();
  const freshOutliers = [];
  for (const l of leads) {
    if (l.nonUsdCurrency) continue;
    if (l.baseMid >= 45000 && Array.isArray(l.techStack)) {
      for (const sk of l.techStack) {
        if (!skillBuckets.has(sk)) skillBuckets.set(sk, []);
        skillBuckets.get(sk).push(l.baseMid);
      }
    }
    const co = l.company || l.source || "";
    if (co) {
      if (!coSurge.has(co)) coSurge.set(co, { company: co, fresh14: 0, total: 0, bases: [] });
      const entry = coSurge.get(co);
      entry.total++;
      if (l.postedAt && now - l.postedAt <= 14 * 86400000) entry.fresh14++;
      if (l.baseMid >= 45000) entry.bases.push(l.baseMid);
    }
    if (l.baseMid >= 160000 && l.postedAt && now - l.postedAt <= 7 * 86400000 && l.roleLevel !== "management" && l.roleLevel !== "junior") {
      freshOutliers.push(l);
    }
  }

  const skillLift = [...skillBuckets.entries()]
    .filter(([, vals]) => vals.length >= 12)
    .map(([skill, vals]) => {
      vals.sort((a, b) => a - b);
      const med = quantile(vals, 0.5);
      return { skill, medianBase: med, lift: med - overallMedBase, n: vals.length };
    })
    .sort((a, b) => b.lift - a.lift)
    .slice(0, 8);

  const hiringSurge = [...coSurge.values()]
    .filter(c => c.fresh14 >= 2)
    .sort((a, b) => b.fresh14 - a.fresh14 || b.total - a.total)
    .slice(0, 8)
    .map(c => {
      c.bases.sort((a, b) => a - b);
      return { company: c.company, fresh14: c.fresh14, total: c.total, medianBase: quantile(c.bases, 0.5) };
    });

  freshOutliers.sort((a, b) => (b.totalCompEst || b.baseMid) - (a.totalCompEst || a.baseMid));
  const outliers48h = freshOutliers.slice(0, 6).map(l => ({
    id: l.id, company: l.company, title: l.title, baseMid: l.baseMid,
    totalCompEst: l.totalCompEst, postedAt: l.postedAt, isRemote: l.isRemote
  }));

  return {
    totalLeads: leads.length,
    pricedCount: allBase.length,
    equityCount,
    bonusCount,
    todayCount,
    medianBase: overallMedBase,
    medianTc: quantile(allTc, 0.5),
    userStartYear: userState.userStartYear || 2021,
    userYoe,
    userBucket,
    yoeStats,
    skillLift,
    hiringSurge,
    outliers48h
  };
}

function buildTasteProfile(leads) {
  const stackW = new Map();
  const wordW = new Map();
  const coW = new Map();
  const titleTokens = (t) => (String(t || "").toLowerCase().match(/\b(ai|ml|llm|frontend|backend|fullstack|full-stack|distributed|infra|infrastructure|platform|systems|security|mobile|android|ios|data|cloud|devtools|compiler|graphics|gpu|robotics|crypto|blockchain|embedded|firmware|hardware|payments|fintech)\b/g) || []);
  let saves = 0, passes = 0;
  for (const l of leads) {
    const isSaved = !!userState.saved?.[l.id];
    const isHidden = !!userState.hidden?.[l.id];
    if (!isSaved && !isHidden) continue;
    const w = isSaved ? 1 : -1;
    if (isSaved) saves++;
    else passes++;
    for (const sk of (l.techStack || [])) stackW.set(sk, (stackW.get(sk) || 0) + w * 2.5);
    for (const tk of titleTokens(l.title)) wordW.set(tk, (wordW.get(tk) || 0) + w * 2.0);
    if (l.company) coW.set(l.company.toLowerCase(), (coW.get(l.company.toLowerCase()) || 0) + w * 3.5);
  }
  const topLiked = [...stackW.entries(), ...wordW.entries()].filter(([, v]) => v > 0).sort((a, b) => b[1] - a[1]).slice(0, 4).map(([k]) => k);
  const topAvoided = [...stackW.entries(), ...wordW.entries()].filter(([, v]) => v < 0).sort((a, b) => a[1] - b[1]).slice(0, 3).map(([k]) => k);
  return {
    saves, passes, topLiked, topAvoided,
    scoreDelta(l) {
      if (saves + passes === 0) return 0;
      let d = 0;
      for (const sk of (l.techStack || [])) d += (stackW.get(sk) || 0);
      for (const tk of titleTokens(l.title)) d += (wordW.get(tk) || 0);
      if (l.company) d += (coW.get(l.company.toLowerCase()) || 0);
      return Math.max(-15, Math.min(18, Math.round(d)));
    }
  };
}

function sendJson(res, obj, code = 200) {
  const body = JSON.stringify(obj);
  res.writeHead(code, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store"
  });
  res.end(body);
}

function csvEscape(v) {
  const s = String(v ?? "");
  return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
}

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml"
};

const server = http.createServer(async (req, res) => {
  const u = new URL(req.url, `http://localhost:${PORT}`);
  const p = u.pathname;

  if (p === "/api/mega-jobs" && req.method === "GET") {
    const byUrl = new Map();
    const scoreRich = (j) => (j.payAmount > 0 ? 4 : 0) + (j.isRemote ? 1 : 0) + (j.techStack ? 1 : 0) + (j.minYoe >= 0 ? 1 : 0);
    for (const l of getMegaJobs()) {
      if (!l || !l.url || !isSweTitle(l.title)) continue;
      byUrl.set(l.url, { ...l, description: (l.description || "").slice(0, 480) });
    }
    for (const l of allLeads) {
      if (!l || !l.url || l.nonUsdCurrency || ("gig" === l.type && !isSweTitle(l.title))) continue;
      const cand = {
        source: l.source || "", company: l.company || "", title: l.title || "",
        url: l.url, meta: l.meta || "", payText: l.payText || "", payAmount: l.payAmount || 0,
        payMin: l.payMin || 0, payMax: l.payMax || 0,
        annualBonus: l.annualBonus || "", equityInfo: l.equityInfo || "",
        isRemote: Boolean(l.isRemote),
        minYoe: l.minYoe ?? -1, maxYoe: l.maxYoe ?? -1,
        techStack: Array.isArray(l.techStack) ? l.techStack.join(" · ") : (l.techStack || ""),
        realTalk: l.realTalk || "",
        description: (l.description || "").slice(0, 480), postedAt: l.postedAt || 0
      };
      const prev = byUrl.get(l.url);
      if (!prev || scoreRich(cand) > scoreRich(prev)) byUrl.set(l.url, cand);
    }
    const combined = [...byUrl.values()];
    const payload = Buffer.from(JSON.stringify(combined), "utf8");
    const ae = String(req.headers["accept-encoding"] || "");
    if (ae.includes("gzip")) {
      const gz = zlib.gzipSync(payload, { level: 4 });
      res.writeHead(200, { "Content-Type": "application/json; charset=utf-8", "Content-Encoding": "gzip", "Access-Control-Allow-Origin": "*" });
      return res.end(gz);
    }
    res.writeHead(200, { "Content-Type": "application/json; charset=utf-8", "Access-Control-Allow-Origin": "*" });
    return res.end(payload);
  }

  if (p === "/api/jobs" && req.method === "GET") {
    syncIdAndUrlMaps();
    const taste = buildTasteProfile(allLeads);
    const cleanLeads = allLeads.filter(l => !userState.hidden[l.id] && !l.nonUsdCurrency);
    const benchmarks = computeBenchmarks(cleanLeads);
    // Strip heavy full descriptions from list payload (~80% smaller); apply Taste Engine delta live
    const lightLeads = cleanLeads.map(({ description, ...rest }) => {
      const tasteDelta = taste.scoreDelta(rest);
      return {
        ...rest,
        tasteDelta,
        score: Math.max(15, Math.min(99, (rest.score || 50) + tasteDelta))
      };
    });
    return sendJson(res, {
      scan: scanState,
      benchmarks,
      taste: { saves: taste.saves, passes: taste.passes, topLiked: taste.topLiked, topAvoided: taste.topAvoided },
      userState,
      leads: lightLeads
    });
  }

  if (p === "/api/sync" && req.method === "POST") {
    let body = "";
    for await (const chunk of req) body += chunk;
    try {
      const inc = JSON.parse(body || "{}");
      syncIdAndUrlMaps();
      // Merge incoming URL-keyed state from mobile
      if (inc.savedByUrl && typeof inc.savedByUrl === "object") {
        for (const [rawU, st] of Object.entries(inc.savedByUrl)) {
          const nu = normalizeSyncUrl(rawU);
          if (nu && st) userState.savedByUrl[nu] = st;
        }
      }
      if (inc.viewedByUrl && typeof inc.viewedByUrl === "object") {
        for (const [rawU, ts] of Object.entries(inc.viewedByUrl)) {
          const nu = normalizeSyncUrl(rawU);
          if (nu && ts) userState.viewedByUrl[nu] = Math.max(Number(userState.viewedByUrl[nu] || 0), Number(ts) || Date.now());
        }
      }
      if (inc.hiddenByUrl && typeof inc.hiddenByUrl === "object") {
        for (const [rawU, v] of Object.entries(inc.hiddenByUrl)) {
          const nu = normalizeSyncUrl(rawU);
          if (nu && v) userState.hiddenByUrl[nu] = true;
        }
      }
      if (inc.notesByUrl && typeof inc.notesByUrl === "object") {
        for (const [rawU, n] of Object.entries(inc.notesByUrl)) {
          const nu = normalizeSyncUrl(rawU);
          if (nu && n && !userState.notesByUrl[nu]) userState.notesByUrl[nu] = String(n);
        }
      }
      syncIdAndUrlMaps();
      saveUserState();
      return sendJson(res, {
        ok: true,
        syncedAt: Date.now(),
        savedByUrl: userState.savedByUrl,
        viewedByUrl: userState.viewedByUrl,
        hiddenByUrl: userState.hiddenByUrl,
        notesByUrl: userState.notesByUrl
      });
    } catch (e) {
      return sendJson(res, { error: e.message }, 400);
    }
  }

  if (p.startsWith("/api/job/") && req.method === "GET") {
    const id = decodeURIComponent(p.slice("/api/job/".length));
    const found = allLeads.find(l => l.id === id);
    if (!found) return sendJson(res, { error: "Not found" }, 404);
    return sendJson(res, { id: found.id, description: found.description || found.snippet || "" });
  }

  if (p === "/api/refresh" && req.method === "POST") {
    startLiveScan();
    return sendJson(res, { ok: true, scan: scanState });
  }

  if (p === "/api/ai-tailor" && req.method === "POST") {
    let body = "";
    for await (const chunk of req) body += chunk;
    try {
      const { id, mode } = JSON.parse(body || "{}");
      const job = allLeads.find(l => l.id === id);
      if (!job) return sendJson(res, { error: "Job not found" }, 404);
      const apiKey = userState.geminiApiKey || process.env.GEMINI_API_KEY || "";
      const stack = (job.techStack || []).join(", ") || "full-stack engineering";
      const resume = (userState.resumeText || "").trim();
      const yoe = Math.max(1, CURRENT_YEAR - (userState.userStartYear || 2021));

      if (apiKey) {
        try {
          const prompt = mode === "dm"
            ? `Write a crisp, high-signal 3-sentence LinkedIn/email outreach message to a hiring manager at ${job.company} for "${job.title}". Candidate has ${yoe} years of SWE experience (since ${userState.userStartYear || 2021}). Resume context: ${resume.slice(0, 1200)}. Role details: ${(job.description || job.snippet || "").slice(0, 1500)}. No fluff, no buzzwords.`
            : `Write 3 concise, quantified resume bullet points tailored for "${job.title}" at ${job.company} (stack: ${stack}). Candidate has ${yoe} years of SWE experience. Candidate resume: ${resume.slice(0, 1500)}. Job description: ${(job.description || job.snippet || "").slice(0, 2000)}. Output 3 bullet points starting with "- ".`;
          const gRes = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(apiKey)}`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }] })
          });
          if (gRes.ok) {
            const gJson = await gRes.json();
            const text = gJson.candidates?.[0]?.content?.parts?.[0]?.text;
            if (text) return sendJson(res, { ok: true, provider: "gemini-2.5-flash", text: text.trim() });
          }
        } catch {}
      }

      // Smart local fallback (works offline / without API key!)
      const matched = (job.techStack || []).filter(s => !resume || resume.toLowerCase().includes(s.toLowerCase()));
      const missing = (job.techStack || []).filter(s => resume && !resume.toLowerCase().includes(s.toLowerCase()));
      const text = mode === "dm"
        ? `Hi — I saw ${job.company} is hiring a ${job.title}. I've been building production software for ${yoe} years (since ${userState.userStartYear || 2021}) with deep hands-on work in ${(matched.length ? matched : job.techStack || ["TypeScript", "Python"]).slice(0, 3).join(", ")}. I'd love to share a quick note on how my background maps to this team — open to a 10-min chat this week?`
        : [
            `- Architected and shipped production systems using ${(matched.length ? matched : job.techStack || ["TypeScript", "React", "SQL"]).slice(0, 3).join(", ")}, directly aligning with ${job.company}'s ${job.title} stack.`,
            `- Led end-to-end delivery across ${yoe}+ years of software engineering, improving reliability, latency, and developer velocity across core customer-facing workflows.`,
            missing.length
              ? `- Rapidly ramped on adjacent infrastructure (${missing.slice(0, 3).join(", ")}) to deliver resilient, measurable product impact.`
              : `- Collaborated cross-functionally with product, design, and infra teams to scale high-throughput services.`
          ].join("\n");
      return sendJson(res, { ok: true, provider: "local", text });
    } catch (e) {
      return sendJson(res, { error: e.message }, 400);
    }
  }

  if (p === "/api/state" && req.method === "POST") {
    let body = "";
    for await (const chunk of req) body += chunk;
    try {
      const patch = JSON.parse(body || "{}");
      let needsRescore = false;
      if (patch.saved !== undefined) {
        // Also remove any URL that was unsaved on Web
        const idToUrl = new Map(allLeads.map(l => [l.id, normalizeSyncUrl(l.url)]));
        for (const oldId of Object.keys(userState.saved || {})) {
          if (!patch.saved[oldId]) {
            const nu = idToUrl.get(oldId);
            if (nu) delete userState.savedByUrl[nu];
          }
        }
        userState.saved = patch.saved;
      }
      if (patch.viewed !== undefined) {
        const idToUrl = new Map(allLeads.map(l => [l.id, normalizeSyncUrl(l.url)]));
        for (const oldId of Object.keys(userState.viewed || {})) {
          if (!patch.viewed[oldId]) {
            const nu = idToUrl.get(oldId);
            if (nu) delete userState.viewedByUrl[nu];
          }
        }
        userState.viewed = patch.viewed;
      }
      if (patch.hidden !== undefined) userState.hidden = patch.hidden;
      if (patch.notes !== undefined) userState.notes = patch.notes;
      if (patch.appliedAt !== undefined) userState.appliedAt = patch.appliedAt;
      if (Array.isArray(patch.offers)) userState.offers = patch.offers;
      if (patch.geminiApiKey !== undefined) userState.geminiApiKey = String(patch.geminiApiKey || "").trim();
      if (patch.resumeText !== undefined) userState.resumeText = String(patch.resumeText || "").slice(0, 20000);
      if (patch.userStartYear !== undefined) userState.userStartYear = Number(patch.userStartYear) || 2021;
      if (Array.isArray(patch.skills)) { userState.skills = patch.skills; needsRescore = true; }
      syncIdAndUrlMaps();
      saveUserState();
      if (needsRescore) allLeads = allLeads.map(l => enrichLead(l));
      return sendJson(res, { ok: true, userState });
    } catch (e) {
      return sendJson(res, { error: e.message }, 400);
    }
  }

  if (p === "/api/check-url" && req.method === "GET") {
    const targetUrl = safeHttpUrl(u.searchParams.get("url") || "");
    const leadId = u.searchParams.get("id") || "";
    if (!targetUrl) return sendJson(res, { ok: false, dead: true, status: 400 });
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), 4500);
    try {
      let r = await fetch(targetUrl, {
        method: "HEAD",
        redirect: "follow",
        signal: ctrl.signal,
        headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36" }
      });
      if (r.status === 405 || r.status === 501) {
        r = await fetch(targetUrl, {
          method: "GET",
          redirect: "follow",
          signal: ctrl.signal,
          headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36" }
        });
      }
      const dead = r.status === 404 || r.status === 410;
      if (dead && leadId) {
        const before = allLeads.length;
        allLeads = allLeads.filter(l => l.id !== leadId);
        if (allLeads.length !== before) saveCache();
      }
      return sendJson(res, { ok: !dead, dead, status: r.status });
    } catch {
      return sendJson(res, { ok: true, dead: false, status: 0 });
    } finally {
      clearTimeout(timer);
    }
  }

  if (p === "/api/export.csv" && req.method === "GET") {
    const rows = [
      ["Company", "Title", "Base Min", "Base Max", "Base Mid", "Est TC", "Bonus", "Sign-On", "Equity", "YoE", "Remote", "US", "Type", "Stack", "Match %", "URL"]
    ];
    for (const l of allLeads) {
      if (userState.hidden[l.id] || l.nonUsdCurrency) continue;
      rows.push([
        l.company, l.title, l.payMin, l.payMax, l.baseMid, l.totalCompEst,
        l.annualBonus, l.signOnBonus, l.equityInfo, l.expLevel,
        l.isRemote ? "Yes" : "No", l.usExplicit ? "Yes" : "No", l.employmentType,
        (l.techStack || []).join(" | "), l.score, l.url
      ]);
    }
    const csv = rows.map(r => r.map(csvEscape).join(",")).join("\n");
    res.writeHead(200, {
      "Content-Type": "text/csv; charset=utf-8",
      "Content-Disposition": 'attachment; filename="opportunity-radar-jobs.csv"'
    });
    return res.end(csv);
  }

  // Static files
  const rel = p === "/" ? "index.html" : p.replace(/^\/+/, "");
  const filePath = path.join(PUBLIC_DIR, rel);
  if (!filePath.startsWith(PUBLIC_DIR) || !fs.existsSync(filePath)) {
    res.writeHead(404);
    return res.end("Not found");
  }
  const ext = path.extname(filePath);
  res.writeHead(200, { "Content-Type": MIME[ext] || "application/octet-stream" });
  fs.createReadStream(filePath).pipe(res);
});

loadCache();
syncIdAndUrlMaps();
server.listen(PORT, "0.0.0.0", () => {
  console.log(`Opportunity Radar Web Terminal running at http://localhost:${PORT} (LAN & USB sync enabled)`);
  startLiveScan();
});

loadMegaCache();
setTimeout(() => { runMegaCrawl().catch(() => {}); }, 2000);
setInterval(() => { runMegaCrawl().catch(() => {}); }, 30 * 60 * 1000);
