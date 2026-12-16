# Build numbering rule

Every build sent to a phone, and every published build, must carry a `versionCode`
**strictly greater than the last published one**. The published feed on GitHub
(`update.json`) is the floor.

Why: the update check compares integer `versionCode` (never the version string) and
offers an update only when the feed's code is greater than the installed code. A test
build numbered below the published code (for example 3, while the feed held 102) makes
the phone offer a *downgrade* to the older published APK.

Current floor: 102 (published 1.0.0).
- 1.0.2 test build: versionCode 3 - the bug that caused the 1.0.0 downgrade offer.
- 1.0.3: versionCode 103 - first build above the floor.

Before every build: read the live `update.json`, take its `versionCode`, add at least 1.
