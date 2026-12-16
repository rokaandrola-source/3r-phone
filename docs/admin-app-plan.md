# 3R Phone — admin app + config channel (plan)

Written 2026-12-16, after the Apps Script backend went live and the design was sent for approval.

## Endpoint (already deployed, Version 3)

`https://script.google.com/macros/s/AKfycbyj4PaZCvHgxqYMxTrKx_5IJCxJratDA1P0_xjYrBPlCu-7qqX6K7iXfu7PfaU3wg1PBQ/exec`

GET
- `?config=1` → `{rev, updated, announce, release, links, supporters}` — what every install pulls on launch.
- `?supporters=1` → `{supporters:[{name,amount}]}` (active only).
- `?stats=1&key=ADMIN_KEY` → `{installs, activeToday, active7, opensToday, opensAll, versions, configRev, configDelivered}`.

POST (JSON body, `Content-Type: text/plain`)
- `{kind:"install", id, v}` — once per install.
- `{kind:"open", id, v, seen}` — every launch; `seen` = config rev the device applied.
- `{kind:"add"|"remove", name, amount, key}` — supporters.
- `{kind:"config", key, announce, release, links}` — bump `rev`, all fields replaced.

Storage: Script Properties (`installs`, `users`, `opens`, `versions`, `seen`, `supp`, `config`, `ADMIN_KEY`).
No sheet: Google refused spreadsheet creation for this account in the browser and the granted scope was Sheets-only,
so the sheet path was dropped. `SHEET_ID` can be wired later if a sheet is wanted.

## Design tokens (from Mohamed's reference, 2026-12-16)

- Fonts: Tajawal — headings and buttons 500 (use Bold file if 500 is unavailable), body 400, numbers 700.
- Primary sage `#8FAF9F`; sage text `#5E8574`; pill bg `#EFF5F1`.
- Background `#FAFAF8`; card `#FFFFFF` with 2px border `#ECECE7`, radius 28dp; inner radius 20-24dp.
- Text `#1B1B1B`; secondary `#8A8A85`; hint `#9A9A94`; warning card bg `#FDF9F2` border `#E4D9C8`.
- Big number 86sp bold; section label 24sp secondary; body 26sp.
- Bottom bar: 3 items, active in sage.

## Admin app (module `:admin`, package `com.r3.phone.admin`)

Standalone control panel. No dialer, no call log, no calling code, no dependency on `:phone`.
PIN = the ADMIN_KEY stored in prefs after first entry.

Screens: Dashboard (stats + version breakdown + "still on old version" + notify button),
Supporters (list, add, hide), Publish (announcement, release, notify).
Open questions for Mohamed: which numbers go big on the dashboard; whether Publish keeps a history.

## Phone app changes

1. `Stats.java` (done, commit 5058591): anonymous install/open ping on dialer open.
2. Settings switch "Send anonymous usage count" (not built yet — nothing ships before it exists).
3. `Config.java`: pull `?config=1` on launch, cache, apply announcement + release prompt; supporters read from
   the same payload with the static GitHub JSON as fallback.
4. Fourth selectable theme in the calm sage style (keep the existing three).

## Push

Start with the in-app notice (config pulled on launch; zero cost, no new deps).
FCM later: new dedicated Firebase project (Mohamed chose a new one, not the Salma academy project),
Cloud Messaging, both apps registered, service-account key in the vault, HTTP v1 send from the same Apps Script.
Check for anything that could start billing before enabling.
