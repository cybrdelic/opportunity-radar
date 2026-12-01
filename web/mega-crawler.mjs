import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const MEGA_CACHE_FILE = path.join(__dirname, "mega-index.json");

const WORKDAY_F500 = [
  ["Salesforce", "https://salesforce.wd12.myworkdayjobs.com/wday/cxs/salesforce/External_Career_Site/jobs", "https://salesforce.wd12.myworkdayjobs.com/External_Career_Site"],
  ["Adobe", "https://adobe.wd5.myworkdayjobs.com/wday/cxs/adobe/external_experienced/jobs", "https://adobe.wd5.myworkdayjobs.com/external_experienced"],
  ["Capital One", "https://capitalone.wd12.myworkdayjobs.com/wday/cxs/capitalone/Capital_One/jobs", "https://capitalone.wd12.myworkdayjobs.com/Capital_One"],
  ["PayPal", "https://paypal.wd12.myworkdayjobs.com/wday/cxs/paypal/jobs/jobs", "https://paypal.wd12.myworkdayjobs.com/jobs"],
  ["Intel", "https://intel.wd1.myworkdayjobs.com/wday/cxs/intel/External/jobs", "https://intel.wd1.myworkdayjobs.com/External"],
  ["Workday", "https://workday.wd5.myworkdayjobs.com/wday/cxs/workday/Workday/jobs", "https://workday.wd5.myworkdayjobs.com/Workday"],
  ["Target", "https://target.wd5.myworkdayjobs.com/wday/cxs/target/targetcareers/jobs", "https://target.wd5.myworkdayjobs.com/targetcareers"],
  ["Nvidia", "https://nvidia.wd5.myworkdayjobs.com/wday/cxs/nvidia/NVIDIAExternalCareerSite/jobs", "https://nvidia.wd5.myworkdayjobs.com/NVIDIAExternalCareerSite"],
  ["Cisco", "https://cisco.wd5.myworkdayjobs.com/wday/cxs/cisco/Cisco_Careers/jobs", "https://cisco.wd5.myworkdayjobs.com/Cisco_Careers"],
  ["HPE", "https://hpe.wd5.myworkdayjobs.com/wday/cxs/hpe/Jobsathpe/jobs", "https://hpe.wd5.myworkdayjobs.com/Jobsathpe"],
  ["HP Inc", "https://hp.wd5.myworkdayjobs.com/wday/cxs/hp/ExternalCareerSite/jobs", "https://hp.wd5.myworkdayjobs.com/ExternalCareerSite"],
  ["Broadcom", "https://broadcom.wd1.myworkdayjobs.com/wday/cxs/broadcom/External_Career/jobs", "https://broadcom.wd1.myworkdayjobs.com/External_Career"],
  ["CrowdStrike", "https://crowdstrike.wd5.myworkdayjobs.com/wday/cxs/crowdstrike/crowdstrikecareers/jobs", "https://crowdstrike.wd5.myworkdayjobs.com/crowdstrikecareers"],
  ["Red Hat", "https://redhat.wd5.myworkdayjobs.com/wday/cxs/redhat/jobs/jobs", "https://redhat.wd5.myworkdayjobs.com/jobs"],
  ["eBay", "https://ebay.wd5.myworkdayjobs.com/wday/cxs/ebay/apply/jobs", "https://ebay.wd5.myworkdayjobs.com/apply"],
  ["Home Depot", "https://homedepot.wd5.myworkdayjobs.com/wday/cxs/homedepot/CareerDepot/jobs", "https://homedepot.wd5.myworkdayjobs.com/CareerDepot"],
  ["Northrop Grumman", "https://ngc.wd1.myworkdayjobs.com/wday/cxs/ngc/Northrop_Grumman_External_Site/jobs", "https://ngc.wd1.myworkdayjobs.com/Northrop_Grumman_External_Site"],
  ["Raytheon RTX", "https://globalhr.wd5.myworkdayjobs.com/wday/cxs/globalhr/REC_RTX_Ext_Gateway/jobs", "https://globalhr.wd5.myworkdayjobs.com/REC_RTX_Ext_Gateway"],
  ["Leidos", "https://leidos.wd5.myworkdayjobs.com/wday/cxs/leidos/External/jobs", "https://leidos.wd5.myworkdayjobs.com/External"],
  ["Booz Allen", "https://bah.wd1.myworkdayjobs.com/wday/cxs/bah/BAH_Jobs/jobs", "https://bah.wd1.myworkdayjobs.com/BAH_Jobs"],
  ["Analog Devices", "https://analogdevices.wd1.myworkdayjobs.com/wday/cxs/analogdevices/External/jobs", "https://analogdevices.wd1.myworkdayjobs.com/External"],
  ["Applied Materials", "https://amat.wd1.myworkdayjobs.com/wday/cxs/amat/External/jobs", "https://amat.wd1.myworkdayjobs.com/External"],
  ["Micron", "https://micron.wd1.myworkdayjobs.com/wday/cxs/micron/External/jobs", "https://micron.wd1.myworkdayjobs.com/External"],
  ["Motorola Solutions", "https://motorolasolutions.wd5.myworkdayjobs.com/wday/cxs/motorolasolutions/Careers/jobs", "https://motorolasolutions.wd5.myworkdayjobs.com/Careers"],
  ["Marvell", "https://marvell.wd1.myworkdayjobs.com/wday/cxs/marvell/MarvellCareers/jobs", "https://marvell.wd1.myworkdayjobs.com/MarvellCareers"],
  ["Cadence", "https://cadence.wd1.myworkdayjobs.com/wday/cxs/cadence/External_Careers/jobs", "https://cadence.wd1.myworkdayjobs.com/External_Careers"],
  ["General Motors", "https://generalmotors.wd5.myworkdayjobs.com/wday/cxs/generalmotors/Careers_GM/jobs", "https://generalmotors.wd5.myworkdayjobs.com/Careers_GM"],
  ["Boeing", "https://boeing.wd1.myworkdayjobs.com/wday/cxs/boeing/EXTERNAL_CAREERS/jobs", "https://boeing.wd1.myworkdayjobs.com/EXTERNAL_CAREERS"],
  ["Caterpillar", "https://cat.wd5.myworkdayjobs.com/wday/cxs/cat/CaterpillarCareers/jobs", "https://cat.wd5.myworkdayjobs.com/CaterpillarCareers"],
  ["Citi", "https://citi.wd5.myworkdayjobs.com/wday/cxs/citi/2/jobs", "https://citi.wd5.myworkdayjobs.com/2"],
  ["State Street", "https://statestreet.wd1.myworkdayjobs.com/wday/cxs/statestreet/Global/jobs", "https://statestreet.wd1.myworkdayjobs.com/Global"],
  ["Mastercard", "https://mastercard.wd1.myworkdayjobs.com/wday/cxs/mastercard/CorporateCareers/jobs", "https://mastercard.wd1.myworkdayjobs.com/CorporateCareers"],
  ["Fidelity", "https://fmr.wd1.myworkdayjobs.com/wday/cxs/fmr/FidelityCareers/jobs", "https://fmr.wd1.myworkdayjobs.com/FidelityCareers"],
  ["Morgan Stanley", "https://ms.wd5.myworkdayjobs.com/wday/cxs/ms/External/jobs", "https://ms.wd5.myworkdayjobs.com/External"],
  ["FIS", "https://fis.wd5.myworkdayjobs.com/wday/cxs/fis/SearchJobs/jobs", "https://fis.wd5.myworkdayjobs.com/SearchJobs"],
  ["Bank of America", "https://ghr.wd1.myworkdayjobs.com/wday/cxs/ghr/Lateral-US/jobs", "https://ghr.wd1.myworkdayjobs.com/Lateral-US"],
  ["Fiserv", "https://fiserv.wd5.myworkdayjobs.com/wday/cxs/fiserv/EXT/jobs", "https://fiserv.wd5.myworkdayjobs.com/EXT"],
  ["BlackRock", "https://blackrock.wd1.myworkdayjobs.com/wday/cxs/blackrock/BlackRock_Professional/jobs", "https://blackrock.wd1.myworkdayjobs.com/BlackRock_Professional"],
  ["Truist", "https://truist.wd1.myworkdayjobs.com/wday/cxs/truist/Careers/jobs", "https://truist.wd1.myworkdayjobs.com/Careers"],
  ["Equifax", "https://equifax.wd5.myworkdayjobs.com/wday/cxs/equifax/External/jobs", "https://equifax.wd5.myworkdayjobs.com/External"],
  ["Travelers", "https://travelers.wd5.myworkdayjobs.com/wday/cxs/travelers/External/jobs", "https://travelers.wd5.myworkdayjobs.com/External"],
  ["US Bank", "https://usbank.wd1.myworkdayjobs.com/wday/cxs/usbank/US_Bank_Careers/jobs", "https://usbank.wd1.myworkdayjobs.com/US_Bank_Careers"],
  ["TransUnion", "https://transunion.wd5.myworkdayjobs.com/wday/cxs/transunion/TransUnion/jobs", "https://transunion.wd5.myworkdayjobs.com/TransUnion"],
  ["PNC", "https://pnc.wd5.myworkdayjobs.com/wday/cxs/pnc/External/jobs", "https://pnc.wd5.myworkdayjobs.com/External"],
  ["Johnson & Johnson", "https://jj.wd5.myworkdayjobs.com/wday/cxs/jj/JJ/jobs", "https://jj.wd5.myworkdayjobs.com/JJ"],
  ["T-Mobile", "https://tmobile.wd1.myworkdayjobs.com/wday/cxs/tmobile/External/jobs", "https://tmobile.wd1.myworkdayjobs.com/External"],
  ["CVS Health", "https://cvshealth.wd1.myworkdayjobs.com/wday/cxs/cvshealth/CVS_Health_Careers/jobs", "https://cvshealth.wd1.myworkdayjobs.com/CVS_Health_Careers"],
  ["Merck", "https://msd.wd5.myworkdayjobs.com/wday/cxs/msd/SearchJobs/jobs", "https://msd.wd5.myworkdayjobs.com/SearchJobs"],
  ["Cigna", "https://cigna.wd5.myworkdayjobs.com/wday/cxs/cigna/cignacareers/jobs", "https://cigna.wd5.myworkdayjobs.com/cignacareers"],
  ["Nike", "https://nike.wd1.myworkdayjobs.com/wday/cxs/nike/nke/jobs", "https://nike.wd1.myworkdayjobs.com/nke"],
  ["3M", "https://3m.wd1.myworkdayjobs.com/wday/cxs/3m/Search/jobs", "https://3m.wd1.myworkdayjobs.com/Search"],
  ["AT&T", "https://att.wd1.myworkdayjobs.com/wday/cxs/att/ATTGeneral/jobs", "https://att.wd1.myworkdayjobs.com/ATTGeneral"],
  ["Humana", "https://humana.wd5.myworkdayjobs.com/wday/cxs/humana/Humana_External_Career_Site/jobs", "https://humana.wd5.myworkdayjobs.com/Humana_External_Career_Site"],
  ["Verizon", "https://verizon.wd12.myworkdayjobs.com/wday/cxs/verizon/verizon-careers/jobs", "https://verizon.wd12.myworkdayjobs.com/verizon-careers"],
  ["Warner Bros", "https://warnerbros.wd5.myworkdayjobs.com/wday/cxs/warnerbros/global/jobs", "https://warnerbros.wd5.myworkdayjobs.com/global"]
];

