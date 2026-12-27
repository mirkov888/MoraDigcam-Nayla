package com.ridecomp.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ridecomp.data.db.DbNames

/** Rider marker with optional photo (stage 2, OpenTracks-style); deleted with its ride. */
@Entity(
    tableName = DbNames.TABLE_MARKERS,
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activity_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["activity_id", "t"])],
)
data class MarkerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "activity_id") val activityId: Long,
    @ColumnInfo(name = "t") val timeMs: Long,
    val lat: Double?,
    val lon: Double?,
    @ColumnInfo(name = "altitude_m") val altitudeM: Double?,
    @ColumnInfo(name = "distance_m") val distanceM: Double,
    val label: String,
    @ColumnInfo(name = "photo_uri") val photoUri: String?,
)
