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
            String carrier = pick.getCarrierName() == null ? "" : pick.getCarrierName().toString();
            return com.r3.common.Loc.t("SIM ") + (pick.getSimSlotIndex() + 1) + (carrier.isEmpty() ? "" : "  \u2022  " + carrier);
        } catch (Exception e) {
            return fallback(c, call);
        }
    }

    private static String fallback(Context c, Call call) {
        try {
            PhoneAccountHandle h = call.getDetails().getAccountHandle();
            if (h == null) return "";
            PhoneAccount pa = c.getSystemService(TelecomManager.class).getPhoneAccount(h);
            if (pa != null && pa.getLabel() != null) return pa.getLabel().toString();
        } catch (Exception ignored) {}
        return "";
    }
}
