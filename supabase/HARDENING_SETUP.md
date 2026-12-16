# Guida Hardening Community Ristrette (Supabase Free Tier — 0 €/mese)

Questa guida riepiloga i passaggi una-tantum su **Supabase** e **GitHub** per completare l'hardening già implementato nel codice.

---

## 1. Applicare la migrazione SQL `003_community_hardening.sql`

1. Apri il tuo progetto su [Supabase Dashboard](https://supabase.com/dashboard) → **SQL Editor → New query**.
2. Incolla ed esegui tutto il contenuto di `supabase/migrations/003_community_hardening.sql`.
3. Vai su **Reports → Security Advisor** e verifica che non ci siano errori né warning su RLS o `search_path`.
4. Vai su **Project Settings → API** e imposta **Max Rows = `1000`**.

---

## 2. Chiudere le registrazioni pubbliche + deploy Edge Function `register-with-invite`

1. Su Supabase Dashboard vai su **Authentication → Sign In / Providers** (o *Settings*) e imposta:
   - **Allow new users to sign up**: **OFF** (disattivato)
   - **Minimum password length**: **`8`** (o `10`)
2. Installa la CLI Supabase e fai il deploy della Edge Function di registrazione con codice invito:
   ```bash
   supabase login
   supabase link --project-ref <IL_TUO_PROJECT_REF>
   supabase functions deploy register-with-invite --no-verify-jwt
   ```
   *(Le variabili `SUPABASE_URL` e `SUPABASE_SERVICE_ROLE_KEY` sono già iniettate automaticamente da Supabase nell'ambiente della Edge Function.)*
3. Crea il tuo primo codice invito dallo **SQL Editor**:
   ```sql
   INSERT INTO private.invite_codes (code, label, max_uses, expires_at)
   VALUES ('POD-AMICI-2026', 'Gruppo Commander amici', 20, now() + interval '60 days');
   ```
   Per revocare un codice in qualsiasi momento:
   ```sql
   UPDATE private.invite_codes SET is_active = false WHERE code = 'POD-AMICI-2026';
   ```
   Per vedere chi ha usato un codice:
   ```sql
   SELECT * FROM private.invite_redemptions ORDER BY redeemed_at DESC;
   ```

---

## 3. Custom SMTP gratuito (consigliato per "Password dimenticata" e conferma email)

Lo SMTP integrato di Supabase ha un limite bassissimo (~2 email/ora).
1. Crea un account gratuito su **Resend** (3.000 email/mese) o **Brevo** (300 email/giorno).
2. Su Supabase Dashboard vai su **Authentication → SMTP Settings**, abilita **Enable Custom SMTP** e inserisci host, porta, username e API key del provider.
3. *(Opzionale)* Se vuoi richiedere anche la conferma email oltre al codice invito:
   ```bash
   supabase secrets set REQUIRE_EMAIL_CONFIRMATION=true
   ```

---

## 4. Firma Android Release privata (GitHub Secrets)

Prima di distribuire l'APK alla community, genera una keystore **privata** (da NON committare mai su Git):

```bash
keytool -genkeypair -v \
  -keystore mtgmanager-release.jks \
  -alias mtgmanager \
  -keyalg RSA -keysize 2048 -validity 10000
```

Codificala in Base64 (PowerShell):
```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("mtgmanager-release.jks")) | Set-Clipboard
```

Aggiungi questi 4 **Repository Secrets** su GitHub (*Settings → Secrets and variables → Actions*):
- `ANDROID_KEYSTORE_BASE64`: il contenuto Base64 della `.jks`
- `ANDROID_KEYSTORE_PASSWORD`: password dello store
- `ANDROID_KEY_ALIAS`: es. `mtgmanager`
- `ANDROID_KEY_PASSWORD`: password della chiave

Una volta configurati, il workflow `.github/workflows/build-android.yml` passerà automaticamente a compilare e pubblicare l'APK **Release firmato con R8 attivo** (`MTGManager-release.apk`).
*(Nota: chi aveva installato la vecchia build `debug` dovrà disinstallarla una sola volta prima di installare la nuova build `release`.)*

---

## 5. Backup cifrato, monitoraggio 500 MB e keep-alive gratis (GitHub Actions)

Il workflow `.github/workflows/supabase-maintenance.yml` esegue automaticamente:
- **Keep-alive ogni 4 giorni** (evita la pausa automatica dopo 7 giorni di inattività).
- **Backup settimanale cifrato (`pg_dump` + AES-256)** salvato come artifact nel repo privato (retention 30 giorni) + controllo spazio DB (fallisce e ti invia notifica email se superi **375 MB** / 75% dei 500 MB).

Configura questi **Repository Secrets** su GitHub:
- `SUPABASE_URL`: es. `https://<project-ref>.supabase.co`
- `SUPABASE_PUBLISHABLE_KEY`: la tua `sb_publishable_...`
- `SUPABASE_DB_URL`: connection string PostgreSQL da Supabase (*Connect → Direct o Session Pooler*, formato `postgresql://...`)
- `BACKUP_ENCRYPTION_PASSPHRASE`: passphrase robusta per cifrare i dump (`openssl enc -aes-256-cbc -pbkdf2`)

Per decifrare un backup in caso di ripristino:
```bash
openssl enc -d -aes-256-cbc -pbkdf2 -iter 200000 -in mtgmanager-backup.sql.gz.enc -out mtgmanager-backup.sql.gz
gunzip mtgmanager-backup.sql.gz
```
