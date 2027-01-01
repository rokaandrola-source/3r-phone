package com.r3.phone;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import com.r3.common.Loc;

/**
 * SOS in the quick settings: pulled down from any screen, the lock screen included, and pressed
 * once. It sends the same message the five volume presses send.
 *
 * <p>The tile carries its own siren, drawn here rather than left to the system, and a press always
 * answers: what it is doing, what is missing, or that the message is on its way. A press that says
 * nothing is a press the person cannot trust.</p>
 */
public class SosTile extends TileService {

    @Override public void onStartListening() {
        super.onStartListening();
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(Emergency.on(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setLabel(getString(R.string.sos_tile));
        try { t.setIcon(Icon.createWithResource(this, R.drawable.ic_sos)); } catch (Exception ignored) {}
        t.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        try {
            String to = Emergency.number(this);
            if (to == null || to.trim().isEmpty()) {
                toast(Loc.t("Choose an emergency contact in Settings first"));
                openSettings();
                return;
            }
            if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                toast(Loc.t("Allow messages first, then the SOS goes by itself"));
                openSettings();
                return;
            }
            toast(Loc.t("Sending the SOS"));
            boolean went = Emergency.send(this);
            toast(went ? Loc.t("The SOS is sent") : Loc.t("The SOS is waiting for a network"));
            Tile t = getQsTile();
            if (t != null) {
                t.setState(Tile.STATE_ACTIVE);
                t.setIcon(Icon.createWithResource(this, R.drawable.ic_sos));
                t.updateTile();
            }
        } catch (Throwable e) {
            toast(Loc.t("The SOS did not go"));
        }
    }

    /** Said out loud, so a press is never a silent nothing. */
    private void toast(final String s) {
        try {
            new Handler(getMainLooper()).post(() -> {
                try { Toast.makeText(getApplicationContext(), s, Toast.LENGTH_LONG).show(); } catch (Exception ignored) {}
            });
        } catch (Exception ignored) {}
    }

    /** Opens the emergency section, where the missing number or permission is one press away. */
    private void openSettings() {
        try {
            Intent i = new Intent(this, PhoneSettingsActivity.class).putExtra("group", "sos");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivityAndCollapse(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(this, PhoneSettingsActivity.class).putExtra("group", "sos");
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception ignored) {}
        }
    }
}
