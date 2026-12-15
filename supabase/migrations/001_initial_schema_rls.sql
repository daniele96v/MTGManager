-- ============================================================================
-- MTGManager — Fase 6: Schema PostgreSQL Supabase + Row Level Security (RLS)
-- ============================================================================
-- Come usarlo:
-- 1. Apri il tuo progetto su https://supabase.com
-- 2. Vai su "SQL Editor" -> "New query"
-- 3. Incolla TUTTO questo file e clicca "Run"
-- ============================================================================

-- Trigger condiviso: aggiorna automaticamente server_updated_at ad ogni INSERT/UPDATE
CREATE OR REPLACE FUNCTION public.mtg_touch_server_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.server_updated_at := now();
    RETURN NEW;
END;
$$;

-- ----------------------------------------------------------------------------
-- 1. user_settings (1 riga per utente)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.user_settings (
    user_id                 uuid PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    price_provider          text NOT NULL DEFAULT 'cardmarket',
    price_metric            text NOT NULL DEFAULT 'trend',
    display_currency        text NOT NULL DEFAULT 'EUR',
    theme_mode              text NOT NULL DEFAULT 'dark',
    preferred_language      text NOT NULL DEFAULT 'en',
    auto_update_wifi_only   boolean NOT NULL DEFAULT true,
    legality_alerts_enabled boolean NOT NULL DEFAULT true,
    updated_at              bigint NOT NULL,
    updated_by_device       text NOT NULL,
    server_updated_at       timestamptz NOT NULL DEFAULT now()
);

DROP TRIGGER IF EXISTS trg_user_settings_touch ON public.user_settings;
CREATE TRIGGER trg_user_settings_touch
    BEFORE INSERT OR UPDATE ON public.user_settings
    FOR EACH ROW EXECUTE FUNCTION public.mtg_touch_server_updated_at();

-- ----------------------------------------------------------------------------
-- 2. binders (raccoglitori)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.binders (
    user_id                 uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    id                      text NOT NULL,
    name                    text NOT NULL,
    type                    text NOT NULL,
    description             text,
    color_hex               text,
    icon_name               text,
    sort_order              integer NOT NULL DEFAULT 0,
    include_in_total_value  boolean NOT NULL DEFAULT true,
    created_at              bigint NOT NULL,
    updated_at              bigint NOT NULL,
    deleted_at              bigint,
    updated_by_device       text NOT NULL,
    server_updated_at       timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, id)
);

CREATE INDEX IF NOT EXISTS idx_binders_user_sync
    ON public.binders (user_id, server_updated_at);

DROP TRIGGER IF EXISTS trg_binders_touch ON public.binders;
CREATE TRIGGER trg_binders_touch
    BEFORE INSERT OR UPDATE ON public.binders
    FOR EACH ROW EXECUTE FUNCTION public.mtg_touch_server_updated_at();

-- ----------------------------------------------------------------------------
-- 3. collection_entries (carte nei raccoglitori)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.collection_entries (
    user_id             uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    id                  text NOT NULL,
    binder_id           text NOT NULL,
    scryfall_id         text NOT NULL,
    oracle_id           text NOT NULL,
    quantity            integer NOT NULL DEFAULT 1,
    finish              text NOT NULL DEFAULT 'nonfoil',
    condition           text NOT NULL DEFAULT 'NM',
    language            text NOT NULL DEFAULT 'en',
    is_altered          boolean NOT NULL DEFAULT false,
    is_signed           boolean NOT NULL DEFAULT false,
    is_misprint         boolean NOT NULL DEFAULT false,
    purchase_price      double precision,
    purchase_currency   text,
    purchased_at        bigint,
    notes               text,
    created_at          bigint NOT NULL,
    updated_at          bigint NOT NULL,
    deleted_at          bigint,
    updated_by_device   text NOT NULL,
    server_updated_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, id),
    CONSTRAINT fk_collection_binder
        FOREIGN KEY (user_id, binder_id) REFERENCES public.binders(user_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_collection_entries_user_sync
    ON public.collection_entries (user_id, server_updated_at);

DROP TRIGGER IF EXISTS trg_collection_entries_touch ON public.collection_entries;
CREATE TRIGGER trg_collection_entries_touch
    BEFORE INSERT OR UPDATE ON public.collection_entries
    FOR EACH ROW EXECUTE FUNCTION public.mtg_touch_server_updated_at();

-- ----------------------------------------------------------------------------
-- 4. decks (mazzi)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.decks (
    user_id             uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    id                  text NOT NULL,
    name                text NOT NULL,
    format              text NOT NULL,
    description         text,
    cover_scryfall_id   text,
    color_identity_mask integer NOT NULL DEFAULT 0,
    created_at          bigint NOT NULL,
    updated_at          bigint NOT NULL,
    deleted_at          bigint,
    updated_by_device   text NOT NULL,
    server_updated_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, id)
);

