/**
 * Opportunity Radar — Anywhere Cloud Sync Worker (Cloudflare Workers + KV)
 * Deploy once (`npx wrangler deploy`) to sync Saved, Viewed, Hidden, Notes & Resume
 * between Android & Web over 5G/Wi-Fi from anywhere (no home PC required).
 *
 * KV binding required in wrangler.toml: RADAR_SYNC
 */
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization"
    };
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });

    if (url.pathname === "/api/sync" && request.method === "POST") {
      try {
        const inc = await request.json();
        const key = "state:default";
        const curRaw = await env.RADAR_SYNC.get(key);
        const cur = curRaw ? JSON.parse(curRaw) : {
          savedByUrl: {}, viewedByUrl: {}, hiddenByUrl: {}, notesByUrl: {}, resumeText: ""
        };
        if (inc.savedByUrl) Object.assign(cur.savedByUrl, inc.savedByUrl);
        if (inc.viewedByUrl) {
          for (const [k, ts] of Object.entries(inc.viewedByUrl)) {
            cur.viewedByUrl[k] = Math.max(Number(cur.viewedByUrl[k] || 0), Number(ts) || Date.now());
          }
        }
        if (inc.hiddenByUrl) Object.assign(cur.hiddenByUrl, inc.hiddenByUrl);
        if (inc.notesByUrl) {
          for (const [k, v] of Object.entries(inc.notesByUrl)) {
            if (v) cur.notesByUrl[k] = String(v);
          }
        }
        if (inc.resumeText && inc.resumeText.length > (cur.resumeText || "").length) {
          cur.resumeText = inc.resumeText.slice(0, 20000);
        }
        await env.RADAR_SYNC.put(key, JSON.stringify(cur));
        return new Response(JSON.stringify({ ok: true, syncedAt: Date.now(), ...cur }), {
          headers: { ...cors, "Content-Type": "application/json" }
        });
      } catch (e) {
        return new Response(JSON.stringify({ error: e.message }), { status: 400, headers: cors });
      }
    }
    return new Response("Opportunity Radar Sync Worker OK", { headers: cors });
  }
};
