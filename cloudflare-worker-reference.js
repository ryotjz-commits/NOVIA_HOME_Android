
const ALLOWED_ORIGIN = "https://ryotjz-commits.github.io";

const PINS = ["V0", "V1", "V2", "V3"];
const TIMEZONE = "Asia/Jakarta";
const BLYNK_TIMEOUT_MS = 7000;

const PASSWORD_ITERATIONS = 100000;
const SESSION_DAYS = 30;

const CHANNEL_NAMES = [
  "Lampu Depan",
  "Lampu Tengah",
  "Lampu Kamar",
  "Kipas Angin"
];

// ======================================
// GENERAL HELPERS
// ======================================

function corsHeaders(origin) {
  const headers = {
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization",
    "Access-Control-Max-Age": "86400",
    "Vary": "Origin"
  };

  if (origin === ALLOWED_ORIGIN) {
    headers["Access-Control-Allow-Origin"] = ALLOWED_ORIGIN;
  }

  return headers;
}

function json(data, status = 200, headers = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...headers,
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store"
    }
  });
}

function errorResponse(message, status, headers) {
  return json({ success: false, error: message }, status, headers);
}

function isPlainObject(value) {
  return value !== null &&
    typeof value === "object" &&
    !Array.isArray(value);
}

async function readJson(request) {
  try {
    const body = await request.json();
    return isPlainObject(body) ? body : null;
  } catch {
    return null;
  }
}

function validChannel(value) {
  const channel = Number(value);
  return Number.isInteger(channel) &&
    channel >= 0 &&
    channel <= 3;
}

function validTime(value) {
  return typeof value === "string" &&
    /^([01]\d|2[0-3]):[0-5]\d$/.test(value);
}

function randomBytes(length) {
  const bytes = new Uint8Array(length);
  crypto.getRandomValues(bytes);
  return bytes;
}

function base64url(bytes) {
  let binary = "";

  for (const byte of bytes) {
    binary += String.fromCharCode(byte);
  }

  return btoa(binary)
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

function fromBase64url(value) {
  const normalized = value
    .replace(/-/g, "+")
    .replace(/_/g, "/");

  const binary = atob(
    normalized + "=".repeat((4 - normalized.length % 4) % 4)
  );

  return Uint8Array.from(
    binary,
    char => char.charCodeAt(0)
  );
}

async function sha256(value) {
  const bytes = new TextEncoder().encode(value);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return base64url(new Uint8Array(digest));
}

function safeEqual(a, b) {
  if (typeof a !== "string" || typeof b !== "string") {
    return false;
  }

  let difference = a.length ^ b.length;
  const length = Math.max(a.length, b.length);

  for (let i = 0; i < length; i++) {
    difference |=
      (a.charCodeAt(i) || 0) ^
      (b.charCodeAt(i) || 0);
  }

  return difference === 0;
}

function sessionExpiry() {
  return new Date(
    Date.now() + SESSION_DAYS * 86400000
  ).toISOString().slice(0, 19).replace("T", " ");
}

// ======================================
// PASSWORD SECURITY
// ======================================

async function createPasswordHash(password, salt) {
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(password),
    "PBKDF2",
    false,
    ["deriveBits"]
  );

  const result = await crypto.subtle.deriveBits(
    {
      name: "PBKDF2",
      salt,
      iterations: PASSWORD_ITERATIONS,
      hash: "SHA-256"
    },
    key,
    256
  );

  return new Uint8Array(result);
}

async function verifyPassword(password, salt, expectedHash) {
  const actual = await createPasswordHash(password, salt);

  if (actual.length !== expectedHash.length) {
    return false;
  }

  let difference = 0;

  for (let i = 0; i < actual.length; i++) {
    difference |= actual[i] ^ expectedHash[i];
  }

  return difference === 0;
}

// ======================================
// DATABASE AUTHENTICATION
// ======================================

function authDatabase(env) {
  if (!env.AUTH_DB) {
    throw new Error("AUTH_DB binding missing");
  }

  return env.AUTH_DB;
}

function bearerToken(request) {
  const header = request.headers.get("Authorization") || "";
  const match = header.match(/^Bearer\s+([A-Za-z0-9_-]+)$/i);

  return match ? match[1] : null;
}

