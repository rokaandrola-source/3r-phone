package com.r3.phone;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The Excel file is a real one: the parts Excel needs, with the names and the log inside. */
public class XlsxTest {

    private static Map<String, String> unzip(byte[] bytes) throws Exception {
        Map<String, String> parts = new HashMap<>();
        ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(bytes));
        ZipEntry e;
        while ((e = z.getNextEntry()) != null) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = z.read(buf)) > 0) bo.write(buf, 0, n);
            parts.put(e.getName(), bo.toString("UTF-8"));
        }
        z.close();
        return parts;
    }

    @Test public void twoSheetsWithTheRowsInside() throws Exception {
        List<String[]> names = new ArrayList<>();
        names.add(new String[]{"أبو ركان", "01002846010"});
        names.add(new String[]{"Mona & Ali <home>", "01001112222"});

        List<String[]> calls = new ArrayList<>();
        calls.add(new String[]{"أبو ركان", "01002846010", "واردة", "2026-12-28 17:10", "1:07"});

        List<Xlsx.Sheet> sheets = Arrays.asList(
                new Xlsx.Sheet("الأسماء", new String[]{"الاسم", "الرقم"}, names),
                new Xlsx.Sheet("المكالمات", new String[]{"الاسم", "الرقم", "النوع", "الوقت", "المدة"}, calls));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Xlsx.write(out, sheets);
        byte[] bytes = out.toByteArray();
        assertTrue("the file has to be a zip", bytes.length > 500 && bytes[0] == 'P' && bytes[1] == 'K');

        Map<String, String> parts = unzip(bytes);
        for (String part : new String[]{"[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml",
                "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml"}) {
            assertNotNull(part + " is missing", parts.get(part));
        }
        String wb = parts.get("xl/workbook.xml");
        assertTrue(wb.contains("name=\"الأسماء\""));
        assertTrue(wb.contains("name=\"المكالمات\""));

        String s1 = parts.get("xl/worksheets/sheet1.xml");
        assertTrue("right to left", s1.contains("rightToLeft=\"1\""));
        assertTrue(s1.contains("أبو ركان"));
        assertTrue("the ampersand and the brackets are escaped, not broken", s1.contains("Mona &amp; Ali &lt;home&gt;"));
        assertTrue("the header row is the bold style", s1.contains("<c r=\"A1\" t=\"inlineStr\" s=\"1\">"));

        String s2 = parts.get("xl/worksheets/sheet2.xml");
        assertTrue(s2.contains("1:07"));
        assertEquals(5, count(s2, "<c r=") - 5);   // five columns in the header row and five in the data row

        // A real file on disk, so a spreadsheet program can be pointed at it.
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "3r-phone.xlsx"));
        fo.write(bytes);
        fo.close();
    }

    private static int count(String s, String needle) {
        int n = 0, i = 0;
        while ((i = s.indexOf(needle, i)) >= 0) { n++; i += needle.length(); }
        return n;
    }
}
