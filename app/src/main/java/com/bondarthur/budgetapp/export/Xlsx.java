package com.bondarthur.budgetapp.export;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Minimal OOXML (.xlsx) writer with fills, bold, money formats, pie and bar charts.
 * Pure Java (no Android APIs) so it can be unit-tested on the JVM.
 */
public final class Xlsx {

    private Xlsx() {}

    public static final class Cell {
        public String text;
        public Double num;
        public String fill;
        public boolean bold;
        public boolean money;

        public static Cell txt(String t) { Cell c = new Cell(); c.text = t == null ? "" : t; return c; }
        public static Cell n(double v) { Cell c = new Cell(); c.num = v; return c; }
        public static Cell moneyCell(double v) { Cell c = new Cell(); c.num = v; c.money = true; return c; }
        public static Cell head(String t) { Cell c = txt(t); c.bold = true; return c; }
        public Cell fill(String hex) { fill = hex; return this; }
        public Cell bold() { bold = true; return this; }
    }

    public static final class Chart {
        public final String type;
        public final String catRange;
        public final String valRange;
        public final int anchorRow;
        public final int anchorCol;
        public final List<String> colors;

        public Chart(String type, String catRange, String valRange, int anchorRow, int anchorCol, List<String> colors) {
            this.type = type;
            this.catRange = catRange;
            this.valRange = valRange;
            this.anchorRow = anchorRow;
            this.anchorCol = anchorCol;
            this.colors = colors;
        }
    }

    public static final class Sheet {
        public final String name;
        public final List<List<Cell>> rows = new ArrayList<>();
        public final List<Chart> charts = new ArrayList<>();
        public Sheet(String name) { this.name = name; }
        public void addRow(List<Cell> cells) { rows.add(cells); }
    }

