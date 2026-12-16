-- ============================================================================
-- MTGManager — Migrazione 002: Collection Decks (deck_binder), source_binder_id e Proxy
-- ============================================================================
-- Eseguire nello SQL Editor di Supabase dopo 001_initial_schema_rls.sql
-- ============================================================================

-- 1. binders: collegamento 1-a-1 opzionale con decks per tipo 'deck_binder'
ALTER TABLE public.binders
    ADD COLUMN IF NOT EXISTS linked_deck_id text;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_binders_linked_deck'
    ) THEN
        ALTER TABLE public.binders
            ADD CONSTRAINT fk_binders_linked_deck
            FOREIGN KEY (user_id, linked_deck_id)
            REFERENCES public.decks(user_id, id)
            ON DELETE SET NULL
            DEFERRABLE INITIALLY DEFERRED;
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_binders_linked_deck_type'
    ) THEN
        ALTER TABLE public.binders
            ADD CONSTRAINT chk_binders_linked_deck_type
            CHECK (
                (type = 'deck_binder' AND linked_deck_id IS NOT NULL)
                OR (type <> 'deck_binder' AND linked_deck_id IS NULL)
            );
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS idx_binders_linked_deck_active
    ON public.binders (user_id, linked_deck_id)
    WHERE linked_deck_id IS NOT NULL AND deleted_at IS NULL;

-- 2. collection_entries: flag proxy (valore economico = 0) + source_binder_id per smontaggio 1-tap
ALTER TABLE public.collection_entries
    ADD COLUMN IF NOT EXISTS is_proxy boolean NOT NULL DEFAULT false;

ALTER TABLE public.collection_entries
    ADD COLUMN IF NOT EXISTS source_binder_id text;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_collection_source_binder'
    ) THEN
        ALTER TABLE public.collection_entries
            ADD CONSTRAINT fk_collection_source_binder
            FOREIGN KEY (user_id, source_binder_id)
            REFERENCES public.binders(user_id, id)
            ON DELETE SET NULL
            DEFERRABLE INITIALLY DEFERRED;
    END IF;
END $$;

-- 3. deck_cards: conteggio proxy separato da quantity
ALTER TABLE public.deck_cards
    ADD COLUMN IF NOT EXISTS proxy_quantity integer NOT NULL DEFAULT 0;

UPDATE public.deck_cards
SET proxy_quantity = quantity
WHERE is_proxy = true AND proxy_quantity = 0;
