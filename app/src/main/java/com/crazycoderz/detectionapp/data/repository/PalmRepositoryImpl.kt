package com.crazycoderz.detectionapp.data.repository

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.graphics.Bitmap
import android.provider.Settings
import com.crazycoderz.detectionapp.core.Result
import com.crazycoderz.detectionapp.data.local.PalmDao
import com.crazycoderz.detectionapp.data.local.dao.CaptureDao
import com.crazycoderz.detectionapp.data.local.entities.CaptureSessionEntity
import com.crazycoderz.detectionapp.data.local.entities.DeviceAnalyticsEntity
import com.crazycoderz.detectionapp.data.local.entities.FingerCaptureEntity
import com.crazycoderz.detectionapp.domain.models.FingerType
import com.crazycoderz.detectionapp.domain.models.HandType
import com.crazycoderz.detectionapp.domain.models.PalmMetadata
import com.crazycoderz.detectionapp.domain.repository.PalmRepository
import com.crazycoderz.detectionapp.location.LocationResolver
import com.crazycoderz.detectionapp.storage.ImageStorageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PalmRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val palmDao: PalmDao,
    private val captureDao: CaptureDao,
    private val locationResolver: LocationResolver,
    private val storageManager: ImageStorageManager
) : PalmRepository {

    override suspend fun savePalmData(
        bitmap: Bitmap,
        handType: HandType,
        brightness: Double,
        blurScore: Double,
        dorsalDetected: Boolean,
        detectionConfidence: Float
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val uri = storageManager.savePalmImage(bitmap, handType.name)
                ?: return@withContext Result.Error(Exception("Failed to save image to storage"))

            val cameraInfo = readBackCameraInfo()
            val location = locationResolver.resolveLastKnownLocation()
            val sessionId = captureDao.insertSession(
                CaptureSessionEntity(
                    handType = handType,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    address = location.address,
                    city = location.city,
                    state = location.state,
                    country = location.country,
                    postalCode = location.postalCode
                )
            )
            val metadataJsonPath = storageManager.saveMetadataJson(
                "Palm_${handType.name}",
                buildMetadataJson(
                    mapOf(
                        "captureType" to "PALM",
                        "sessionId" to sessionId,
                        "handType" to handType.name,
                        "imagePath" to uri.toString(),
                        "blurScore" to blurScore,
                        "brightnessScore" to brightness,
                        "dorsalDetected" to dorsalDetected,
                        "detectionConfidence" to detectionConfidence,
                        "address" to location.address,
                        "latitude" to location.latitude,
                        "longitude" to location.longitude,
                        "city" to location.city,
                        "state" to location.state,
                        "country" to location.country,
                        "postalCode" to location.postalCode,
                        "cameraId" to cameraInfo.cameraId,
                        "cameraType" to cameraInfo.cameraType
                    )
                )
            )?.toString().orEmpty()
            val metadata = PalmMetadata(
                handType = handType,
                brightnessScore = brightness,
                blurScore = blurScore,
                exposureState = 0, // Placeholder
                focusDistance = cameraInfo.focusDistance,
                aperture = cameraInfo.aperture,
                focalLength = cameraInfo.focalLength,
                cameraId = cameraInfo.cameraId,
                cameraType = cameraInfo.cameraType,
                lightingCondition = classifyLighting(brightness),
                deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                    ?: android.os.Build.MODEL,
                imagePath = uri.toString(),
                sessionId = sessionId,
                metadataJsonPath = metadataJsonPath,
                latitude = location.latitude,
                longitude = location.longitude,
                address = location.address,
                city = location.city,
                state = location.state,
                country = location.country,
                postalCode = location.postalCode,
                dorsalDetected = dorsalDetected,
                detectionConfidence = detectionConfidence,
                ridgeEndpointCount = estimateRidgeEndpoints(brightness, blurScore),
                orientationScore = estimateOrientationScore(brightness, blurScore)
            )

            val id = palmDao.insertPalmMetadata(metadata)
            captureDao.attachPalm(sessionId, id)
            captureDao.insertDeviceAnalytics(
                DeviceAnalyticsEntity(
                    sessionId = sessionId,
                    deviceId = metadata.deviceId,
                    cameraId = cameraInfo.cameraId,
                    cameraType = cameraInfo.cameraType,
                    focalLength = cameraInfo.focalLength,
                    aperture = cameraInfo.aperture,
                    focusDistance = cameraInfo.focusDistance,
                    brightnessScore = brightness,
                    blurScore = blurScore,
                    lightingCondition = metadata.lightingCondition
                )
            )
            Result.Success(id)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override suspend fun saveFingerData(
        bitmap: Bitmap,
        handType: HandType,
        fingerType: FingerType,
        palmId: Long,
        blurScore: Double,
        brightness: Double,
        dorsalDetected: Boolean,
        matchStatus: String,
        matchScore: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val palmRecord = palmDao.getPalmMetadataById(palmId)
                ?: return@withContext Result.Error(Exception("Palm record not found"))
            val uri = storageManager.saveFingerImage(bitmap, handType.name, fingerType.displayName)
            if (uri != null) {
                val metadataJsonPath = storageManager.saveMetadataJson(
                    "Finger_${handType.name}_${fingerType.name}",
                    buildMetadataJson(
                        mapOf(
                            "captureType" to "FINGER",
                            "sessionId" to palmRecord.sessionId,
                            "palmId" to palmId,
                            "fingerType" to fingerType.name,
                            "handType" to handType.name,
                            "imagePath" to uri.toString(),
                            "blurScore" to blurScore,
                            "brightnessScore" to brightness,
                            "dorsalDetected" to dorsalDetected,
                            "matchStatus" to matchStatus,
                            "matchScore" to matchScore,
                            "latitude" to palmRecord.latitude,
                            "longitude" to palmRecord.longitude,
                            "address" to palmRecord.address,
                            "city" to palmRecord.city,
                            "state" to palmRecord.state,
                            "country" to palmRecord.country,
                            "postalCode" to palmRecord.postalCode
                        )
                    )
                )?.toString().orEmpty()
                captureDao.insertFingerCapture(
                    FingerCaptureEntity(
                        sessionId = palmRecord.sessionId,
                        palmId = palmId,
                        handType = handType,
                        fingerType = fingerType,
                        imagePath = uri.toString(),
                        blurScore = blurScore,
                        brightnessScore = brightness,
                        dorsalDetected = dorsalDetected,
                        matchStatus = matchStatus,
                        matchScore = matchScore,
                        latitude = palmRecord.latitude,
                        longitude = palmRecord.longitude,
                        address = palmRecord.address,
                        city = palmRecord.city,
                        state = palmRecord.state,
                        country = palmRecord.country,
                        postalCode = palmRecord.postalCode,
                        metadataJsonPath = metadataJsonPath
                    )
                )
                Result.Success(uri.toString())
            } else {
                Result.Error(Exception("Failed to save finger image"))
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    override fun getAllPalmRecords(): Flow<List<PalmMetadata>> {
        return palmDao.getAllPalmMetadata()
    }

    override suspend fun getPalmRecord(id: Long): PalmMetadata? {
        return palmDao.getPalmMetadataById(id)
    }

    override suspend fun completeSessionForPalm(palmId: Long) {
        val palmRecord = palmDao.getPalmMetadataById(palmId) ?: return
        captureDao.completeSession(palmRecord.sessionId)
    }

    override fun observeSessions(): Flow<List<CaptureSessionEntity>> {
        return captureDao.observeSessions()
    }

    override suspend fun getSession(id: Long): CaptureSessionEntity? {
        return captureDao.getSession(id)
    }

    override suspend fun getFingerCaptures(sessionId: Long): List<FingerCaptureEntity> {
        return captureDao.getFingerCaptures(sessionId)
    }

    private fun readBackCameraInfo(): CameraInfoSnapshot {
        return try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: manager.cameraIdList.firstOrNull().orEmpty()

            val characteristics = manager.getCameraCharacteristics(cameraId)
            val apertures = characteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
            val focalLengths = characteristics.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            val minimumFocusDistance = characteristics.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
            val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
            CameraInfoSnapshot(
                cameraId = cameraId,
                cameraType = if (facing == CameraCharacteristics.LENS_FACING_FRONT) "front" else "rear",
                focalLength = focalLengths?.firstOrNull() ?: 0f,
                aperture = apertures?.firstOrNull() ?: 0f,
                focusDistance = minimumFocusDistance ?: 0f
            )
        } catch (exception: Exception) {
            CameraInfoSnapshot()
        }
    }

    private fun classifyLighting(brightness: Double): String = when {
        brightness < 40.0 -> "LOW_LIGHT"
        brightness > 200.0 -> "BRIGHT_LIGHT"
        else -> "NORMAL_LIGHT"
    }

    private fun estimateRidgeEndpoints(brightness: Double, blurScore: Double): Int {
        return ((brightness / 8.0) + (blurScore / 30.0)).toInt().coerceIn(10, 80)
    }

    private fun estimateOrientationScore(brightness: Double, blurScore: Double): Double {
        return ((brightness / 255.0) * 0.45 + (blurScore / 500.0) * 0.55).coerceIn(0.0, 1.0)
    }

    private fun buildMetadataJson(values: Map<String, Any?>): String {
        return values.entries.joinToString(
            separator = ",\n  ",
            prefix = "{\n  ",
            postfix = "\n}"
        ) { (key, value) ->
            val encodedValue = when (value) {
                null -> "null"
                is Number, is Boolean -> value.toString()
                else -> "\"${value.toString().replace("\"", "\\\"")}\""
            }
            "\"$key\": $encodedValue"
        }
    }

    private data class CameraInfoSnapshot(
        val cameraId: String = "unknown",
        val cameraType: String = "rear",
        val focalLength: Float = 0f,
        val aperture: Float = 0f,
        val focusDistance: Float = 0f
    )
}
