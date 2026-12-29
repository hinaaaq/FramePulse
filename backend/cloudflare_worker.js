/**
 * Cloudflare Worker backend for the FramePulse global leaderboard.
 * Requires KV namespace binding `LICENSES`.
 * Optional secret `OWNER_API_SECRET` gates `isOwner` developer badges.
 */

const MIN_BENCHMARK_SECONDS = 15;
const MAX_BENCHMARK_SECONDS = 3600;
const SUBMIT_COOLDOWN_MS = 30_000;
const PROOF_MAX_SKEW_MS = 5 * 60_000;
const IP_HOURLY_WINDOW_MS = 60 * 60_000;
const IP_MAX_DISTINCT_ENTRIES_PER_HOUR = 5;
const EMAIL_STRICT_REGEX = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
const CLIENT_KEY_REGEX = /^[a-f0-9]{32,64}$/;

const ENTRY_KEY_PREFIX = "lb:entry:";
const RL_ACCT_PREFIX = "lb:rl:acct:";
const RL_IP_PREFIX = "lb:rl:ip:";
const GLOBAL_LIST_KEY = "leaderboard:global";

// Serializes concurrent submissions inside the same Worker isolate to prevent KV read-modify-write races.
let submitMutex = Promise.resolve();
function withSubmitLock(fn) {
  const next = submitMutex.then(fn, fn);
  submitMutex = next.catch(() => {});
  return next;
}

const ipHourlyTracker = new Map();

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

async function verifyOwnerHeader(request, env) {
  const secret = env && typeof env.OWNER_API_SECRET === "string" ? env.OWNER_API_SECRET.trim() : "";
  if (secret.length < 16) return false;
  const provided = (request.headers.get("X-FramePulse-Owner-Key") || "").trim();
  if (!provided) return false;
  return safeEqual(provided, secret);
}

function entryKvKey(normGame, normName) {
  return `${ENTRY_KEY_PREFIX}${encodeURIComponent(normGame)}:${encodeURIComponent(normName)}`;
}

function stripInternalFields(entry) {
  const { ownerTag: _o, hasClientKey: _c, ipTag: _i, ...pub } = entry;
  return pub;
}

async function loadAuthoritativeEntries(kv) {
  const globalList = (await kv.get(GLOBAL_LIST_KEY, "json")) || [];
  if (typeof kv.list !== "function") {
    return Array.isArray(globalList) ? globalList : [];
  }
  const merged = new Map();
  if (Array.isArray(globalList)) {
    for (const item of globalList) {
      if (!item || !item.nickname || !item.game) continue;
      const k = `${String(item.game).toLowerCase()}::${String(item.nickname).toLowerCase()}`;
      merged.set(k, item);
    }
  }
  try {
    const listed = await kv.list({ prefix: ENTRY_KEY_PREFIX, limit: 200 });
    const keys = (listed && Array.isArray(listed.keys)) ? listed.keys : [];
    const fetched = await Promise.all(keys.map(k => kv.get(k.name, "json").catch(() => null)));
    for (const item of fetched) {
      if (!item || !item.nickname || !item.game) continue;
      const k = `${String(item.game).toLowerCase()}::${String(item.nickname).toLowerCase()}`;
      const prev = merged.get(k);
      if (!prev || (item.updatedAt || 0) >= (prev.updatedAt || 0)) {
        merged.set(k, item);
      }
    }
  } catch (_) {
    // Fall back to global list if KV list operation fails transiently.
  }
  return Array.from(merged.values());
}

