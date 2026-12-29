package com.r3.phone;

import com.r3.common.G;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What someone means when they type a sentence into the log's search box.
 *
 * <p>«كلمت مين امبارح» is not a name, so matching it against the rows finds nothing. The words are
 * split instead: a day («امبارح», «today»), a kind of call («مكالمات»), and whatever is left is the
 * person. Whatever is left is then matched the old way - a name inside a name, or the digits of a
 * number.</p>
 */
final class PlainSearch {

    /** Words that say what happened, not who: they never match a name. */
    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "كلمت", "كلم", "كلمه", "كلمتها", "كلمتني", "مين", "مكالمات", "مكالمة", "اتصالات", "اتصال",
            "اتصلت", "اتصل", "من", "مع", "في", "على", "النهاردة", "النهارده", "امبارح", "امبارحه",
            "امس", "الاسبوع", "أسبوع", "الشهر", "شهر", "الصبح", "بعد", "قبل", "و", "يا", "هو", "هي",
            "called", "call", "calls", "who", "did", "i", "with", "to", "from", "today", "yesterday",
            "the", "a", "an", "week", "month", "last", "this"));

    private static final Set<String> TODAY = new HashSet<>(Arrays.asList("النهاردة", "النهارده", "today"));
    private static final Set<String> YESTERDAY = new HashSet<>(Arrays.asList("امبارح", "امبارحه", "امس", "yesterday"));
    private static final Set<String> WEEK = new HashSet<>(Arrays.asList("الاسبوع", "أسبوع", "week"));
    private static final Set<String> MONTH = new HashSet<>(Arrays.asList("الشهر", "شهر", "month"));

    /** null = no day asked for; otherwise {from, to} in millis. */
    final long[] day;
    /** The words that name a person; empty means "anyone". */
    final List<String> who;

    private PlainSearch(long[] day, List<String> who) {
        this.day = day;
        this.who = who;
    }

    static PlainSearch parse(String q) {
        String text = q == null ? "" : q.trim().toLowerCase();
        long[] day = null;
        long today = Stats.dayStart(System.currentTimeMillis());
        long dayMs = 24L * 3600L * 1000L;
        List<String> who = new ArrayList<>();
        for (String w : text.split("[\\s،,.؟?!]+")) {
            if (w.isEmpty()) continue;
            if (TODAY.contains(w)) { day = new long[]{today, today + dayMs}; continue; }
            if (YESTERDAY.contains(w)) { day = new long[]{today - dayMs, today}; continue; }
            if (WEEK.contains(w)) { day = new long[]{today - 6 * dayMs, today + dayMs}; continue; }
            if (MONTH.contains(w)) { day = new long[]{today - 29 * dayMs, today + dayMs}; continue; }
            if (STOP.contains(w)) continue;
            who.add(w);
        }
        return new PlainSearch(day, who);
    }

    /** Whether this row is inside the day the sentence asked for. */
    boolean dayOk(long date) {
        return day == null || (date >= day[0] && date < day[1]);
    }

    /** Whether the sentence named this row, by name or by digits. */
    boolean whoOk(String name, String number) {
        if (who.isEmpty()) return true;
        for (String w : who) if (hit(name, number, w)) return true;
        return false;
    }

    /** Reproduces the old matching for the before/after renders only. */
    static boolean OLD = false;

    /**
     * One rule for every search, with no branching: the words typed are matched against the name,
     * and against the number only when the word itself is digits. «gom3» is a name - it is never
     * read as the number 3 - so it finds Gom3a and nothing else. «0100» is a number and finds the
     * numbers that contain it.
     */
    static boolean hit(String name, String number, String word) {
        String w = word == null ? "" : word.trim().toLowerCase();
        if (w.isEmpty()) return true;
        String n = name == null ? "" : name.toLowerCase();
        if (n.contains(w)) return true;
        String d = w.replaceAll("[^0-9]", "");
        String nd = number == null ? "" : number.replaceAll("[^0-9]", "");
        if (OLD) return !d.isEmpty() && nd.contains(d);
        if (d.isEmpty() || d.length() != w.length()) return false;   // letters in it: a name, not a number
        return nd.contains(d);
    }

    /** True when the sentence asked for a day or a person at all. */
    boolean narrows() { return day != null || !who.isEmpty(); }

    /** The words left for the person, as one string for the address book search. */
    String person() {
        StringBuilder b = new StringBuilder();
        for (String w : who) { if (b.length() > 0) b.append(' '); b.append(w); }
        return b.toString();
    }

    static String key(String number) { return G.key(number); }
}
