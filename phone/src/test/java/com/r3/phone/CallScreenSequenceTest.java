package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.telecom.Call;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Walks the page the way a person does - open it, flip every switch, drag a row, hide the numbers,
 * save, come back - and draws the real view tree after every step. A tree that is rebuilt while it
 * is being drawn leaves a null in the child list and the framework then crashes on the next draw;
 * measuring alone would never show that, so every step here ends in a real draw.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class CallScreenSequenceTest {

    private static final String ALL = "mute,speaker,keypad,hold,merge,addcall,notes,bt";

    private void prefs() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0)
                .putString("inCallBtns", ALL).putString("inCallBtnOff", "")
                .putBoolean("inCallBoxes", true).putBoolean("hideNumbers", false)
                .putFloat("photoFx", 0f).putFloat("photoFy", 0f).apply();
    }

    /** One full pass of the main thread plus a real draw of the whole tree. */
    private int draw(Activity a, String name) throws Exception {
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        if (a instanceof InCallActivity) {
            // the call screen fills the window; measuring it open would lay it out at nothing
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
        } else {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            decor.layout(0, 0, w, Math.max(decor.getMeasuredHeight(), G.dp(a, 400)));
        }
        Bitmap b = Bitmap.createBitmap(w, decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        // a second draw on the same tree: this is where a broken child list shows up
        decor.draw(new Canvas(b));
        if (name != null) {
            File out = new File("/tmp/seq/" + name + ".png");
            out.getParentFile().mkdirs();
            FileOutputStream fos = new FileOutputStream(out);
            b.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
        }
        return b.getHeight();
    }

    private static View byText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static View byTag(View v, String tag) {
        if (tag.equals(String.valueOf(v.getTag()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byTag(g.getChildAt(i), tag);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static void click(View v) {
        assertNotNull(v);
        v.performClick();
    }

    /** Taps the switch itself, the way a finger does, not the row around it. */
    private void clickPill(CallScreenActivity a, String tag) {
        View row = byTag(a.getWindow().getDecorView(), tag);
        assertNotNull(tag, row);
        ((ViewGroup) row).getChildAt(1).performClick();
    }

    @Test public void theWholePageDrawnAtEveryStep() throws Exception {
        prefs();
        ActivityController<CallScreenActivity> ctl = Robolectric.buildActivity(CallScreenActivity.class).setup();
        CallScreenActivity a = ctl.get();
        draw(a, "01-open");

        // open the button list
        click(byTag(a.getWindow().getDecorView(), "edit-buttons"));
        draw(a, "02-list-open");

        // every switch, one at a time: off then back on
        for (String id : CallDeck.IDS) {
            View row = byTag(a.getWindow().getDecorView(), "btn:" + id);
            assertNotNull("row " + id, row);
            ((ViewGroup) row).getChildAt(2).performClick();
            draw(a, null);
        }
        draw(a, "03-all-off");
        for (String id : CallDeck.IDS) {
            View row = byTag(a.getWindow().getDecorView(), "btn:" + id);
            ((ViewGroup) row).getChildAt(2).performClick();
            draw(a, null);
        }
        draw(a, "04-all-on");

        // a drag that ends somewhere else
        a.move("notes", 0);
        draw(a, "05-reordered");
        a.move("mute", 7);
        draw(a, "06-reordered-again");

        // the frame, then the numbers
        clickPill(a, "set:Frame around the buttons");
        draw(a, "07-no-frame");
        clickPill(a, "set:Hide numbers");
        draw(a, "08-numbers-hidden");

        // collapse the list, then save
        click(byTag(a.getWindow().getDecorView(), "done"));
        draw(a, "09-collapsed");
        click(byTag(a.getWindow().getDecorView(), "save"));
        ShadowLooper.idleMainLooper();
        assertTrue("the page closed after saving", a.isFinishing());

        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        assertEquals("notes,speaker,keypad,hold,merge,addcall,bt,mute", sp.getString("inCallBtns", ""));
        assertEquals("", sp.getString("inCallBtnOff", "x"));
        org.junit.Assert.assertFalse(sp.getBoolean("inCallBoxes", true));
        org.junit.Assert.assertTrue(sp.getBoolean("hideNumbers", false));
    }

    /** The call screen with what the page saved, drawn twice: two rows, no frame, no number. */
    @Test public void callScreenAfterThePage() throws Exception {
        prefs();
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("inCallBtns", "notes,mute,speaker,keypad,hold,merge,addcall,bt")
                .putBoolean("inCallBoxes", false).putBoolean("hideNumbers", true).apply();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE);
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();

        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01000000000", null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 42000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);

        Activity a = Robolectric.buildActivity(InCallActivity.class).setup().get();
        for (int i = 0; i < 6; i++) { Thread.sleep(120); ShadowLooper.idleMainLooper(); }
        draw(a, "10-call-after-save");
        assertTrue(byText(a.getWindow().getDecorView(), "تجربة واحدة") != null);
        assertTrue("the number is hidden", byText(a.getWindow().getDecorView(), "01000000000") == null);
    }
}
