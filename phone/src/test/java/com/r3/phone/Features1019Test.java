package com.r3.phone;

import android.app.Activity;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Looper;
import android.provider.ContactsContract;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.r3.common.Loc;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowContentResolver;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

/** The pieces of 1.0.19 that can be checked without a phone, plus a still of each new screen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class Features1019Test {

    private Context app;

    @Before public void setUp() {
        app = RuntimeEnvironment.getApplication();
        T.sp(app).edit().clear().apply();
        app.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 3)
                .putInt("accent", 6).putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(app, "ar");
    }

    // ---------- the square on the card ----------

    @Test public void theSquareIsTheOneADecoderRead() {
        boolean[][] m = Qr.encode("hello 3R");
        assertNotNull(m);
        String[] want = {
            "111111100001001111111",
            "100000100010101000001",
            "101110100110101011101",
            "101110100101101011101",
            "101110100111101011101",
            "100000101000001000001",
            "111111101010101111111",
            "000000000110000000000",
            "100101101001110100000",
            "001100001001010000011",
            "110001110011010101101",
            "000110001110111011011",
            "010001111001001010000",
            "000000001100011000101",
            "111111100011101011110",
            "100000101110001100010",
            "101110100100111000010",
            "101110101100011111111",
            "101110100111011010101",
            "100000100011100000000",
            "111111101100010101010"
        };
        assertEquals(want.length, m.length);
        for (int y = 0; y < want.length; y++) {
            StringBuilder b = new StringBuilder();
            for (boolean v : m[y]) b.append(v ? '1' : '0');
            assertEquals("row " + y, want[y], b.toString());
        }
    }

    @Test public void aLongerCardGrowsTheSquare() {
        assertTrue(Qr.encode("x".repeat(120)).length > Qr.encode("hello 3R").length);
        assertEquals(21, Qr.encode("hello 3R").length);
    }

    @Test public void theSameCardAlwaysDrawsTheSameSquare() {
        boolean[][] a = Qr.encode("BEGIN:VCARD\nFN:محمد جميل\nTEL:01002846010\nEND:VCARD");
        boolean[][] b = Qr.encode("BEGIN:VCARD\nFN:محمد جميل\nTEL:01002846010\nEND:VCARD");
        assertNotNull(a);
        for (int y = 0; y < a.length; y++) {
            for (int x = 0; x < a.length; x++) assertEquals(a[y][x], b[y][x]);
        }
    }

    // ---------- offering to save an unknown number ----------

    @Test public void onlyARealCallFromSomeoneUnknownIsOffered() {
        assertFalse("no number, nothing to save", SaveNumber.worth(app, "", true, false));
        assertTrue(SaveNumber.worth(app, "01002846010", true, false));
        assertTrue(SaveNumber.worth(app, "01002846010", false, true));
        assertFalse("a call that never connected and was not missed", SaveNumber.worth(app, "01002846010", false, false));
    }

    @Test public void aHiddenNumberIsNeverOffered() {
        Private.add(app, "01002846010");
        assertFalse(SaveNumber.worth(app, "01002846010", true, true));
    }

    // ---------- the screens ----------

    @Test public void theCardScreen() throws Exception {
        T.sp(app).edit().putString(MyCardActivity.K_NAME, "محمد جميل")
                .putString(MyCardActivity.K_NUMBER, "01002846010").apply();
        shoot(Robolectric.buildActivity(MyCardActivity.class).setup().get(), "36-card");
    }

    @Test public void theEmergencyNumbersScreen() throws Exception {
        shoot(Robolectric.buildActivity(EmergencyNumbersActivity.class).setup().get(), "37-emergency");
    }

    @Test public void theCleanupScreen() throws Exception {
        ShadowContentResolver.registerProviderInternal(ContactsContract.AUTHORITY, new MessyContacts());
        Activity a = Robolectric.buildActivity(CleanupActivity.class).setup().get();
        Thread.sleep(300);
        shadowOf(Looper.getMainLooper()).idle();
        shoot(a, "38-cleanup");
    }

    @Test public void theCleanupScreenAfterSmartSelect() throws Exception {
        ShadowContentResolver.registerProviderInternal(ContactsContract.AUTHORITY, new MessyContacts());
        Activity a = Robolectric.buildActivity(CleanupActivity.class).setup().get();
        Thread.sleep(300);
        shadowOf(Looper.getMainLooper()).idle();
        View smart = byText(a.getWindow().getDecorView(), Loc.t("Smart select"));
        assertNotNull("the smart select button is in the header", smart);
        smart.performClick();
        shadowOf(Looper.getMainLooper()).idle();
        shoot(a, "39-cleanup-smart");
    }

    private static View byText(View root, String text) {
        if (root instanceof TextView && text.contentEquals(((TextView) root).getText())) return root;
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View v = byText(g.getChildAt(i), text);
                if (v != null) return v;
            }
        }
        return null;
    }

    private void shoot(Activity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(822, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1782, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 822, 1782);
        Bitmap bmp = Bitmap.createBitmap(822, 1782, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }

    /** An address book with the two problems the screen is for: a number saved twice, and a name with no name. */
    public static class MessyContacts extends ContentProvider {
        private static final String[][] ROWS = {
                {"أحمد سمير", "01005556666"},
                {"أحمد سمير", "01005556666"},
                {"منى عبد الله", "01001112222"},
                {"01198765432", "01198765432"},
                {"محمود النجار", "01234567890"},
                {"سارة", "01234567890"},
                {"Smsm \uD83D\uDE0A", "01009998888"},
                {"3my Samy", "01009998888"},
                {"كريم", "01277778888"},
        };

        @Override public boolean onCreate() { return true; }

        @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) {
            MatrixCursor c = new MatrixCursor(new String[]{
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER});
            if (!uri.toString().contains("/data")) return c;
            long id = 1;
            for (String[] r : ROWS) c.addRow(new Object[]{id++, r[0], r[1]});
            return c;
        }

        @Override public String getType(Uri uri) { return null; }
        @Override public Uri insert(Uri uri, ContentValues v) { return null; }
        @Override public int delete(Uri uri, String s, String[] a) { return 0; }
        @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
    }
}
