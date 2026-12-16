# AdMob in 3R Phone: what is built, what is his

## Decision
One plain, non-rewarded banner inside the existing "Support the Developer" section of
the phone app's settings. No rewarded ads, no interstitials, no ads on the call screen
or the dialer. The ad pays for the app without asking anything of the person using it.

## What is in the app now (build 1.0.4, versionCode 104)
- `com.google.android.gms:play-services-ads:23.6.0` in `phone/build.gradle`.
- `com.google.android.gms.ads.APPLICATION_ID` in `AndroidManifest.xml`, currently
  Google's public **test** app id `ca-app-pub-3940256099942544~3347511713`.
- One `AdView` (BANNER) at the bottom of the Support section in
  `PhoneSettingsActivity`, currently Google's public **test** unit id
  `ca-app-pub-3940256099942544/6300978111`.
- The whole block is wrapped so a missing SDK or no fill never breaks settings.

## Two values to swap when the account exists
1. `phone/src/main/AndroidManifest.xml` -> the `ads.APPLICATION_ID` meta-data value.
2. `phone/src/main/java/com/r3/phone/PhoneSettingsActivity.java` -> `banner.setAdUnitId(...)`.

Both are single-line swaps; nothing else changes.

## Steps that are his (nobody else can do these)
1. Create the AdMob account at https://admob.google.com with his own Google account
   (the same account that owns the app, or a new one he controls). Accept Google's
   AdMob terms there - the terms are accepted by the account owner, not by an agent.
2. Fill the payment profile: legal name, address, and how he wants to be paid.
3. Fill the tax information (US tax form / non-US declaration as AdMob asks).
4. Add the app in AdMob: Apps -> Add app -> Android -> "not listed on a store yet" ->
   app name 3R Phone -> package name `com.r3.phone.direct`.
5. Create one ad unit: Ad units -> Add ad unit -> Banner -> name it (for example
   "settings support banner"). AdMob then shows two ids.
6. Send back two strings:
   - the **app id**, shaped `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`
   - the **ad unit id**, shaped `ca-app-pub-XXXXXXXXXXXXXXXX/NNNNNNNNNN`
   Where he finds them: the app id is on the app's page in AdMob (App settings), the
   ad unit id is on the ad unit's own page right after creating it.
7. Nothing else. No store listing is needed for AdMob to serve ads.

## What I do the moment those two ids arrive
Swap the two lines above, rebuild as the next versionCode, send the APK. Ads stay test
ads until then, so nothing fake is ever billed.
