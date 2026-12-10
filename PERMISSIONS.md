# Permissions Disclosure

SSCM requests only the minimum permissions necessary for call screening and user-triggered features:

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `BIND_CALL_SCREENING_SERVICE` | System Service Permission | Required by Android Telecom so `SscmCallScreeningService` can receive incoming call metadata before ringing when the user grants `RoleManager.ROLE_CALL_SCREENING`. |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Normal (Install-time) | Used only for user-initiated AI Security Analyst queries and optional user-consented remote reputation lookups/sync. |
| `RECEIVE_BOOT_COMPLETED` | Normal (Install-time) | Re-schedules WorkManager periodic expired-block cleanup after device reboot. |
| `POST_NOTIFICATIONS` | Runtime (Android 13+) | Displays notifications when a call is blocked or flagged as suspected spam. |
| `READ_CONTACTS` | Optional Runtime | Requested only if the user taps "Import Contact" in the Whitelist screen. Never uploaded. |

**Deliberately Omitted**: `READ_CALL_LOG`, `CALL_PHONE`, `RECORD_AUDIO`, `READ_EXTERNAL_STORAGE`, `SYSTEM_ALERT_WINDOW`.
