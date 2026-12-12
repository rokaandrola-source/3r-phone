package com.r3.phone;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;

/**
 * The number field on the dialer. No input method can ever attach to it (see onCreateInputConnection),
 * so the on-screen keypad is the only way to type, and the caret is drawn here because the field is
 * drawn without the framework cursor.
 *
 * <p>Selection, copy and paste are the framework's own: a long press starts the system text selection
 * with its floating toolbar (Copy / Paste / Select all), and paste is the system clipboard path, only
 * normalised to what a phone number can contain.</p>
 */
final class DialField extends EditText {

    /** Longest number this field will hold, so a pasted block of text cannot run away with it. */
    static final int MAX_CHARS = 30;

    private final Paint caret = new Paint(Paint.ANTI_ALIAS_FLAG);

    DialField(Context c) {
        super(c);
        // Focusable in touch mode only so the framework will run its own selection and its Copy/Paste
        // toolbar. An input connection is never created, so no keyboard can open on it.
        setFocusable(true);
        setFocusableInTouchMode(true);
        setShowSoftInputOnFocus(false);
    }

    /** The structural part: an input method has nothing here to connect to. */
    @Override public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
        return null;
    }

    /**
     * Paste through the system clipboard, then keep only what a number can hold: ASCII digits plus
     * + * #. Arabic-Indic and Persian digits are converted, spaces, dashes and brackets are dropped,
     * so a number copied out of a message or a web page still dials.
     */
    @Override public boolean onTextContextMenuItem(int id) {
        if (id == android.R.id.paste) {
            CharSequence raw = clipboardText();
            if (raw == null) return super.onTextContextMenuItem(id);
            String clean = sanitize(raw.toString());
            if (clean.isEmpty()) return true;
            int s = getSelectionStart(), e = getSelectionEnd();
            if (s < 0) s = getText().length();
            if (e < 0) e = s;
            if (s > e) { int t = s; s = e; e = t; }
            s = Math.max(0, Math.min(s, getText().length()));
            e = Math.max(s, Math.min(e, getText().length()));
            getText().replace(s, e, clean);
            setSelection(Math.min(getText().length(), s + clean.length()));
            return true;
        }
        return super.onTextContextMenuItem(id);
    }

    /** Digits (ASCII, Arabic-Indic or Persian) and + * # only, capped at {@link #MAX_CHARS}. */
    static String sanitize(String raw) {
        if (raw == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < raw.length() && b.length() < MAX_CHARS; i++) {
            char ch = raw.charAt(i);
            if (ch >= '\u0660' && ch <= '\u0669') ch = (char) ('0' + (ch - '\u0660'));       // ٠-٩
            else if (ch >= '\u06F0' && ch <= '\u06F9') ch = (char) ('0' + (ch - '\u06F0'));  // ۰-۹
            if ((ch >= '0' && ch <= '9') || ch == '+' || ch == '*' || ch == '#') b.append(ch);
        }
        return b.toString();
    }

    private CharSequence clipboardText() {
        try {
            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) return null;
            ClipData cd = cm.getPrimaryClip();
            if (cd == null || cd.getItemCount() == 0) return null;
            return cd.getItemAt(0).coerceToText(getContext());
        } catch (Exception e) {
            return null;
        }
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
        if (getSelectionStart() != getSelectionEnd()) return;      // a selection is showing: no caret on top of it
        int off = getSelectionStart();
        if (off < 0) off = getText().length();
        off = Math.max(0, Math.min(off, l.getText().length()));
        float x = getTotalPaddingLeft() + l.getPrimaryHorizontal(off);
        float top = getTotalPaddingTop()
                + (getHeight() - getTotalPaddingTop() - getTotalPaddingBottom() - l.getHeight()) / 2f;
        c.drawRect(x, top, x + Math.max(2f, caret.getStrokeWidth()), top + l.getHeight(), caret);
    }
}