CREATE INDEX IF NOT EXISTS idx_decks_user_sync
    ON public.decks (user_id, server_updated_at);

DROP TRIGGER IF EXISTS trg_decks_touch ON public.decks;
CREATE TRIGGER trg_decks_touch
    BEFORE INSERT OR UPDATE ON public.decks
    FOR EACH ROW EXECUTE FUNCTION public.mtg_touch_server_updated_at();

-- ----------------------------------------------------------------------------
-- 5. deck_cards (carte nei mazzi)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.deck_cards (
    user_id             uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    id                  text NOT NULL,
    deck_id             text NOT NULL,
    scryfall_id         text NOT NULL,
    oracle_id           text NOT NULL,
    board               text NOT NULL DEFAULT 'main',
    quantity            integer NOT NULL DEFAULT 1,
    finish              text NOT NULL DEFAULT 'nonfoil',
    category_tag        text,
    is_proxy            boolean NOT NULL DEFAULT false,
    created_at          bigint NOT NULL,
    updated_at          bigint NOT NULL,
    deleted_at          bigint,
    updated_by_device   text NOT NULL,
    server_updated_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, id),
    CONSTRAINT fk_deck_cards_deck
        FOREIGN KEY (user_id, deck_id) REFERENCES public.decks(user_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_deck_cards_user_sync
    ON public.deck_cards (user_id, server_updated_at);

DROP TRIGGER IF EXISTS trg_deck_cards_touch ON public.deck_cards;
CREATE TRIGGER trg_deck_cards_touch
    BEFORE INSERT OR UPDATE ON public.deck_cards
    FOR EACH ROW EXECUTE FUNCTION public.mtg_touch_server_updated_at();

-- ----------------------------------------------------------------------------
-- 6. valuation_snapshots (storico valore collezione/binder)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.valuation_snapshots (
    user_id             uuid NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    id                  text NOT NULL,
    scope_type          text NOT NULL,
    scope_id            text NOT NULL DEFAULT '',
    snapshot_date       text NOT NULL,
    provider            text NOT NULL,
    currency            text NOT NULL,
    total_value         double precision NOT NULL,
    card_count          integer NOT NULL,
    priced_card_count   integer NOT NULL,
    created_at          bigint NOT NULL,
    updated_at          bigint NOT NULL,
    deleted_at          bigint,
    updated_by_device   text NOT NULL,
    server_updated_at   timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, id),
    UNIQUE (user_id, scope_type, scope_id, snapshot_date, provider)
);

CREATE INDEX IF NOT EXISTS idx_valuation_snapshots_user_sync
    ON public.valuation_snapshots (user_id, server_updated_at);

DROP TRIGGER IF EXISTS trg_valuation_snapshots_touch ON public.valuation_snapshots;
CREATE TRIGGER trg_valuation_snapshots_touch
    BEFORE INSERT OR UPDATE ON public.valuation_snapshots
    FOR EACH ROW EXECUTE FUNCTION public.mtg_touch_server_updated_at();

-- ============================================================================
-- Row Level Security (RLS): ogni utente accede SOLO ai propri dati
-- ============================================================================
ALTER TABLE public.user_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.binders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.collection_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.decks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.deck_cards ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.valuation_snapshots ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "user_settings_owner_all" ON public.user_settings;
CREATE POLICY "user_settings_owner_all"
    ON public.user_settings FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "binders_owner_all" ON public.binders;
CREATE POLICY "binders_owner_all"
    ON public.binders FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "collection_entries_owner_all" ON public.collection_entries;
CREATE POLICY "collection_entries_owner_all"
    ON public.collection_entries FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "decks_owner_all" ON public.decks;
CREATE POLICY "decks_owner_all"
    ON public.decks FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "deck_cards_owner_all" ON public.deck_cards;
CREATE POLICY "deck_cards_owner_all"
    ON public.deck_cards FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "valuation_snapshots_owner_all" ON public.valuation_snapshots;
CREATE POLICY "valuation_snapshots_owner_all"
    ON public.valuation_snapshots FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

-- ============================================================================
-- Table privileges for authenticated role (required alongside RLS on Supabase)
-- ============================================================================
GRANT USAGE ON SCHEMA public TO authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE
    public.user_settings,
    public.binders,
    public.collection_entries,
    public.decks,
    public.deck_cards,
    public.valuation_snapshots
TO authenticated;
