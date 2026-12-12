/**
 * FramePulse — Verified Global Leaderboard Backend (Cloudflare Workers + KV)
 *
 * FramePulse is 100% free forever — zero subscriptions, zero paywalls, zero license keys.
 *
 * REQUIRED CLOUDFLARE DASHBOARD CONFIG:
 * 1. KV Namespace Binding : LICENSES  (stores `leaderboard:global` top 50 verified runs)
 */

const MIN_BENCHMARK_SECONDS = 15;
const MAX_BENCHMARK_SECONDS = 3600;
const SUBMIT_COOLDOWN_MS = 30_000;
const EMAIL_STRICT_REGEX = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
const OWNER_EMAIL_HASHES = new Set([
  "2b62710c0372adb002ffd2ce7004db2e41785da7bf8c7cf5df2d9908e68a5dc8",
  "1d9e68197b96aafc6eba18df3d5cb9763f8ec1f04691db9ea656fa46eb792ae4"
]);

async function sha256Hex(input) {
  const data = new TextEncoder().encode(String(input));
  const hashBuf = await crypto.subtle.digest("SHA-256", data);
  return Array.from(new Uint8Array(hashBuf)).map(b => b.toString(16).padStart(2, "0")).join("");
}

async function safeEqual(a, b) {
  const sa = String(a || "");
  const sb = String(b || "");
  if (!sa || !sb) return false;
  const ha = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(sa)));
  const hb = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(sb)));
  let diff = ha.length ^ hb.length;
  for (let i = 0; i < ha.length; i++) {
    diff |= ha[i] ^ hb[i];
  }
  return diff === 0;
}

async function isOwnerEmail(email) {
  const clean = String(email || "").trim().toLowerCase();
  if (!clean) return false;
  const hex = await sha256Hex("fp-owner:" + clean);
  return OWNER_EMAIL_HASHES.has(hex);
}

function jsonResp(obj, status = 200, extraHeaders = {}) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization",
      ...extraHeaders
    }
  });
}

