package com.ridecomp.data.repository

import com.ridecomp.core.model.RideMarker
import com.ridecomp.core.repository.MarkerRepository
import com.ridecomp.data.db.dao.MarkerDao
import com.ridecomp.data.db.entity.MarkerEntity

/** Room implementation of [MarkerRepository] (stage 2). */
class MarkerRepositoryImpl(private val dao: MarkerDao) : MarkerRepository {
    override suspend fun add(marker: RideMarker): Long = dao.insert(marker.toEntity())

    override suspend fun getForActivity(activityId: Long): List<RideMarker> =
        dao.getForActivity(activityId).map { it.toDomain() }

    override suspend fun setPhoto(markerId: Long, photoUri: String?) = dao.setPhoto(markerId, photoUri)

    private fun RideMarker.toEntity() = MarkerEntity(
        id = id,
        activityId = activityId,
        timeMs = timeMs,
        lat = latDeg,
        lon = lonDeg,
        altitudeM = altitudeM,
        distanceM = distanceM,
        label = label,
        photoUri = photoUri,
    )

    private fun MarkerEntity.toDomain() = RideMarker(
        id = id,
        activityId = activityId,
        timeMs = timeMs,
        latDeg = lat,
        lonDeg = lon,
        altitudeM = altitudeM,
        distanceM = distanceM,
        label = label,
        photoUri = photoUri,
    )
}
