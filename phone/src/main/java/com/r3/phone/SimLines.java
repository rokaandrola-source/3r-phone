package com.r3.phone;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Which line a call used, read from the account the call log recorded for that call.
 *
 * The account id is the subscription on almost every phone, and on some it is the SIM's own id, so
 * both are matched the same way SimInfo does it. Nothing here guesses from the current default SIM:
 * a row says the line the call actually went through, and an old call keeps saying it.
 */
final class SimLines {

    private static final Map<String, String> CACHE = new HashMap<>();

    private SimLines() {}

    static void clear() { CACHE.clear(); }

    /** The account a call log row names is the subscription id, or on some phones the SIM's own id. */
    static boolean matches(String accountId, int subscriptionId, String iccId) {
        if (accountId == null || accountId.trim().isEmpty()) return false;
        if (accountId.equals(String.valueOf(subscriptionId))) return true;
        return iccId != null && !iccId.isEmpty() && accountId.contains(iccId);
    }

    /** "SIM 1", or "SIM 1 • Vodafone" when the operator name is short enough to fit. */
    static String format(int slotIndex, String carrierName) {
        String carrier = carrierName == null ? "" : carrierName.trim();
        if (carrier.indexOf('_') >= 0 || carrier.toUpperCase(Locale.ROOT).contains("LOCAL")) carrier = "";
        if (carrier.length() > 12) carrier = "";       // a long name would crowd the row
        return com.r3.common.Loc.t("SIM ") + (slotIndex + 1) + (carrier.isEmpty() ? "" : "  \u2022  " + carrier);
    }

    /** The 1-based slot the call used, or 0 when it cannot be told. Shown on every row of the log. */
    static int slot(Context c, String accountId) {
        if (accountId == null || accountId.trim().isEmpty()) return 0;
        try {
            if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return 0;
            SubscriptionManager sm = (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            List<SubscriptionInfo> list = sm == null ? null : sm.getActiveSubscriptionInfoList();
            if (list == null) return 0;
            for (SubscriptionInfo si : list) {
                if (matches(accountId, si.getSubscriptionId(), si.getIccId())) return si.getSimSlotIndex() + 1;
            }
        } catch (Exception ignored) {}
        return 0;
    }

    /** "SIM 1", or "SIM 1 • Vodafone" when the operator name is short enough to fit. */
    static String label(Context c, String accountId) {
        if (accountId == null || accountId.trim().isEmpty()) return "";
        String hit = CACHE.get(accountId);
        if (hit != null) return hit;
        String out = "";
        try {
            if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                SubscriptionManager sm = (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
                List<SubscriptionInfo> list = sm == null ? null : sm.getActiveSubscriptionInfoList();
                if (list != null) {
                    for (SubscriptionInfo si : list) {
                        String icc = si.getIccId();
                        if (!matches(accountId, si.getSubscriptionId(), icc)) continue;
                        String carrier = si.getCarrierName() == null ? "" : si.getCarrierName().toString();
                        out = format(si.getSimSlotIndex(), carrier);
                        break;
                    }
                }
            }
        } catch (Exception ignored) {}
        CACHE.put(accountId, out);
        return out;
    }
}
