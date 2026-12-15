package com.example.data.local

import com.example.data.model.InitialExcelSeed
import com.example.util.formatNumber
import org.json.JSONArray
import org.json.JSONObject

data class LedgerSnapshotPayload(
    val activeLedgerId: String,
    val configs: List<LedgerConfigEntity>,
    val days: List<DayRecordEntity>,
    val cigarettes: List<CigaretteItemEntity>,
    val batches: List<CigaretteBatchEntity>,
    val expenses: List<FixedExpenseEntity>,
)

object LedgerSnapshotCodec {
    fun encode(payload: LedgerSnapshotPayload): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("activeLedgerId", payload.activeLedgerId)

        val configsArr = JSONArray()
        payload.configs.forEach { c ->
            configsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("initialCash", c.initialCash)
                    put("selectedDay", c.selectedDay)
                    put("dayFilterMode", c.dayFilterMode)
                }
            )
        }
        root.put("configs", configsArr)

        val daysArr = JSONArray()
        payload.days.forEach { d ->
            daysArr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("ledgerId", d.ledgerId)
                    put("day", d.day)
                    put("dayOrder", d.dayOrder)
                    put("cash", d.cash)
                    put("card", d.card)
                    put("ded1", d.ded1)
                    put("rec1", d.rec1)
                    put("ded2", d.ded2)
                    put("rec2", d.rec2)
                    put("ded3", d.ded3)
                    put("rec3", d.rec3)
                    put("addition", d.addition)
                    put("notes", d.notes)
                }
            )
        }
        root.put("days", daysArr)

        val cigsArr = JSONArray()
        payload.cigarettes.forEach { item ->
            cigsArr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("ledgerId", item.ledgerId)
                    put("sortOrder", item.sortOrder)
                    put("name", item.name)
                    put("q1", item.q1)
                    put("q2", item.q2)
                    put("rem", item.rem)
                    put("cost", item.cost)
                    put("sell", item.sell)
                }
            )
        }
        root.put("cigarettes", cigsArr)

        val batchesArr = JSONArray()
        payload.batches.forEach { b ->
            batchesArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("ledgerId", b.ledgerId)
                    put("cigaretteId", b.cigaretteId)
                    put("sortOrder", b.sortOrder)
                    put("label", b.label)
                    put("quantity", b.quantity)
                    put("note", b.note)
                }
            )
        }
        root.put("batches", batchesArr)

        val expensesArr = JSONArray()
        payload.expenses.forEach { e ->
            expensesArr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("ledgerId", e.ledgerId)
                    put("sortOrder", e.sortOrder)
                    put("type", e.type)
                    put("amount", e.amount)
                }
            )
        }
        root.put("expenses", expensesArr)

        return root.toString()
    }

    fun decode(rawJson: String): LedgerSnapshotPayload {
        val root = JSONObject(rawJson)
        val activeLedgerId = root.optString("activeLedgerId", InitialExcelSeed.LEDGER_ID)
            .ifBlank { InitialExcelSeed.LEDGER_ID }

        val configs = buildList {
            val arr = root.optJSONArray("configs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    LedgerConfigEntity(
                        id = o.getString("id"),
                        initialCash = o.optDouble("initialCash", 0.0),
                        selectedDay = o.optString("selectedDay", InitialExcelSeed.INITIAL_SELECTED_DAY),
                        dayFilterMode = o.optString("dayFilterMode", InitialExcelSeed.INITIAL_FILTER_MODE),
                    )
                )
            }
        }

        val days = buildList {
            val arr = root.optJSONArray("days") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    DayRecordEntity(
                        id = o.getString("id"),
                        ledgerId = o.optString("ledgerId", InitialExcelSeed.LEDGER_ID),
                        day = o.optString("day", ""),
                        dayOrder = o.optInt("dayOrder", 1),
                        cash = o.optDouble("cash", 0.0),
                        card = o.optDouble("card", 0.0),
                        ded1 = o.optDouble("ded1", 0.0),
                        rec1 = o.optString("rec1", ""),
                        ded2 = o.optDouble("ded2", 0.0),
                        rec2 = o.optString("rec2", ""),
                        ded3 = o.optDouble("ded3", 0.0),
                        rec3 = o.optString("rec3", ""),
                        addition = o.optDouble("addition", 0.0),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }

        val cigarettes = buildList {
            val arr = root.optJSONArray("cigarettes") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    CigaretteItemEntity(
                        id = o.getString("id"),
                        ledgerId = o.optString("ledgerId", InitialExcelSeed.LEDGER_ID),
                        sortOrder = o.optInt("sortOrder", i + 1),
                        name = o.optString("name", ""),
                        q1 = o.optDouble("q1", 0.0),
                        q2 = o.optDouble("q2", 0.0),
                        rem = o.optDouble("rem", 0.0),
                        cost = o.optDouble("cost", 0.0),
                        sell = o.optDouble("sell", 0.0),
                    )
                )
            }
        }

        val batches = buildList {
            val arr = root.optJSONArray("batches") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    CigaretteBatchEntity(
                        id = o.getString("id"),
                        ledgerId = o.optString("ledgerId", InitialExcelSeed.LEDGER_ID),
                        cigaretteId = o.getString("cigaretteId"),
                        sortOrder = o.optInt("sortOrder", 1),
                        label = o.optString("label", "هێنراو"),
                        quantity = o.optDouble("quantity", 0.0),
                        note = o.optString("note", ""),
                    )
                )
            }
        }

        val expenses = buildList {
            val arr = root.optJSONArray("expenses") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    FixedExpenseEntity(
                        id = o.getString("id"),
                        ledgerId = o.optString("ledgerId", InitialExcelSeed.LEDGER_ID),
                        sortOrder = o.optInt("sortOrder", i + 1),
                        type = o.optString("type", ""),
                        amount = o.optDouble("amount", 0.0),
                    )
                )
            }
        }

        return LedgerSnapshotPayload(
            activeLedgerId = activeLedgerId,
            configs = configs,
            days = days,
            cigarettes = cigarettes,
            batches = batches,
            expenses = expenses,
        )
    }

    fun buildSummaryText(payload: LedgerSnapshotPayload): String {
        val activeDays = payload.days.count {
            it.cash != 0.0 || it.card != 0.0 || it.ded1 != 0.0 ||
                it.ded2 != 0.0 || it.ded3 != 0.0 || it.addition != 0.0 ||
                it.notes.isNotBlank()
        }
        val totalSales = payload.days.sumOf { it.cash + it.card }
        val batchCount = payload.batches.size
        return "$activeDays ڕۆژی تۆمارکراو • کۆی فرۆش: ${formatNumber(totalSales)} • $batchCount بارە جگەرە"
    }
}
