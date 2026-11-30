import assert from "node:assert/strict";
import worker from "./cloudflare_worker.js";

class MockKV {
  constructor() { this.map = new Map(); }
  async get(key, opts) {
    const raw = this.map.get(key);
    if (raw === undefined) return null;
    const isJson = opts === "json" || (opts && opts.type === "json");
    return isJson ? JSON.parse(raw) : raw;
  }
  async put(key, val) { this.map.set(key, String(val)); }
  async delete(key) { this.map.delete(key); }
}

async function sha256Hex(str) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
  return Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, "0")).join("");
}

async function runTests() {
  const kv = new MockKV();
  const env = { LICENSES: kv };

  // 1. Payment / license endpoints are gone: everything non-leaderboard returns the plain health JSON
  for (const p of ["/api/check", "/license/activate", "/webhook/midtrans", "/webhook/tako", "/webhook/gumroad", "/webhook/kofi"]) {
    const r = await worker.fetch(new Request("https://api.example.com" + p, { method: "POST", body: "{}" }), env);
    const j = await r.json();
    assert.equal(j.status, "ok");
    assert.equal(j.edition, "100% Free");
    assert.equal(j.active, undefined);
  }

  // 2. Leaderboard anti-cheat: reject fake proof, reject <15s, fair pure hardware score, anti-griefing
  {
    const badRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: "player@example.com",
          nickname: "Cheater",
          device: "samsung SM-A245F",
          game: "Valorant Mobile",
          avgFps: 144,
          onePctLow: 144,
          tempC: 25,
          durationSec: 60,
          source: "SF",
          proof: "deadbeef"
        })
      }),
      env
    );
    assert.equal(badRes.status, 403, "Invalid anti-cheat proof must be rejected");

    const shortEmail = "short@example.com";
    const shortProof = await sha256Hex(`fp-ac-v1:${shortEmail}:samsung SM-A245F:Valorant Mobile:90:85:38:10:SF`);
    const shortRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: shortEmail, nickname: "TooShort", device: "samsung SM-A245F", game: "Valorant Mobile",
          avgFps: 90, onePctLow: 85, tempC: 38, durationSec: 10, source: "SF", proof: shortProof
        })
      }),
      env
    );
    assert.equal(shortRes.status, 400, "Sessions < 15s must be rejected");

    const email = "player@example.com";
    const device = "samsung SM-A245F";
    const game = "Valorant Mobile";
    const avgFps = 88, onePctLow = 81, tempC = 39, durationSec = 45, source = "SF";
    const proof = await sha256Hex(`fp-ac-v1:${email}:${device}:${game}:${avgFps}:${onePctLow}:${tempC}:${durationSec}:${source}`);

    const okRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email, nickname: "LegitA24", device, game, avgFps, onePctLow, tempC, durationSec, source, proof
        })
      }),
      env
    );
    const okJson = await okRes.json();
    assert.equal(okJson.ok, true);
    assert.equal(okJson.rank, 1);
    assert.equal(okJson.entries[0].onePctLow, 81, "onePctLow must be stored and returned");
    assert.equal(okJson.entries[0].source, "SF", "source must be stored and returned");
    assert.equal(okJson.entries[0].ownerTag, undefined, "Internal ownerTag must not leak in public response");

    // Griefing attempt: another user tries to overwrite LegitA24 with 12 FPS
    const griefEmail = "troll@example.com";
    const griefProof = await sha256Hex(`fp-ac-v1:${griefEmail}:${device}:${game}:12:10:60:20:STD`);
    const griefRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: griefEmail, nickname: "LegitA24", device, game,
          avgFps: 12, onePctLow: 10, tempC: 60, durationSec: 20, source: "STD", proof: griefProof
        })
      }),
      env
    );
    assert.equal(griefRes.status, 409, "Unrelated user must not overwrite higher score with same nickname");

    // Even a HIGHER score from another account must not hijack someone else's nickname
    const hijackProof = await sha256Hex(`fp-ac-v1:${griefEmail}:${device}:${game}:140:130:30:60:SF`);
    const hijackRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: griefEmail, nickname: "LegitA24", device, game,
          avgFps: 140, onePctLow: 130, tempC: 30, durationSec: 60, source: "SF", proof: hijackProof
        })
      }),
      env
    );
    assert.equal(hijackRes.status, 409, "Nickname hijack must be rejected regardless of score");

    // Invalid email and oversized payload
    const badMail = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", { method: "POST", body: JSON.stringify({ email: "nope", durationSec: 60 }) }),
      env
    );
    assert.equal(badMail.status, 400);
    const big = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", { method: "POST", body: "x".repeat(5000) }),
      env
    );
    assert.equal(big.status, 413);

    const top = await (await worker.fetch(new Request("https://api.example.com/api/leaderboard/top"), env)).json();
    assert.equal(top.entries[0].isPro, undefined);
  }

  console.log("ALL 100% FREE LEADERBOARD WORKER TESTS PASSED!");
}

runTests();
