# The 3R Apps Script (server)

`Code.gs` is the live source of the deployed web app "3R Phone Stats"
(project 1BmHwv7K9-jRdx5M9Df1155Cw4FMXa-WYgsdpzn197O51mBaSlWplJ5Bl, account gemy.awm@gmail.com).
It is kept here so changes are reviewable; the project editor is still the place it runs from.

Endpoints
- GET  ?config=1                 the document every phone pulls: rev, announce, release, links, theme, features, supporters
- GET  ?supporters=1             the active supporters list
- GET  ?stats=1&key=ADMIN_KEY    dashboard numbers
- POST {kind:install|open}       phone telemetry: anonymous id, version, seen config rev
- POST {kind:add|remove}         supporters, admin key required
- POST {kind:config}             announce / release / links / theme / features, admin key required
- POST {kind:setkey,new}         replaces ADMIN_KEY (8+ chars), admin key required

Storage is Script Properties: ADMIN_KEY, config, supp, installs, users, opens, seen, versions.

Deploying: Deploy -> Manage deployments -> Edit -> Version: New version -> Deploy, so the
existing /exec URL keeps working. Deployed versions so far: v4 (config/supporters/stats),
v5 (adds setkey).
