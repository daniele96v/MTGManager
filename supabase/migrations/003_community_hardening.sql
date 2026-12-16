-- ============================================================================
-- MTGManager — Migrazione 003: Hardening Community Ristrette (Supabase Free)
-- ============================================================================
-- Eseguire nello SQL Editor di Supabase dopo 001 e 002.
-- Cosa applica:
-- 1. Fix search_path su mtg_touch_server_updated_at() (zero warning Security Advisor)
-- 2. Chiusura esplicita privilegi al ruolo anon/public + policy RLS TO authenticated
--    ottimizzate con (select auth.uid())
-- 3. Vincoli CHECK anti-abuso su lunghezze testo e range numerici
-- 4. Trigger di quota per utente a protezione dei 500 MB del piano Free
-- 5. Schema privato per codici invito (private.invite_codes + invite_redemptions)
--    e funzioni atomiche riservate esclusivamente a service_role (Edge Function)
-- 6. RPC self-service public.mtg_delete_my_account() per eliminazione account
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. Hardening funzione trigger (search_path immutabile)
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.mtg_touch_server_updated_at()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    NEW.server_updated_at := pg_catalog.now();
    RETURN NEW;
END;
$$;

REVOKE ALL ON FUNCTION public.mtg_touch_server_updated_at() FROM PUBLIC, anon;

-- ----------------------------------------------------------------------------
-- 2. Revoca esplicita privilegi ad anon/public + RLS TO authenticated ottimizzata
-- ----------------------------------------------------------------------------
REVOKE ALL ON TABLE
    public.user_settings,
    public.binders,
    public.collection_entries,
    public.decks,
    public.deck_cards,
    public.valuation_snapshots
FROM anon, PUBLIC;

GRANT USAGE ON SCHEMA public TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE
    public.user_settings,
    public.binders,
    public.collection_entries,
    public.decks,
    public.deck_cards,
    public.valuation_snapshots
TO authenticated;

ALTER TABLE public.user_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.binders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.collection_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.decks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.deck_cards ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.valuation_snapshots ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "user_settings_owner_all" ON public.user_settings;
CREATE POLICY "user_settings_owner_all"
    ON public.user_settings FOR ALL
    TO authenticated
    USING ((SELECT auth.uid()) = user_id)
    WITH CHECK ((SELECT auth.uid()) = user_id);

DROP POLICY IF EXISTS "binders_owner_all" ON public.binders;
CREATE POLICY "binders_owner_all"
    ON public.binders FOR ALL
    TO authenticated
    USING ((SELECT auth.uid()) = user_id)
    WITH CHECK ((SELECT auth.uid()) = user_id);

DROP POLICY IF EXISTS "collection_entries_owner_all" ON public.collection_entries;
CREATE POLICY "collection_entries_owner_all"
    ON public.collection_entries FOR ALL
    TO authenticated
    USING ((SELECT auth.uid()) = user_id)
    WITH CHECK ((SELECT auth.uid()) = user_id);

DROP POLICY IF EXISTS "decks_owner_all" ON public.decks;
CREATE POLICY "decks_owner_all"
    ON public.decks FOR ALL
    TO authenticated
    USING ((SELECT auth.uid()) = user_id)
    WITH CHECK ((SELECT auth.uid()) = user_id);

DROP POLICY IF EXISTS "deck_cards_owner_all" ON public.deck_cards;
CREATE POLICY "deck_cards_owner_all"
    ON public.deck_cards FOR ALL
    TO authenticated
    USING ((SELECT auth.uid()) = user_id)
    WITH CHECK ((SELECT auth.uid()) = user_id);

DROP POLICY IF EXISTS "valuation_snapshots_owner_all" ON public.valuation_snapshots;
CREATE POLICY "valuation_snapshots_owner_all"
    ON public.valuation_snapshots FOR ALL
    TO authenticated
    USING ((SELECT auth.uid()) = user_id)
    WITH CHECK ((SELECT auth.uid()) = user_id);

