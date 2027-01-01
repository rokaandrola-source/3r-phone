package com.r3.phone;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * SOS in the quick settings: pulled down from any screen, the lock screen included, and pressed
 * once. It sends the same message the five volume presses send.
 */
public class SosTile extends TileService {

    @Override public void onStartListening() {
        super.onStartListening();
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(Emergency.on(this) ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setLabel(getString(R.string.sos_tile));
        t.updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        Emergency.send(this);
        Tile t = getQsTile();
        if (t != null) { t.setState(Tile.STATE_ACTIVE); t.updateTile(); }
    }
}
