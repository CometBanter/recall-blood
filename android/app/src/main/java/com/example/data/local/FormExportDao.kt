package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FormExportDao {

    @Query("SELECT * FROM form_exports ORDER BY extractedAtEpochMs DESC")
    fun observeAll(): Flow<List<FormExportEntity>>

    @Query("SELECT * FROM form_exports WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FormExportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FormExportEntity): Long

    @Update
    suspend fun update(entity: FormExportEntity)

    @Query("DELETE FROM form_exports WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM form_exports")
    suspend fun deleteAll()

    // --- Quiz Attempts ---
    @Query("SELECT * FROM quiz_attempts ORDER BY timestampEpochMs DESC")
    fun observeAllAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM quiz_attempts WHERE examId = :examId ORDER BY timestampEpochMs DESC LIMIT 20")
    fun observeAttemptsForExam(examId: Long): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: QuizAttemptEntity): Long

    @Query("DELETE FROM quiz_attempts WHERE examId = :examId")
    suspend fun deleteAttemptsForExam(examId: Long)

    @Query("DELETE FROM quiz_attempts")
    suspend fun deleteAllAttempts()

    // --- Hosted LAN/Hotspot Devices ---
    @Query("SELECT * FROM hosted_devices ORDER BY lastSeenEpochMs DESC")
    fun observeAllHostedDevices(): Flow<List<HostedDeviceEntity>>

    @Query("SELECT * FROM hosted_devices WHERE examId = :examId ORDER BY lastSeenEpochMs DESC")
    fun observeHostedDevicesForExam(examId: Long): Flow<List<HostedDeviceEntity>>

    @Query("SELECT * FROM hosted_devices WHERE deviceKey = :deviceKey LIMIT 1")
    suspend fun getHostedDevice(deviceKey: String): HostedDeviceEntity?

    @Query("SELECT * FROM hosted_devices WHERE deviceId = :deviceId AND isRenamedByHost = 1 LIMIT 1")
    suspend fun findRenamedDeviceById(deviceId: String): HostedDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHostedDevice(device: HostedDeviceEntity)

    @Query("UPDATE hosted_devices SET displayName = :newName, isRenamedByHost = 1 WHERE deviceKey = :deviceKey")
    suspend fun renameHostedDevice(deviceKey: String, newName: String)

    @Query("UPDATE hosted_devices SET displayName = :newName, isRenamedByHost = 1 WHERE deviceId = :deviceId")
    suspend fun renameDeviceEverywhere(deviceId: String, newName: String)

    @Query("DELETE FROM hosted_devices WHERE deviceKey = :deviceKey")
    suspend fun deleteHostedDevice(deviceKey: String)

    @Query("DELETE FROM hosted_devices WHERE examId = :examId")
    suspend fun deleteHostedDevicesForExam(examId: Long)

    @Query("DELETE FROM hosted_devices")
    suspend fun deleteAllHostedDevices()
}

