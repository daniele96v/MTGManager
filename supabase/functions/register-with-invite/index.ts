// ============================================================================
// MTGManager — Supabase Edge Function: register-with-invite
// ============================================================================
// Permette la registrazione SOLO con un codice invito valido presente in
// `private.invite_codes`, mantenendo i signup pubblici DISATTIVATI su Supabase.
//
// Deploy:
//   supabase functions deploy register-with-invite --no-verify-jwt
//
// Variabili opzionali (Supabase Edge Function Secrets):
//   REQUIRE_EMAIL_CONFIRMATION=true   (consigliato se hai configurato Custom SMTP)
//                                     (default: false -> account subito attivo
//                                      poiche' l'utente e' gia' autorizzato dal codice invito)
// ============================================================================

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.4";

const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json; charset=utf-8",
};

const MIN_PASSWORD_LENGTH = 8;
const MAX_PASSWORD_LENGTH = 128;
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

// Simple in-memory per-isolate rate limiter (burst protection per IP)
const RATE_WINDOW_MS = 10 * 60 * 1000; // 10 minuti
const MAX_ATTEMPTS_PER_WINDOW = 10;
const attemptLog = new Map<string, number[]>();

function isRateLimited(ip: string): boolean {
  const now = Date.now();
  const recent = (attemptLog.get(ip) ?? []).filter((ts) => now - ts < RATE_WINDOW_MS);
  if (recent.length >= MAX_ATTEMPTS_PER_WINDOW) {
    attemptLog.set(ip, recent);
    return true;
  }
  recent.push(now);
  attemptLog.set(ip, recent);
  return false;
}

function jsonResponse(status: number, body: Record<string, unknown>): Response {
  return new Response(JSON.stringify(body), { status, headers: CORS_HEADERS });
}

Deno.serve(async (req: Request): Promise<Response> => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: CORS_HEADERS });
  }

  if (req.method !== "POST") {
    return jsonResponse(405, { error: "Metodo non consentito." });
  }

  const clientIp =
    req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ||
    req.headers.get("cf-connecting-ip")?.trim() ||
    "unknown";

  if (isRateLimited(clientIp)) {
    return jsonResponse(429, {
      error: "Troppi tentativi di registrazione. Riprova tra qualche minuto.",
    });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const requireEmailConfirmation =
    (Deno.env.get("REQUIRE_EMAIL_CONFIRMATION") ?? "false").toLowerCase() === "true";

  if (!supabaseUrl || !serviceRoleKey) {
    console.error("Missing SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY");
    return jsonResponse(500, { error: "Configurazione server incompleta." });
  }

  let payload: { email?: unknown; password?: unknown; inviteCode?: unknown };
  try {
    payload = await req.json();
  } catch {
    return jsonResponse(400, { error: "Richiesta JSON non valida." });
  }

  const email = typeof payload.email === "string" ? payload.email.trim().toLowerCase() : "";
  const password = typeof payload.password === "string" ? payload.password : "";
  const inviteCode =
    typeof payload.inviteCode === "string" ? payload.inviteCode.trim().toUpperCase() : "";

  if (!EMAIL_REGEX.test(email) || email.length > 254) {
    return jsonResponse(400, { error: "Inserisci un indirizzo email valido." });
  }

  if (password.length < MIN_PASSWORD_LENGTH || password.length > MAX_PASSWORD_LENGTH) {
    return jsonResponse(400, {
      error: `La password deve avere tra ${MIN_PASSWORD_LENGTH} e ${MAX_PASSWORD_LENGTH} caratteri.`,
    });
  }

  if (inviteCode.length < 4 || inviteCode.length > 64) {
    return jsonResponse(400, { error: "Inserisci un codice invito valido." });
  }

  const supabaseAdmin = createClient(supabaseUrl, serviceRoleKey, {
    auth: {
      autoRefreshToken: false,
      persistSession: false,
    },
  });

  // 1. Prenotazione atomica del codice invito in `private.invite_codes`
  const { data: reserved, error: reserveErr } = await supabaseAdmin.rpc(
    "mtg_reserve_invite_code",
    { p_code: inviteCode },
  );

  if (reserveErr) {
    console.error("mtg_reserve_invite_code error:", reserveErr.message);
    return jsonResponse(500, { error: "Errore nella verifica del codice invito." });
  }

  if (reserved !== true) {
    return jsonResponse(403, {
      error: "Codice invito non valido, scaduto o già esaurito.",
    });
  }

  // 2. Creazione utente tramite Admin API (funziona anche con signup pubblici OFF)
  const { data: created, error: createErr } = await supabaseAdmin.auth.admin.createUser({
    email,
    password,
    email_confirm: !requireEmailConfirmation,
    user_metadata: {
      invited_with_code: inviteCode,
    },
  });

  if (createErr || !created.user) {
    // Rollback dello slot prenotato
    await supabaseAdmin.rpc("mtg_release_invite_code", { p_code: inviteCode });

    const raw = createErr?.message ?? "";
    if (
      raw.toLowerCase().includes("already been registered") ||
      raw.toLowerCase().includes("already exists") ||
      raw.toLowerCase().includes("duplicate")
    ) {
      return jsonResponse(409, {
        error: "Esiste già un account con questa email: usa 'Accedi'.",
      });
    }

    console.error("admin.createUser error:", raw);
    return jsonResponse(400, {
      error: raw || "Impossibile creare l'account.",
    });
  }

  // 3. Audit log utilizzo codice invito
  const { error: auditErr } = await supabaseAdmin.rpc("mtg_record_invite_redemption", {
    p_code: inviteCode,
    p_user_id: created.user.id,
    p_email: email,
  });
  if (auditErr) {
    console.error("mtg_record_invite_redemption error:", auditErr.message);
  }

  // 4. Se richiesta conferma email via Custom SMTP, invia link di verifica
  if (requireEmailConfirmation) {
    await supabaseAdmin.auth.resend({ type: "signup", email });
  }

  return jsonResponse(201, {
    ok: true,
    userId: created.user.id,
    email: created.user.email ?? email,
    emailConfirmationRequired: requireEmailConfirmation,
    message: requireEmailConfirmation
      ? "Account creato! Controlla l'email per confermare l'indirizzo e poi accedi."
      : "Account creato con successo! Accesso in corso...",
  });
});