-- ----------------------------------------------------------------------------
-- 3. Vincoli CHECK su lunghezze testo e valori numerici (anti Storage DoS)
-- ----------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_user_settings_bounds') THEN
        ALTER TABLE public.user_settings
            ADD CONSTRAINT chk_user_settings_bounds CHECK (
                char_length(price_provider) <= 32
                AND char_length(price_metric) <= 32
                AND char_length(display_currency) <= 8
                AND char_length(theme_mode) <= 32
                AND char_length(preferred_language) <= 16
                AND char_length(updated_by_device) <= 128
            );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_binders_bounds') THEN
        ALTER TABLE public.binders
            ADD CONSTRAINT chk_binders_bounds CHECK (
                char_length(id) BETWEEN 1 AND 128
                AND char_length(name) BETWEEN 1 AND 160
                AND char_length(type) BETWEEN 1 AND 32
                AND (description IS NULL OR char_length(description) <= 2000)
                AND (color_hex IS NULL OR char_length(color_hex) <= 16)
                AND (icon_name IS NULL OR char_length(icon_name) <= 64)
                AND (linked_deck_id IS NULL OR char_length(linked_deck_id) <= 128)
                AND char_length(updated_by_device) <= 128
            );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_collection_entries_bounds') THEN
        ALTER TABLE public.collection_entries
            ADD CONSTRAINT chk_collection_entries_bounds CHECK (
                char_length(id) BETWEEN 1 AND 128
                AND char_length(binder_id) BETWEEN 1 AND 128
                AND char_length(scryfall_id) BETWEEN 1 AND 64
                AND char_length(oracle_id) BETWEEN 1 AND 64
                AND quantity BETWEEN 0 AND 10000
                AND char_length(finish) <= 32
                AND char_length(condition) <= 16
                AND char_length(language) <= 16
                AND (source_binder_id IS NULL OR char_length(source_binder_id) <= 128)
                AND (purchase_currency IS NULL OR char_length(purchase_currency) <= 8)
                AND (purchase_price IS NULL OR (purchase_price >= 0 AND purchase_price <= 10000000))
                AND (notes IS NULL OR char_length(notes) <= 4000)
                AND char_length(updated_by_device) <= 128
            );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_decks_bounds') THEN
        ALTER TABLE public.decks
            ADD CONSTRAINT chk_decks_bounds CHECK (
                char_length(id) BETWEEN 1 AND 128
                AND char_length(name) BETWEEN 1 AND 160
                AND char_length(format) BETWEEN 1 AND 48
                AND (description IS NULL OR char_length(description) <= 4000)
                AND (cover_scryfall_id IS NULL OR char_length(cover_scryfall_id) <= 64)
                AND char_length(updated_by_device) <= 128
            );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_deck_cards_bounds') THEN
        ALTER TABLE public.deck_cards
            ADD CONSTRAINT chk_deck_cards_bounds CHECK (
                char_length(id) BETWEEN 1 AND 128
                AND char_length(deck_id) BETWEEN 1 AND 128
                AND char_length(scryfall_id) BETWEEN 1 AND 64
                AND char_length(oracle_id) BETWEEN 1 AND 64
                AND char_length(board) BETWEEN 1 AND 32
                AND quantity BETWEEN 0 AND 10000
                AND proxy_quantity BETWEEN 0 AND 10000
                AND char_length(finish) <= 32
                AND (category_tag IS NULL OR char_length(category_tag) <= 64)
                AND char_length(updated_by_device) <= 128
            );
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_valuation_snapshots_bounds') THEN
        ALTER TABLE public.valuation_snapshots
            ADD CONSTRAINT chk_valuation_snapshots_bounds CHECK (
                char_length(id) BETWEEN 1 AND 128
                AND char_length(scope_type) BETWEEN 1 AND 32
                AND char_length(scope_id) <= 128
                AND char_length(snapshot_date) BETWEEN 1 AND 32
                AND char_length(provider) BETWEEN 1 AND 32
                AND char_length(currency) BETWEEN 1 AND 8
                AND card_count BETWEEN 0 AND 1000000
                AND priced_card_count BETWEEN 0 AND 1000000
                AND char_length(updated_by_device) <= 128
            );
    END IF;
END $$;

-- ----------------------------------------------------------------------------
-- 4. Quote per utente (protezione dei 500 MB del piano Free)
--    Gli UPSERT su righe gia esistenti (user_id, id) non vengono mai bloccati.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.mtg_enforce_user_quota()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = ''
AS $$
DECLARE
    v_existing boolean := false;
    v_count bigint := 0;
    v_limit bigint := 0;
