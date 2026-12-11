package com.bondarthur.budgetapp.export

import com.bondarthur.budgetapp.data.Category
import com.bondarthur.budgetapp.data.Deposit
import com.bondarthur.budgetapp.data.Expense
import com.bondarthur.budgetapp.data.Pot
import com.bondarthur.budgetapp.data.Recurring
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object Export {

    private val palette = listOf(
        0xFFFF6B57, 0xFF00C2A8, 0xFFFFB300, 0xFF7CCB4F, 0xFF9C6BFF,
        0xFF2979FF, 0xFFFF5C8A, 0xFFFF8A3C, 0xFF00B0FF, 0xFFD44BFB
    )

    private val monthFmt = DateTimeFormatter.ofPattern("MMM yyyy")
    private val dayFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private fun catHex(i: Int): String = String.format("%06X", palette[((i % palette.size) + palette.size) % palette.size] and 0xFFFFFF)

    private fun lightHex(i: Int): String {
        val c = palette[((i % palette.size) + palette.size) % palette.size]
        fun blend(sh: Int): Int {
            val v = (c shr (sh * 8)) and 0xFF
            val b = v + ((255 - v) * 0.72).toInt()
            return b.toInt().coerceAtMost(255)
        }
        return String.format("%02X%02X%02X", blend(2), blend(1), blend(0))
    }

    private fun tsToMonth(ts: Long): YearMonth =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate().let { YearMonth.of(it.year, it.monthValue) }

    private fun tsToDate(ts: Long): String =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate().format(dayFmt)

    private fun ref(sheet: String, range: String): String = "'${sheet.replace("'", "''")}'!$range"

    fun build(
        categories: List<Category>,
        expenses: List<Expense>,
        recurring: List<Recurring>,
        deposits: List<Deposit>,
        pots: List<Pot>
    ): List<Xlsx.Sheet> {
        val sheets = mutableListOf<Xlsx.Sheet>()

        val catById = categories.associateBy { it.id }
        val months = (expenses.map { tsToMonth(it.ts) } + deposits.map { tsToMonth(it.ts) }).distinct().sorted()
        val summary = Xlsx.Sheet("Summary")
        summary.addRow(listOf(Xlsx.Cell.head("BudgetApp — Summary")))
        summary.addRow(emptyList())
        val header = mutableListOf<Xlsx.Cell>(Xlsx.Cell.head("Category"))
        months.forEach { header.add(Xlsx.Cell.head(it.format(monthFmt))) }
        header.add(Xlsx.Cell.head("Total"))
        summary.addRow(header)

        val monthTotals = months.map { m -> expenses.filter { tsToMonth(it.ts) == m }.sumOf { it.amount } }
        categories.forEach { cat ->
            val row = mutableListOf<Xlsx.Cell>(Xlsx.Cell.txt(cat.name).fill(lightHex(cat.colorIndex)))
            months.forEach { m ->
                row.add(Xlsx.Cell.moneyCell(expenses.filter { it.categoryId == cat.id && tsToMonth(it.ts) == m }.sumOf { it.amount }))
            }
            row.add(Xlsx.Cell.moneyCell(expenses.filter { it.categoryId == cat.id }.sumOf { it.amount }))
            summary.addRow(row)
        }
        val totalRow = mutableListOf<Xlsx.Cell>(Xlsx.Cell.head("Total"))
        monthTotals.forEach { totalRow.add(Xlsx.Cell.moneyCell(it).bold()) }
        totalRow.add(Xlsx.Cell.moneyCell(expenses.sumOf { it.amount }))
        val totalIdx = summary.rows.size + 1
        summary.addRow(totalRow)

        if (months.isNotEmpty()) {
            val lastCol = colLetter(months.size)
            val totalColLetter = colLetter(months.size + 1)
            summary.charts.add(
                Xlsx.Chart(
                    "bar",
                    ref("Summary", "\$B\$3:\$${lastCol}\$3"),
                    ref("Summary", "\$B\$$totalIdx:\$${totalColLetter}\$$totalIdx"),
                    totalIdx + 2, 0, listOf("2FA79B")
                )
            )
        }
        sheets.add(summary)

        val monthsWithExpenses = expenses.map { tsToMonth(it.ts) }.distinct().sorted()
        monthsWithExpenses.forEach { m ->
            val sheet = Xlsx.Sheet(m.format(monthFmt))
            val (from, to) = monthBounds(m)
            val monthExpenses = expenses.filter { it.ts >= from && it.ts < to }.sortedBy { it.ts }
            sheet.addRow(listOf(Xlsx.Cell.head(m.format(monthFmt))))
            sheet.addRow(emptyList())
            sheet.addRow(
                listOf(
                    Xlsx.Cell.head("Date"), Xlsx.Cell.head("Category"), Xlsx.Cell.head("Amount"),
                    Xlsx.Cell.head("Note"), Xlsx.Cell.head("Recurring")
                )
            )
            monthExpenses.forEach { e ->
                val cat = catById[e.categoryId]
                sheet.addRow(
                    listOf(
                        Xlsx.Cell.txt(tsToDate(e.ts)),
                        Xlsx.Cell.txt(cat?.name ?: "Unknown").fill(lightHex(cat?.colorIndex ?: 8)),
                        Xlsx.Cell.moneyCell(e.amount),
                        Xlsx.Cell.txt(e.note),
                        Xlsx.Cell.txt(if (e.recurringId != null) "yes" else "")
                    )
                )
            }
            sheet.addRow(listOf(Xlsx.Cell.head("Total"), Xlsx.Cell.txt(""), Xlsx.Cell.moneyCell(monthExpenses.sumOf { it.amount }).bold()))

            sheet.addRow(emptyList())
            sheet.addRow(listOf(Xlsx.Cell.head("By category")))
            val catStart = sheet.rows.size + 1
            val byCat = monthExpenses.groupBy { it.categoryId }
                .mapValues { (_, v) -> v.sumOf { it.amount } }
                .entries.sortedByDescending { it.value }
            val chartColors = mutableListOf<String>()
            byCat.forEach { (catId, total) ->
                val cat = catById[catId]
                sheet.addRow(
                    listOf(
                        Xlsx.Cell.txt(cat?.name ?: "Unknown").fill(lightHex(cat?.colorIndex ?: 8)),
                        Xlsx.Cell.moneyCell(total)
                    )
                )
                chartColors.add(catHex(cat?.colorIndex ?: 8))
            }
            if (byCat.isNotEmpty()) {
                val endRow = catStart + byCat.size - 1
                sheet.charts.add(
                    Xlsx.Chart(
                        "pie",
                        ref(m.format(monthFmt), "\$A\$$catStart:\$A\$$endRow"),
                        ref(m.format(monthFmt), "\$B\$$catStart:\$B\$$endRow"),
                        1, 6, chartColors
                    )
                )
            }
            sheets.add(sheet)
        }

        if (deposits.isNotEmpty()) {
            val sheet = Xlsx.Sheet("Savings")
            sheet.addRow(listOf(Xlsx.Cell.head("Savings")))
            sheet.addRow(emptyList())
            sheet.addRow(
                listOf(
                    Xlsx.Cell.head("Date"), Xlsx.Cell.head("Pot"), Xlsx.Cell.head("Amount"),
                    Xlsx.Cell.head("Type"), Xlsx.Cell.head("Note")
                )
            )
            deposits.sortedBy { it.ts }.forEach { d ->
                sheet.addRow(
                    listOf(
                        Xlsx.Cell.txt(tsToDate(d.ts)),
                        Xlsx.Cell.txt(potName(pots, d)),
                        Xlsx.Cell.moneyCell(d.amount),
                        Xlsx.Cell.txt(if (d.recurringId != null) "recurring" else "manual"),
                        Xlsx.Cell.txt(d.note)
                    )
                )
            }
            sheets.add(sheet)
        }
        return sheets
    }

    private fun potName(pots: List<Pot>, d: Deposit): String =
        pots.find { it.id == d.potId }?.name ?: ("Pot #" + d.potId)

    private fun monthBounds(m: YearMonth): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val from = m.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = m.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return from to to
    }

    private fun colLetter(index: Int): String {
        var c = index + 1
        val sb = StringBuilder()
        while (c > 0) {
            c--
            sb.insert(0, ('A' + c % 26))
            c /= 26
        }
        return sb.toString()
    }
}
