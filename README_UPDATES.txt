UPDATES + SUPPORTERS - how the official build stays fresh
=========================================================

One GitHub repo hosts everything: rokaandrola-source/3r-phone
- GitHub Releases hold the APKs.
- GitHub Pages serves three small JSON files (in the /docs folder of the repo):

  docs/update.json          -> 3R Phone update feed
  docs/update-contacts.json -> 3R Contacts update feed
  docs/supporters.json      -> Top Supporters list shown inside the apps

PUBLISHING AN UPDATE
1. Raise versionCode + versionName in phone/build.gradle (or contacts/build.gradle).
2. Build: BUILD_APK.bat (or BUILD_CONTACTS_APK.bat).
3. Make a new GitHub Release in rokaandrola-source/3r-phone, tag like v2027.7,
   and attach the APK. The APK download address is then:
   https://github.com/rokaandrola-source/3r-phone/releases/download/v2027.7/3R_Phone.apk
4. Edit docs/update.json: new versionCode, versionName, that download address, notes.
   Every installed app offers the update within a day (it checks about twice a day).
   If the user taps "Later", the app asks again after 2 days. Set "mandatory": true
   only for an update that must happen.
5. The new APK must be signed with the SAME key (keystore/r3phone.jks) and have a
   higher versionCode, or Android refuses to install it over the old one.

TOP SUPPORTERS
Edit docs/supporters.json and add a line per supporter:
  { "name": "Ahmed S.", "amount": 250 }
Only a display name and an amount. Never a phone number or an email.
If a supporter prefers to stay unnamed, use "فاعل خير" as the name.
The apps show the list biggest-first and refresh it in the background.
