package com.r3.phone;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Which line a call used, read from the account the call log recorded for that call.
 *
 * Phones write three different things into that column: the subscription id, the SIM's own id, and
 * on some of them the SIM slot index itself. Worse, from Android 10 the SIM id is hidden from an
 * app that is not the system dialer, so the id in the log cannot be compared with it any more. The
 * registered phone accounts still carry the very same id the log recorded, and their order is the
 * slot order, so they are asked as well. Nothing here guesses from the current default SIM: a row
 * says the line the call actually went through, and an old call keeps saying it.
 */
final class SimLines {

    private static final Map<String, String> CACHE = new HashMap<>();
    private static final Map<String, Integer> SLOTS = new HashMap<>();

    private SimLines() {}

    static void clear() { CACHE.clear(); SLOTS.clear(); }

    /** The account a call log row names is the subscription id, or on some phones the SIM's own id. */
    static boolean matches(String accountId, int subscriptionId, String iccId) {
        if (accountId == null || accountId.trim().isEmpty()) return false;
        if (accountId.equals(String.valueOf(subscriptionId))) return true;
        return iccId != null && !iccId.isEmpty() && accountId.contains(iccId);
    }

    /** "SIM 1", or "SIM 1 \u2022 Vodafone" when the operator name is short enough to fit. */
    static String format(int slotIndex, String carrierName) {
        String carrier = carrierName == null ? "" : carrierName.trim();
        if (carrier.indexOf('_') >= 0 || carrier.toUpperCase(Locale.ROOT).contains("LOCAL")) carrier = "";
        if (carrier.length() > 12) carrier = "";       // a long name would crowd the row
        return com.r3.common.Loc.t("SIM ") + (slotIndex + 1) + (carrier.isEmpty() ? "" : "  \u2022  " + carrier);
    }

    /** Every line the phone still knows: the ones in use first, then the ones it can still read. */
    private static List<SubscriptionInfo> lines(Context c) {
        List<SubscriptionInfo> out = new ArrayList<>();
        try {
            SubscriptionManager sm = (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm == null) return out;
            List<SubscriptionInfo> act = sm.getActiveSubscriptionInfoList();
            if (act != null) out.addAll(act);
            List<SubscriptionInfo> more = null;
            try { more = sm.getAccessibleSubscriptionInfoList(); } catch (Exception ignored) {}
            if (more != null) {
                for (SubscriptionInfo si : more) {
                    boolean dup = false;
                    for (SubscriptionInfo x : out) {
                        if (x.getSubscriptionId() == si.getSubscriptionId()) { dup = true; break; }
                    }
                    if (!dup) out.add(si);
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    /** The slot of the account the phone registered for a line, 1-based, or 0 when it is unknown. */
    private static int slotOfAccount(Context c, String accountId) {
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm == null) return 0;
            List<PhoneAccountHandle> accounts = tm.getCallCapablePhoneAccounts();
            if (accounts == null) return 0;
            for (int i = 0; i < accounts.size(); i++) {
                PhoneAccountHandle h = accounts.get(i);
                if (h == null || h.getId() == null) continue;
                // The registered account carries the same id the log recorded, even where the SIM's
                // own id is hidden from us, and the accounts come in slot order.
                if (h.getId().equals(accountId)) return i + 1;
            }
            for (int i = 0; i < accounts.size(); i++) {
                PhoneAccountHandle h = accounts.get(i);
                if (h == null || h.getId() == null) continue;
                if (h.getId().length() >= 8 && accountId.length() >= 8
                        && (h.getId().contains(accountId) || accountId.contains(h.getId()))) return i + 1;
            }
        } catch (Exception ignored) {}
        return 0;
    }

    /** The 1-based slot the call used, or 0 when this phone never said which line it was. */
    static int slot(Context c, String accountId) {
        String id = accountId == null ? "" : accountId.trim();
        Integer hit = SLOTS.get(id);
        if (hit != null) return hit;
        int out = resolve(c, id);
        SLOTS.put(id, out);
        return out;
    }

    private static int resolve(Context c, String id) {
        try {
            if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return 0;
            List<SubscriptionInfo> list = lines(c);
            if (!id.isEmpty()) {
                // 1. the subscription id, or the SIM's own id written inside the account id
                for (SubscriptionInfo si : list) {
                    if (matches(id, si.getSubscriptionId(), si.getIccId())) return si.getSimSlotIndex() + 1;
                }
                // 2. the registered phone account: the id is the same, and the order is the slots
                int acc = slotOfAccount(c, id);
                if (acc > 0) return acc;
                // 3. some phones write the slot index itself (0 or 1) instead of an account id
                if (id.length() <= 2 && isDigits(id)) {
                    int n = Integer.parseInt(id);
                    for (SubscriptionInfo si : list) if (si.getSimSlotIndex() == n) return n + 1;
                }
            }
            // A row with no account at all, or one this phone no longer knows: a phone with a single
            // line has only one answer, and that answer is still the truth.
            if (list.size() == 1) return list.get(0).getSimSlotIndex() + 1;
        } catch (Exception ignored) {}
        return 0;
    }

    private static boolean isDigits(String s) {
        for (int i = 0; i < s.length(); i++) if (!Character.isDigit(s.charAt(i))) return false;
        return !s.isEmpty();
    }

    /** "SIM 1": the short form a row shows beside the call. */
    static String line(Context c, String accountId) {
        int s = slot(c, accountId);
        return s > 0 ? com.r3.common.Loc.t("SIM ") + s : "";
    }

    /** "SIM 1", or "SIM 1 \u2022 Vodafone" when the operator name is short enough to fit. */
    static String label(Context c, String accountId) {
        String id = accountId == null ? "" : accountId.trim();
        String hit = CACHE.get(id);
        if (hit != null) return hit;
        int s = slot(c, id);
        String out = s > 0 ? format(s - 1, carrier(c, id, s)) : "";
        CACHE.put(id, out);
        return out;
    }

    /** The operator of the line, when it is a name a person reads rather than an internal label. */
    private static String carrier(Context c, String accountId, int slot) {
        try {
            List<SubscriptionInfo> list = lines(c);
            for (SubscriptionInfo si : list) {
                if (si.getSimSlotIndex() + 1 != slot) continue;
                if (!matches(accountId, si.getSubscriptionId(), si.getIccId())) continue;
                return si.getCarrierName() == null ? "" : si.getCarrierName().toString();
            }
            if (accountId.isEmpty()) {
                for (SubscriptionInfo si : list) {
                    if (si.getSimSlotIndex() + 1 == slot) return si.getCarrierName() == null ? "" : si.getCarrierName().toString();
                }
            }
        } catch (Exception ignored) {}
        return "";
    }
}
