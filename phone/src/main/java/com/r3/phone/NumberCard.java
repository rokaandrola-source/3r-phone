package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.provider.CallLog;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * What the app can say about a number with no internet at all: which network it belongs to, which
 * governorate it is from, and how many times it has called.
 *
 * <p>Egyptian mobile numbers start 010 (Vodafone), 011 (Etisalat), 012 (Orange), 015 (WE). A
 * landline starts 0 + an area code, and the area code is the governorate. Nothing here is looked
 * up online, so it works on a plane and costs nothing.</p>
 */
final class NumberCard {

    private static final String[][] AREA = {
            {"2", "القاهرة"}, {"3", "الإسكندرية"}, {"40", "الغربية"}, {"45", "البحيرة"},
            {"46", "مطروح"}, {"47", "كفر الشيخ"}, {"48", "المنوفية"}, {"50", "الدقهلية"},
            {"55", "الشرقية"}, {"57", "دمياط"}, {"62", "بورسعيد"}, {"64", "الإسماعيلية"},
            {"65", "البحر الأحمر"}, {"66", "بورسعيد"}, {"68", "جنوب سيناء"}, {"69", "شمال سيناء"},
            {"82", "بني سويف"}, {"84", "الفيوم"}, {"86", "المنيا"}, {"88", "أسيوط"},
            {"90", "الأقصر"}, {"92", "سوهاج"}, {"95", "أسوان"}, {"96", "قنا"}, {"97", "الأقصر"},
    };

    private NumberCard() {}

    static String carrier(String number) {
        String k = Blocked.digits(number);
        if (k.startsWith("010")) return "Vodafone";
        if (k.startsWith("011")) return "Etisalat";
        if (k.startsWith("012")) return "Orange";
        if (k.startsWith("015")) return "WE";
        return "";
    }

    /** The governorate of a landline, from its area code; empty for a mobile or an unknown number. */
    static String governorate(String number) {
        String k = Blocked.digits(number);
        if (!k.startsWith("0") || carrier(k).length() > 0) return "";
        String rest = k.substring(1);
        for (String[] row : AREA) {
            if (rest.startsWith(row[0])) return row[1];
        }
        return "";
    }

    /** How many times this number is in the call log. */
    static int timesCalled(Context c, String number) {
        Cursor cur = null;
        int n = 0;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls._ID}, CallLog.Calls.NUMBER + "=?",
                    new String[]{number}, null);
            if (cur != null) n = cur.getCount();
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return n;
    }

    /** The three lines under the number, ready for a dialog or for the ringing screen. */
    static String text(Context c, String number) {
        StringBuilder b = new StringBuilder();
        String net = carrier(number);
        String gov = governorate(number);
        if (!net.isEmpty()) b.append(Loc.t("Network")).append(": ").append(net);
        else if (!gov.isEmpty()) b.append(Loc.t("Governorate")).append(": ").append(gov);
        else b.append(Loc.t("Not a known Egyptian number"));
        int times = timesCalled(c, number);
        if (times > 0) {
            if (b.length() > 0) b.append('\n');
            b.append(Loc.t("Called")).append(": ").append(times).append(" ").append(Loc.t("times"));
        }
        return b.toString();
    }

    /** One short line for the ringing screen: Vodafone · القاهرة · 3 مرات. */
    static String line(Context c, String number) {
        StringBuilder b = new StringBuilder();
        String net = carrier(number);
        String gov = governorate(number);
        if (!net.isEmpty()) b.append(net);
        if (!gov.isEmpty()) { if (b.length() > 0) b.append(" · "); b.append(gov); }
        int times = timesCalled(c, number);
        if (times > 0) {
            if (b.length() > 0) b.append(" · ");
            b.append(times).append(' ').append(Loc.t("times"));
        }
        return b.toString();
    }

    static void show(Activity a, String number, String name) {
        if (a == null || a.isFinishing()) return;
        new AlertDialog.Builder(a)
                .setTitle(name == null || name.trim().isEmpty() ? number : name)
                .setMessage(number + "\n\n" + text(a, number))
                .setPositiveButton(Loc.t("Close"), null)
                .show();
    }
}
