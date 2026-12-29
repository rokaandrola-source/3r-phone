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
            // The same resolution the log rows use, so the pop-up and the row after the call agree
            // on which line it was. One line in the phone is still a line, and it is still named.
            return SimLines.label(c, h == null ? null : h.getId());
        } catch (Exception e) {
            return "";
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
