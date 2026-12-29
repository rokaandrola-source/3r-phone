package com.r3.phone;

/**
 * The card as a link: the one address the square can point at, with the card itself written into
 * the address so nothing has to be stored anywhere. Not switched on until the page is published.
 */
final class CardPage {

    /** Empty until the page is live: the square carries the contact itself until then. */
    static final String BASE = "";   // set to the 3R card page address when it is live

    static boolean live() { return !BASE.isEmpty(); }

    /**
     * The card written small enough to travel in a link: short keys, "|" between fields, "+" for a
     * space, and no escaping of the characters an address already allows.
     */
    static String payload(CardStore d) {
        StringBuilder b = new StringBuilder();
        field(b, "n", d.name);
        field(b, "p", d.number);
        field(b, "ph", d.photoUrl);
        for (String[] r : d.rows) {
            if (r[1] == null || r[1].trim().isEmpty()) continue;
            field(b, key(r[0]), r[1].trim());
        }
        return b.toString();
    }

    static String url(CardStore d) { return BASE + "#" + payload(d); }

    private static String key(String platform) {
        if ("whatsapp".equals(platform)) return "w";
        if ("facebook".equals(platform)) return "f";
        if ("telegram".equals(platform)) return "t";
        if ("instagram".equals(platform)) return "i";
        if ("linkedin".equals(platform)) return "l";
        if ("x".equals(platform)) return "x";
        if ("tiktok".equals(platform)) return "k";
        if ("snapchat".equals(platform)) return "s";
        if ("number".equals(platform)) return "m";
        return "u";
    }

    private static void field(StringBuilder b, String key, String value) {
        if (value == null || value.isEmpty()) return;
        if (b.length() > 0) b.append('|');
        b.append(key).append(':').append(esc(value));
    }

    private static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == ' ') b.append('+');
            else if (ch == '+') b.append("%2B");
            else if (ch == '|' || ch == '%' || ch == '#' || ch == '&' || ch == '?') b.append('%').append(String.format("%02X", (int) ch));
            else b.append(ch);
        }
        return b.toString();
    }
}
