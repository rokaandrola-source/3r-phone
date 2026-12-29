package com.r3.phone;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertTrue;

/**
 * Every word the update dialog shows has to exist in Arabic. The notes for the last versions were
 * written in English only, and a few were stored with the Arabic text as the key, so an Arabic
 * phone read them in English. This walks the dialog's own strings and fails on any that is missing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class WhatsNewArabicTest {

    @Test public void everyNoteIsTranslated() throws Exception {
        String src = read(new File("src/main/java/com/r3/phone/WhatsNew.java"));
        List<String> keys = new ArrayList<>();
        Matcher m = Pattern.compile("Loc\\.t\\(\"((?:[^\"\\\\]|\\\\.)*)\"\\)").matcher(src);
        while (m.find()) keys.add(unescape(m.group(1)));
        assertTrue("the dialog was found", keys.size() > 20);

        List<String> missing = new ArrayList<>();
        for (String k : keys) {
            String ar = com.r3.common.Loc.ar(k);
            if (ar == null || ar.equals(k)) missing.add(k);
        }
        System.out.println("WHATSNEW keys=" + keys.size() + " untranslated=" + missing.size());
        assertTrue("these update notes have no Arabic: " + missing, missing.isEmpty());
    }

    @Test public void everyNoteIsTranslatedToEgyptianToo() throws Exception {
        String src = read(new File("src/main/java/com/r3/phone/WhatsNew.java"));
        Matcher m = Pattern.compile("Loc\\.t\\(\"((?:[^\"\\\\]|\\\\.)*)\"\\)").matcher(src);
        List<String> missing = new ArrayList<>();
        while (m.find()) {
            String k = unescape(m.group(1));
            String eg = com.r3.common.Loc.eg(k);
            if (eg == null || eg.equals(k)) missing.add(k);
        }
        assertTrue("these update notes have no Egyptian Arabic: " + missing, missing.isEmpty());
    }

    private static String read(File f) throws IOException {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    private static String unescape(String s) {
        return s.replace("\\\"", "\"").replace("\\n", "\n");
    }
}