async function createSession(env, userId) {
  const db = authDatabase(env);

  const token = base64url(randomBytes(32));
  const tokenHash = await sha256(token);
  const expiresAt = sessionExpiry();

  await db.prepare(`
    INSERT INTO sessions (
      token_hash,
      user_id,
      created_at,
      last_seen_at,
      expires_at,
      revoked_at
    )
    VALUES (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ?, NULL)
  `).bind(tokenHash, userId, expiresAt).run();

  return {
    token,
    expires_at: expiresAt
  };
}

async function authenticate(request, env) {
  const token = bearerToken(request);

  if (!token) {
    return null;
  }

  const db = authDatabase(env);
  const tokenHash = await sha256(token);

  const session = await db.prepare(`
    SELECT
      users.id,
      users.username,
      sessions.token_hash
    FROM sessions
    INNER JOIN users ON users.id = sessions.user_id
    WHERE sessions.token_hash = ?
      AND sessions.revoked_at IS NULL
      AND datetime(sessions.expires_at) > datetime('now')
    LIMIT 1
  `).bind(tokenHash).first();

  if (!session) {
    return null;
  }

  await db.prepare(`
    UPDATE sessions
    SET last_seen_at = CURRENT_TIMESTAMP
    WHERE token_hash = ?
  `).bind(tokenHash).run();

  return {
    id: session.id,
    username: session.username,
    token_hash: tokenHash
  };
}

async function requireAuth(request, env) {
  try {
    const user = await authenticate(request, env);

    if (!user) {
      return {
        ok: false,
        response: errorResponse(
          "Unauthorized. Please login again.",
          401,
          corsHeaders(request.headers.get("Origin"))
        )
      };
    }

    return { ok: true, user };
  } catch (error) {
    console.error("Authentication validation failed:", error);

    return {
      ok: false,
      response: errorResponse(
        "Authentication service unavailable",
        503,
        corsHeaders(request.headers.get("Origin"))
      )
    };
  }
}

// ======================================
// AUTH: FIRST ACCOUNT SETUP
// ======================================

async function handleSetup(request, env, headers) {
  if (!env.AUTH_DB) {
    throw new Error("AUTH_DB binding missing");
  }

  if (!env.NOVIA_SETUP_SECRET) {
    throw new Error("NOVIA_SETUP_SECRET missing");
  }

  const body = await readJson(request);

  if (!body) {
    return errorResponse("Invalid JSON", 400, headers);
  }

  if (
    typeof body.setup_secret !== "string" ||
    !safeEqual(body.setup_secret, env.NOVIA_SETUP_SECRET)
  ) {
    return errorResponse("Invalid setup secret", 403, headers);
  }

  const username = typeof body.username === "string"
    ? body.username.trim()
    : "";

  const password = typeof body.password === "string"
    ? body.password
    : "";

  if (!/^[a-zA-Z0-9_.-]{3,32}$/.test(username)) {
    return errorResponse(
      "Username must be 3-32 characters and use letters, numbers, dot, underscore or hyphen",
      400,
      headers
    );
  }

  if (password.length < 8 || password.length > 128) {
    return errorResponse(
      "Password must be between 8 and 128 characters",
      400,
      headers
    );
  }

  const db = authDatabase(env);

  const salt = randomBytes(16);
  const passwordHash = await createPasswordHash(password, salt);

  const userId = crypto.randomUUID();

  const result = await db.prepare(`
    INSERT INTO users (
      id,
      username,
      password_hash,
      password_salt
    )
    SELECT ?, ?, ?, ?
    WHERE NOT EXISTS (
      SELECT 1 FROM users LIMIT 1
    )
  `).bind(
    userId,
    username,
    base64url(passwordHash),
    base64url(salt)
  ).run();

  if (!result.meta || result.meta.changes !== 1) {
    return errorResponse(
      "Initial account already exists. Please login.",
      409,
      headers
    );
  }

  const session = await createSession(env, userId);

  return json({
    success: true,
    message: "Account created successfully",
    token: session.token,
    expires_at: session.expires_at,
    user: {
      id: userId,
      username
    }
  }, 201, headers);
}


// ======================================
// AUTH: LOGIN
// ======================================

