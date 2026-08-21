package com.adnoise.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A simulated ad click: click-through URL extracted from a network request seen
 * while a noise session's WebView loaded [sourceUrl], then fired as a plain GET
 * (#20/#21 — network-layer extraction, not a DOM/touch click). Added for #23.
 */
@Entity(tableName = "ad_click_log")
data class AdClickEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val sourceUrl: String,
    val adDomain: String,
    val clickThroughUrl: String,
)
