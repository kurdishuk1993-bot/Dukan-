package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.CigaretteBatch
import com.example.data.model.CigaretteItem
import com.example.data.model.DayRecord
import com.example.data.model.FixedExpense
import com.example.data.model.InitialExcelSeed
import com.example.data.model.LedgerConfig
import java.util.Locale
import java.util.UUID

@Entity(tableName = "app_state")
data class AppStateEntity(
    @PrimaryKey val id: Int = 1,
    val activeLedgerId: String = InitialExcelSeed.LEDGER_ID,
)

@Entity(tableName = "ledger_config")
data class LedgerConfigEntity(
    @PrimaryKey val id: String = InitialExcelSeed.LEDGER_ID,
    val initialCash: Double = InitialExcelSeed.INITIAL_CASH,
    val selectedDay: String = InitialExcelSeed.INITIAL_SELECTED_DAY,
    val dayFilterMode: String = InitialExcelSeed.INITIAL_FILTER_MODE,
) {
    fun toDomain(): LedgerConfig = LedgerConfig(
        id = id,
        userId = "local",
        initialCash = initialCash,
        selectedDay = selectedDay,
        dayFilterMode = dayFilterMode,
    )

    companion object {
        fun fromDomain(config: LedgerConfig): LedgerConfigEntity = LedgerConfigEntity(
            id = config.id,
            initialCash = config.initialCash,
            selectedDay = config.selectedDay,
            dayFilterMode = config.dayFilterMode,
        )
    }
}

@Entity(
    tableName = "day_records",
    indices = [Index(value = ["ledgerId"])],
)
data class DayRecordEntity(
    @PrimaryKey val id: String,
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val day: String,
    val dayOrder: Int,
    val cash: Double,
    val card: Double,
    val ded1: Double,
    val rec1: String,
    val ded2: Double,
    val rec2: String,
    val ded3: Double,
    val rec3: String,
    val addition: Double,
    val notes: String,
) {
    fun toDomain(): DayRecord = DayRecord(
        id = id,
        ledgerId = ledgerId,
        day = day,
        dayOrder = dayOrder,
        cash = cash,
        card = card,
        ded1 = ded1,
        rec1 = rec1,
        ded2 = ded2,
        rec2 = rec2,
        ded3 = ded3,
        rec3 = rec3,
        addition = addition,
        notes = notes,
    )

    companion object {
        fun fromDomain(day: DayRecord): DayRecordEntity = DayRecordEntity(
            id = day.id.ifBlank { "${day.ledgerId}_${day.day}" },
            ledgerId = day.ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID },
            day = day.day,
            dayOrder = day.dayOrder,
            cash = day.cash.coerceIn(0.0, 100_000_000.0),
            card = day.card.coerceIn(0.0, 100_000_000.0),
            ded1 = day.ded1.coerceIn(0.0, 100_000_000.0),
            rec1 = day.rec1.take(100),
            ded2 = day.ded2.coerceIn(0.0, 100_000_000.0),
            rec2 = day.rec2.take(100),
            ded3 = day.ded3.coerceIn(0.0, 100_000_000.0),
            rec3 = day.rec3.take(100),
            addition = day.addition.coerceIn(0.0, 100_000_000.0),
            notes = day.notes.take(400),
        )
    }
}

@Entity(
    tableName = "cigarettes",
    indices = [Index(value = ["ledgerId"])],
)
data class CigaretteItemEntity(
    @PrimaryKey val id: String,
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val sortOrder: Int,
    val name: String,
    val q1: Double,
    val q2: Double,
    val rem: Double,
    val cost: Double,
    val sell: Double,
) {
    fun toDomain(): CigaretteItem = CigaretteItem(
        id = id,
        ledgerId = ledgerId,
        sortOrder = sortOrder,
        name = name,
        q1 = q1,
        q2 = q2,
        rem = rem,
        cost = cost,
        sell = sell,
    )

    companion object {
        fun fromDomain(item: CigaretteItem): CigaretteItemEntity = CigaretteItemEntity(
            id = item.id.ifBlank {
                String.format(Locale.US, "%s_cig_%02d", item.ledgerId, item.sortOrder)
            },
            ledgerId = item.ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID },
            sortOrder = item.sortOrder,
            name = item.name.take(120),
            q1 = item.q1.coerceIn(0.0, 1_000_000.0),
            q2 = item.q2.coerceIn(0.0, 1_000_000.0),
            rem = item.rem.coerceIn(0.0, 1_000_000.0),
            cost = item.cost.coerceIn(0.0, 10_000_000.0),
            sell = item.sell.coerceIn(0.0, 10_000_000.0),
        )
    }
}

@Entity(
    tableName = "cigarette_batches",
    indices = [Index(value = ["cigaretteId"]), Index(value = ["ledgerId"])],
)
data class CigaretteBatchEntity(
    @PrimaryKey val id: String,
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val cigaretteId: String,
    val sortOrder: Int,
    val label: String,
    val quantity: Double,
    val note: String,
) {
    fun toDomain(): CigaretteBatch = CigaretteBatch(
        id = id,
        ledgerId = ledgerId,
        cigaretteId = cigaretteId,
        sortOrder = sortOrder,
        label = label,
        quantity = quantity,
        note = note,
    )

    companion object {
        fun fromDomain(batch: CigaretteBatch): CigaretteBatchEntity = CigaretteBatchEntity(
            id = batch.id.ifBlank { "${batch.cigaretteId}_${UUID.randomUUID().toString().take(8)}" },
            ledgerId = batch.ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID },
            cigaretteId = batch.cigaretteId,
            sortOrder = batch.sortOrder,
            label = batch.label.trim().ifBlank { "هێنراو ${batch.sortOrder}" }.take(60),
            quantity = batch.quantity.coerceIn(0.0, 1_000_000.0),
            note = batch.note.trim().take(120),
        )
    }
}

@Entity(
    tableName = "fixed_expenses",
    indices = [Index(value = ["ledgerId"])],
)
data class FixedExpenseEntity(
    @PrimaryKey val id: String,
    val ledgerId: String = InitialExcelSeed.LEDGER_ID,
    val sortOrder: Int,
    val type: String,
    val amount: Double,
) {
    fun toDomain(): FixedExpense = FixedExpense(
        id = id,
        ledgerId = ledgerId,
        sortOrder = sortOrder,
        type = type,
        amount = amount,
    )

    companion object {
        fun fromDomain(exp: FixedExpense): FixedExpenseEntity = FixedExpenseEntity(
            id = exp.id.ifBlank { String.format(Locale.US, "%s_exp_%02d", exp.ledgerId, exp.sortOrder) },
            ledgerId = exp.ledgerId.ifBlank { InitialExcelSeed.LEDGER_ID },
            sortOrder = exp.sortOrder,
            type = exp.type.trim().ifBlank { "خەرجی" }.take(120),
            amount = exp.amount.coerceIn(0.0, 100_000_000.0),
        )
    }
}

@Entity(tableName = "recycle_bin")
data class RecycleBinEntryEntity(
    @PrimaryKey val id: String,
    val scopeType: String,
    val title: String,
    val summary: String,
    val activeLedgerId: String,
    val deletedAtMillis: Long,
    val payloadJson: String,
)

