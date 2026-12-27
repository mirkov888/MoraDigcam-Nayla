package com.ridecomp.core.usecase

import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.model.RideMarker
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.repository.MarkerRepository
import com.ridecomp.core.source.Clock

/**
 * Drops a marker on the running ride from the live snapshot (single GPS/BLE engine: the
 * position/distance come from [LiveRide], no second location source). Null when no ride is
 * active. Indoors the marker simply has no position.
 */
public class AddRideMarkerUseCase(
    private val markers: MarkerRepository,
    private val clock: Clock,
) {
    public suspend operator fun invoke(activityId: Long?, live: LiveRide): RideMarker? {
        if (activityId == null || live.status == RideStatus.IDLE || live.status == RideStatus.FINISHED) {
            return null
        }
        val marker = RideMarker(
            activityId = activityId,
            timeMs = clock.nowMs(),
            latDeg = live.latDeg,
            lonDeg = live.lonDeg,
            altitudeM = live.elevation.altitudeM,
            distanceM = live.distanceM,
        )
        return marker.copy(id = markers.add(marker))
    }
}

/** Attaches a photo (content URI string) to a marker, or clears it with null. */
public class SetMarkerPhotoUseCase(private val markers: MarkerRepository) {
    public suspend operator fun invoke(markerId: Long, photoUri: String?) {
        if (markerId > 0) markers.setPhoto(markerId, photoUri)
    }
}

/** Markers of a finished ride for the detail screen, oldest first. */
public class GetRideMarkersUseCase(private val markers: MarkerRepository) {
    public suspend operator fun invoke(activityId: Long): List<RideMarker> =
        markers.getForActivity(activityId)
}
