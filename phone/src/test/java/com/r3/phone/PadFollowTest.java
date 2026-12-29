package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.widget.ListView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * A drag on the glass page pulls the pad's sheet away: it starts moving on the first pixel of the
 * drag, the rows behind it stay exactly where they are while it goes, the same gesture carries on
 * as an ordinary scroll once it is gone, and nothing brings it back except the keypad tab.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PadFollowTest {

    private Activity a;
    private ListView list;
    private View keys, header, page;

    @org.junit.Before public void setUp() throws Exception { boot(); }

    private void boot() throws Exception {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", "ar").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE);
        com.r3.common.G.resetNames();
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) {
            Thread.sleep(50);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        FakeContacts.LIST = new String[][]{
                {"أبو ركان", "01002846010"}, {"منى", "01001112222"}, {"رانيا", "01005554444"}};
        FakeContacts.FIRST = null;
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogMany.class).create("call_log").get();

        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        a = c.get();
        for (int k = 0; k < 6; k++) { Thread.sleep(200); org.robolectric.shadows.ShadowLooper.idleMainLooper(); lay(); }
        list = (ListView) f("recentsList");
        keys = (View) f("pageKeys");
        header = (View) f("recHeaderBox");
        page = (View) f("pageRecents");
        Method place = DialerActivity.class.getDeclaredMethod("placePad");
        place.setAccessible(true);
        place.invoke(a);
    }

    private Object f(String n) throws Exception {
        Field fd = DialerActivity.class.getDeclaredField(n);
        fd.setAccessible(true);
        return fd.get(a);
    }

    private void lay() {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    /** How far the sheet has to go to be out of the page. */
    private int padHeight() throws Exception {
        Method m = DialerActivity.class.getDeclaredMethod("padTravel");
        m.setAccessible(true);
        return (Integer) m.invoke(a);
    }

    private float padY() { return keys.getTranslationY(); }

    private void send(int action, float x, float y, long down, long when) {
        android.view.MotionEvent ev = android.view.MotionEvent.obtain(down, when, action, x, y, 0);
        a.getWindow().getDecorView().dispatchTouchEvent(ev);
        ev.recycle();
    }

    /** A drag straight up the page, a slice at a time, the way a finger does it. */
    private void drag(float fromY, float by, int steps) throws Exception {
        long down = 1000, when = 1000;
        float x = 400;
        send(android.view.MotionEvent.ACTION_DOWN, x, fromY, down, when);
        for (int i = 1; i <= steps; i++) {
            when += 16;
            send(android.view.MotionEvent.ACTION_MOVE, x, fromY - by * i / steps, down, when);
            lay();
        }
        send(android.view.MotionEvent.ACTION_UP, x, fromY - by, down, when + 16);
        lay();
    }

    @Test public void theDragPullsTheSheetAway() throws Exception {
        int travel = padHeight();
        assertTrue("the sheet has somewhere to go", travel > 200);
        assertEquals("pad up: nothing is pulled away", 0f, padY(), 0.5f);

        drag(700, 60, 6);
        assertTrue("the very first slice of the drag already moves it", padY() > 0);
        assertTrue("but it is not gone yet", padY() < travel);

        drag(700, travel, 20);
        assertEquals("the drag takes it right out of the page", travel, padY(), 1f);
    }

    @Test public void theRowsDoNotMoveWhileTheSheetGoes() throws Exception {
        int firstBefore = list.getFirstVisiblePosition();
        int topBefore = list.getChildAt(0).getTop();

        drag(700, padHeight() / 2, 10);
        assertTrue("the sheet moved", padY() > 0);
        assertEquals("the list did not move at all", topBefore, list.getChildAt(0).getTop());
        assertEquals("not even by a row", firstBefore, list.getFirstVisiblePosition());
    }

    @Test public void theSameDragCarriesOnAsAScroll() throws Exception {
        int travel = padHeight();
        // far more drag than the sheet needs: the rest of it has to scroll the list
        drag(900, travel + 400, 30);
        assertEquals("the sheet is gone", travel, padY(), 1f);
        assertTrue("the rest of the drag scrolled the list", list.getFirstVisiblePosition() >= 3);
    }

    @Test public void itNeverComesBackOnItsOwn() throws Exception {
        int travel = padHeight();
        drag(900, travel + 200, 20);
        assertEquals("gone", travel, padY(), 1f);

        // a drag the other way: the sheet must not come back
        long down = 5000, when = 5000;
        send(android.view.MotionEvent.ACTION_DOWN, 400, 400, down, when);
        for (int i = 1; i <= 10; i++) { when += 16; send(android.view.MotionEvent.ACTION_MOVE, 400, 400 + 30 * i, down, when); lay(); }
        send(android.view.MotionEvent.ACTION_UP, 400, 700, down, when + 16);
        lay();
        assertEquals("a drag back down does not bring it back", travel, padY(), 1f);
    }

    @Test public void theKeypadTabBringsItBack() throws Exception {
        drag(900, padHeight() + 200, 20);
        assertEquals("gone", padHeight(), padY(), 1f);

        Method show = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        show.setAccessible(true);
        show.invoke(a, 0);
        lay();
        assertEquals("asking for the keypad puts the sheet back up", 0f, padY(), 1f);
    }

    @Test public void theHeaderRidesTheSameMotion() throws Exception {
        int headH = header.getHeight();
        assertTrue("the header has a height", headH > 100);
        assertEquals("pad up: the header is off the top edge", -headH, header.getTranslationY(), 1f);

        drag(700, padHeight() / 2, 10);
        assertTrue("half way: the header is on its way in",
                header.getTranslationY() > -headH && header.getTranslationY() < 0);

        drag(700, padHeight(), 20);
        assertEquals("pad gone: the header sits where it belongs", 0f, header.getTranslationY(), 1f);
    }

    @Test public void theListNeverChangesSizeOrPosition() throws Exception {
        int pageUp = page.getHeight(), listUp = list.getHeight(), listTopUp = list.getTop(), headUp = header.getHeight();
        drag(700, padHeight(), 20);
        assertEquals("the page keeps its height", pageUp, page.getHeight());
        assertEquals("the list keeps its height", listUp, list.getHeight());
        assertEquals("the list keeps its place in the page", listTopUp, list.getTop());
        assertEquals("the header keeps its height", headUp, header.getHeight());
    }
}
