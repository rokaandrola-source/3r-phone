# Known-good config and rollback

The phone app is read-only against the endpoint. Only the admin app writes, and only with ADMIN_KEY.

## What a phone can do

- GET `?config=1`, GET `?supporters=1`, GET `?stats=1` (admin only, needs the key).
- POST exactly two bodies, both from `Stats.java`:
  - `{"kind":"install","id":"<random 20 chars>","v":"<version>"}`
  - `{"kind":"open","id":"<random 20 chars>","v":"<version>","seen":<config rev>}`
- Nothing else. No key, no names, no numbers, no call data, no contacts.

## Known-good config

`config-backup.json` in this folder is the state the endpoint is known to serve correctly
(no announcement, no release prompt, calm-sage theme, empty links, all features on).
Publish it back with the admin key if anything goes wrong:

```
POST <exec url>   (text/plain body)
{"kind":"config","key":"<ADMIN_KEY>","announce":null,"release":null,"theme":null,"links":null,"features":null}
```

`theme:null` means "no published theme": every phone falls back to its built-in calm look.
Each phone also keeps the last theme that validated, so a bad file cannot lock anyone out.

## Rollback steps

1. In the admin app: المظهر ← "رجّع الثيم الافتراضي" (publishes calm-sage again), or
2. Post the known-good body above, or
3. Post `{"kind":"config","key":"<ADMIN_KEY>","announce":null}` to clear a bad announcement.

A device applies a change on its next app open; nothing changes while the app is closed.