function checkIpHourlyQuota(ipTag, entryId, now) {
  if (!ipTag) return true;
  if (ipHourlyTracker.size > 512) {
    for (const [k, v] of ipHourlyTracker.entries()) {
      if (now - v.windowStart >= IP_HOURLY_WINDOW_MS) ipHourlyTracker.delete(k);
    }
  }
  let state = ipHourlyTracker.get(ipTag);
  if (!state || (now - state.windowStart) >= IP_HOURLY_WINDOW_MS) {
    state = { windowStart: now, entries: new Set() };
    ipHourlyTracker.set(ipTag, state);
  }
  if (state.entries.has(entryId)) return true;
  if (state.entries.size >= IP_MAX_DISTINCT_ENTRIES_PER_HOUR) return false;
  state.entries.add(entryId);
  return true;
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
      "Access-Control-Allow-Headers": "Content-Type, Authorization, X-FramePulse-Owner-Key",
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

    if (path === "/api/leaderboard/top" && request.method === "GET") {
      if (!env || !env.LICENSES) {
        return jsonResp({ ok: false, error: "storage_unavailable" }, 503);
      }
      const list = await loadAuthoritativeEntries(env.LICENSES);
      list.sort((a, b) => (b.score - a.score) || ((a.updatedAt || 0) - (b.updatedAt || 0)));
      const sanitized = list.slice(0, 30).map(stripInternalFields);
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

      const parsedFps = parseInt(body.avgFps, 10);
      const parsedLow = parseInt(body.onePctLow, 10);
      const parsedTemp = parseInt(body.tempC, 10);
      const durationSec = parseInt(body.durationSec || "0", 10) || 0;

      if (!Number.isFinite(parsedFps) || parsedFps < 10 || parsedFps > 240) {
        return jsonResp({ ok: false, error: "invalid_fps_range" }, 400, { "Cache-Control": "no-store" });
      }
      const fps = Math.max(10, Math.min(144, parsedFps));
      const rawLow = Number.isFinite(parsedLow) ? parsedLow : fps;
      if (rawLow < 1 || rawLow > parsedFps) {
        return jsonResp({ ok: false, error: "inconsistent_frame_metrics" }, 400, { "Cache-Control": "no-store" });
      }
      const onePctLow = Math.max(1, Math.min(fps, rawLow));
      const temp = Math.max(20, Math.min(65, Number.isFinite(parsedTemp) ? parsedTemp : 38));
      const source = body.source === "SF" ? "SF" : "STD";
      const clientProof = String(body.proof || "").trim().toLowerCase();
      const clientKey = String(body.clientKey || "").trim().toLowerCase();
      const hasValidClientKey = CLIENT_KEY_REGEX.test(clientKey);
      const hasTimestamp = body.timestampMs !== undefined && body.timestampMs !== null;
      const timestampMs = hasTimestamp ? Number(body.timestampMs) : 0;

      if (!EMAIL_STRICT_REGEX.test(email) || email.length > 120) {
        return jsonResp({ ok: false, error: "invalid_email" }, 400, { "Cache-Control": "no-store" });
      }
      if (body.clientKey !== undefined && !hasValidClientKey) {
        return jsonResp({ ok: false, error: "invalid_client_key" }, 400, { "Cache-Control": "no-store" });
      }
      if (durationSec > MAX_BENCHMARK_SECONDS) {
        return jsonResp({ ok: false, error: "session_too_long" }, 400, { "Cache-Control": "no-store" });
      }
      if (durationSec < MIN_BENCHMARK_SECONDS) {
        return jsonResp({ ok: false, error: "session_too_short" }, 400, { "Cache-Control": "no-store" });
      }

      const now = Date.now();
      let expectedProof;
      if (hasValidClientKey && hasTimestamp) {
        if (!Number.isFinite(timestampMs) || Math.abs(now - timestampMs) > PROOF_MAX_SKEW_MS) {
          return jsonResp({ ok: false, error: "proof_expired" }, 403, { "Cache-Control": "no-store" });
        }
        expectedProof = await sha256Hex(
          `fp-ac-v2:${clientKey}:${timestampMs}:${email}:${rawDevice}:${rawGame}:${fps}:${onePctLow}:${temp}:${durationSec}:${source}`
        );
      } else {
        if (env.REQUIRE_V2_PROOF === "true") {
          return jsonResp({ ok: false, error: "upgrade_required" }, 426, { "Cache-Control": "no-store" });
        }
        expectedProof = await sha256Hex(
          `fp-ac-v1:${email}:${rawDevice}:${rawGame}:${fps}:${onePctLow}:${temp}:${durationSec}:${source}`
        );
      }

      if (!clientProof || !(await safeEqual(clientProof, expectedProof))) {
        return jsonResp({ ok: false, error: "invalid_benchmark_proof" }, 403, { "Cache-Control": "no-store" });
      }

      // Never trust client-supplied email alone for OWNER badges; require server-side secret verification.
      const isOwner = await verifyOwnerHeader(request, env);
      const ownerTag = hasValidClientKey
        ? (await sha256Hex(`fp-lb-v2:${email}:${clientKey}`)).slice(0, 24)
        : (await sha256Hex(`fp-lb:${email}`)).slice(0, 16);

      const rawIp = (request.headers.get("CF-Connecting-IP") || "").trim();
      const ipTag = rawIp ? (await sha256Hex(`fp-ip:${rawIp}`)).slice(0, 16) : "";

      const score = Math.round(
        (fps * 8) +
        (onePctLow * 2) -
        Math.max(0, temp - 35) * 8
      );

      const normName = rawName.toLowerCase();
      const normGame = rawGame.toLowerCase();
      const perEntryKey = entryKvKey(normGame, normName);
      const acctRlKey = `${RL_ACCT_PREFIX}${ownerTag}:${encodeURIComponent(normGame)}`;
      const ipRlKey = ipTag ? `${RL_IP_PREFIX}${ipTag}` : "";

      return withSubmitLock(async () => {
        const submitNow = Date.now();

        // Dedicated KV + list rate-limit checks prevent rapid flood even across Rotating emails/IPs.
        const [acctLastRaw, ipLastRaw, directExisting, currentList] = await Promise.all([
          env.LICENSES.get(acctRlKey),
          ipRlKey ? env.LICENSES.get(ipRlKey) : Promise.resolve(null),
          env.LICENSES.get(perEntryKey, "json").catch(() => null),
          loadAuthoritativeEntries(env.LICENSES)
        ]);

        const acctLast = acctLastRaw ? Number(acctLastRaw) : 0;
        const ipLast = ipLastRaw ? Number(ipLastRaw) : 0;
        if ((acctLast && (submitNow - acctLast) < SUBMIT_COOLDOWN_MS) ||
            (ipLast && (submitNow - ipLast) < SUBMIT_COOLDOWN_MS)) {
          return jsonResp({ ok: false, error: "rate_limited" }, 429, { "Cache-Control": "no-store", "Retry-After": "30" });
        }

        const prevSelf = currentList.find(
          item => item.ownerTag === ownerTag && String(item.game || "").toLowerCase() === normGame
        );
        if (prevSelf && typeof prevSelf.updatedAt === "number" && (submitNow - prevSelf.updatedAt) < SUBMIT_COOLDOWN_MS) {
          return jsonResp({ ok: false, error: "rate_limited" }, 429, { "Cache-Control": "no-store", "Retry-After": "30" });
        }

        // Authoritative nickname ownership check against both per-entry key and merged list.
        const conflictCandidate = directExisting || currentList.find(item =>
          String(item.nickname || "").toLowerCase() === normName &&
          String(item.game || "").toLowerCase() === normGame
        );
        if (conflictCandidate && conflictCandidate.ownerTag && conflictCandidate.ownerTag !== ownerTag) {
          return jsonResp({ ok: false, error: "nickname_in_use" }, 409, { "Cache-Control": "no-store" });
        }

        if (!checkIpHourlyQuota(ipTag, `${normGame}::${normName}`, submitNow)) {
          return jsonResp({ ok: false, error: "rate_limited" }, 429, { "Cache-Control": "no-store", "Retry-After": "60" });
        }

        // Remove previous entry for this (ownerTag, game) so switching nicknames cleans up the old KV shard.
        const staleOwnEntries = currentList.filter(item =>
          item.ownerTag === ownerTag &&
          String(item.game || "").toLowerCase() === normGame &&
          String(item.nickname || "").toLowerCase() !== normName
        );

        let list = currentList.filter(item => {
          const sameGame = String(item.game || "").toLowerCase() === normGame;
          const sameNick = String(item.nickname || "").toLowerCase() === normName;
          if (ownerTag && item.ownerTag === ownerTag && sameGame) return false;
          if (!item.ownerTag && sameNick && sameGame) return false;
          return !(sameNick && sameGame);
        });

        const newRecord = {
          nickname: rawName,
          device: rawDevice,
          game: rawGame,
          avgFps: fps,
          onePctLow,
          tempC: temp,
          score,
          source,
          isOwner: Boolean(isOwner || (conflictCandidate && conflictCandidate.ownerTag === ownerTag && conflictCandidate.isOwner)),
          ownerTag,
          hasClientKey: hasValidClientKey,
          updatedAt: submitNow
        };

        list.push(newRecord);
        list.sort((a, b) => (b.score - a.score) || ((a.updatedAt || 0) - (b.updatedAt || 0)));
        const evicted = list.slice(50);
        list = list.slice(0, 50);

        const writes = [
          env.LICENSES.put(acctRlKey, String(submitNow), { expirationTtl: 60 }),
          env.LICENSES.put(GLOBAL_LIST_KEY, JSON.stringify(list))
        ];
        if (ipRlKey) {
          writes.push(env.LICENSES.put(ipRlKey, String(submitNow), { expirationTtl: 60 }));
        }
        if (list.some(item => item.ownerTag === ownerTag && String(item.game || "").toLowerCase() === normGame)) {
          writes.push(env.LICENSES.put(perEntryKey, JSON.stringify(newRecord)));
        }
        if (typeof env.LICENSES.delete === "function") {
          for (const old of staleOwnEntries) {
            writes.push(env.LICENSES.delete(entryKvKey(normGame, String(old.nickname || "").toLowerCase())).catch(() => {}));
          }
          for (const dropped of evicted) {
            const dGame = String(dropped.game || "").toLowerCase();
            const dNick = String(dropped.nickname || "").toLowerCase();
            writes.push(env.LICENSES.delete(entryKvKey(dGame, dNick)).catch(() => {}));
          }
        }
        await Promise.all(writes);

        const rankIdx = list.findIndex(item =>
          item.ownerTag === ownerTag &&
          String(item.game || "").toLowerCase() === normGame
        );
        const rank = rankIdx >= 0 ? rankIdx + 1 : 0;
        const publicEntries = list.slice(0, 30).map(stripInternalFields);
        return jsonResp({ ok: true, rank, score, isOwner: newRecord.isOwner, entries: publicEntries }, 200, { "Cache-Control": "no-store" });
      });
    }

    return jsonResp({
      service: "FramePulse Leaderboard API",
      edition: "100% Free",
      supportUrl: "https://tako.id/Lazyperson",
      status: "ok"
    });
  }
};
