package com.example.gasolineras.features.stationdetail.data

import androidx.room3.Entity

/**
 * Historical prices of one municipality and product on a single past day (`dateIso`, `YYYY-MM-DD`). Past days do
 * not change, so once downloaded they survive restarts and Ministry 503 outages; entries older than the retention
 * window are pruned on write.
 */
@Entity(
    tableName = "history_cache",
    primaryKeys = ["municipalityId", "productId", "dateIso"]
)
data class HistoryCacheEntity(
    val municipalityId: String,
    val productId: String,
    val dateIso: String,
    /** JSON object mapping `IDEESS` -> positive price for every station in the municipality on that day. */
    val pricesJson: String
)