const EXTRA_GH = [
  ["spacex", "SpaceX"], ["lucidmotors", "Lucid"], ["purestorage", "Pure Storage"],
  ["fanduel", "FanDuel"], ["mozilla", "Mozilla"], ["wayfair", "Wayfair"],
  ["etsy", "Etsy"], ["chewy", "Chewy"], ["opendoor", "Opendoor"],
  ["tempus", "Tempus"], ["gopuff", "Gopuff"], ["whatnot", "Whatnot"],
  ["poshmark", "Poshmark"], ["mercari", "Mercari"], ["zapier", "Zapier"],
  ["automattic", "Automattic"], ["nytimes", "NY Times"], ["soundcloud", "SoundCloud"],
  ["valve", "Valve"], ["glossier", "Glossier"], ["thredup", "ThredUp"],
  ["stripe", "Stripe"], ["anthropic", "Anthropic"], ["databricks", "Databricks"],
  ["airbnb", "Airbnb"], ["coinbase", "Coinbase"], ["cloudflare", "Cloudflare"],
  ["figma", "Figma"], ["doordashusa", "DoorDash"], ["robinhood", "Robinhood"],
  ["vercel", "Vercel"], ["datadog", "Datadog"], ["mongodb", "MongoDB"],
  ["andurilindustries", "Anduril"], ["waymo", "Waymo"], ["samsara", "Samsara"],
  ["klaviyo", "Klaviyo"], ["fivetran", "Fivetran"], ["rippling", "Rippling"],
  ["plaid", "Plaid"], ["toast", "Toast"], ["brex", "Brex"],
  ["roblox", "Roblox"], ["reddit", "Reddit"], ["discord", "Discord"],
  ["gusto", "Gusto"], ["gitlab", "GitLab"], ["chime", "Chime"],
  ["okta", "Okta"], ["elastic", "Elastic"], ["cockroachlabs", "Cockroach Labs"],
  ["confluent", "Confluent"], ["hashicorp", "HashiCorp"], ["twilio", "Twilio"],
  ["asana", "Asana"], ["duolingo", "Duolingo"], ["affirm", "Affirm"],
  ["sofi", "SoFi"], ["block", "Block"], ["squarespace", "Squarespace"],
  ["intercom", "Intercom"], ["amplitude", "Amplitude"], ["zscaler", "Zscaler"],
  ["rubrik", "Rubrik"], ["hubspot", "HubSpot"], ["zendesk", "Zendesk"],
  ["docusign", "DocuSign"], ["box", "Box"], ["grammarly", "Grammarly"],
  ["canva", "Canva"], ["twitch", "Twitch"], ["mixpanel", "Mixpanel"],
  ["mercury", "Mercury"], ["benchling", "Benchling"], ["lattice", "Lattice"],
  ["carta", "Carta"], ["checkr", "Checkr"], ["gong", "Gong"],
  ["braze", "Braze"], ["dbtlabsinc", "dbt Labs"], ["temporaltechnologies", "Temporal"],
  ["planetscale", "PlanetScale"], ["launchdarkly", "LaunchDarkly"], ["pagerduty", "PagerDuty"],
  ["snyk", "Snyk"], ["wiz", "Wiz"], ["verkada", "Verkada"], ["flexport", "Flexport"],
  ["webflow", "Webflow"], ["riotgames", "Riot Games"], ["epicgames", "Epic Games"],
  ["coursera", "Coursera"], ["faire", "Faire"], ["flatironhealth", "Flatiron Health"],
  ["chainguard", "Chainguard"], ["tailscale", "Tailscale"], ["sourcegraph", "Sourcegraph"]
];

