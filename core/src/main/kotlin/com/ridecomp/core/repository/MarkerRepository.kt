package com.ridecomp.core.repository

import com.ridecomp.core.model.RideMarker

/** Ride markers (stage 2). Separate from [ActivityRepository] so existing fakes stay valid. */
public interface MarkerRepository {
    /** Stores [marker] and returns its id. */
    public suspend fun add(marker: RideMarker): Long

    /** Markers of a ride, oldest first. */
    public suspend fun getForActivity(activityId: Long): List<RideMarker>

    /** Attaches (or clears, with null) the photo of one marker. */
    public suspend fun setPhoto(markerId: Long, photoUri: String?)
}

/** No markers: default for exporters constructed without a marker store (tests, old callers). */
public object EmptyMarkerRepository : MarkerRepository {
    override suspend fun add(marker: RideMarker): Long = 0L
    override suspend fun getForActivity(activityId: Long): List<RideMarker> = emptyList()
    override suspend fun setPhoto(markerId: Long, photoUri: String?): Unit = Unit
}
