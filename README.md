# Samsung Smart Call Manager (SSCM)

Samsung Smart Call Manager (SSCM) is a privacy-first, local-first Android call screening, caller reputation lookup, and spam protection application designed with a Samsung One UI-inspired Jetpack Compose Material 3 interface.

## Key Capabilities
- **Official Android Call Screening (`CallScreeningService`)**: Screens incoming calls before ringing using `RoleManager.ROLE_CALL_SCREENING` against a local Room SQLite database within a strict 3.5-second internal timeout (fail-open safety).
- **Vietnamese & International E.164 Normalization**: Supports Vietnamese mobile (`03x`, `05x`, `07x`, `08x`, `09x`, `+84`, `84`), landlines (`02x`), `1800`/`1900` shortcodes, emergency bypass (`112`, `113`, `114`, `115`, `911`), and international E.164 numbers.
- **Modular Smart Spam Detection Engine**: Evaluates emergency bypass, whitelist priority, exact & prefix/temporary blocklists, custom prefix/range/repeated-caller/international/hidden rules, and local/community reputation scores.
- **Independent Blocklist & Whitelist**: Search, filter, bulk delete, contact picker import, and validated JSON backup/restore.
- **AI Call Security Analyst (Gemini via Firebase AI Logic)**: Multi-turn chat interface with toggleable High Thinking Mode (`ThinkingLevel.HIGH` on `gemini-4-hydrogen` with automatic `gemini-3.5-flash-lite` fallback) to analyze suspicious calls and scam scripts.
- **Bilingual Support**: Instant in-app switching between English and Vietnamese (`vi`).

## Disclaimer
SSCM uses only standard public Android APIs (`android.telecom.CallScreeningService`, `RoleManager`, `Room`, `WorkManager`). It does not claim official Samsung certification, modify system APKs, or use private Samsung APIs.