const CURATED_ASHBY = [
  ["openai", "OpenAI"], ["linear", "Linear"], ["ramp", "Ramp"], ["notion", "Notion"],
  ["retool", "Retool"], ["elevenlabs", "ElevenLabs"], ["perplexity", "Perplexity"],
  ["modal", "Modal"], ["supabase", "Supabase"], ["deel", "Deel"], ["vanta", "Vanta"],
  ["anysphere", "Cursor"], ["cohere", "Cohere"], ["harvey", "Harvey"], ["glean", "Glean"],
  ["character", "Character.AI"], ["runway", "Runway"], ["clickhouse", "ClickHouse"],
  ["sierra", "Sierra"], ["cognition", "Cognition"], ["decagon", "Decagon"],
  ["temporal", "Temporal"], ["suno", "Suno"], ["writer", "Writer"], ["sentry", "Sentry"],
  ["render", "Render"], ["replit", "Replit"], ["abridge", "Abridge"], ["pika", "Pika"],
  ["elicit", "Elicit"], ["resend", "Resend"], ["plaid", "Plaid"], ["apollo", "Apollo"],
  ["kalshi", "Kalshi"], ["deepgram", "Deepgram"], ["plane", "Plane"], ["dust", "Dust"],
  ["braintrust", "Braintrust"], ["polymarket", "Polymarket"], ["sanity", "Sanity"],
  ["livekit", "LiveKit"], ["workos", "WorkOS"], ["attio", "Attio"],
  ["cartesia", "Cartesia"], ["warp", "Warp"], ["midjourney", "Midjourney"],
  ["e2b", "E2B"], ["phantom", "Phantom"], ["krea", "Krea"], ["baseten", "Baseten"],
  ["hex", "Hex"], ["clay", "Clay"], ["ashby", "Ashby"]
];

const CURATED_LEVER = [
  ["plaid", "Plaid"], ["palantir", "Palantir"], ["netlify", "Netlify"],
  ["flexport", "Flexport"], ["spotify", "Spotify"], ["wealthfront", "Wealthfront"],
  ["benchling", "Benchling"], ["verkada", "Verkada"], ["whoop", "WHOOP"],
  ["mistral", "Mistral AI"], ["zoox", "Zoox"], ["shieldai", "Shield AI"],
  ["appliedintuition", "Applied Intuition"], ["kodiak", "Kodiak"],
  ["relativity", "Relativity Space"], ["joby", "Joby Aviation"],
  ["ro", "Ro"], ["hinge", "Hinge"], ["color", "Color"]
];

const BAD_TITLES = [
  "director", "vice president", " vp ", "head of", "chief ", " cto ", " cio ", " ciso ", " cfo ", " ceo ",
  "manager", "supervisor", "superintendent", "president", "partner", "counsel", "attorney", "lawyer", "paralegal",
  "trainer", "annotat", "rater", "evaluator", "language specialist", "linguist", "translat", "interpret",
  "data entry", "loss prevention", "asset protection", "security guard", "security officer", "physical security",
  "recruiter", "recruiting", "talent acquisition", "human resources", " hr ", "people ops",
  "sales", "account executive", "account manager", "business development", "solutions consultant", "solutions architect",
  "customer success", "customer support", "technical support", "help desk", "helpdesk", "it support", "desktop support",
  "field service", "field engineer", "support engineer", "customer engineer", "solutions engineer", "sales engineer", "pre-sales", "presales",
  "technician", "mechanic", "electrician", "plumber", "machinist", "welder", "operator", "installer",
  "nurse", "therapist", "doctor", "physician", "pharmacist", "clinical", "medical", "dental", "healthcare",
  "accountant", "accounting", "bookkeeper", "payroll", "accounts payable", "accounts receivable", "finance", "financial", "auditor", "compliance", "underwriter", "actuary", "banker", "teller", "loan ",
  "marketing", "brand ", "communications", "public relations", "copywriter", "content ", "social media", "seo ", "growth ",
  "designer", " ux ", "ui/ux", "graphic", "illustrator", "animator", "video editor", "writer", "editor",
  "operations", "supply chain", "logistics", "warehouse", "driver", "delivery", "retail", "store ", "cashier", "barista", "chef", "cook", "janitor", "custodian",
  "intern ", "internship", "co-op", "student", "fellowship", "apprentice",
  "coordinator", "assistant", "specialist", "representative", "clerk", "administrator", "receptionist", "concierge", "dispatcher",
  "business analyst", "financial analyst", "data analyst", "security analyst", "operations analyst", "systems analyst", "qa analyst", "risk analyst", "credit analyst", "analyst",
  "mechanical", "electrical", "civil ", "chemical", "industrial", "manufacturing", "structural", "aerospace", "propulsion", "avionics", "thermal", "optical", "packaging engineer", "process engineer", "quality engineer", "reliability engineer", "hardware", "silicon", "asic", "fpga", "pcb", "rf ", "validation", "test engineer", "quality assurance", " qa ", "manual qa",
  "scrum master", "agile coach", "product owner", "product manager", "program manager", "project manager", "release manager", "delivery manager", "business transformation", "consultant", "advisor", "instructor", "teacher", "professor", "coach"
];

const GOOD_SWE_TITLES = [
  "software engineer", "software developer", " swe ", "(swe)", "software dev",
  "backend engineer", "back-end engineer", "backend developer", "back-end developer",
  "frontend engineer", "front-end engineer", "frontend developer", "front-end developer",
  "full stack engineer", "fullstack engineer", "full-stack engineer",
  "full stack developer", "fullstack developer", "full-stack developer",
  "full stack software", "fullstack software", "full-stack software",
  "mobile engineer", "ios engineer", "android engineer", "ios developer", "android developer",
  "web developer", "web engineer", "ui engineer", "product engineer",
  "platform engineer", "infrastructure engineer", "systems engineer", "distributed systems",
  "cloud engineer", "devops engineer", "site reliability", " sre ", "(sre)",
  "security engineer", "application security", "appsec engineer", "product security engineer",
  "ml engineer", "machine learning engineer", "ai engineer", "llm engineer",
  "data engineer", "analytics engineer", "embedded software", "firmware engineer",
  "compiler engineer", "graphics engineer", "robotics software", "perception engineer",
  "blockchain engineer", "protocol engineer", "kernel engineer", "application engineer",
  "systems developer", "programmer", "member of technical staff"
];

export function isSweTitle(rawTitle) {
  if (!rawTitle) return false;
  const title = String(rawTitle).trim();
  if (!title) return false;
  for (let i = 0; i < title.length; i++) {
    const ch = title.charCodeAt(i);
    if (ch > 0x024F && ch !== 0x2013 && ch !== 0x2014 && ch !== 0x2019 && ch !== 0x2022) return false;
  }
  const t = ` ${title.toLowerCase()} `;
  for (const bad of BAD_TITLES) if (t.includes(bad)) return false;
  for (const good of GOOD_SWE_TITLES) if (t.includes(good)) return true;
  return false;
}

function cleanStr(s) {
  return String(s || "").replace(/\s+/g, " ").trim();
}

