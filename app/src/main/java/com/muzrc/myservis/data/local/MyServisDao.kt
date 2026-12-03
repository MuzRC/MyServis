package com.muzrc.myservis.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MyServisDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC")
    fun observeVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC")
    suspend fun getAllVehicles(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getVehicleById(id: Long): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET currentOdometer = :odometer WHERE id = :vehicleId")
    suspend fun updateOdometer(vehicleId: Long, odometer: Int)

    @Query("UPDATE vehicles SET roadtaxSnoozedUntilMillis = :snoozeUntil WHERE id = :vehicleId")
    suspend fun snoozeRoadtax(vehicleId: Long, snoozeUntil: Long)

    @Query("UPDATE vehicles SET insuranceSnoozedUntilMillis = :snoozeUntil WHERE id = :vehicleId")
    suspend fun snoozeInsurance(vehicleId: Long, snoozeUntil: Long)

    @Query("SELECT * FROM service_records ORDER BY serviceDateMillis DESC, id DESC")
    fun observeAllRecords(): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records WHERE vehicleId = :vehicleId ORDER BY serviceDateMillis DESC, id DESC")
    fun observeRecordsByVehicle(vehicleId: Long): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records ORDER BY serviceDateMillis DESC, id DESC")
    suspend fun getAllRecords(): List<ServiceRecordEntity>

    @Query("SELECT * FROM service_records WHERE id = :id LIMIT 1")
    suspend fun getRecordById(id: Long): ServiceRecordEntity?

    @Query("SELECT * FROM service_records WHERE reminderCompleted = 0 AND (nextServiceDateMillis IS NOT NULL OR nextServiceOdometerKm IS NOT NULL)")
    suspend fun getActiveReminderRecords(): List<ServiceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: ServiceRecordEntity): Long

    @Update
    suspend fun updateRecord(record: ServiceRecordEntity)

    @Delete
    suspend fun deleteRecord(record: ServiceRecordEntity)

    @Query("UPDATE service_records SET snoozedUntilMillis = :snoozeUntil WHERE id = :recordId")
    suspend fun snoozeServiceRecord(recordId: Long, snoozeUntil: Long)

    @Query("UPDATE service_records SET reminderCompleted = 1, snoozedUntilMillis = NULL WHERE id = :recordId")
    suspend fun markReminderCompleted(recordId: Long)

    @Query("UPDATE service_records SET reminderCompleted = 1, snoozedUntilMillis = NULL WHERE vehicleId = :vehicleId AND id != :exceptRecordId AND reminderCompleted = 0")
    suspend fun completePreviousRemindersForVehicle(vehicleId: Long, exceptRecordId: Long)

    @Query("DELETE FROM service_records")
    suspend fun clearAllRecords()

    @Query("DELETE FROM vehicles")
    suspend fun clearAllVehicles()

    @Transaction
    suspend fun replaceAllData(vehicles: List<VehicleEntity>, records: List<ServiceRecordEntity>) {
        clearAllRecords()
        clearAllVehicles()
        vehicles.forEach { insertVehicle(it) }
        records.forEach { insertRecord(it) }
    }
}
