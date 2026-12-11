package com.bondarthur.budgetapp.data

import java.util.Calendar
import java.util.TimeZone

object RecurringEngine {

    fun run() {
        val now = System.currentTimeMillis()
        val nowCal = Calendar.getInstance(TimeZone.getDefault())
        nowCal.timeInMillis = now
        val endY = nowCal.get(Calendar.YEAR)
        val endM = nowCal.get(Calendar.MONTH)

        for (t in Repo.recurring()) {
            if (!t.active) continue
            val startCal = Calendar.getInstance(TimeZone.getDefault())
            startCal.timeInMillis = t.startDate
            var y = startCal.get(Calendar.YEAR)
            var m = startCal.get(Calendar.MONTH)

            loop@ while (y < endY || (y == endY && m <= endM)) {
                val probe = Calendar.getInstance(TimeZone.getDefault())
                probe.clear()
                probe.set(y, m, 1)
                val day = minOf(t.day, probe.getActualMaximum(Calendar.DAY_OF_MONTH))
                probe.set(y, m, day, 12, 0, 0)
                val ts = probe.timeInMillis
                if (ts > now || ts <= t.lastRun) {
                    m++
                    if (m > 11) { m = 0; y++ }
                    continue
                }
                if (t.endDate != null && ts > t.endDate) break@loop
                if (t.kind == "expense") Repo.addExpense(t.refId, t.amount, ts, t.note, t.id)
                else Repo.addDeposit(t.refId, t.amount, ts, t.note, t.id)
                m++
                if (m > 11) { m = 0; y++ }
            }
            val stillActive = t.endDate == null || now <= t.endDate
            Repo.setRecurringProgress(t.id, stillActive, now)
        }
        Repo.bump()
    }
}