BEGIN
    CASE TG_TABLE_NAME
        WHEN 'binders' THEN
            v_limit := 100;
            SELECT EXISTS(
                SELECT 1 FROM public.binders WHERE user_id = NEW.user_id AND id = NEW.id
            ) INTO v_existing;
            IF v_existing THEN RETURN NEW; END IF;
            SELECT count(*) INTO v_count FROM public.binders WHERE user_id = NEW.user_id;

        WHEN 'decks' THEN
            v_limit := 200;
            SELECT EXISTS(
                SELECT 1 FROM public.decks WHERE user_id = NEW.user_id AND id = NEW.id
            ) INTO v_existing;
            IF v_existing THEN RETURN NEW; END IF;
            SELECT count(*) INTO v_count FROM public.decks WHERE user_id = NEW.user_id;

        WHEN 'collection_entries' THEN
            v_limit := 30000;
            SELECT EXISTS(
                SELECT 1 FROM public.collection_entries WHERE user_id = NEW.user_id AND id = NEW.id
            ) INTO v_existing;
            IF v_existing THEN RETURN NEW; END IF;
            SELECT count(*) INTO v_count FROM public.collection_entries WHERE user_id = NEW.user_id;

        WHEN 'deck_cards' THEN
            v_limit := 25000;
            SELECT EXISTS(
                SELECT 1 FROM public.deck_cards WHERE user_id = NEW.user_id AND id = NEW.id
            ) INTO v_existing;
            IF v_existing THEN RETURN NEW; END IF;
            SELECT count(*) INTO v_count FROM public.deck_cards WHERE user_id = NEW.user_id;

        WHEN 'valuation_snapshots' THEN
            v_limit := 2500;
            SELECT EXISTS(
                SELECT 1 FROM public.valuation_snapshots WHERE user_id = NEW.user_id AND id = NEW.id
            ) INTO v_existing;
            IF v_existing THEN RETURN NEW; END IF;
            SELECT count(*) INTO v_count FROM public.valuation_snapshots WHERE user_id = NEW.user_id;

        ELSE
            RETURN NEW;
    END CASE;

    IF v_count >= v_limit THEN
        RAISE EXCEPTION 'Quota massima raggiunta per % (limite: % elementi per account).',
            TG_TABLE_NAME, v_limit
            USING ERRCODE = 'check_violation';
    END IF;

    RETURN NEW;
END;
$$;

REVOKE ALL ON FUNCTION public.mtg_enforce_user_quota() FROM PUBLIC, anon;

DROP TRIGGER IF EXISTS trg_binders_quota ON public.binders;
CREATE TRIGGER trg_binders_quota
    BEFORE INSERT ON public.binders
    FOR EACH ROW EXECUTE FUNCTION public.mtg_enforce_user_quota();

DROP TRIGGER IF EXISTS trg_decks_quota ON public.decks;
CREATE TRIGGER trg_decks_quota
    BEFORE INSERT ON public.decks
    FOR EACH ROW EXECUTE FUNCTION public.mtg_enforce_user_quota();

DROP TRIGGER IF EXISTS trg_collection_entries_quota ON public.collection_entries;
CREATE TRIGGER trg_collection_entries_quota
    BEFORE INSERT ON public.collection_entries
    FOR EACH ROW EXECUTE FUNCTION public.mtg_enforce_user_quota();

DROP TRIGGER IF EXISTS trg_deck_cards_quota ON public.deck_cards;
CREATE TRIGGER trg_deck_cards_quota
    BEFORE INSERT ON public.deck_cards
    FOR EACH ROW EXECUTE FUNCTION public.mtg_enforce_user_quota();

DROP TRIGGER IF EXISTS trg_valuation_snapshots_quota ON public.valuation_snapshots;
CREATE TRIGGER trg_valuation_snapshots_quota
    BEFORE INSERT ON public.valuation_snapshots
    FOR EACH ROW EXECUTE FUNCTION public.mtg_enforce_user_quota();