async function handleLogin(request, env, headers) {
  const body = await readJson(request);

  if (!body) {
    return errorResponse("Invalid JSON", 400, headers);
  }

  const username = typeof body.username === "string"
    ? body.username.trim()
    : "";

  const password = typeof body.password === "string"
    ? body.password
    : "";

  if (!username || !password) {
    return errorResponse(
      "Username and password are required",
      400,
      headers
    );
  }

  const db = authDatabase(env);

  const user = await db.prepare(`
    SELECT id, username, password_hash, password_salt
    FROM users
    WHERE username = ?
    LIMIT 1
  `).bind(username).first();

  if (!user) {
    return errorResponse("Invalid username or password", 401, headers);
  }

  let valid = false;

  try {
    valid = await verifyPassword(
      password,
      fromBase64url(user.password_salt),
      fromBase64url(user.password_hash)
    );
  } catch (error) {
    console.error("Password verification failed:", error);
    throw new Error("Password verification service failed");
  }

  if (!valid) {
    return errorResponse("Invalid username or password", 401, headers);
  }

  const session = await createSession(env, user.id);

  return json({
    success: true,
    message: "Login successful",
    token: session.token,
    expires_at: session.expires_at,
    user: {
      id: user.id,
      username: user.username
    }
  }, 200, headers);
}

// ======================================
// AUTH: CURRENT USER
// ======================================

async function handleMe(request, env, headers) {
  const auth = await requireAuth(request, env);

  if (!auth.ok) {
    return auth.response;
  }

  return json({
    success: true,
    user: {
      id: auth.user.id,
      username: auth.user.username
    }
  }, 200, headers);
}

// ======================================
// AUTH: LOGOUT
// ======================================

async function handleLogout(request, env, headers) {
  const token = bearerToken(request);

  if (!token) {
    return errorResponse("Unauthorized", 401, headers);
  }

  const db = authDatabase(env);
  const tokenHash = await sha256(token);

  await db.prepare(`
    UPDATE sessions
    SET revoked_at = CURRENT_TIMESTAMP
    WHERE token_hash = ?
      AND revoked_at IS NULL
  `).bind(tokenHash).run();

  return json({
    success: true,
    message: "Logged out successfully"
  }, 200, headers);
}

// ======================================
// BLYNK HTTP HELPER
// ======================================

function blynkUrl(env, endpoint) {
  if (!env.BLYNK_BASE_URL || !env.BLYNK_AUTH_TOKEN) {
    throw new Error("Blynk configuration missing");
  }

  let api;

  try {
    api = new URL(endpoint, env.BLYNK_BASE_URL);
  } catch {
    throw new Error("Invalid BLYNK_BASE_URL");
  }

  api.searchParams.set("token", env.BLYNK_AUTH_TOKEN);

  return api;
}

async function blynkFetch(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    signal: AbortSignal.timeout(BLYNK_TIMEOUT_MS)
  });

  if (!response.ok) {
    throw new Error(`Blynk HTTP error: ${response.status}`);
  }

  return response;
}

async function blynkWrite(env, channel, value) {
  if (
    !validChannel(channel) ||
    ![0, 1].includes(Number(value))
  ) {
    throw new Error("Invalid Blynk channel or value");
  }

  const api = blynkUrl(env, "/external/api/update");

  api.searchParams.set(PINS[channel], String(Number(value)));

  await blynkFetch(api, { method: "GET" });
}

async function blynkReadPin(env, pin) {
  const api = blynkUrl(env, "/external/api/get");

  api.searchParams.set(pin, "");

  const response = await blynkFetch(api, {
    method: "GET",
    headers: { Accept: "text/plain" }
  });

  const value = (await response.text()).trim();

  if (value !== "0" && value !== "1") {
    throw new Error(`Invalid Blynk value for ${pin}`);
  }

  return Number(value);
}

async function blynkRead(env) {
  const entries = await Promise.all(
    PINS.map(async pin => [
      pin,
      await blynkReadPin(env, pin)
    ])
  );

  return Object.fromEntries(entries);
}

async function blynkHardwareConnected(env) {
  const api = blynkUrl(
    env,
    "/external/api/isHardwareConnected"
  );

  const response = await blynkFetch(api, {
    method: "GET",
    headers: { Accept: "text/plain" }
  });

  const value = (await response.text()).trim().toLowerCase();

  if (value !== "true" && value !== "false") {
    throw new Error("Invalid Blynk hardware status response");
  }

  return value === "true";
}

// ======================================
// EXISTING DATABASE HELPER
// ======================================

function automationDatabase(env) {
  if (!env.DB) {
    throw new Error("DB binding missing");
  }

  return env.DB;
}

// ======================================
// MANUAL CONTROL
// ======================================

