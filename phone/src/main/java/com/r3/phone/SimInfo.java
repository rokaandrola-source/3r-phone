package com.r3.phone;

import com.r3.common.Loc;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telecom.Call;
import android.telecom.PhoneAccount;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import java.util.List;

/** Which SIM / line a call went through: "SIM 1 - Vodafone". */
final class SimInfo {
    private SimInfo() {}

    static String describe(Context c, Call call) {
        try {
            // One line needs no badge, and the account label some phones hand out is not a name
            // a person should read ("Oppo_LocalQuickDisconnected, LOCAL").
            if (activeLines(c) < 2) return "";
            PhoneAccountHandle h = call.getDetails().getAccountHandle();
            if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return fallback(c, call);
            SubscriptionManager sm = (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            List<SubscriptionInfo> list = sm == null ? null : sm.getActiveSubscriptionInfoList();
            if (list == null || list.isEmpty()) return fallback(c, call);
            SubscriptionInfo pick = null;
            if (h != null && h.getId() != null) {
                String id = h.getId();
                for (SubscriptionInfo si : list) {
                    String icc = si.getIccId();
                    if (id.equals(String.valueOf(si.getSubscriptionId())) || (icc != null && !icc.isEmpty() && id.contains(icc))) {
                        pick = si;
                        break;
                    }
                }
            }
            if (pick == null && list.size() == 1) pick = list.get(0);
            if (pick == null) return fallback(c, call);
            String carrier = pick.getCarrierName() == null ? "" : pick.getCarrierName().toString().trim();
            if (carrier.indexOf('_') >= 0 || carrier.toUpperCase(java.util.Locale.ROOT).contains("LOCAL")) carrier = "";
            return com.r3.common.Loc.t("SIM ") + (pick.getSimSlotIndex() + 1) + (carrier.isEmpty() ? "" : "  \u2022  " + carrier);
        } catch (Exception e) {
            return fallback(c, call);
        }
    }

    /** How many SIMs are actually in use; below two, the SIM line is noise. */
    static int activeLines(Context c) {
        try {
            if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return 0;
            SubscriptionManager sm = (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            List<SubscriptionInfo> list = sm == null ? null : sm.getActiveSubscriptionInfoList();
            return list == null ? 0 : list.size();
        } catch (Exception e) {
            return 0;
        }
    }

    /** No label is better than the phone's internal account name, so this is empty on purpose. */
    private static String fallback(Context c, Call call) {
        return "";
    }
}
