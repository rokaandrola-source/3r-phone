# Galaxy Store build: one switch, not a fork

Two store rules change what the app may do. Both are handled by one build flag so the code
stays single-source.

## The flag
`phone/build.gradle` gets, in `defaultConfig`:

    // The APK he hands out updates itself; a store build must not.
    buildConfigField "boolean", "STORE_BUILD", "${project.hasProperty('store') ? 'true' : 'false'}"

So `gradle :phone:assembleRelease -Pstore=true` produces the store APK and the ordinary
build is unchanged. No second branch, no second source tree.

## What the flag switches off (rule 1.1.8 self-update, 1.2.8 in-app downloads)
Every place that can fetch and install an APK, checked one by one:
- `DialerActivity` line ~262: the background update check on launch.
- `PhoneSettingsActivity` line ~281 and `AboutActivity` line ~252: the "Check for updates" row.
- `UpdateUi.check` / `UpdateActivity`: the download screen and its installer intent.
- The config-driven release prompt in `DialerActivity.hasRealRelease` and the update-type
  announcement gate: with the flag on, the server's `release` is ignored entirely.
- `UpdateReminder` scheduling, if it is started anywhere: same gate.
Nothing else in the app downloads or installs anything; supporters, announcements and the
theme are plain data.

## Rule 1.4.1: no sound in silent mode
«رن تاني» deliberately breaks silent mode for a chosen contact, for up to 45 s, and puts the
phone back afterwards (`Silence.java`). That is the feature, so it cannot be "fixed" without
removing it. Options, for his decision only:
1. Explicit consent: a one-time screen before the first contact switch is turned on, saying
   in plain words that a second call from that contact will ring even on silent, plus the
   same warning inside the per-contact switch. Keep the feature.
2. Store build drops the feature through the same flag (a second `buildConfigField`), the
   handout APK keeps it.
3. Both: consent in the handout build, feature off in the store build.
I am not changing it until he answers.

## What the store pack needs besides the APK
- Real screenshots at the sizes Galaxy Store asks for, from the store build (no update row).
- A privacy statement for the anonymous install/open counters the app sends.
- The signing key already used (`keystore/r3phone.jks`, same certificate as every build).