function decodeHtmlEntities(s) {
  if (!s) return "";
  return String(s)
    .replace(/&amp;/g, "&")
    .replace(/&lt;/g, "<")
    .replace(/&gt;/g, ">")
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&apos;|&#x27;/g, "'")
    .replace(/&nbsp;/g, " ")
    .replace(/&ndash;|&#8211;/g, "–")
    .replace(/&mdash;|&#8212;/g, "—")
    .replace(/&#(\d+);/g, (_, d) => String.fromCharCode(Number(d) || 32));
}

function htmlToText(html) {
  if (!html) return "";
  let s = decodeHtmlEntities(html);
  if (s.includes("<")) s = decodeHtmlEntities(s);
  return s
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/<(?:br|\/p|\/div|\/li|\/h[1-6]|\/tr)\b[^>]*>/gi, "\n")
    .replace(/<li\b[^>]*>/gi, "• ")
    .replace(/<[^>]+>/g, " ")
    .replace(/[ \t]+/g, " ")
    .replace(/ *\n */g, "\n")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

function parseIsoDate(s) {
  if (!s) return 0;
  const ms = Date.parse(String(s));
  return Number.isFinite(ms) && ms > 1e12 ? ms : 0;
}

function parseWorkdayPostedOn(s) {
  if (!s) return 0;
  const low = String(s).toLowerCase();
  if (low.includes("30+") || low.includes("+")) return 0;
  const now = Date.now();
  if (low.includes("today")) return now;
  if (low.includes("yesterday")) return now - 86400000;
  const m = low.match(/(\d+)/);
  if (m) {
    const d = Number(m[1]);
    if (d >= 1 && d <= 29) return now - d * 86400000;
  }
  return 0;
}

function parseScaledMoney(numStr, suffix) {
  let v = Number(String(numStr || "").replace(/,/g, "")) || 0;
  if (/k/i.test(suffix)) v *= 1000;
  else if (/m/i.test(suffix)) v *= 1000000;
  return Math.round(v);
}

function fmtK(v) {
  return Math.round(v / 1000) + "k";
}

function extractPayFromText(text) {
  if (!text) return { payText: "", payAmount: 0, payMin: 0, payMax: 0 };
  const cleaned = cleanStr(text);
  const low = cleaned.toLowerCase();
  const re = /(?:usd|us\$)?\s*\$\s*([0-9][0-9,]*(?:\.\d+)?)\s*([kKmM]?)\s*(?:(?:-|to|–|—)\s*(?:usd|us\$)?\s*\$?\s*([0-9][0-9,]*(?:\.\d+)?)\s*([kKmM]?))?\s*(?:\/\s*(?:hr|hour|year|yr|mo|month)|per\s+(?:hour|year|month))?/gi;
  const anti = ["billion", "valuation", "funding", "raised", "market cap", "arr", "revenue", "seed round", "series a", "series b", "budget", "tvl", "grant pool"];
  const nonBase = ["bonus", "sign-on", "sign on", "signing", "stipend", "relocation", "equity", "rsu", "stock", "grant"];
  const pro = ["salary", "compensation", "base salary", "base pay", "salary range", "annual base", "pay range", "/yr", "/year", "per year", "/hr", "per hour", "annually", "annual"];
  let best = null;
  let bestScore = -999;
  let m;
  while ((m = re.exec(cleaned)) !== null) {
    const raw = cleanStr(m[0]).replace(/[,.;:]+$/, "").trim();
    let v1 = parseScaledMoney(m[1], m[2]);
    let v2 = m[3] ? parseScaledMoney(m[3], m[4]) : 0;
    const isHr = /\/hr|\/hour|per hour/i.test(raw);
    const isMo = /\/mo|\/month|per month/i.test(raw);
    if (isHr) {
      if (v1 > 0) v1 *= 2000;
      if (v2 > 0) v2 *= 2000;
    } else if (isMo) {
      if (v1 > 0) v1 *= 12;
      if (v2 > 0) v2 *= 12;
    }
    const lo = v2 > 0 ? Math.min(v1, v2) : v1;
    const hi = v2 > 0 ? Math.max(v1, v2) : v1;
    if (hi < 45000 || hi > 650000 || lo < 35000) continue;
    const ctx = low.slice(Math.max(0, m.index - 75), Math.min(low.length, m.index + raw.length + 75));
    const near = low.slice(Math.max(0, m.index - 28), Math.min(low.length, m.index + raw.length + 28));
    let sc = 0;
    for (const w of anti) if (ctx.includes(w)) sc -= 50;
    for (const w of nonBase) if (near.includes(w)) sc -= 25;
    for (const w of pro) if (ctx.includes(w)) sc += 12;
    if (ctx.includes("base salary") || ctx.includes("base pay") || ctx.includes("salary range") || ctx.includes("annual base")) sc += 10;
    if (v2 > 0) sc += 10;
    if (sc > bestScore) {
      bestScore = sc;
      best = { payText: raw, payAmount: Math.round((lo + hi) / 2), payMin: lo, payMax: hi };
    }
  }
  return (bestScore >= 0 && best) ? best : { payText: "", payAmount: 0, payMin: 0, payMax: 0 };
}

const FOREIGN_LOC_RX = /\b(india|bangalore|bengaluru|hyderabad|gurgaon|gurugram|pune|mumbai|delhi|israel|tel aviv|yokneam|uk|united kingdom|london|dublin|ireland|germany|berlin|munich|france|paris|spain|madrid|barcelona|netherlands|amsterdam|poland|warsaw|krakow|canada|toronto|vancouver|montreal|australia|sydney|melbourne|singapore|japan|tokyo|korea|seoul|brazil|mexico|argentina|colombia|emea|apac|latam|europe|switzerland|zurich|sweden|stockholm|czech|prague|romania|bucharest|taiwan|china|shanghai|beijing)\b/i;
const US_LOC_RX = /(?<![a-z])(us|u\.s\.|usa|u\.s\.a\.|united states|us-only|us only|north america|san francisco|new york|nyc|austin|seattle|boston|chicago|los angeles|denver|atlanta|miami|palo alto|mountain view|menlo park|sunnyvale|san jose|redmond|bellevue)(?![a-z])|,\s*(ca|ny|tx|wa|ma|co|il|va|nc|ga|fl|pa|nj|oh|az|ut|or)\b/i;
const NON_USD_RX = /(?:[€£₹¥₩]|\b(?:EUR|GBP|CAD|AUD|CHF|INR|JPY|PLN|SEK|NOK|DKK|BRL|SGD|NZD|MXN|ZAR|KRW|HKD|CZK|HUF)\b|C\$|A\$|R\$)/i;
const STACK_PAIRS = [
  [/\breact\b/i, "React"], [/\btypescript\b/i, "TypeScript"], [/next\.js/i, "Next.js"],
  [/\bpython\b/i, "Python"], [/\brust\b/i, "Rust"], [/\b(?:golang|go)\b/i, "Go"],
  [/node\.js/i, "Node.js"], [/\bpostgres(?:ql)?\b/i, "Postgres"], [/\bgraphql\b/i, "GraphQL"],
  [/\bkotlin\b/i, "Kotlin"], [/\bswift\b/i, "Swift"], [/\bandroid\b/i, "Android"],
  [/\baws\b/i, "AWS"], [/\b(?:kubernetes|k8s)\b/i, "K8s"], [/\bdocker\b/i, "Docker"],
  [/\bpytorch\b/i, "PyTorch"], [/\bllm\b/i, "LLM"], [/\bwebgpu\b/i, "WebGPU"],
  [/c\+\+/i, "C++"], [/\bjava\b/i, "Java"], [/\bredis\b/i, "Redis"],
  [/\bdjango\b/i, "Django"], [/\bterraform\b/i, "Terraform"], [/\bsql\b/i, "SQL"]
];
const RX_YOE_RANGE = /(\d{1,2})\s*(?:-|to|–)\s*(\d{1,2})\+?\s*(?:years?|yrs?)\s+(?:of\s+)?(?:experience|exp|engineering|software|development|professional|building|developing|working|in\b)/i;
const RX_YOE_SINGLE = /(?:minimum\s+(?:of\s+)?|at\s+least\s+|bs\s*\+\s*)?(\d{1,2})\s*\+?\s*(?:years?|yrs?)\s+(?:of\s+)?(?:experience|exp|engineering|software|development|professional|building|developing|working|in\b)/i;
const RX_ACTION = /\b(you will|you'll|in this role|as an? |own |architect |design and build|build and scale|develop and maintain|implement |optimize |lead the |ship |debug |collaborate with engineers)\b/i;
const RX_FLUFF = /(^at [a-z]|is on a mission|our mission|equal opportunity|affirmative action|about us|founded in|headquartered|compensation:|salary range|pay range|benefits include|401\(k\)|reasonable accommodation|drug screen|background check)/i;

function extractRealTalkFromText(plain) {
  if (!plain) return "";
  const lines = String(plain).replace(/\r\n/g, "\n").split(/\n+/);
  let out = "", count = 0;
  for (const rawLn of lines) {
    const ln = rawLn.replace(/^[•\-*▪–—\s]+/, "").replace(/\s+/g, " ").trim();
    if (ln.length < 35 || ln.length > 320 || RX_FLUFF.test(ln)) continue;
    if (RX_ACTION.test(ln)) {
      if (out && out.length + ln.length > 340) break;
      out += (out ? " " : "") + ln.replace(/[.!?]+$/, "") + ".";
      if (++count >= 2) break;
    }
  }
  return out;
}

/** Extract pay, bonus, equity, remote verity, YoE, stack & Real Talk from the FULL JD before compacting. */
function enrichFullJob(job, fullText) {
  const title = cleanStr(job.title);
  const meta = cleanStr(job.meta);
  const raw = `${title} ${meta} ${fullText || ""}`;
  const low = raw.toLowerCase();

  // Check currency strictly (skip non-USD roles at crawl time)
  const curCheck = `${job.payText || ""} ${title}`;
  if (NON_USD_RX.test(curCheck) && !/\bUSD\b|\bUS\$/i.test(curCheck)) return null;

  // Skip obviously foreign-only locked postings if no US location header
  const locText = `${meta} ${title}`.toLowerCase();
  if (FOREIGN_LOC_RX.test(locText) && !US_LOC_RX.test(locText)) return null;

  // Comp extraction on full JD
  if (!(job.payAmount > 0 && job.payMin > 0)) {
    const p = extractPayFromText(fullText || "");
    if (p.payAmount > 0) {
      job.payText = p.payText;
      job.payAmount = p.payAmount;
      job.payMin = p.payMin;
      job.payMax = p.payMax;
    }
  }
  if (job.payText) job.payText = String(job.payText).replace(/[,.;:]+$/, "").trim();

  // Bonus & Equity extraction on full JD if missing
  if (!job.annualBonus) {
    const annPct = raw.match(/(?:up to\s+)?(\d{1,2}(?:\.\d)?)%\s*(?:annual|performance|target|cash|discretionary)?\s*bonus/i);
    const annDol = raw.match(/\$([0-9,]+(?:\.\d+)?)(k?)\s*(?:annual|performance|target|cash)?\s*bonus/i);
    if (annPct && Number(annPct[1]) > 0 && Number(annPct[1]) <= 50) {
      job.annualBonus = job.payAmount > 0
        ? `${annPct[1]}% (~$${fmtK(job.payAmount * Number(annPct[1]) / 100)}/yr)`
        : `${annPct[1]}% bonus`;
    } else if (annDol) {
      const amt = parseScaledMoney(annDol[1], annDol[2]);
      if (amt >= 1000 && amt <= 250000) job.annualBonus = `$${fmtK(amt)} bonus`;
    }
  }
  if (!job.equityInfo) {
    const eqDol = raw.match(/\$([0-9,]+(?:\.\d+)?)(k?)\s*(?:in\s+)?(?:equity|rsu|rsus|stock options?|stock grant)/i);
    if (eqDol) {
      const amt = parseScaledMoney(eqDol[1], eqDol[2]);
      if (amt >= 2000 && amt <= 2000000) {
        const fourYr = /over 4 year|4-year|4 year/i.test(low) || amt >= 180000;
        job.equityInfo = fourYr ? `$${fmtK(amt)}/4yr (~$${fmtK(amt / 4)}/yr)` : `$${fmtK(amt)}/yr equity`;
      }
    } else if (/stock option|\brsu\b|\besop\b|equity package|equity grant/i.test(low)) {
      job.equityInfo = /rsu/i.test(low) ? "RSUs" : (/stock option/i.test(low) ? "Options" : "Equity");
    }
  }

  // Accurate Remote detection: never let hybrid/onsite jobs get marked Remote from boilerplate!
  const headerLow = `${meta} ${title}`.toLowerCase();
  const explicitlyNotRem = /not remote|no remote|not a remote|this role is not remote|on-site only|onsite only|in-office only/.test(low);
  const headerHybrid = /\b(?:hybrid|on-site|onsite|in-office|in office|in person)\b/.test(headerLow);
  const headerRemoteOpt = /(?:or remote|remote,\s*us|remote\s*\(u\.s|remote\s*-\s*us|\|\s*remote|remote\s*\/|\/\s*remote|\bremote\b)/.test(headerLow) && !headerHybrid
    || /(?:or remote|\|\s*remote|\/\s*remote|remote option)/.test(headerLow);
  const locSaysRem = /\b(?:remote|work from home|wfh|anywhere|virtual|distributed)\b/.test(headerLow);
  const descSaysRem = /(?:100% remote|fully remote|remote-first|remote first|work remotely)/.test(low);
  job.isRemote = Boolean(!explicitlyNotRem && (!headerHybrid || headerRemoteOpt) && (job.isRemote || locSaysRem || (!headerHybrid && descSaysRem)));

  // Tech stack (top 5 from full JD)
  const foundStack = [];
  for (const [rx, label] of STACK_PAIRS) {
    if (foundStack.length >= 5) break;
    if (rx.test(raw)) foundStack.push(label);
  }
  job.techStack = foundStack.join(" · ");

  // YoE extraction on full JD + role seniority floor
  const tLow = title.toLowerCase();
  let minY = -1, maxY = -1;
  if (/\b(intern|internship|co-op|new grad|new graduate|junior|entry[- ]level|associate|swe i)\b/.test(tLow)) {
    minY = 0; maxY = 2;
  } else {
    const rm = raw.match(RX_YOE_RANGE);
    const sm = !rm && raw.match(RX_YOE_SINGLE);
    if (rm && Number(rm[1]) <= 15) {
      minY = Number(rm[1]); maxY = Math.min(18, Math.max(minY, Number(rm[2])));
    } else if (sm && Number(sm[1]) <= 15) {
      minY = Number(sm[1]); maxY = Math.min(18, minY + 2);
    }
    if (/\b(principal|distinguished|fellow)\b/.test(tLow)) {
      if (minY < 8) { minY = 8; maxY = Math.max(12, maxY); }
    } else if (/\b(staff|architect)\b/.test(tLow)) {
      if (minY < 6) { minY = 6; maxY = Math.max(9, maxY); }
    } else if (/\b(senior|sr\.?|lead|iv)\b/.test(tLow)) {
      if (minY < 4) { minY = 4; maxY = Math.max(7, maxY); }
    }
  }
  if (minY >= 0) { job.minYoe = minY; job.maxYoe = maxY; }

  job.realTalk = extractRealTalkFromText(fullText);
  job.description = cleanStr(fullText).slice(0, 450);
  return job;
}

async function fetchJson(url, opts = {}, timeoutMs = 10000) {
  const ctrl = new AbortController();
  const t = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const res = await fetch(url, { ...opts, signal: ctrl.signal, headers: { "User-Agent": "OpportunityRadarMega/51.0", ...(opts.headers || {}) } });
    if (!res.ok) return null;
    return await res.json();
  } catch { return null; }
  finally { clearTimeout(t); }
}

async function fetchText(url, timeoutMs = 10000) {
  const ctrl = new AbortController();
  const t = setTimeout(() => ctrl.abort(), timeoutMs);
  try {
    const res = await fetch(url, { signal: ctrl.signal, headers: { "User-Agent": "OpportunityRadarMega/51.0" } });
    if (!res.ok) return "";
    return await res.text();
  } catch { return ""; }
  finally { clearTimeout(t); }
}

async function runPool(items, limit, fn) {
  let idx = 0;
  const workers = Array.from({ length: Math.min(limit, Math.max(1, items.length)) }, async () => {
    while (idx < items.length) {
      const cur = items[idx++];
      try { await fn(cur); } catch {}
    }
  });
  await Promise.all(workers);
}

let megaJobs = [];
let megaCrawling = false;

export function loadMegaCache() {
  try {
    if (fs.existsSync(MEGA_CACHE_FILE)) {
      const parsed = JSON.parse(fs.readFileSync(MEGA_CACHE_FILE, "utf8"));
      if (Array.isArray(parsed)) megaJobs = parsed;
    }
  } catch {}
  return megaJobs;
}

export function getMegaJobs() {
  return megaJobs;
}

export async function runMegaCrawl() {
  if (megaCrawling) return megaJobs.length;
  megaCrawling = true;
  const out = [];
  const seenUrl = new Set();
  const pushJob = (j, fullText) => {
    if (!j || !j.title || !j.url || seenUrl.has(j.url)) return;
    if (!isSweTitle(j.title)) return;
    const enriched = enrichFullJob(j, fullText ?? j.description ?? "");
    if (!enriched) return;
    seenUrl.add(enriched.url);
    out.push(enriched);
  };

  try {
    // 0. Dynamic ATS Board Discovery via SimplifyJobs active registry (discovers ~580+ GH, ~480+ Ashby, ~220+ Lever companies!)
    const ghMap = new Map(EXTRA_GH.map(([s, c]) => [s.toLowerCase(), c]));
    const ashMap = new Map(CURATED_ASHBY.map(([s, c]) => [s.toLowerCase(), c]));
    const levMap = new Map(CURATED_LEVER.map(([s, c]) => [s.toLowerCase(), c]));
    const simpList = await fetchJson("https://raw.githubusercontent.com/SimplifyJobs/New-Grad-Positions/dev/.github/scripts/listings.json", {}, 15000);
    if (Array.isArray(simpList)) {
      for (const x of simpList) {
        if (!x || !x.url) continue;
        const u = String(x.url);
        const co = cleanStr(x.company_name || "");
        let m;
        if (!u.includes(".eu.") && (m = u.match(/(?:job-)?boards\.greenhouse\.io\/([^\/?#]+)/i))) {
          const sl = m[1].toLowerCase();
          if (!ghMap.has(sl) && co) ghMap.set(sl, co);
        } else if ((m = u.match(/jobs\.ashbyhq\.com\/([^\/?#]+)/i))) {
          const sl = m[1].toLowerCase();
          if (!ashMap.has(sl) && co) ashMap.set(sl, co);
        } else if ((m = u.match(/jobs\.lever\.co\/([^\/?#]+)/i))) {
          const sl = m[1].toLowerCase();
          if (!levMap.has(sl) && co) levMap.set(sl, co);
        }
        // Also ingest active US Simplify direct entries
        if (x.active && x.is_visible && isSweTitle(x.title)) {
          const locs = Array.isArray(x.locations) ? x.locations : [];
          const usLoc = locs.find(l => /united states|usa|remote|, [A-Z]{2}\b/i.test(l) && !/remote in (?:uk|canada|india|europe|germany)/i.test(l));
          if (usLoc) {
            const pMs = x.date_posted > 1e11 ? x.date_posted : (x.date_posted ? x.date_posted * 1000 : 0);
            pushJob({
              source: co || "Simplify", company: co || "Tech Co", title: cleanStr(x.title),
              url: u, meta: cleanStr(usLoc),
              payText: "", payAmount: 0, payMin: 0, payMax: 0,
              isRemote: /remote/i.test(usLoc),
              postedAt: pMs
            }, `${co} — ${x.title} (${usLoc}).`);
          }
        }
      }
    }
    console.log(`[MegaCrawler] Discovered live ATS boards -> GH:${ghMap.size}, Ashby:${ashMap.size}, Lever:${levMap.size}`);

    // 1. All Ashby Boards (?includeCompensation=true for structured Base + Bonus + Equity)
    await runPool([...ashMap.entries()], 20, async ([slug, co]) => {
      const data = await fetchJson(`https://api.ashbyhq.com/posting-api/job-board/${slug}?includeCompensation=true`, {}, 9000);
      for (const j of (data?.jobs || [])) {
        if (!j.title || !(j.jobUrl || j.applyUrl)) continue;
        if (!isSweTitle(j.title)) continue;
        const loc = cleanStr(j.location || "");
        const fullTxt = j.descriptionHtml ? htmlToText(j.descriptionHtml) : cleanStr(j.descriptionPlain || "");
        const rec = {
          source: co, company: co, title: cleanStr(j.title),
          url: j.jobUrl || j.applyUrl,
          meta: loc + (j.isRemote ? " | Remote" : ""),
          payText: "", payAmount: 0, payMin: 0, payMax: 0,
          annualBonus: "", equityInfo: "",
          isRemote: Boolean(j.isRemote),
          postedAt: parseIsoDate(j.publishedAt)
        };
        const tiers = j.compensation?.compensationTiers;
        const comps = Array.isArray(tiers) && tiers[0]?.components;
        if (Array.isArray(comps)) {
          for (const c of comps) {
            const ct = String(c.compensationType || "").toLowerCase();
            const cur = String(c.currencyCode || "USD").toUpperCase();
            if (cur && cur !== "USD" && cur !== "$") return;
            const lo = Number(c.minValue || 0), hi = Number(c.maxValue || 0);
            const mult = /hour/i.test(c.interval) ? 2000 : (/month/i.test(c.interval) ? 12 : 1);
            if ((ct.includes("salary") || ct.includes("base")) && (lo > 0 || hi > 0)) {
              const aLo = Math.round((lo || hi) * mult), aHi = Math.round((hi || lo) * mult);
              if (aHi >= 45000 && aHi <= 650000) {
                rec.payMin = Math.min(aLo, aHi); rec.payMax = Math.max(aLo, aHi);
                rec.payAmount = Math.round((rec.payMin + rec.payMax) / 2);
                rec.payText = rec.payMin !== rec.payMax ? `$${fmtK(rec.payMin)} - $${fmtK(rec.payMax)}` : `$${fmtK(rec.payMax)}`;
              }
            } else if (ct.includes("bonus") && (lo > 0 || hi > 0)) {
              rec.annualBonus = `$${fmtK(hi || lo)} bonus`;
            } else if (ct.includes("equity") && (lo > 0 || hi > 0)) {
              const v = Math.round(hi || lo);
              rec.equityInfo = v <= 10 ? `${v}% equity` : `$${fmtK(v)} equity`;
            }
          }
        }
        pushJob(rec, fullTxt);
      }
    });

    // 2. All Lever Boards (structured salaryRange + workplaceType)
    await runPool([...levMap.entries()], 20, async ([slug, co]) => {
      const jobs = await fetchJson(`https://api.lever.co/v0/postings/${slug}?mode=json`, {}, 9000);
      if (!Array.isArray(jobs)) return;
      for (const j of jobs) {
        if (!j.text || !j.hostedUrl) continue;
        if (!isSweTitle(j.text)) continue;
        const cats = j.categories || {};
        const loc = cleanStr(cats.location || "");
        const wp = cleanStr(j.workplaceType || "").toLowerCase();
        const sections = [j.descriptionPlain || ""];
        for (const s of (j.lists || [])) sections.push(`${s.text || ""}\n${htmlToText(s.content || "")}`);
        if (j.additionalPlain) sections.push(j.additionalPlain);
        const fullTxt = sections.join("\n\n").trim();
        const rec = {
          source: co, company: co, title: cleanStr(j.text),
          url: j.hostedUrl,
          meta: loc + (wp === "remote" && !/remote/i.test(loc) ? " | Remote" : ""),
          payText: "", payAmount: 0, payMin: 0, payMax: 0,
          isRemote: wp === "remote",
          postedAt: j.createdAt > 1e11 ? j.createdAt : 0
        };
        const sr = j.salaryRange;
        if (sr && (sr.min > 0 || sr.max > 0)) {
          const cur = String(sr.currency || "USD").toUpperCase();
          if (cur && cur !== "USD" && cur !== "$") continue;
          const mult = /hour/i.test(sr.interval) ? 2000 : (/month/i.test(sr.interval) ? 12 : 1);
          const aLo = Math.round((sr.min || sr.max) * mult), aHi = Math.round((sr.max || sr.min) * mult);
          if (aHi >= 45000 && aHi <= 650000) {
            rec.payMin = Math.min(aLo, aHi); rec.payMax = Math.max(aLo, aHi);
            rec.payAmount = Math.round((rec.payMin + rec.payMax) / 2);
            rec.payText = rec.payMin !== rec.payMax ? `$${fmtK(rec.payMin)} - $${fmtK(rec.payMax)}` : `$${fmtK(rec.payMax)}`;
          }
        }
        pushJob(rec, fullTxt);
      }
    });

    // 3. All Greenhouse Boards (?content=true -> extract comp/YoE/stack from FULL JD, then compact)
    await runPool([...ghMap.entries()], 18, async ([slug, co]) => {
      const data = await fetchJson(`https://boards-api.greenhouse.io/v1/boards/${slug}/jobs?content=true`, {}, 11000);
      for (const j of (data?.jobs || [])) {
        if (!j.title || !j.absolute_url || !isSweTitle(j.title)) continue;
        const loc = cleanStr(j.location?.name || "");
        const fullTxt = j.content ? htmlToText(j.content) : `${co} — ${cleanStr(j.title)} (${loc}).`;
        pushJob({
          source: co, company: co, title: cleanStr(j.title),
          url: j.absolute_url, meta: loc,
          payText: "", payAmount: 0, payMin: 0, payMax: 0,
          isRemote: /remote/i.test(loc),
          postedAt: parseIsoDate(j.updated_at)
        }, fullTxt);
      }
    });

    // 4. Amazon deep paginated (software-development + machine-learning-science, US)
    const amzTasks = [];
    for (let off = 0; off < 1800; off += 100) amzTasks.push(["software-development", off]);
    for (let off = 0; off < 400; off += 100) amzTasks.push(["machine-learning-science", off]);
    await runPool(amzTasks, 8, async ([cat, off]) => {
      const data = await fetchJson(`https://www.amazon.jobs/en/search.json?normalized_country_code[]=USA&category[]=${cat}&offset=${off}&result_limit=100`);
      for (const j of (data?.jobs || [])) {
        if (!j.title || !j.job_path) continue;
        const fullTxt = htmlToText([j.description, j.basic_qualifications, j.preferred_qualifications].filter(Boolean).join("\n\n"));
        pushJob({
          source: "Amazon", company: "Amazon", title: cleanStr(j.title),
          url: "https://www.amazon.jobs" + j.job_path,
          meta: cleanStr(j.normalized_location || "United States"),
          postedAt: parseIsoDate(j.posted_date)
        }, fullTxt);
      }
    });

    // 5. Oracle Cloud HCM (Oracle & JPMorgan Chase)
    const hcmTenants = [
      ["Oracle", "https://eeho.fa.us2.oraclecloud.com/hcmRestApi/resources/latest/recruitingCEJobRequisitions?onlyData=true&expand=requisitionList.secondaryLocations&finder=findReqs;siteNumber=CX_45001,limit=50,keyword=%22Software%20Engineer%22,offset=", "https://eeho.fa.us2.oraclecloud.com/hcmUI/CandidateExperience/en/sites/CX_45001/job/"],
      ["JPMorgan Chase", "https://jpmc.fa.oraclecloud.com/hcmRestApi/resources/latest/recruitingCEJobRequisitions?onlyData=true&expand=requisitionList.secondaryLocations&finder=findReqs;siteNumber=CX_1001,limit=50,keyword=%22Software%20Engineer%22,offset=", "https://jpmc.fa.oraclecloud.com/hcmUI/CandidateExperience/en/sites/CX_1001/job/"]
    ];
    for (const [co, api, base] of hcmTenants) {
      await runPool(Array.from({ length: 28 }, (_, i) => i * 50), 6, async (off) => {
        const data = await fetchJson(api + off);
        for (const j of (data?.items?.[0]?.requisitionList || [])) {
          if (!j.Title || !j.Id) continue;
          const fullTxt = htmlToText(j.ShortDescriptionStr || `${co} — ${j.Title}`);
          pushJob({
            source: co, company: co, title: cleanStr(j.Title),
            url: base + j.Id, meta: cleanStr(j.PrimaryLocation || "United States"),
            postedAt: parseIsoDate(j.PostedDate)
          }, fullTxt);
        }
      });
    }

    // 6. 55 Fortune 500 Workday CXS tenants (multi-query + detail enrichment for freshest US SWE roles)
    const wdCandidates = [];
    const wdSeen = new Set();
    const wdQueries = ["Software Engineer", "Backend", "Full Stack", "Machine Learning"];
    await runPool(WORKDAY_F500, 10, async ([co, api, base]) => {
      const cxsBase = api.replace(/\/jobs$/, "");
      let pickedForCo = 0;
      for (const qText of wdQueries) {
        for (let off = 0; off < 160; off += 20) {
          const data = await fetchJson(api, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ appliedFacets: {}, limit: 20, offset: off, searchText: qText })
          }, 7000);
          const arr = data?.jobPostings || [];
          if (!arr.length) break;
          for (const j of arr) {
            if (!j.title || !j.externalPath) continue;
            const url = base + j.externalPath;
            if (wdSeen.has(url) || !isSweTitle(j.title)) continue;
            wdSeen.add(url);
            const loc = cleanStr(j.locationsText || "United States");
            const rec = {
              source: co, company: co, title: cleanStr(j.title),
              url, meta: loc,
              postedAt: parseWorkdayPostedOn(j.postedOn),
              _fullTxt: `${co} — ${cleanStr(j.title)} (${loc}).`,
              _detailUrl: pickedForCo < 15 ? (cxsBase + j.externalPath) : ""
            };
            if (rec._detailUrl) pickedForCo++;
            wdCandidates.push(rec);
          }
          if (arr.length < 20) break;
        }
      }
    });
    await runPool(wdCandidates.filter(r => r._detailUrl).slice(0, 700), 12, async (rec) => {
      const d = await fetchJson(rec._detailUrl, {}, 6500);
      const info = d?.jobPostingInfo;
      if (!info) return;
      const ft = htmlToText(info.jobDescription || "");
      if (ft.length > 80) rec._fullTxt = ft;
      if (/remote/i.test(info.remoteType || "")) rec.isRemote = true;
    });
    for (const r of wdCandidates) {
      const ft = r._fullTxt;
      delete r._fullTxt; delete r._detailUrl;
      pushJob(r, ft);
    }

    // 7. SmartRecruiters
    const srItems = [];
    for (const [slug, co] of [["BoschGroup", "Bosch"], ["ServiceNow", "ServiceNow"], ["Experian", "Experian"], ["WesternDigital", "Western Digital"]]) {
      let srDetCnt = 0;
      for (let off = 0; off < 600; off += 100) {
        const data = await fetchJson(`https://api.smartrecruiters.com/v1/companies/${slug}/postings?q=software&limit=100&offset=${off}`);
        const arr = data?.content || [];
        if (!arr.length) break;
        for (const j of arr) {
          if (!j.name || !j.id || !isSweTitle(j.name)) continue;
          const loc = [j.location?.city, j.location?.region, j.location?.country].filter(Boolean).join(", ");
          const country = String(j.location?.country || "").toLowerCase();
          const rec = {
            source: co, company: co, title: cleanStr(j.name),
            url: `https://jobs.smartrecruiters.com/${slug}/${j.id}`,
            meta: (loc || "United States") + (j.location?.remote ? " | Remote" : ""),
            isRemote: Boolean(j.location?.remote),
            postedAt: parseIsoDate(j.releasedDate),
            _fullTxt: `${co} — ${cleanStr(j.name)} (${loc}).`,
            _detailUrl: (country === "us" && srDetCnt < 35) ? `https://api.smartrecruiters.com/v1/companies/${slug}/postings/${j.id}` : ""
          };
          if (rec._detailUrl) srDetCnt++;
          srItems.push(rec);
        }
        if (arr.length < 100) break;
      }
    }
    await runPool(srItems.filter(r => r._detailUrl), 10, async (rec) => {
      const d = await fetchJson(rec._detailUrl, {}, 6500);
      const secs = d?.jobAd?.sections;
      if (!secs) return;
      const ft = [secs.jobDescription?.text, secs.qualifications?.text, secs.additionalInformation?.text]
        .filter(Boolean).map(htmlToText).join("\n\n").trim();
      if (ft.length > 80) rec._fullTxt = ft;
    });
    for (const r of srItems) {
      const ft = r._fullTxt;
      delete r._fullTxt; delete r._detailUrl;
      pushJob(r, ft);
    }

    // 8. Diverse Non-SV Remote Aggregators (Himalayas, Remotive, RemoteOK, Jobicy, WorkingNomads, WeWorkRemotely RSS, HN Who's Hiring)
    await runPool(Array.from({ length: 50 }, (_, i) => i * 20), 6, async (off) => {
      const data = await fetchJson(`https://himalayas.app/jobs/api?limit=20&offset=${off}`);
      for (const j of (data?.jobs || [])) {
        if (!j.title || !(j.applicationLink || j.guid)) continue;
        const fullTxt = htmlToText(j.description || j.excerpt || "");
        const rec = {
          source: "Himalayas", company: cleanStr(j.companyName || "Remote Co"), title: cleanStr(j.title),
          url: j.applicationLink || j.guid,
          meta: "Remote | " + (Array.isArray(j.locationRestrictions) && j.locationRestrictions.length ? j.locationRestrictions.join(", ") : "United States"),
          isRemote: true,
          postedAt: j.pubDate > 1e11 ? j.pubDate : (j.pubDate ? j.pubDate * 1000 : 0)
        };
        if (j.minSalary >= 45000 && j.maxSalary >= j.minSalary) {
          rec.payMin = Math.round(j.minSalary); rec.payMax = Math.round(j.maxSalary);
          rec.payAmount = Math.round((rec.payMin + rec.payMax) / 2);
          rec.payText = `$${fmtK(rec.payMin)} - $${fmtK(rec.payMax)}`;
        }
        pushJob(rec, fullTxt);
      }
    });

    const [remotive, remoteOk, jobicy, nomads, wwrXml, hnSearch] = await Promise.all([
      fetchJson("https://remotive.com/api/remote-jobs?category=software-dev", {}, 12000),
      fetchJson("https://remoteok.com/api", {}, 12000),
      fetchJson("https://jobicy.com/api/v2/remote-jobs?count=100&industry=engineering", {}, 12000),
      fetchJson("https://www.workingnomads.com/api/exposed_jobs/", {}, 12000),
      fetchText("https://weworkremotely.com/categories/remote-programming-jobs.rss", 12000),
      fetchJson("https://hn.algolia.com/api/v1/search_by_date?tags=story,author_whoishiring&hitsPerPage=6", {}, 9000)
    ]);

    for (const j of (remotive?.jobs || [])) {
      pushJob({
        source: "Remotive", company: cleanStr(j.company_name || "Remote Co"), title: cleanStr(j.title),
        url: j.url, meta: cleanStr((j.candidate_required_location || "Remote") + " | Remote"),
        payText: cleanStr(j.salary || ""), isRemote: true, postedAt: parseIsoDate(j.publication_date)
      }, htmlToText(j.description || ""));
    }
    if (Array.isArray(remoteOk)) {
      for (const j of remoteOk.slice(1)) {
        if (!j || !j.position || !j.url) continue;
        const rec = {
          source: "RemoteOK", company: cleanStr(j.company || "Remote Co"), title: cleanStr(j.position),
          url: j.url, meta: cleanStr((j.location || "Remote") + " | Remote"),
          isRemote: true, postedAt: j.epoch > 1e8 ? j.epoch * 1000 : parseIsoDate(j.date)
        };
        if (j.salary_min >= 45000 && j.salary_max >= j.salary_min) {
          rec.payMin = Math.round(j.salary_min); rec.payMax = Math.round(j.salary_max);
          rec.payAmount = Math.round((rec.payMin + rec.payMax) / 2);
          rec.payText = `$${fmtK(rec.payMin)} - $${fmtK(rec.payMax)}`;
        }
        pushJob(rec, htmlToText(j.description || ""));
      }
    }
    for (const j of (jobicy?.jobs || [])) {
      const rec = {
        source: "Jobicy", company: cleanStr(j.companyName || "Remote Co"), title: cleanStr(j.jobTitle),
        url: j.url, meta: cleanStr((j.jobGeo || "Remote") + " | Remote"),
        isRemote: true, postedAt: parseIsoDate(j.pubDate)
      };
      if (j.annualSalaryMin >= 45000 && j.annualSalaryMax >= j.annualSalaryMin) {
        rec.payMin = Math.round(j.annualSalaryMin); rec.payMax = Math.round(j.annualSalaryMax);
        rec.payAmount = Math.round((rec.payMin + rec.payMax) / 2);
        rec.payText = `$${fmtK(rec.payMin)} - $${fmtK(rec.payMax)}`;
      }
      pushJob(rec, htmlToText(j.jobDescription || j.jobExcerpt || ""));
    }
    if (Array.isArray(nomads)) {
      for (const j of nomads) {
        if (!j || !j.title || !j.url) continue;
        pushJob({
          source: "Working Nomads", company: cleanStr(j.company_name || "Remote Co"), title: cleanStr(j.title),
          url: j.url, meta: cleanStr((j.location || "Remote") + " | Remote"),
          isRemote: true, postedAt: parseIsoDate(j.pub_date)
        }, htmlToText(j.description || ""));
      }
    }
    if (wwrXml) {
      const items = wwrXml.match(/<item\b[\s\S]*?<\/item>/gi) || [];
      for (const it of items) {
        const rawTitle = htmlToText((it.match(/<title>([\s\S]*?)<\/title>/i) || [])[1] || "");
        const link = cleanStr(htmlToText((it.match(/<link>([\s\S]*?)<\/link>/i) || [])[1] || ""));
        const desc = htmlToText((it.match(/<description>([\s\S]*?)<\/description>/i) || [])[1] || "");
        const pub = (it.match(/<pubDate>([\s\S]*?)<\/pubDate>/i) || [])[1] || "";
        const colon = rawTitle.indexOf(":");
        const co = colon > 0 ? cleanStr(rawTitle.slice(0, colon)) : "Remote Co";
        const ti = colon > 0 ? cleanStr(rawTitle.slice(colon + 1)) : rawTitle;
        if (!ti || !link) continue;
        pushJob({
          source: "WeWorkRemotely", company: co, title: ti, url: link,
          meta: "Remote | Worldwide", isRemote: true, postedAt: parseIsoDate(pub)
        }, desc);
      }
    }
    const hnThreads = (hnSearch?.hits || []).filter(h => /who is hiring/i.test(h.title || "")).slice(0, 2);
    for (const th of hnThreads) {
      const item = await fetchJson(`https://hn.algolia.com/api/v1/items/${th.objectID}`, {}, 10000);
      for (const c of (item?.children || [])) {
        if (!c?.text) continue;
        const plain = htmlToText(c.text);
        const hdr = plain.split("\n")[0] || "";
        const seg = hdr.split(/\s*\|\s*/);
        if (seg.length < 3 || hdr.length < 8) continue;
        const co = cleanStr(seg[0].replace(/https?:\/\/\S+/g, "").replace(/\(\s*\)/g, ""));
        const roleSeg = seg.slice(1).find(s => !/remote|onsite|full|http/i.test(s) && /engineer|developer|architect|full.?stack|frontend|backend|data|ml|ai|hacker|founding/i.test(s)) || "";
        if (!co || !roleSeg) continue;
        const urlM = c.text.match(/href="(https?:\/\/[^"]+)"/i);
        const u = (urlM && !urlM[1].includes("news.ycombinator.com")) ? urlM[1] : `https://news.ycombinator.com/item?id=${c.id}`;
        pushJob({
          source: "HN Who's Hiring", company: co, title: cleanStr(roleSeg),
          url: u, meta: cleanStr(seg[1]), isRemote: /remote/i.test(hdr),
          postedAt: c.created_at_i ? c.created_at_i * 1000 : 0
        }, plain);
      }
    }

    if (out.length > 0) {
      megaJobs = out;
      fs.writeFileSync(MEGA_CACHE_FILE, JSON.stringify(out), "utf8");
      console.log(`[MegaCrawler] Indexed ${out.length} enriched SWE jobs (${new Set(out.map(x => x.company)).size} companies, ${out.filter(x => x.payAmount > 0).length} w/ pay) -> mega-index.json`);
    }
  } finally {
    megaCrawling = false;
  }
  return megaJobs.length;
}
