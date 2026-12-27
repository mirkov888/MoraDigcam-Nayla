package com.ridecomp.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.ridecomp.data.db.DbNames
import com.ridecomp.data.db.entity.MarkerEntity

@Dao
interface MarkerDao {
    @Insert
    suspend fun insert(marker: MarkerEntity): Long

    @Query("SELECT * FROM ${DbNames.TABLE_MARKERS} WHERE activity_id = :activityId ORDER BY t ASC, id ASC")
    suspend fun getForActivity(activityId: Long): List<MarkerEntity>

    @Query("UPDATE ${DbNames.TABLE_MARKERS} SET photo_uri = :photoUri WHERE id = :markerId")
    suspend fun setPhoto(markerId: Long, photoUri: String?)
}
