package com.r3.phone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.view.MotionEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;

/**
 * The number on the dialpad. It is a text field only so a cursor can sit between the digits; it is
 * never focusable and it hands out no input connection, so no keyboard can attach to it at all.
 * Hiding a keyboard that was already asked to open would leave the same trap for the next build, so
 * this one makes sure nothing ever asks.
 */
final class DialField extends EditText {

    private final Paint caret = new Paint(Paint.ANTI_ALIAS_FLAG);

    DialField(Context c) {
        super(c);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setShowSoftInputOnFocus(false);
    }

    /** The structural part: an input method has nothing here to connect to. */
    @Override public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        return null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN && getLayout() != null) {
            int x = (int) e.getX() - getTotalPaddingLeft() + getScrollX();
            int y = (int) e.getY() - getTotalPaddingTop() + getScrollY();
            int line = getLayout().getLineForVertical(y);
            int off = getLayout().getOffsetForHorizontal(line, x);
            setSelection(Math.max(0, Math.min(off, getText().length())));
            invalidate();
        }
        return true;
    }

    void setCaret(int color, int widthPx) {
        caret.setColor(color);
        caret.setStrokeWidth(widthPx);
        invalidate();
    }

    /** Without focus the framework draws no cursor, so this one is drawn here. */
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        Layout l = getLayout();
        if (l == null || caret.getStrokeWidth() <= 0 || l.getText() == null) return;
        int off = getSelectionStart();
        if (off < 0) off = getText().length();
        off = Math.max(0, Math.min(off, l.getText().length()));
        float x = getTotalPaddingLeft() + l.getPrimaryHorizontal(off);
        float top = getTotalPaddingTop()
                + (getHeight() - getTotalPaddingTop() - getTotalPaddingBottom() - l.getHeight()) / 2f;
        c.drawRect(x, top, x + Math.max(2f, caret.getStrokeWidth()), top + l.getHeight(), caret);
    }
}