-- ----------------------------------------------------------------------------
-- 5. Schema privato per Codici Invito (non esposto su PostgREST)
--    Usato esclusivamente dalla Edge Function `register-with-invite` (service_role)
-- ----------------------------------------------------------------------------
CREATE SCHEMA IF NOT EXISTS private;
REVOKE ALL ON SCHEMA private FROM PUBLIC, anon, authenticated;

CREATE TABLE IF NOT EXISTS private.invite_codes (
    code        text PRIMARY KEY CHECK (code = upper(btrim(code)) AND char_length(code) BETWEEN 4 AND 64),
    label       text,
    max_uses    integer NOT NULL DEFAULT 1 CHECK (max_uses > 0),
    used_count  integer NOT NULL DEFAULT 0 CHECK (used_count >= 0 AND used_count <= max_uses),
    expires_at  timestamptz,
    is_active   boolean NOT NULL DEFAULT true,
    created_at  timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS private.invite_redemptions (
    id          bigserial PRIMARY KEY,
    code        text NOT NULL REFERENCES private.invite_codes(code) ON DELETE RESTRICT,
    user_id     uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    email       text NOT NULL,
    redeemed_at timestamptz NOT NULL DEFAULT now()
);

REVOKE ALL ON TABLE private.invite_codes, private.invite_redemptions FROM PUBLIC, anon, authenticated;

-- Prenota atomicamente 1 utilizzo di un codice invito (solo service_role)
CREATE OR REPLACE FUNCTION public.mtg_reserve_invite_code(p_code text)
RETURNS boolean
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_norm text := upper(btrim(coalesce(p_code, '')));
    v_updated integer := 0;
BEGIN
    IF char_length(v_norm) < 4 THEN
        RETURN false;
    END IF;

    UPDATE private.invite_codes
    SET used_count = used_count + 1
    WHERE code = v_norm
      AND is_active = true
      AND used_count < max_uses
      AND (expires_at IS NULL OR expires_at > pg_catalog.now());

    GET DIAGNOSTICS v_updated = ROW_COUNT;
    RETURN v_updated = 1;
END;
$$;

-- Rilascia lo slot se la creazione utente fallisce (solo service_role)
CREATE OR REPLACE FUNCTION public.mtg_release_invite_code(p_code text)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_norm text := upper(btrim(coalesce(p_code, '')));
BEGIN
    UPDATE private.invite_codes
    SET used_count = GREATEST(used_count - 1, 0)
    WHERE code = v_norm;
END;
$$;

-- Registra l'audit dell'invito utilizzato (solo service_role)
CREATE OR REPLACE FUNCTION public.mtg_record_invite_redemption(
    p_code text,
    p_user_id uuid,
    p_email text
)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_norm text := upper(btrim(coalesce(p_code, '')));
BEGIN
    INSERT INTO private.invite_redemptions (code, user_id, email)
    VALUES (v_norm, p_user_id, lower(btrim(p_email)));
END;
$$;

REVOKE ALL ON FUNCTION public.mtg_reserve_invite_code(text) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.mtg_release_invite_code(text) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.mtg_record_invite_redemption(text, uuid, text) FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.mtg_reserve_invite_code(text) TO service_role;
GRANT EXECUTE ON FUNCTION public.mtg_release_invite_code(text) TO service_role;
GRANT EXECUTE ON FUNCTION public.mtg_record_invite_redemption(text, uuid, text) TO service_role;

-- ----------------------------------------------------------------------------
-- 6. RPC self-service: eliminazione definitiva del proprio account (GDPR)
--    Le FK ON DELETE CASCADE puliscono automaticamente tutte le 6 tabelle.
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.mtg_delete_my_account()
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_uid uuid := auth.uid();
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Autenticazione richiesta.' USING ERRCODE = '42501';
    END IF;

    DELETE FROM auth.users WHERE id = v_uid;
END;
$$;

REVOKE ALL ON FUNCTION public.mtg_delete_my_account() FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.mtg_delete_my_account() TO authenticated;

-- ============================================================================
-- ESEMPIO CREAZIONE CODICE INVITO (da eseguire manualmente in SQL Editor):
--   INSERT INTO private.invite_codes (code, label, max_uses, expires_at)
--   VALUES ('POD-COMMANDER-2026', 'Gruppo Commander amici', 15, now() + interval '30 days');
-- ============================================================================
