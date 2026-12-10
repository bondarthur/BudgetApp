package com.bondarthur.budgetapp.export;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilderFactory;

public class XlsxTest {

    private Map<String, String> unzip(byte[] bytes) throws IOException {
        Map<String, String> entries = new HashMap<>();
        ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(bytes));
        ZipEntry e;
        while ((e = zin.getNextEntry()) != null) {
            StringBuilder sb = new StringBuilder();
            byte[] buf = new byte[4096];
            int n;
            while ((n = zin.read(buf)) > 0) sb.append(new String(buf, 0, n, "UTF-8"));
            entries.put(e.getName(), sb.toString());
            zin.closeEntry();
        }
        zin.close();
        return entries;
    }

    @Test
    public void buildsValidWorkbookWithCharts() throws Exception {
        Xlsx.Sheet summary = new Xlsx.Sheet("Summary");
        summary.addRow(Arrays.asList(Xlsx.Cell.head("BudgetApp - Summary")));
        summary.addRow(new ArrayList<Xlsx.Cell>());
        summary.addRow(Arrays.asList(Xlsx.Cell.head("Category"), Xlsx.Cell.head("Jan 2026"), Xlsx.Cell.head("Total")));
        summary.addRow(Arrays.asList(
            Xlsx.Cell.txt("Food & Nightlife").fill("F9E1DB"),
            Xlsx.Cell.moneyCell(120.5),
            Xlsx.Cell.moneyCell(300)
        ));
        summary.addRow(Arrays.asList(Xlsx.Cell.head("Total"), Xlsx.Cell.moneyCell(120.5), Xlsx.Cell.moneyCell(300)));
        summary.charts.add(new Xlsx.Chart("bar", "'Summary'!$B$3:$B$3", "'Summary'!$B$5:$B$5", 7, 0, Arrays.asList("2FA79B")));

        Xlsx.Sheet month = new Xlsx.Sheet("Jan 2026");
        month.addRow(Arrays.asList(Xlsx.Cell.head("Jan 2026")));
        month.addRow(new ArrayList<Xlsx.Cell>());
        month.addRow(Arrays.asList(Xlsx.Cell.head("Date"), Xlsx.Cell.head("Category"), Xlsx.Cell.head("Amount")));
        month.addRow(Arrays.asList(Xlsx.Cell.txt("2026-01-15"), Xlsx.Cell.txt("Food & Nightlife"), Xlsx.Cell.moneyCell(23.9)));
        month.charts.add(new Xlsx.Chart("pie", "'Jan 2026'!$A$5:$A$5", "'Jan 2026'!$B$5:$B$5", 1, 5, Arrays.asList("E8846B")));

        byte[] bytes = Xlsx.build(Arrays.asList(summary, month));
        assertTrue(bytes.length > 0);

        Map<String, String> entries = unzip(bytes);
        assertTrue(entries.containsKey("[Content_Types].xml"));
        assertTrue(entries.containsKey("_rels/.rels"));
        assertTrue(entries.containsKey("xl/workbook.xml"));
        assertTrue(entries.containsKey("xl/styles.xml"));
        assertTrue(entries.containsKey("xl/theme/theme1.xml"));
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"));
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"));
        assertTrue(entries.containsKey("xl/charts/chart1.xml"));
        assertTrue(entries.containsKey("xl/charts/chart2.xml"));
        assertTrue(entries.containsKey("xl/drawings/drawing1.xml"));

        for (Map.Entry<String, String> en : entries.entrySet()) {
            if (en.getKey().endsWith(".xml") || en.getKey().endsWith(".rels")) {
                try {
                    DocumentBuilderFactory.newInstance().newDocumentBuilder()
                        .parse(new ByteArrayInputStream(en.getValue().getBytes("UTF-8")));
                } catch (Exception ex) {
                    throw new AssertionError("Malformed XML in " + en.getKey() + ": " + ex.getMessage(), ex);
                }
            }
        }

        String workbook = entries.get("xl/workbook.xml");
        assertTrue(workbook.contains("name=\"Summary\""));
        assertTrue(workbook.contains("name=\"Jan 2026\""));

        String sheet1 = entries.get("xl/worksheets/sheet1.xml");
        assertTrue(sheet1.contains("BudgetApp - Summary"));
        assertTrue(sheet1.contains("<drawing r:id=\"rId1\"/>"));

        String chart1 = entries.get("xl/charts/chart1.xml");
        assertTrue(chart1.contains("barChart"));
        String chart2 = entries.get("xl/charts/chart2.xml");
        assertTrue(chart2.contains("pieChart"));
        assertTrue(chart2.contains("srgbClr val=\"E8846B\""));
    }

    @Test
    public void colNamesAreCorrect() throws Exception {
        Xlsx.Sheet s = new Xlsx.Sheet("T");
        List<Xlsx.Cell> row = new ArrayList<>();
        for (int i = 0; i < 28; i++) row.add(Xlsx.Cell.txt("x" + i));
        s.addRow(row);
        byte[] bytes = Xlsx.build(Arrays.asList(s));
        Map<String, String> entries = unzip(bytes);
        String sheet = entries.get("xl/worksheets/sheet1.xml");
        assertNotNull(sheet);
        assertTrue(sheet.contains("r=\"AB1\""));
        assertEquals(0, entries.get("xl/styles.xml").indexOf("<?xml"));
    }
}