async function handleControl(request, env, headers) {
  const body = await readJson(request);

  if (!body) {
    return errorResponse("Invalid JSON", 400, headers);
  }

  const channel = Number(body.channel);
  const value = Number(body.value);

  if (
    !validChannel(channel) ||
    ![0, 1].includes(value)
  ) {
    return errorResponse("Invalid channel or value", 400, headers);
  }

  await blynkWrite(env, channel, value);

  if (value === 0) {
    await automationDatabase(env)
      .prepare("DELETE FROM timers WHERE channel = ?")
      .bind(channel)
      .run();
  }

  return json({
    success: true,
    channel,
    pin: PINS[channel],
    value
  }, 200, headers);
}

// ======================================
// TIMER CONTROL
// ======================================

async function handleTimer(request, env, headers) {
  const body = await readJson(request);

  if (!body) {
    return errorResponse("Invalid JSON", 400, headers);
  }

  const channel = Number(body.channel);
  const minutes = Number(body.minutes);

  if (
    !validChannel(channel) ||
    !Number.isInteger(minutes) ||
    minutes < 0 ||
    minutes > 10080
  ) {
    return errorResponse(
      "Invalid channel or minutes",
      400,
      headers
    );
  }

  const db = automationDatabase(env);

  if (minutes === 0) {
    await db.prepare(
      "DELETE FROM timers WHERE channel = ?"
    ).bind(channel).run();

    return json({
      success: true,
      message: "Timer cancelled",
      channel
    }, 200, headers);
  }

  const now = Math.floor(Date.now() / 1000);
  const deadline = now + minutes * 60;

  await db.prepare(`
    INSERT INTO timers (channel, deadline_at)
    VALUES (?, ?)
    ON CONFLICT(channel)
    DO UPDATE SET
      deadline_at = excluded.deadline_at,
      updated_at = CURRENT_TIMESTAMP
  `).bind(channel, deadline).run();

  return json({
    success: true,
    channel,
    minutes,
    deadline_at: deadline,
    server_now: now
  }, 200, headers);
}

async function handleTimerList(env, headers) {
  const result = await automationDatabase(env).prepare(`
    SELECT channel, deadline_at
    FROM timers
    ORDER BY channel
  `).all();

  return json({
    success: true,
    server_now: Math.floor(Date.now() / 1000),
    timers: result.results || []
  }, 200, headers);
}

// ======================================
// DAILY SCHEDULE
// ======================================

async function handleSchedule(request, env, headers) {
  const body = await readJson(request);

  if (!body) {
    return errorResponse("Invalid JSON", 400, headers);
  }

  const channel = Number(body.channel);
  const enabled = Number(body.enabled);
  const onTime = body.on_time;
  const offTime = body.off_time;
  const weekdayMask = Number(body.weekday_mask);

  if (
    !validChannel(channel) ||
    ![0, 1].includes(enabled) ||
    !validTime(onTime) ||
    !validTime(offTime) ||
    onTime === offTime ||
    !Number.isInteger(weekdayMask) ||
    weekdayMask < 1 ||
    weekdayMask > 127
  ) {
    return errorResponse(
      "Invalid schedule configuration",
      400,
      headers
    );
  }

  const name =
    typeof body.name === "string" &&
    body.name.trim().length > 0
      ? body.name.trim().slice(0, 60)
      : CHANNEL_NAMES[channel];

  await automationDatabase(env).prepare(`
    INSERT INTO schedules (
      name,
      channel,
      enabled,
      on_time,
      off_time,
      weekday_mask,
      updated_at
    )
    VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
    ON CONFLICT(channel)
    DO UPDATE SET
      name = excluded.name,
      enabled = excluded.enabled,
      on_time = excluded.on_time,
      off_time = excluded.off_time,
      weekday_mask = excluded.weekday_mask,
      updated_at = CURRENT_TIMESTAMP
  `).bind(
    name,
    channel,
    enabled,
    onTime,
    offTime,
    weekdayMask
  ).run();

  return json({
    success: true,
    message: "Schedule saved",
    channel,
    enabled,
    on_time: onTime,
    off_time: offTime,
    weekday_mask: weekdayMask
  }, 200, headers);
}

