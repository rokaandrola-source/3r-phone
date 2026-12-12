package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** Selection, copy and paste on the dialer's number field. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class DialFieldTest {

    private Context ctx;
    private DialField f;
    private ClipboardManager cm;

    @Before public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        f = new DialField(ctx);
        cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
        clip("");
    }

    private void clip(String s) { cm.setPrimaryClip(ClipData.newPlainText("number", s)); }

    private String clipText() {
        return cm.getPrimaryClip().getItemAt(0).coerceToText(ctx).toString();
    }

    private boolean paste() { return f.onTextContextMenuItem(android.R.id.paste); }

    private boolean copy() { return f.onTextContextMenuItem(android.R.id.copy); }

    @Test public void pastesAPlainNumber() {
        clip("01002846010");
        assertTrue(paste());
        assertEquals("01002846010", f.getText().toString());
    }

    @Test public void keepsThePlusAndDropsSpaces() {
        clip("+20 100 696 2478");
        paste();
        assertEquals("+201006962478", f.getText().toString());
        assertEquals("+201006962478".length(), f.getSelectionStart());
    }

    @Test public void convertsArabicIndicDigits() {
        clip("\u0660\u0661\u0660\u0660\u0662\u0668\u0664\u0666\u0660\u0661\u0660");   // ٠١٠٠٢٨٤٦٠١٠
        paste();
        assertEquals("01002846010", f.getText().toString());
    }

    @Test public void convertsPersianDigits() {
        clip("\u06F0\u06F1\u06F2\u06F3");                                              // ۰۱۲۳
        paste();
        assertEquals("0123", f.getText().toString());
    }

    @Test public void capsAVeryLongNumber() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 60; i++) b.append((char) ('0' + (i % 10)));
        clip(b.toString());
        paste();
        assertEquals(DialField.MAX_CHARS, f.getText().toString().length());
    }

    @Test public void pasteReplacesTheSelection() {
        f.setText("01002846010");
        f.setSelection(0, 3);
        clip("011");
        paste();
        assertEquals("01102846010", f.getText().toString());
        assertEquals(3, f.getSelectionStart());
    }

    @Test public void pasteInsertsAtTheCaret() {
        f.setText("0100");
        f.setSelection(4);
        clip("+20");
        paste();
        assertEquals("0100+20", f.getText().toString());
    }

    @Test public void pasteOnAnEmptyFieldWorks() {
        clip("01015599581");
        paste();
        assertEquals("01015599581", f.getText().toString());
    }

    @Test public void copyTakesTheSelectedPart() {
        f.setText("+201006962478");
        f.setSelection(0, 3);                       // "+20"
        assertTrue(copy());
        assertEquals("+20", clipText());
        assertEquals("+201006962478", f.getText().toString());
    }

    @Test public void selectAllThenCopyTakesTheWholeNumber() {
        f.setText("01002846010");
        f.onTextContextMenuItem(android.R.id.selectAll);
        assertEquals(0, Math.min(f.getSelectionStart(), f.getSelectionEnd()));
        assertEquals(11, Math.max(f.getSelectionStart(), f.getSelectionEnd()));
        assertTrue(copy());
        assertEquals("01002846010", clipText());
    }

    @Test public void pastingTextWithNoNumberLeavesTheFieldAlone() {
        f.setText("0100");
        f.setSelection(4);
        clip("hello there");
        paste();
        assertEquals("0100", f.getText().toString());
    }

    /** A tap anywhere in the number moves the caret there (the field is a real input field, not a label). */
    @Test public void tapMovesTheCaret() {
        f.setText("01002846010");
        layout();
        tap(6);
        int nearStart = f.getSelectionStart();
        tap(790);
        int nearEnd = f.getSelectionStart();
        assertTrue("tap near the start should land early, was " + nearStart, nearStart <= 2);
        assertTrue("tap near the end should land late, was " + nearEnd, nearEnd >= 9);
    }

    /**
     * The field is a real editable with a caret: focusable in touch mode so the framework runs its own
     * selection and Copy/Paste toolbar, and with no input connection so no keyboard can ever open.
     */
    @Test public void theFieldIsARealEditableWithNoKeyboard() {
        assertTrue(f.isFocusableInTouchMode());
        assertTrue(f.getText() instanceof android.text.Editable);
        assertNull("an input method must never attach to the number field",
                f.onCreateInputConnection(new android.view.inputmethod.EditorInfo()));
        assertFalse(f.getShowSoftInputOnFocus());
    }

    private void layout() {
        if (f.getParent() == null) {
            android.widget.FrameLayout host = new android.widget.FrameLayout(ctx);
            host.addView(f, new android.widget.FrameLayout.LayoutParams(800, 120));
            host.measure(android.view.View.MeasureSpec.makeMeasureSpec(800, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(120, android.view.View.MeasureSpec.EXACTLY));
            host.layout(0, 0, 800, 120);
        }
        f.setTextSize(34);
        f.measure(android.view.View.MeasureSpec.makeMeasureSpec(800, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(120, android.view.View.MeasureSpec.EXACTLY));
        f.layout(0, 0, 800, 120);
    }

    private void tap(float x) {
        long t = android.os.SystemClock.uptimeMillis();
        android.view.MotionEvent down = android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_DOWN, x, 60, 0);
        android.view.MotionEvent up = android.view.MotionEvent.obtain(t, t + 40, android.view.MotionEvent.ACTION_UP, x, 60, 0);
        f.dispatchTouchEvent(down);
        f.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
    }

    /** The case Mohamed described: type a service code like *123#, then paste a number after it. */
    @Test public void serviceCodeThenPastedNumber() throws Exception {
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        java.lang.reflect.Field ff = DialerActivity.class.getDeclaredField("display");
        ff.setAccessible(true);
        EditText display = (EditText) ff.get(a);
        java.lang.reflect.Method type = DialerActivity.class.getDeclaredMethod("typeKey", String.class);
        type.setAccessible(true);
        for (String k : new String[]{"*", "1", "2", "3", "#"}) type.invoke(a, k);
        assertEquals("*123#", display.getText().toString());
        assertEquals(5, display.getSelectionStart());
        clip("01002846010");
        assertTrue(display.onTextContextMenuItem(android.R.id.paste));
        assertEquals("*123#01002846010", display.getText().toString());
        assertEquals(16, display.getSelectionStart());
    }

    /** End to end through the real dialer: type a few digits, then paste the rest from the clipboard. */
    @Test public void pasteLandsInTheDialerField() throws Exception {
        ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
        DialerActivity a = ctl.get();
        java.lang.reflect.Field ff = DialerActivity.class.getDeclaredField("display");
        ff.setAccessible(true);
        EditText display = (EditText) ff.get(a);
        java.lang.reflect.Method type = DialerActivity.class.getDeclaredMethod("typeKey", String.class);
        type.setAccessible(true);
        type.invoke(a, "010");
        assertEquals("010", display.getText().toString());
        clip("+20 100 696 2478");
        display.onTextContextMenuItem(android.R.id.paste);
        assertEquals("010+201006962478", display.getText().toString());
        display.setSelection(0, 3);
        assertTrue(display.onTextContextMenuItem(android.R.id.copy));
        assertEquals("010", clipText());
        assertFalse(display.getText().toString().isEmpty());
    }
}
