package com.r3.phone;

import com.r3.common.Loc;

/** Edit these values, rebuild, done. */
final class AppInfo {
    static final String APP_NAME = com.r3.common.Loc.t("3R Phone");
    static final String DEV_NAME = com.r3.common.Loc.t("Mohamed Gamil");
    // TODO(dev details): confirm with Mohamed before publishing — keep or replace.
    static final String DEV_PHONE = "01025796968";
    static final String DEV_PHONE_INTL = "201025796968";     // for WhatsApp (country code, no +)
    static final int YEAR = 2027;
    static final String FB_URL = "https://www.facebook.com/abu.rakan.official.page/";

    /** https address of update.json (GitHub Pages of the release repo). */
    static final String UPDATE_URL = "https://rokaandrola-source.github.io/3r-phone/update.json";
    /** https address of supporters.json (same feed; edit it to add supporters, no app update needed). */
    static final String SUPPORTERS_URL = "https://rokaandrola-source.github.io/3r-phone/supporters.json";

    /** Support the Developer: shown in Settings. Leave empty to hide a method. */
    static final String SUPPORT_INSTAPAY = "";             // e.g. "mohamed@instapay"
    static final String SUPPORT_VODAFONE_CASH = "";        // e.g. "010XXXXXXXX"

    /** Optional: Google Cloud Translation API key for live translate. Empty = free public endpoint (fine for personal use). */
    static final String TRANSLATE_API_KEY = "";

    private AppInfo() {}
}