async function handleScheduleList(env, headers) {
  const result = await automationDatabase(env).prepare(`
    SELECT
      id,
      name,
      channel,
      enabled,
      on_time,
      off_time,
      weekday_mask
    FROM schedules
    ORDER BY channel
  `).all();

  return json({
    success: true,
    schedules: result.results || []
  }, 200, headers);
}



// ======================================
// TIMEZONE HELPERS
// ======================================

function localDateParts(date = new Date()) {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: TIMEZONE,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    weekday: "short",
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23"
  }).formatToParts(date);

  return Object.fromEntries(
    parts.map(part => [part.type, part.value])
  );
}

function dateString(parts) {
  return `${parts.year}-${parts.month}-${parts.day}`;
}

function weekdayBit(parts) {
  const days = [
    "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
  ];

  const index = days.indexOf(parts.weekday);

  return index < 0 ? 0 : (1 << index);
}

// ======================================
// CRON: DAILY SCHEDULE
// ======================================

async function runSchedules(env) {
  const now = localDateParts();
  const today = dateString(now);
  const currentTime = `${now.hour}:${now.minute}`;
  const bit = weekdayBit(now);

  if (!bit) {
    throw new Error("Unable to determine local weekday");
  }

  const db = automationDatabase(env);

  const result = await db.prepare(`
    SELECT * FROM schedules WHERE enabled = 1
  `).all();

  for (const schedule of (result.results || [])) {
    if (!(Number(schedule.weekday_mask) & bit)) {
      continue;
    }

    let action = null;
    let dateColumn = null;

    if (
      schedule.on_time === currentTime &&
      schedule.last_on_date !== today
    ) {
      action = 1;
      dateColumn = "last_on_date";
    } else if (
      schedule.off_time === currentTime &&
      schedule.last_off_date !== today
    ) {
      action = 0;
      dateColumn = "last_off_date";
    }

    if (action === null) {
      continue;
    }

    const previousDate = schedule[dateColumn];

    const claim = await db.prepare(`
      UPDATE schedules
      SET ${dateColumn} = ?
      WHERE id = ?
        AND (${dateColumn} IS NULL OR ${dateColumn} != ?)
    `).bind(today, schedule.id, today).run();

    if (!claim.meta || !claim.meta.changes) {
      continue;
    }

    try {
      await blynkWrite(
        env,
        Number(schedule.channel),
        action
      );
    } catch (error) {
      await db.prepare(`
        UPDATE schedules
        SET ${dateColumn} = ?
        WHERE id = ? AND ${dateColumn} = ?
      `).bind(
        previousDate ?? null,
        schedule.id,
        today
      ).run();

      throw error;
    }
  }
}

// ======================================
// CRON: TIMER AUTOMATION
// ======================================

async function runTimers(env) {
  const now = Math.floor(Date.now() / 1000);
  const db = automationDatabase(env);

  const result = await db.prepare(`
    SELECT channel, deadline_at
    FROM timers
    WHERE deadline_at <= ?
    ORDER BY deadline_at ASC
  `).bind(now).all();

  for (const timer of (result.results || [])) {
    await blynkWrite(
      env,
      Number(timer.channel),
      0
    );

    await db.prepare(`
      DELETE FROM timers
      WHERE channel = ? AND deadline_at = ?
    `).bind(
      timer.channel,
      timer.deadline_at
    ).run();
  }
}

// ======================================
// MAIN WORKER
// ======================================

