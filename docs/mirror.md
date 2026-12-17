# The mirror: same APK, second link

The app reads its update feed from GitHub Pages, and the feed points at a GitHub Release.
This mirror is a second, independent link to the same two files so a GitHub outage does not
stop a release from reaching people.

- Feed: https://cdn.jsdelivr.net/gh/rokaandrola-source/3r-phone@mirror/update.json
- APK:  https://cdn.jsdelivr.net/gh/rokaandrola-source/3r-phone@mirror/3R-Phone-<version>.apk

Both come from the `mirror` branch of the same repository, served by jsDelivr (a real CDN,
no account, no card, no bandwidth bill). The `mirror` branch holds release files only; the
code lives on `main`.

## Publishing a new version to the mirror (about two minutes)

    git checkout mirror
    cp /downloads/3R-Phone-<version>.apk .
    # edit update.json: versionCode, versionName, sha256, and apkUrl to the jsDelivr APK link
    git add -A && git commit -m "mirror: <version>" && git push origin mirror
    git checkout main

Then confirm the CDN has it (jsDelivr caches, so a brand-new file can take a minute):

    curl -s -o /dev/null -w "%{http_code}\n" https://cdn.jsdelivr.net/gh/rokaandrola-source/3r-phone@mirror/update.json
    curl -sL https://cdn.jsdelivr.net/gh/rokaandrola-source/3r-phone@mirror/3R-Phone-<version>.apk -o /tmp/m.apk
    sha256sum /tmp/m.apk

If a file was replaced and the CDN still serves the old one, purge it:
https://www.jsdelivr.com/tools/purge with the full URL.

Keep only the current APK on the branch. jsDelivr's terms forbid using it as general-purpose
file hosting; one release file per version is fine, a growing pile of old builds is not.

## If GitHub goes down (what to do, in order)

1. The mirror still answers while its cache is warm: post the jsDelivr APK link in the Telegram
   channel so people can install by hand. Nothing in the app needs to change for this.
2. A build already installed cannot be redirected while GitHub is down, because it asks GitHub
   for the feed. That is why the mirror link is published by hand during an outage.
3. When GitHub is back, or with the next build anyway, decide once: either keep GitHub as the
   feed and the mirror as the hand-out link, or point `AppInfo.UPDATE_URL` at the jsDelivr feed
   (one constant, one build). Nothing else in the app reads the feed.
4. The APK and the feed on the mirror are the same bytes as GitHub's. The hash in both feeds is
   identical, so a mirror download can be checked against it.
