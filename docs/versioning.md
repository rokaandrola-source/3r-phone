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

## The unified build (1.1.0, versionCode 112)

Builds that reached a phone over Dec 13-17, by versionCode: 102 (published 1.0.0), 103,
105 (missed-call fix), 106-111. The display labels ran out of step with the codes
(1.0.4 build104 vs 1.0.3 build105), which is how a "newer looking" label ended up below
an older code.

From here the label is only a label. The number that decides an update is versionCode, and
every build must be above the highest code already on a phone. 1.1.0 carries code 112 and
holds the missed-call fix, the AdMob banner on test ids, and the calm fourth theme.

## 1.1.1 (versionCode 113)

Same three pieces as 1.1.0, with the calm look flattened at his request: no shadow behind
the numbers on the call screen, and flat single-colour fills on the chips, the segmented
controls and the round action buttons instead of gradients. Other themes keep their
gradients and shadows.