export default {
  async fetch(request, env) {
    const origin = request.headers.get("Origin");
    const headers = corsHeaders(origin);
    const url = new URL(request.url);
    const path = url.pathname;

    if (origin && origin !== ALLOWED_ORIGIN) {
      return new Response("Origin not allowed", {
        status: 403
      });
    }

    if (request.method === "OPTIONS") {
      if (origin !== ALLOWED_ORIGIN) {
        return new Response("Origin not allowed", {
          status: 403
        });
      }

      return new Response(null, {
        status: 204,
        headers
      });
    }

    if (path === "/" && request.method === "GET") {
      return json({
        success: true,
        service: "NOVIA HOME API",
        version: "V5 Authentication Edition",
        endpoints: [
          "POST /api/auth/setup",
          "POST /api/auth/login",
          "GET /api/auth/me",
          "POST /api/auth/logout",
          "GET /api/status",
          "POST /api/control",
          "GET /api/timers",
          "POST /api/timer",
          "GET /api/schedules",
          "POST /api/schedule"
        ]
      }, 200, headers);
    }

    if (!path.startsWith("/api/")) {
      return errorResponse("Endpoint not found", 404, headers);
    }

    try {
        // ----------------------------------
      // PUBLIC AUTHENTICATION ENDPOINTS
      // ----------------------------------

      if (
        path === "/api/auth/setup" &&
        request.method === "POST"
      ) {
        return await handleSetup(request, env, headers);
      }

      if (
        path === "/api/auth/login" &&
        request.method === "POST"
      ) {
        return await handleLogin(request, env, headers);
      }

      if (
        path === "/api/auth/me" &&
        request.method === "GET"
      ) {
        return await handleMe(request, env, headers);
      }

      if (
        path === "/api/auth/logout" &&
        request.method === "POST"
      ) {
        return await handleLogout(request, env, headers);
      }

      // ----------------------------------
      // ALL REMAINING API ROUTES REQUIRE LOGIN
      // ----------------------------------

      const protectedRoutes = [
        "/api/status",
        "/api/control",
        "/api/timer",
        "/api/timers",
        "/api/schedule",
        "/api/schedules"
      ];

      if (!protectedRoutes.includes(path)) {
        return errorResponse("Endpoint not found", 404, headers);
      }

      const auth = await requireAuth(request, env);

      if (!auth.ok) {
        return auth.response;
      }

      // ----------------------------------
      // DEVICE STATUS
      // ----------------------------------

      if (
        path === "/api/status" &&
        request.method === "GET"
      ) {
        if (!env.BLYNK_AUTH_TOKEN || !env.BLYNK_BASE_URL) {
          throw new Error("Blynk configuration missing");
        }

        let deviceOnline = null;

        try {
          deviceOnline = await blynkHardwareConnected(env);
        } catch (error) {
          console.error("ESP32 status check failed:", error);
        }

        const emptyChannels = {
          V0: null,
          V1: null,
          V2: null,
          V3: null
        };

        let channels = emptyChannels;
        let channelsAvailable = false;
        let channelReadError = false;

        if (deviceOnline === true) {
          try {
            channels = await blynkRead(env);
            channelsAvailable = true;
          } catch (error) {
            channelReadError = true;
            console.error("Relay status read failed:", error);
          }
        }

        return json({
          success: true,
          device: "NOVIA HOME ESP32",
          deviceOnline,
          connectionStatus:
            deviceOnline === true ? "ONLINE" :
            deviceOnline === false ? "OFFLINE" :
            "UNKNOWN",
          channels,
          channelsAvailable,
          channelReadError,
          checkedAt: new Date().toISOString()
        }, 200, headers);
      }

      // ----------------------------------
      // AUTOMATION ENDPOINTS
      // ----------------------------------

      if (
        path === "/api/control" &&
        request.method === "POST"
      ) {
        if (!env.BLYNK_AUTH_TOKEN || !env.BLYNK_BASE_URL) {
          throw new Error("Blynk configuration missing");
        }

        return await handleControl(request, env, headers);
      }

      if (
        path === "/api/timer" &&
        request.method === "POST"
      ) {
        return await handleTimer(request, env, headers);
      }

      if (
        path === "/api/timers" &&
        request.method === "GET"
      ) {
        return await handleTimerList(env, headers);
      }

      if (
        path === "/api/schedule" &&
        request.method === "POST"
      ) {
        return await handleSchedule(request, env, headers);
      }

      if (
        path === "/api/schedules" &&
        request.method === "GET"
      ) {
        return await handleScheduleList(env, headers);
      }

      return errorResponse("Method not allowed", 405, headers);

    } catch (error) {
      console.error("NOVIA HOME API operation failed:", error);

      return errorResponse(
        "NOVIA HOME API operation failed",
        502,
        headers
      );
    }
  },

  // ====================================
  // CRON TRIGGER
  // ====================================

  async scheduled(controller, env, ctx) {
    if (
      !env.DB ||
      !env.BLYNK_AUTH_TOKEN ||
      !env.BLYNK_BASE_URL
    ) {
      console.error("Automation configuration missing");
      return;
    }

    try {
      await runSchedules(env);
    } catch (error) {
      console.error(
        "NOVIA schedule automation failed:",
        error
      );
    }

    try {
      await runTimers(env);
    } catch (error) {
      console.error(
        "NOVIA timer automation failed:",
        error
      );
    }

    console.log(
      "NOVIA HOME automation completed:",
      controller.cron
    );
  }
};