export default {
  async fetch(request, env) {
    if (request.method === "OPTIONS") {
      return jsonResp({ ok: true }, 200);
    }

    const url = new URL(request.url);
    const path = url.pathname;

    // --- GLOBAL LEADERBOARD (TOP 50 + SERVER-VERIFIED BENCHMARK PROOF) ---
    if (path === "/api/leaderboard/top" && request.method === "GET") {
      if (!env || !env.LICENSES) {
        return jsonResp({ ok: false, error: "storage_unavailable" }, 503);
      }
      const list = (await env.LICENSES.get("leaderboard:global", "json")) || [];
      const sanitized = list.slice(0, 30).map(({ ownerTag, ...pub }) => pub);
      return jsonResp({ ok: true, entries: sanitized }, 200, { "Cache-Control": "public, max-age=15" });
    }

    if (path === "/api/leaderboard/submit" && request.method === "POST") {
      if (!env || !env.LICENSES) {
        return jsonResp({ ok: false, error: "storage_unavailable" }, 503, { "Cache-Control": "no-store" });
      }
      const rawText = await request.text().catch(() => "");
      if (rawText.length > 4096) {
        return jsonResp({ ok: false, error: "payload_too_large" }, 413, { "Cache-Control": "no-store" });
      }
      let body = null;
      try { body = JSON.parse(rawText); } catch (_) { body = null; }
      if (!body || typeof body !== "object") {
        return jsonResp({ ok: false, error: "invalid_json" }, 400, { "Cache-Control": "no-store" });
      }

      const rawName = String(body.nickname || "Player").replace(/[^a-zA-Z0-9 _.-]/g, "").trim().slice(0, 18) || "Player";
      const rawDevice = String(body.device || "Android").replace(/[^a-zA-Z0-9 _.-]/g, "").trim().slice(0, 24) || "Android";
      const rawGame = String(body.game || "Valorant Mobile").replace(/[^a-zA-Z0-9 _.-]/g, "").trim().slice(0, 24) || "Valorant Mobile";
      const email = String(body.email || "").trim().toLowerCase();

      const fps = Math.max(10, Math.min(144, parseInt(body.avgFps || "0", 10) || 0));
      const onePctLow = Math.max(1, Math.min(fps, parseInt(body.onePctLow || String(fps), 10) || 1));
      const temp = Math.max(20, Math.min(65, parseInt(body.tempC || "0", 10) || 0));
      const durationSec = parseInt(body.durationSec || "0", 10) || 0;
      const source = body.source === "SF" ? "SF" : "STD";
      const clientProof = String(body.proof || "").trim().toLowerCase();

      if (!EMAIL_STRICT_REGEX.test(email) || email.length > 120) {
        return jsonResp({ ok: false, error: "invalid_email" }, 400, { "Cache-Control": "no-store" });
      }
      if (durationSec > MAX_BENCHMARK_SECONDS) {
        return jsonResp({ ok: false, error: "session_too_long" }, 400, { "Cache-Control": "no-store" });
      }
      if (durationSec < MIN_BENCHMARK_SECONDS) {
        return jsonResp({ ok: false, error: "session_too_short" }, 400, { "Cache-Control": "no-store" });
      }

      const expectedProof = await sha256Hex(
        `fp-ac-v1:${email}:${rawDevice}:${rawGame}:${fps}:${onePctLow}:${temp}:${durationSec}:${source}`
      );
      if (!clientProof || !(await safeEqual(clientProof, expectedProof))) {
        return jsonResp({ ok: false, error: "invalid_benchmark_proof" }, 403, { "Cache-Control": "no-store" });
      }

      const isOwner = await isOwnerEmail(email);
      const ownerTag = (await sha256Hex("fp-lb:" + email)).slice(0, 16);
      const now = Date.now();

      // Fair pure hardware performance score — zero pay-to-win bonuses
      const score = Math.round(
        (fps * 8) +
        (onePctLow * 2) -
        Math.max(0, temp - 35) * 8
      );

      let list = (await env.LICENSES.get("leaderboard:global", "json")) || [];
      const normName = rawName.toLowerCase();
      const normGame = rawGame.toLowerCase();

      // Anti-flood cooldown per account + game
      const prevSelf = list.find(item => item.ownerTag === ownerTag && String(item.game || "").toLowerCase() === normGame);
      if (prevSelf && typeof prevSelf.updatedAt === "number" && (now - prevSelf.updatedAt) < SUBMIT_COOLDOWN_MS) {
        return jsonResp({ ok: false, error: "rate_limited" }, 429, { "Cache-Control": "no-store", "Retry-After": "30" });
      }

      // Case-insensitive nickname collision protection
      const existingConflict = list.find(item =>
        String(item.nickname || "").toLowerCase() === normName &&
        String(item.game || "").toLowerCase() === normGame
      );
      if (existingConflict && existingConflict.ownerTag && existingConflict.ownerTag !== ownerTag) {
        return jsonResp({ ok: false, error: "nickname_in_use" }, 409, { "Cache-Control": "no-store" });
      }

      list = list.filter(item => {
        const sameGame = String(item.game || "").toLowerCase() === normGame;
        const sameNick = String(item.nickname || "").toLowerCase() === normName;
        if (ownerTag && item.ownerTag === ownerTag && sameGame) return false;
        if (!item.ownerTag && sameNick && sameGame) return false;
        if (ownerTag && item.ownerTag === ownerTag && sameNick && sameGame) return false;
        return true;
      });

      list.push({
        nickname: rawName,
        device: rawDevice,
        game: rawGame,
        avgFps: fps,
        onePctLow,
        tempC: temp,
        score,
        source,
        isOwner,
        ownerTag,
        updatedAt: now
      });
      list.sort((a, b) => b.score - a.score);
      list = list.slice(0, 50);
      await env.LICENSES.put("leaderboard:global", JSON.stringify(list));

      const rank = list.findIndex(item =>
        (ownerTag ? item.ownerTag === ownerTag : String(item.nickname || "").toLowerCase() === normName) &&
        String(item.game || "").toLowerCase() === normGame
      ) + 1;
      const publicEntries = list.slice(0, 30).map(({ ownerTag: _t, ...pub }) => pub);
      return jsonResp({ ok: true, rank, score, isOwner, entries: publicEntries }, 200, { "Cache-Control": "no-store" });
    }

    return jsonResp({
      service: "FramePulse Verified Leaderboard API",
      edition: "100% Free",
      supportUrl: "https://tako.id/Lazyperson",
      status: "ok"
    });
  }
};
