# Privacy Policy

1. **Local-First Processing**: All incoming call screening evaluates strictly against your on-device Room SQLite database. Incoming call phone numbers are never transmitted off-device during call screening.
2. **No Call Recording or Hidden Telemetry**: SSCM never records call audio, never reads SMS, and contains zero third-party ad or analytics SDKs.
3. **No Contact or Call Log Uploads**: Contacts imported into your Whitelist stay locally in SQLite. SSCM does not request `READ_CALL_LOG`.
4. **Optional Features Require Explicit Action**:
   - Remote Reputation Lookup & Sync only operate if you explicitly toggle privacy consent and configure an HTTPS endpoint in Settings.
   - The AI Security Analyst only sends the text messages you explicitly submit to Gemini via Firebase AI Logic.
5. **User Control**: You can export your lists/rules as JSON or permanently erase all local data at any time from Settings.
