# API Specification

SSCM operates fully offline by default. Optional remote reputation, identity, reporting, and delta-sync integrations are abstracted behind four interfaces in `com.example.core.network`:

- `SpamReputationProvider`: `GET v1/reputation/lookup?number=<E164>`
- `CallerIdentityProvider`: `GET v1/identity/resolve?number=<E164>`
- `CommunityReportProvider`: `POST v1/community/reports`
- `SpamDatabaseSyncProvider`: `GET v1/sync/delta?since=<epochMs>`

## Reliability & Security Controls
- **Consent Gate**: Remote calls only run when `privacyConsentGiven == true`, `onlineLookupEnabled == true` (or `autoSyncEnabled == true`), and a valid `https://` base URL is configured by the user.
- **TLS Enforcement**: `res/xml/network_security_config.xml` sets `cleartextTrafficPermitted="false"`; OkHttp enforces `ConnectionSpec.MODERN_TLS`.
- **Timeouts & Retries**: 6s connect / 8s read & write timeouts; up to 3 attempts with exponential backoff (`400ms`, `800ms`) on transient HTTP 429/502/503/504 or `IOException`.
- **Rate Limiting**: `ApiRateLimiter` enforces minimum 800ms spacing between requests.
- **No Screening Blocking**: `SscmCallScreeningService` never invokes any network provider inside `onScreenCall`.
