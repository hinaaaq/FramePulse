import { webcrypto } from "node:crypto";
if (!globalThis.crypto) globalThis.crypto = webcrypto;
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
  async list(opts = {}) {
    const prefix = opts.prefix || "";
    const limit = opts.limit || 1000;
    const keys = [];
    for (const k of this.map.keys()) {
      if (k.startsWith(prefix)) {
        keys.push({ name: k });
        if (keys.length >= limit) break;
      }
    }
    return { keys, list_complete: true };
  }
}

async function sha256Hex(str) {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str));
  return Array.from(new Uint8Array(buf)).map(b => b.toString(16).padStart(2, "0")).join("");
}

async function runTests() {
  const kv = new MockKV();
  const env = { LICENSES: kv, OWNER_API_SECRET: "super-secret-owner-token-2026" };

  // Missing KV binding returns 503 instead of crashing.
  {
    const noKvTop = await worker.fetch(new Request("https://api.example.com/api/leaderboard/top"), {});
    assert.equal(noKvTop.status, 503);
    assert.equal(noKvTop.headers.get("X-Content-Type-Options"), "nosniff");
  }

  // Non-leaderboard legacy routes return the health JSON payload.
  for (const p of ["/api/check", "/license/activate", "/webhook/midtrans", "/webhook/tako", "/webhook/gumroad", "/webhook/kofi"]) {
    const r = await worker.fetch(new Request("https://api.example.com" + p, { method: "POST", body: "{}" }), env);
    const j = await r.json();
    assert.equal(j.status, "ok");
    assert.equal(j.edition, "100% Free");
    assert.equal(j.active, undefined);
  }

  // Leaderboard validation: v2 cryptographic clientKey + timestamp anti-replay, rate limiting, and nickname protection.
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
    assert.equal(badRes.headers.get("Cache-Control"), "no-store");

    // Inconsistent frame metrics (onePctLow > avgFps) must be rejected with 400.
    const inconsistentRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: "player@example.com",
          nickname: "BadMath",
          device: "samsung SM-A245F",
          game: "Valorant Mobile",
          avgFps: 60,
          onePctLow: 95,
          tempC: 36,
          durationSec: 45,
          source: "SF",
          proof: "deadbeef"
        })
      }),
      env
    );
    assert.equal(inconsistentRes.status, 400, "onePctLow > avgFps must be rejected");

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

    // v2 submission with per-install 256-bit clientKey and fresh timestamp
    const email = "player@example.com";
    const clientKey = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90";
    const tsNow = Date.now();
    const device = "samsung SM-A245F";
    const game = "Valorant Mobile";
    const avgFps = 88, onePctLow = 81, tempC = 39, durationSec = 45, source = "SF";
    const v2Proof = await sha256Hex(
      `fp-ac-v2:${clientKey}:${tsNow}:${email}:${device}:${game}:${avgFps}:${onePctLow}:${tempC}:${durationSec}:${source}`
    );

    const okRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email, clientKey, timestampMs: tsNow, nickname: "LegitA24", device, game,
          avgFps, onePctLow, tempC, durationSec, source, proof: v2Proof
        })
      }),
      env
    );
    const okJson = await okRes.json();
    assert.equal(okJson.ok, true);
    assert.equal(okJson.rank, 1);
    assert.equal(okJson.isOwner, false, "Client email alone must never grant isOwner");
    assert.equal(okJson.entries[0].onePctLow, 81, "onePctLow must be stored and returned");
    assert.equal(okJson.entries[0].source, "SF", "source must be stored and returned");
    assert.equal(okJson.entries[0].ownerTag, undefined, "Internal ownerTag must not leak in public response");
    assert.equal(okJson.entries[0].hasClientKey, undefined, "Internal hasClientKey must not leak in public response");

    // Expired v2 timestamp replay (> 5 min old) must be rejected with 403.
    const oldTs = tsNow - 10 * 60_000;
    const replayProof = await sha256Hex(
      `fp-ac-v2:${clientKey}:${oldTs}:replay@example.com:${device}:${game}:${avgFps}:${onePctLow}:${tempC}:${durationSec}:${source}`
    );
    const replayRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: "replay@example.com", clientKey, timestampMs: oldTs, nickname: "Replayer", device, game,
          avgFps, onePctLow, tempC, durationSec, source, proof: replayProof
        })
      }),
      env
    );
    assert.equal(replayRes.status, 403, "Expired v2 timestamp must be rejected");

    // Immediate duplicate submission by same account must be rate-limited.
    const floodRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email, clientKey, timestampMs: tsNow, nickname: "LegitA24", device, game,
          avgFps, onePctLow, tempC, durationSec, source, proof: v2Proof
        })
      }),
      env
    );
    assert.equal(floodRes.status, 429, "Rapid duplicate submission must be rate-limited");

    // Attacker who knows victim's email AND nickname still cannot hijack score without victim's 256-bit clientKey!
    const sameEmailNoKeyProof = await sha256Hex(`fp-ac-v1:${email}:${device}:${game}:15:10:60:20:STD`);
    const emailSpoofRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email, nickname: "LegitA24", device, game,
          avgFps: 15, onePctLow: 10, tempC: 60, durationSec: 20, source: "STD", proof: sameEmailNoKeyProof
        })
      }),
      env
    );
    assert.equal(emailSpoofRes.status, 409, "Knowing victim's email without their clientKey must NOT hijack their nickname");

    // Another account cannot overwrite an existing nickname, including case variants.
    const griefEmail = "troll@example.com";
    const griefProof = await sha256Hex(`fp-ac-v1:${griefEmail}:${device}:${game}:12:10:60:20:STD`);
    const griefRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          email: griefEmail, nickname: "legita24", device, game,
          avgFps: 12, onePctLow: 10, tempC: 60, durationSec: 20, source: "STD", proof: griefProof
        })
      }),
      env
    );
    assert.equal(griefRes.status, 409, "Case-variant nickname hijack must be rejected");

    // Owner badge requires valid X-FramePulse-Owner-Key header matching env.OWNER_API_SECRET.
    const ownerKeyClient = "f0e1d2c3b4a5968778695a4b3c2d1e0ff0e1d2c3b4a5968778695a4b3c2d1e0f";
    const ownerEmail = "owner@example.com";
    const ownerProof = await sha256Hex(
      `fp-ac-v2:${ownerKeyClient}:${tsNow}:${ownerEmail}:${device}:${game}:120:115:35:60:SF`
    );
    const fakeOwnerRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "X-FramePulse-Owner-Key": "wrong-secret"
        },
        body: JSON.stringify({
          email: ownerEmail, clientKey: ownerKeyClient, timestampMs: tsNow, nickname: "FakeOwner",
          device, game, avgFps: 120, onePctLow: 115, tempC: 35, durationSec: 60, source: "SF", proof: ownerProof
        })
      }),
      env
    );
    const fakeOwnerJson = await fakeOwnerRes.json();
    assert.equal(fakeOwnerJson.isOwner, false, "Invalid X-FramePulse-Owner-Key must never grant isOwner");

    const realOwnerClient = "11223344556677889900aabbccddeeff11223344556677889900aabbccddeeff";
    const realOwnerProof = await sha256Hex(
      `fp-ac-v2:${realOwnerClient}:${tsNow}:dev@example.com:${device}:${game}:120:115:35:60:SF`
    );
    const realOwnerRes = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "X-FramePulse-Owner-Key": "super-secret-owner-token-2026"
        },
        body: JSON.stringify({
          email: "dev@example.com", clientKey: realOwnerClient, timestampMs: tsNow, nickname: "ShinDev",
          device, game, avgFps: 120, onePctLow: 115, tempC: 35, durationSec: 60, source: "SF", proof: realOwnerProof
        })
      }),
      env
    );
    const realOwnerJson = await realOwnerRes.json();
    assert.equal(realOwnerJson.isOwner, true, "Valid X-FramePulse-Owner-Key must grant isOwner");

    // Concurrent parallel submissions must be serialized without losing entries or allowing race hijacks (#03).
    const parallelTasks = Array.from({ length: 5 }, async (_, i) => {
      const pMail = `concurrent${i}@example.com`;
      const pKey = `${String(i).repeat(32)}abcdef0123456789abcdef0123456789`.slice(0, 64);
      const pNick = `Racer${i}`;
      const pFps = 70 + i * 5;
      const pLow = 65 + i * 4;
      const pProof = await sha256Hex(
        `fp-ac-v2:${pKey}:${tsNow}:${pMail}:${device}:${game}:${pFps}:${pLow}:37:45:SF`
      );
      return worker.fetch(
        new Request("https://api.example.com/api/leaderboard/submit", {
          method: "POST",
          headers: { "Content-Type": "application/json", "CF-Connecting-IP": `203.0.113.${10 + i}` },
          body: JSON.stringify({
            email: pMail, clientKey: pKey, timestampMs: tsNow, nickname: pNick,
            device, game, avgFps: pFps, onePctLow: pLow, tempC: 37, durationSec: 45, source: "SF", proof: pProof
          })
        }),
        env
      );
    });
    const parallelRes = await Promise.all(parallelTasks);
    for (const r of parallelRes) {
      assert.equal(r.status, 200, "Distinct concurrent submissions must all succeed");
    }

    // Verify none of the 5 concurrent submissions were lost to a read-modify-write race.
    const topAfterRace = await (await worker.fetch(new Request("https://api.example.com/api/leaderboard/top"), env)).json();
    for (let i = 0; i < 5; i++) {
      assert.ok(
        topAfterRace.entries.some(e => e.nickname === `Racer${i}`),
        `Concurrent entry Racer${i} must not be lost`
      );
    }

    // Per-IP flood protection blocks rotating-email spam from the same CF-Connecting-IP.
    const spamIp = "198.51.100.77";
    const spamProof1 = await sha256Hex(`fp-ac-v1:bot1@example.com:${device}:${game}:100:95:35:30:SF`);
    const spamProof2 = await sha256Hex(`fp-ac-v1:bot2@example.com:${device}:${game}:100:95:35:30:SF`);
    const s1 = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": spamIp },
        body: JSON.stringify({
          email: "bot1@example.com", nickname: "SpamBot1", device, game,
          avgFps: 100, onePctLow: 95, tempC: 35, durationSec: 30, source: "SF", proof: spamProof1
        })
      }),
      env
    );
    assert.equal(s1.status, 200);
    const s2 = await worker.fetch(
      new Request("https://api.example.com/api/leaderboard/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json", "CF-Connecting-IP": spamIp },
        body: JSON.stringify({
          email: "bot2@example.com", nickname: "SpamBot2", device, game,
          avgFps: 100, onePctLow: 95, tempC: 35, durationSec: 30, source: "SF", proof: spamProof2
        })
      }),
      env
    );
    assert.equal(s2.status, 429, "Same-IP rotating-email spam within 30s must be rate-limited");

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
  }

  console.log("All worker tests passed.");
}

runTests();
