# Release rules

Standing instruction from Mohamed, given 2026-12-17 after the 1.0.0 launch showed an
"update available" card that pointed at the old build 102:

## The feed moves with the build, in the same moment

Every new build that goes to Mohamed ships with the update feed already matching it. Not after,
not on request, not in a later commit. Before the APK is handed over:

1. The APK is built and its real size and sha256 are read from the built file.
2. `docs/update.json` gets the new `versionCode`, `versionName`, `apkUrl`, `size`, `sha256` and
   real notes.
3. The feed is committed **and pushed**, then fetched from the live URL
   `https://rokaandrola-source.github.io/3r-phone/update.json` and read back. The live page is the
   only proof; a local file proves nothing. Pages can lag a minute, so fetch until it shows the new
   numbers.
4. The `apkUrl` must already serve the file it names. If the APK is not published yet, the feed
   stays down (see below); a feed that points at a missing or older file is worse than no feed.

## When the build is not meant to be an update

Keep the feed at `versionCode` 0 with an empty `apkUrl`, size 0, empty `sha256`. The app only offers
an update when the feed's code is strictly greater than its own (`Updater`: `i.code > versionCode(c)`),
so 0 offers nothing to any build, and nothing is downloadable from it.

## What went wrong on 2026-12-17

The feed file was edited locally but never pushed. The live feed still advertised code 102, the
freshly installed 1.0.0 (code 1) saw it as an update, and started downloading the old 2.1 MB APK.
The lesson is the whole of rule 3: push first, then read the live URL back before reporting.
