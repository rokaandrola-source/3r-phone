package com.r3.phone;

import java.io.OutputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * A real .xlsx with no library behind it: the handful of OOXML parts Excel insists on, zipped.
 *
 * <p>Every cell is an inline string, so there is no shared-string table to keep in step, and the
 * sheet is marked right-to-left so the Arabic columns start where the reader expects. The header row
 * is the second cell style: bold. That is the whole format.</p>
 */
final class Xlsx {

    static final class Sheet {
        final String name;
        final String[] head;
        final List<String[]> rows;

        Sheet(String name, String[] head, List<String[]> rows) {
            this.name = name;
            this.head = head;
            this.rows = rows;
        }
    }

    private static final String STYLES =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
            + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
            + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>"
            + "<fill><patternFill patternType=\"gray125\"/></fill></fills>"
            + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
            + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
            + "<cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
            + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/></cellXfs>"
            + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
            + "</styleSheet>";

    private Xlsx() {}

    static void write(OutputStream out, List<Sheet> sheets) throws Exception {
        ZipOutputStream z = new ZipOutputStream(out);

        StringBuilder types = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
                .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
                .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
                .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
                .append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        for (int i = 1; i <= sheets.size(); i++) {
            types.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
                    .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        types.append("</Types>");
        put(z, "[Content_Types].xml", types.toString());

        put(z, "_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>");

        StringBuilder wb = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
                .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");
        StringBuilder rels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 1; i <= sheets.size(); i++) {
            wb.append("<sheet name=\"").append(esc(sheets.get(i - 1).name)).append("\" sheetId=\"").append(i)
                    .append("\" r:id=\"rId").append(i).append("\"/>");
            rels.append("<Relationship Id=\"rId").append(i)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                    .append(i).append(".xml\"/>");
        }
        wb.append("</sheets></workbook>");
        rels.append("<Relationship Id=\"rId").append(sheets.size() + 1)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
                .append("</Relationships>");
        put(z, "xl/workbook.xml", wb.toString());
        put(z, "xl/_rels/workbook.xml.rels", rels.toString());
        put(z, "xl/styles.xml", STYLES);

        for (int i = 0; i < sheets.size(); i++) {
            put(z, "xl/worksheets/sheet" + (i + 1) + ".xml", sheet(sheets.get(i)));
        }
        z.finish();
        z.flush();
    }

    private static String sheet(Sheet s) {
        StringBuilder b = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
                .append("<sheetViews><sheetView rightToLeft=\"1\" workbookViewId=\"0\">")
                .append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
                .append("</sheetView></sheetViews>");
        cols(b, s);
        b.append("<sheetData>");
        row(b, 1, s.head, true);
        int r = 2;
        for (String[] line : s.rows) row(b, r++, line, false);
        b.append("</sheetData></worksheet>");
        return b.toString();
    }

    /** Column widths from the widest cell in each column, so a number or a date is never cut off. */
    private static void cols(StringBuilder b, Sheet s) {
        int width = s.head == null ? 0 : s.head.length;
        for (String[] r : s.rows) width = Math.max(width, r.length);
        if (width == 0) return;
        b.append("<cols>");
        for (int i = 0; i < width; i++) {
            int chars = s.head != null && i < s.head.length ? len(s.head[i]) : 0;
            for (String[] r : s.rows) if (i < r.length) chars = Math.max(chars, len(r[i]));
            int w = Math.max(10, Math.min(42, chars + 3));
            b.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
                    .append("\" width=\"").append(w).append("\" customWidth=\"1\"/>");
        }
        b.append("</cols>");
    }

    private static int len(String s) { return s == null ? 0 : s.length(); }

    private static void row(StringBuilder b, int r, String[] cells, boolean bold) {
        b.append("<row r=\"").append(r).append("\">");
        for (int i = 0; i < cells.length; i++) {
            String v = cells[i] == null ? "" : cells[i];
            b.append("<c r=\"").append(col(i)).append(r).append("\" t=\"inlineStr\"")
                    .append(bold ? " s=\"1\"" : "").append("><is><t xml:space=\"preserve\">")
                    .append(esc(v)).append("</t></is></c>");
        }
        b.append("</row>");
    }

    /** 0 -> A, 25 -> Z, 26 -> AA. */
    private static String col(int i) {
        StringBuilder s = new StringBuilder();
        int n = i;
        while (true) {
            s.insert(0, (char) ('A' + (n % 26)));
            n = n / 26 - 1;
            if (n < 0) break;
        }
        return s.toString();
    }

    private static String esc(String s) {
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&': b.append("&amp;"); break;
                case '<': b.append("&lt;"); break;
                case '>': b.append("&gt;"); break;
                case '"': b.append("&quot;"); break;
                case '\'': b.append("&apos;"); break;
                default:
                    // Control characters are not allowed in XML at all.
                    if (ch < 0x20 && ch != '\n' && ch != '\t') b.append(' ');
                    else b.append(ch);
            }
        }
        return b.toString();
    }

    private static void put(ZipOutputStream z, String name, String body) throws Exception {
        z.putNextEntry(new ZipEntry(name));
        z.write(body.getBytes("UTF-8"));
        z.closeEntry();
    }
}
