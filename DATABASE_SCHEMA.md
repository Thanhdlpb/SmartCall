# Database Schema (`SscmDatabase`, Version 1)

Engine: Room + SQLite (`sscm_call_manager.db`), `exportSchema = true`.

## Entities (11 Tables)
1. `phone_numbers` (`PhoneNumberEntity`): Normalized E.164 PK (`normalizedNumber`), display number, country code, region label, carrier hint, number type, timestamps.
2. `spam_reports` (`SpamReportEntity`): Local & false-positive reports indexed by `normalizedNumber` and `createdAt`.
3. `number_reputations` (`NumberReputationEntity`): Aggregated category, confidence score, report counts, `identityType` (`VERIFIED`, `COMMUNITY_REPORTED`, `ALGORITHMIC_SUSPECTED`, `UNKNOWN`), caller label.
4. `blocklist` (`BlocklistEntity`): Unique index on `normalizedNumberOrPrefix`, supports `isPrefix`, `groupName`, optional `expiresAt` for temporary blocks.
5. `whitelist` (`WhitelistEntity`): Unique index on `normalizedNumber`, `trustType` (`TRUSTED_CONTACT`, `FAVORITE`, `EMERGENCY`, `CUSTOM`), `priorityOverride`.
6. `call_screening_events` (`CallScreeningEventEntity`): App-owned log of screened calls, actions, categories, confidence, reason codes, and `isFalsePositiveReported`.
7. `user_rules` (`UserRuleEntity`): Custom rules (`PREFIX`, `RANGE`, `INTERNATIONAL`, `HIDDEN`, `REPEATED_CALLER`) with priority and enable toggle.
8. `categories` (`CategoryEntity`): Localized English/Vietnamese category metadata and default blocking risk weight.
9. `community_reports` (`CommunityReportEntity`): Deduplicated community submissions with anonymized `clientHash` and moderation status.
10. `database_sync` (`DatabaseSyncEntity`): Sync status, timestamp, record count, and error tracking per provider.
11. `app_settings` (`AppSettingsEntity`): Singleton settings row (`id = 1`) storing protection state, mode, sensitivity, category toggles, consent, theme, and language.