    public static byte[] build(List<Sheet> sheets) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bos);

        List<String> fills = new ArrayList<>();
        Map<String, Integer> fillIdx = new LinkedHashMap<>();
        List<String> xfs = new ArrayList<>();
        Map<String, Integer> xfIdx = new LinkedHashMap<>();

        StringBuilder contentTypes = new StringBuilder();
        contentTypes.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
            .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
            .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
            .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>")
            .append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
            .append("<Override PartName=\"/xl/theme/theme1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.theme+xml\"/>");

        int chartCounter = 0;
        int drawingCounter = 0;

        StringBuilder wbRels = new StringBuilder();
        wbRels.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");

        StringBuilder workbook = new StringBuilder();
        workbook.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
            .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>");

        for (int s = 0; s < sheets.size(); s++) {
            Sheet sheet = sheets.get(s);
            String sheetPath = "/xl/worksheets/sheet" + (s + 1) + ".xml";
            contentTypes.append("<Override PartName=\"").append(sheetPath)
                .append("\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
            wbRels.append("<Relationship Id=\"rId").append(s + 1)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                .append(s + 1).append(".xml\"/>");
            workbook.append("<sheet name=\"").append(esc(sheet.name)).append("\" sheetId=\"").append(s + 1)
                .append("\" r:id=\"rId").append(s + 1).append("\"/>");

            zipSheet(zip, sheet, s + 1, fillIdx, xfIdx, fills, xfs);

            if (!sheet.charts.isEmpty()) {
                drawingCounter++;
                List<String> chartTargets = new ArrayList<>();
                for (Chart ch : sheet.charts) {
                    chartCounter++;
                    String chartTarget = "../charts/chart" + chartCounter + ".xml";
                    chartTargets.add(chartTarget);
                    contentTypes.append("<Override PartName=\"/xl/charts/chart").append(chartCounter)
                        .append("\" ContentType=\"application/vnd.openxmlformats-officedocument.drawingml.chart+xml\"/>");
                    zipEntry(zip, "xl/charts/chart" + chartCounter + ".xml", chartXml(ch));
                }
                contentTypes.append("<Override PartName=\"/xl/drawings/drawing").append(drawingCounter)
                    .append("\" ContentType=\"application/vnd.openxmlformats-officedocument.drawing+xml\"/>");
                zipEntry(zip, "xl/drawings/drawing" + drawingCounter + ".xml", drawingXml(sheet.charts));
                StringBuilder dRels = new StringBuilder();
                dRels.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                    .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
                for (int ci = 0; ci < chartTargets.size(); ci++) {
                    dRels.append("<Relationship Id=\"rId").append(ci + 1)
                        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart\" Target=\"")
                        .append(chartTargets.get(ci)).append("\"/>");
                }
                dRels.append("</Relationships>");
                zipEntry(zip, "xl/drawings/_rels/drawing" + drawingCounter + ".xml.rels", dRels.toString());
                StringBuilder sheetRels = new StringBuilder();
                sheetRels.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                    .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
                    .append("<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing\" Target=\"../drawings/drawing")
                    .append(drawingCounter).append(".xml\"/></Relationships>");
                zipEntry(zip, "xl/worksheets/_rels/sheet" + (s + 1) + ".xml.rels", sheetRels.toString());
            }
        }

        workbook.append("</sheets></workbook>");
        wbRels.append("<Relationship Id=\"rId").append(sheets.size() + 1)
            .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
            .append("<Relationship Id=\"rId").append(sheets.size() + 2)
            .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme\" Target=\"theme/theme1.xml\"/>")
            .append("</Relationships>");
        contentTypes.append("</Types>");

        zipEntry(zip, "[Content_Types].xml", contentTypes.toString());
        zipEntry(zip, "_rels/.rels",
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>");
        zipEntry(zip, "xl/workbook.xml", workbook.toString());
        zipEntry(zip, "xl/_rels/workbook.xml.rels", wbRels.toString());
        zipEntry(zip, "xl/styles.xml", stylesXml(fills, xfs));
        zipEntry(zip, "xl/theme/theme1.xml", themeXml());
        zip.close();
        return bos.toByteArray();
    }

    private static void zipSheet(ZipOutputStream zip, Sheet sheet, int sheetNo,
                                 Map<String, Integer> fillIdx, Map<String, Integer> xfIdx,
                                 List<String> fills, List<String> xfs) throws IOException {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
            .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">");

        int[] widths = colWidths(sheet);
        xml.append("<cols>");
        for (int i = 0; i < widths.length; i++) {
            xml.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
                .append("\" width=\"").append(widths[i]).append("\" customWidth=\"1\"/>");
        }
        xml.append("</cols><sheetData>");

        for (int r = 0; r < sheet.rows.size(); r++) {
            List<Cell> row = sheet.rows.get(r);
            xml.append("<row r=\"").append(r + 1).append("\">");
            for (int c = 0; c < row.size(); c++) {
                Cell cell = row.get(c);
                if (cell == null || (cell.text == null && cell.num == null)) continue;
                String ref = colName(c) + (r + 1);
                int xf = styleIdx(cell, fillIdx, xfIdx, fills, xfs);
                if (cell.num != null) {
                    xml.append("<c r=\"").append(ref).append("\" s=\"").append(xf).append("\"><v>")
                        .append(formatNum(cell.num)).append("</v></c>");
                } else {
                    xml.append("<c r=\"").append(ref).append("\" t=\"inlineStr\" s=\"").append(xf)
                        .append("\"><is><t xml:space=\"preserve\">").append(esc(cell.text)).append("</t></is></c>");
                }
            }
            xml.append("</row>");
        }
        xml.append("</sheetData>")
            .append("<pageMargins left=\"0.5\" right=\"0.5\" top=\"0.6\" bottom=\"0.6\" header=\"0.3\" footer=\"0.3\"/>");
        if (!sheet.charts.isEmpty()) {
            xml.append("<drawing r:id=\"rId1\"/>");
        }
        xml.append("</worksheet>");
        zipEntry(zip, "xl/worksheets/sheet" + sheetNo + ".xml", xml.toString());
    }

    private static int[] colWidths(Sheet sheet) {
        int maxCols = 0;
        for (List<Cell> row : sheet.rows) maxCols = Math.max(maxCols, row.size());
        int[] w = new int[maxCols];
        for (List<Cell> row : sheet.rows) {
            for (int c = 0; c < row.size(); c++) {
                Cell cell = row.get(c);
                int len = 8;
                if (cell != null) {
                    if (cell.text != null) len = cell.text.length();
                    else if (cell.num != null) len = cell.money ? 12 : 9;
                }
                w[c] = Math.max(w[c], Math.min(34, len + 3));
            }
        }
        return w;
    }

    private static String colName(int c) {
        StringBuilder sb = new StringBuilder();
        c++;
        while (c > 0) {
            c--;
            sb.insert(0, (char) ('A' + c % 26));
            c /= 26;
        }
        return sb.toString();
    }

    private static String formatNum(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
        return String.valueOf(v);
    }

    private static int styleIdx(Cell cell, Map<String, Integer> fillIdx, Map<String, Integer> xfIdx,
                                List<String> fills, List<String> xfs) {
        String fillKey = cell.fill == null ? "" : cell.fill.toUpperCase();
        Integer fillId;
        if (fillKey.isEmpty()) {
            fillId = 0;
        } else {
            fillId = fillIdx.get(fillKey);
            if (fillId == null) {
                fills.add(fillKey);
                fillId = fills.size() + 1;
                fillIdx.put(fillKey, fillId);
            }
        }
        int numFmtId = cell.money ? 164 : 0;
        String key = cell.bold + "|" + fillId + "|" + numFmtId;
        Integer xf = xfIdx.get(key);
        if (xf == null) {
            xfs.add(key);
            xf = xfs.size();
            xfIdx.put(key, xf);
        }
        return xf;
    }

    private static String stylesXml(List<String> fills, List<String> xfs) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
            .append("<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"&quot;$&quot;#,##0.00\"/></numFmts>")
            .append("<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>")
            .append("<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>")
            .append("<fills count=\"").append(fills.size() + 2).append("\">")
            .append("<fill><patternFill patternType=\"none\"/></fill>")
            .append("<fill><patternFill patternType=\"gray125\"/></fill>");
        for (String hex : fills) {
            sb.append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF").append(hex)
                .append("\"/><bgColor indexed=\"64\"/></patternFill></fill>");
        }
        sb.append("</fills>")
            .append("<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>")
            .append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>")
            .append("<cellXfs count=\"").append(xfs.size() + 1).append("\">")
            .append("<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>");
        for (String key : xfs) {
            String[] parts = key.split("\\|");
            boolean bold = Boolean.parseBoolean(parts[0]);
            int fillId = Integer.parseInt(parts[1]);
            int numFmtId = Integer.parseInt(parts[2]);
            sb.append("<xf numFmtId=\"").append(numFmtId).append("\" fontId=\"").append(bold ? 1 : 0)
                .append("\" fillId=\"").append(fillId).append("\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\" applyFill=\"1\" applyFont=\"1\"/>");
        }
        sb.append("</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>");
        return sb.toString();
    }

    private static String chartXml(Chart ch) {
        boolean pie = "pie".equals(ch.type);
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<c:chartSpace xmlns:c=\"http://schemas.openxmlformats.org/drawingml/2006/chart\" ")
            .append("xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" ")
            .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
            .append("<c:roundedCorners val=\"0\"/><c:chart><c:autoTitleDeleted val=\"1\"/>")
            .append("<c:plotArea><c:layout/>");
        if (pie) {
            sb.append("<c:pieChart><c:varyColors val=\"1\"/><c:ser>")
                .append("<c:idx val=\"0\"/><c:order val=\"0\"/>");
            for (int i = 0; i < ch.colors.size(); i++) {
                sb.append("<c:dPt><c:idx val=\"").append(i).append("\"/><c:bubble3D val=\"0\"/>")
                    .append("<c:spPr><a:solidFill><a:srgbClr val=\"").append(ch.colors.get(i))
                    .append("\"/></a:solidFill><a:ln><a:noFill/></a:ln></c:spPr></c:dPt>");
            }
            sb.append("<c:cat><c:strRef><c:f>").append(esc(ch.catRange)).append("</c:f></c:strRef></c:cat>")
                .append("<c:val><c:numRef><c:f>").append(esc(ch.valRange)).append("</c:f></c:numRef></c:val>")
                .append("</c:ser><c:firstSliceAng val=\"0\"/></c:pieChart>");
        } else {
            sb.append("<c:barChart><c:barDir val=\"col\"/><c:grouping val=\"clustered\"/><c:varyColors val=\"0\"/><c:ser>")
                .append("<c:idx val=\"0\"/><c:order val=\"0\"/>")
                .append("<c:spPr><a:solidFill><a:srgbClr val=\"").append(ch.colors.get(0)).append("\"/></a:solidFill></c:spPr>")
                .append("<c:cat><c:strRef><c:f>").append(esc(ch.catRange)).append("</c:f></c:strRef></c:cat>")
                .append("<c:val><c:numRef><c:f>").append(esc(ch.valRange)).append("</c:f></c:numRef></c:val>")
                .append("</c:ser><c:gapWidth val=\"60\"/><c:axId val=\"111111111\"/><c:axId val=\"222222222\"/></c:barChart>")
                .append("<c:catAx><c:axId val=\"111111111\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling>")
                .append("<c:delete val=\"0\"/><c:axPos val=\"b\"/><c:crossAx val=\"222222222\"/></c:catAx>")
                .append("<c:valAx><c:axId val=\"222222222\"/><c:scaling><c:orientation val=\"minMax\"/></c:scaling>")
                .append("<c:delete val=\"0\"/><c:axPos val=\"l\"/><c:crossAx val=\"111111111\"/></c:valAx>");
        }
        sb.append("</c:plotArea><c:legend><c:legendPos val=\"").append(pie ? "r" : "b")
            .append("\"/><c:overlay val=\"0\"/></c:legend><c:plotVisOnly val=\"1\"/></c:chart></c:chartSpace>");
        return sb.toString();
    }

    private static String drawingXml(List<Chart> charts) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<xdr:wsDr xmlns:xdr=\"http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing\" ")
            .append("xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\">");
        for (int i = 0; i < charts.size(); i++) {
            Chart ch = charts.get(i);
            int fromCol = ch.anchorCol;
            int fromRow = ch.anchorRow;
            int toCol = fromCol + 8;
            int toRow = fromRow + 14;
            sb.append("<xdr:twoCellAnchor><xdr:from><xdr:col>").append(fromCol)
                .append("</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>").append(fromRow)
                .append("</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from>")
                .append("<xdr:to><xdr:col>").append(toCol).append("</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>")
                .append(toRow).append("</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to>")
                .append("<xdr:graphicFrame macro=\"\"><xdr:nvGraphicFramePr>")
                .append("<xdr:cNvPr id=\"").append(i + 2).append("\" name=\"Chart ").append(i + 1).append("\"/>")
                .append("<xdr:cNvGraphicFramePr/></xdr:nvGraphicFramePr>")
                .append("<xdr:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/></xdr:xfrm>")
                .append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/chart\">")
                .append("<c:chart xmlns:c=\"http://schemas.openxmlformats.org/drawingml/2006/chart\" ")
                .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" r:id=\"rId")
                .append(i + 1).append("\"/></a:graphicData></a:graphic></xdr:graphicFrame>")
                .append("<xdr:clientData/></xdr:twoCellAnchor>");
        }
        sb.append("</xdr:wsDr>");
        return sb.toString();
    }

    private static String themeXml() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<a:theme xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" name=\"BudgetApp\">"
            + "<a:themeElements><a:clrScheme name=\"Office\"><a:dk1><a:sysClr val=\"windowText\" lastClr=\"000000\"/></a:dk1>"
            + "<a:lt1><a:sysClr val=\"window\" lastClr=\"FFFFFF\"/></a:lt1><a:dk2><a:srgbClr val=\"44546A\"/></a:dk2>"
            + "<a:lt2><a:srgbClr val=\"E7E6E6\"/></a:lt2><a:accent1><a:srgbClr val=\"2FA79B\"/></a:accent1>"
            + "<a:accent2><a:srgbClr val=\"E8846B\"/></a:accent2><a:accent3><a:srgbClr val=\"F2B950\"/></a:accent3>"
            + "<a:accent4><a:srgbClr val=\"86B878\"/></a:accent4><a:accent5><a:srgbClr val=\"6D9BD1\"/></a:accent5>"
            + "<a:accent6><a:srgbClr val=\"9A8FD0\"/></a:accent6><a:hlink><a:srgbClr val=\"0563C1\"/></a:hlink>"
            + "<a:folHlink><a:srgbClr val=\"954F72\"/></a:folHlink></a:clrScheme>"
            + "<a:fontScheme name=\"Office\"><a:majorFont><a:latin typeface=\"Calibri Light\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:majorFont>"
            + "<a:minorFont><a:latin typeface=\"Calibri\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:minorFont></a:fontScheme>"
            + "<a:fmtScheme name=\"Office\"><a:fillStyleLst><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill>"
            + "<a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:fillStyleLst>"
            + "<a:lnStyleLst><a:ln><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln>"
            + "<a:ln><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln>"
            + "<a:ln><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln></a:lnStyleLst>"
            + "<a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle>"
            + "<a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst>"
            + "<a:bgFillStyleLst><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill>"
            + "<a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill>"
            + "<a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme>"
            + "</a:themeElements></a:theme>";
    }

    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default:
                    if (ch < 0x20) sb.append(' ');
                    else sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static void zipEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
