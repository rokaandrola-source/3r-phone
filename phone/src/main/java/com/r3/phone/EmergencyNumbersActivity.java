package com.r3.phone;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The official numbers in Egypt, one tap each. The location button sends a map link to the person
 * chosen as the emergency contact: the emergency services themselves do not read messages.
 */
public class EmergencyNumbersActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    /** number, label key, and the colour the row's icon takes. */
    private static final String[][] NUMBERS = {
            {"122", "Police", "0xFFFF453A"},
            {"123", "Ambulance", "0xFFFF453A"},
            {"180", "Fire", "0xFFFF453A"},
            {"128", "Traffic", "0xFF0A84FF"},
            {"126", "Tourist police", "0xFF0A84FF"},
            {"121", "Electricity", "0xFFFF9F0A"},
            {"129", "Gas", "0xFFFF9F0A"},
            {"125", "Water", "0xFF0A84FF"},
    };

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(4));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, Loc.t("Emergency numbers"), 20, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout group = T.group(this);
        for (String[] row : NUMBERS) {
            int color = (int) Long.parseLong(row[2].substring(2), 16);
            View v = T.row(this, R.drawable.ic_call, color, Loc.t(row[1]), row[0], () -> call(row[0]));
            v.setTag("tour:em:" + row[0]);
            T.add(this, group, v);
        }
        box.addView(group);

        TextView note = G.tv(this, Loc.t("The official numbers in Egypt. 112 also reaches the emergency services."),
                12, 0x991B1B1B);
        note.setPadding(dp(6), dp(14), dp(6), dp(6));
        box.addView(note);

        LinearLayout sms = T.group(this);
        T.add(this, sms, T.row(this, R.drawable.ic_share, 0xFF4E9E6A, Loc.t("Send my location to someone"), "",
                this::sendLocation));
        box.addView(sms, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private void call(String number) {
        Intent i = new Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null));
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            i = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null));
        }
        try { startActivity(i); } catch (Exception e) {
            try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))); }
            catch (Exception ignored) {}
        }
    }

    private void sendLocation() {
        String to = Emergency.number(this);
        if (to.isEmpty()) {
            Toast.makeText(this, Loc.t("Choose an emergency contact in Settings first"), Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, PhoneSettingsActivity.class));
            return;
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION}, 64);
            return;
        }
        try {
            SmsManager.getDefault().sendTextMessage(to, null, Emergency.text(this), null, null);
            Toast.makeText(this, Loc.t("Sent to") + " " + (Emergency.name(this).isEmpty() ? to : Emergency.name(this)),
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("Could not send the message"), Toast.LENGTH_SHORT).show();
        }
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        super.onRequestPermissionsResult(rc, p, r);
        if (rc == 64 && r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) sendLocation();
    }
}
