package com.r3.common;

/**
 * A phone number is a left-to-right run of digits, wherever it is written down.
 *
 * <p>In an Arabic page the "+" of an international number is a neutral character at the start of a
 * right-to-left line, so it is drawn at the other end: «201227686348+». An isolate tells the shaper
 * that this run reads left to right, so the number keeps its own order inside any sentence, in any
 * look, and the words around it still read the way the page does.</p>
 */
public final class Numbers {

    private static final char START = '\u2066';   // left-to-right isolate
    private static final char END = '\u2069';     // pop directional isolate

    private Numbers() {}

    /** The number as one left-to-right run. Safe to call twice: an already-marked number is kept. */
    public static String ltr(String number) {
        if (number == null || number.isEmpty()) return number;
        if (number.indexOf(START) >= 0) return number;
        return START + number + END;
    }

    /**
     * How a number is written on this phone: an Egyptian number as he knows it - 01xxxxxxxxx - and
     * a foreign one in its full international form with the plus in front. Anything that is not a
     * number he can recognise is left exactly as it came.
     */
    public static String display(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        if (t.isEmpty()) return t;
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            if (ch >= '0' && ch <= '9') d.append(ch);
        }
        String digits = d.toString();
        if (digits.isEmpty()) return t;
        boolean plus = t.startsWith("+");
        boolean zeroZero = t.startsWith("00");

        // Egypt, written with its country code: +20 10 0696 2478 or 0020... or 20...
        if ((plus || zeroZero || digits.length() == 12) && digits.startsWith("20") && digits.length() == 12) {
            return "0" + digits.substring(2);                       // 01006962478
        }
        if (zeroZero && digits.startsWith("0020")) {
            return "0" + digits.substring(4);
        }
        // Already the way it is dialled here.
        if (digits.length() == 11 && digits.startsWith("01")) return digits;
        // Another country: keep the plus and the code, digits only.
        if (plus) return "+" + digits;
        return t;
    }

    /** The number as it is shown: formatted for display, then kept in its own left-to-right run. */
    public static String show(String raw) {
        return ltr(display(raw));
    }

    /**
     * What leaves the app on the clipboard: digits only, so it pastes straight into WhatsApp or a
     * message. The plus stays in front of a foreign number; nothing else does.
     */
    public static String copy(String raw) {
        if (raw == null) return "";
        String shown = display(raw);
        if (shown.matches("\\+?[0-9]+")) return shown;
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch >= '0' && ch <= '9') d.append(ch);
        }
        if (d.length() == 0) return raw.trim();
        return (raw.trim().startsWith("+") ? "+" : "") + d;
    }

    /** The same for a line that is only a number with spaces or dashes around it. */
    public static String ltrTrim(String number) {
        if (number == null) return null;
        int a = 0, b = number.length();
        while (a < b && Character.isWhitespace(number.charAt(a))) a++;
        while (b > a && Character.isWhitespace(number.charAt(b - 1))) b--;
        return number.substring(0, a) + ltr(number.substring(a, b)) + number.substring(b);
    }
}
