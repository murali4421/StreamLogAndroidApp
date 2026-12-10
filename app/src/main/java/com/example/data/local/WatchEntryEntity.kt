package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CaptureSource
import com.example.data.model.OttPlatform
import com.example.data.model.WatchStatus

@Entity(tableName = "watch_entries")
data class WatchEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val platform: String = OttPlatform.OTHER.name,
    val episodeInfo: String = "",
    val sourceUrl: String = "",
    val thumbnailUrl: String = "",
    val sourcePackage: String = "",
    val sourceAppName: String = "",
    val sourceTypeLabel: String = "App",
    val siteDomain: String = "",
    val watchedSeconds: Long = 0L,
    val totalSeconds: Long = 0L,
    val durationMinutes: Int = 0,
    val progressPercent: Int = 0,
    val status: String = WatchStatus.WATCHING.name,
    val captureSource: String = CaptureSource.MEDIA_SESSION.name,
    val notes: String = "",
    val watchedAtMillis: Long = System.currentTimeMillis()
) {
    fun ottPlatform(): OttPlatform = OttPlatform.fromName(platform)
    fun watchStatus(): WatchStatus = WatchStatus.fromName(status)
    fun sourceType(): CaptureSource = CaptureSource.fromName(captureSource)
}
