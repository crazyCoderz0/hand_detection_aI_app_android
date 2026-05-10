package com.crazycoderz.detectionapp.ui.fragments

import android.graphics.Bitmap
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crazycoderz.detectionapp.core.Result
import com.crazycoderz.detectionapp.detection.BlurAnalyzer
import com.crazycoderz.detectionapp.detection.LightingState
import com.crazycoderz.detectionapp.domain.models.HandDetectionResult
import com.crazycoderz.detectionapp.domain.models.FingerType
import com.crazycoderz.detectionapp.domain.models.HandType
import com.crazycoderz.detectionapp.domain.models.PalmMetadata
import com.crazycoderz.detectionapp.domain.repository.PalmRepository
import com.crazycoderz.detectionapp.matching.MatchingEngine
import com.crazycoderz.detectionapp.matching.MatchingResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PalmDetectionViewModel @Inject constructor(
    private val repository: PalmRepository,
    private val matchingEngine: MatchingEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow<DetectionUiState>(DetectionUiState.Idle)
    val uiState: StateFlow<DetectionUiState> = _uiState.asStateFlow()

    private var enrolledPalmId: Long? = null
    private var enrolledHandType: HandType = HandType.UNKNOWN
    private var currentFingerIndex = 0
    private val totalFingers = 5
    private var stablePalmFrames = 0
    private var stableFingerFrames = 0
    private var captureInProgress = false
    private var lastCaptureAt = 0L
    
    // Session Data
    private val _capturedImagesList = mutableListOf<CapturedImage>()
    private val _capturedImages = MutableStateFlow<List<CapturedImage>>(emptyList())
    val capturedImages: StateFlow<List<CapturedImage>> = _capturedImages.asStateFlow()

    private val _latestPalmRecord = MutableStateFlow<PalmMetadata?>(null)
    val latestPalmRecord: StateFlow<PalmMetadata?> = _latestPalmRecord.asStateFlow()

    private val _lastMatchResult = MutableStateFlow<MatchingResult?>(null)
    val lastMatchResult: StateFlow<MatchingResult?> = _lastMatchResult.asStateFlow()
    
    // Store latest analysis metrics
    var lastLuma: Double = 0.0
    var lastBlurScore: Double = 0.0
    var focusStable: Boolean = true

    fun onHandDetected(result: HandDetectionResult) {
        if (_uiState.value is DetectionUiState.Processing) return
        if (_uiState.value is DetectionUiState.AllFingersCompleted) return

        val captureReady = isQualityReady(result)
        val message = when {
            result.isDorsal && enrolledPalmId == null -> "Palm dorsal side detected, minutiae points won't be extracted."
            result.isDorsal -> "Finger dorsal side detected, please show palm side finger."
            !result.isCentered -> "Center hand inside scanner"
            lastLuma < 40.0 -> "Low light detected"
            lastLuma > 200.0 -> "Bright light detected"
            lastBlurScore < BlurAnalyzer.BLUR_THRESHOLD -> "Image blur detected"
            else -> "Hold steady"
        }

        _uiState.value = DetectionUiState.LiveDetection(
            handType = result.handType,
            isDorsal = result.isDorsal,
            fingerCount = result.fingerCount,
            gestureName = result.gestureName,
            isCentered = result.isCentered,
            confidence = result.confidence,
            brightnessScore = lastLuma,
            blurScore = lastBlurScore,
            captureReady = captureReady,
            message = message
        )

        if (captureReady && enrolledPalmId == null) {
            stablePalmFrames++
            result.bitmap?.let { bitmap ->
                if (stablePalmFrames >= REQUIRED_STABLE_FRAMES) {
                    capturePalm(bitmap, result)
                }
            }
        } else if (captureReady && enrolledPalmId != null) {
            stableFingerFrames++
            result.bitmap?.let { bitmap ->
                if (stableFingerFrames >= REQUIRED_STABLE_FRAMES) {
                    processFingerDetection(bitmap, result)
                }
            }
        } else {
            stablePalmFrames = 0
            stableFingerFrames = 0
        }
    }

    fun capturePalm(bitmap: Bitmap, detection: HandDetectionResult) {
        if (captureInProgress || !canCaptureNow()) return
        captureInProgress = true
        viewModelScope.launch {
            _uiState.value = DetectionUiState.Processing
            
            if (lastBlurScore < BlurAnalyzer.BLUR_THRESHOLD) {
                _uiState.value = DetectionUiState.Error("Image blurred. Please recapture.")
                captureInProgress = false
                return@launch
            }

            val result = repository.savePalmData(
                bitmap,
                detection.handType,
                lastLuma,
                lastBlurScore,
                detection.isDorsal,
                detection.confidence
            )
            when (result) {
                is Result.Success -> {
                    val id = result.data
                    enrolledPalmId = id
                    enrolledHandType = detection.handType
                    
                    // Add to session images
                    val record = repository.getPalmRecord(id)
                    record?.let {
                        _latestPalmRecord.value = it
                        _capturedImagesList.add(CapturedImage(it.imagePath.toUri(), "Palm"))
                        _capturedImages.value = _capturedImagesList.toList()
                    }

                    _uiState.value = DetectionUiState.PalmCaptured(id)
                    startFingerScanning()
                }
                is Result.Error -> {
                    _uiState.value = DetectionUiState.Error(result.exception.message ?: "Failed to save palm")
                }
                else -> {}
            }
            lastCaptureAt = System.currentTimeMillis()
            captureInProgress = false
        }
    }

    private fun startFingerScanning() {
        currentFingerIndex = 0
        _uiState.value = DetectionUiState.FingerScanning(currentFingerIndex + 1, totalFingers, enrolledHandType)
    }

    fun processFingerDetection(bitmap: Bitmap, fingerDetection: HandDetectionResult) {
        val palmId = enrolledPalmId ?: return
        if (_uiState.value is DetectionUiState.Processing || captureInProgress || !canCaptureNow()) return
        captureInProgress = true

        viewModelScope.launch {
            _uiState.value = DetectionUiState.Processing

            if (lastBlurScore < BlurAnalyzer.BLUR_THRESHOLD) {
                _uiState.value = DetectionUiState.Error("Finger image blurred. Please recapture.")
                captureInProgress = false
                return@launch
            }
            
            val palmRecord = repository.getPalmRecord(palmId)
            if (palmRecord == null) {
                _uiState.value = DetectionUiState.Error("Palm record not found")
                captureInProgress = false
                return@launch
            }

            val matchResult = matchingEngine.matchFingerToPalm(
                fingerDetection,
                palmRecord,
                currentFingerIndex
            )

            if (matchResult is MatchingResult.Success) {
                val fingerType = FingerType.scanOrder[currentFingerIndex]
                val resultSave = repository.saveFingerData(
                    bitmap,
                    enrolledHandType,
                    fingerType,
                    palmId,
                    lastBlurScore,
                    lastLuma,
                    fingerDetection.isDorsal,
                    matchResult.message,
                    matchResult.score
                )

                if (resultSave is Result.Success) {
                    _capturedImagesList.add(CapturedImage(resultSave.data.toUri(), fingerType.displayName))
                    _capturedImages.value = _capturedImagesList.toList()
                }
                
                currentFingerIndex++
                if (currentFingerIndex < totalFingers) {
                    _uiState.value = DetectionUiState.FingerScanning(currentFingerIndex + 1, totalFingers, enrolledHandType)
                } else {
                    repository.completeSessionForPalm(palmId)
                    _uiState.value = DetectionUiState.AllFingersCompleted(palmId)
                }
            } else {
                _uiState.value = DetectionUiState.FingerMatchResult(matchResult)
            }
            lastCaptureAt = System.currentTimeMillis()
            stableFingerFrames = 0
            captureInProgress = false
        }
    }

    fun resetSession() {
        enrolledPalmId = null
        enrolledHandType = HandType.UNKNOWN
        currentFingerIndex = 0
        stablePalmFrames = 0
        stableFingerFrames = 0
        captureInProgress = false
        lastCaptureAt = 0L
        lastLuma = 0.0
        lastBlurScore = 0.0
        focusStable = true
        _capturedImagesList.clear()
        _capturedImages.value = emptyList()
        _latestPalmRecord.value = null
        _lastMatchResult.value = null
        _uiState.value = DetectionUiState.Idle
    }

    fun clearSession() = resetSession()

    fun resetDetectionState() {
        stablePalmFrames = 0
        stableFingerFrames = 0
        captureInProgress = false
        _uiState.value = DetectionUiState.Idle
    }

    fun loadPalmRecord(id: Long) {
        viewModelScope.launch {
            val record = repository.getPalmRecord(id)
            _latestPalmRecord.value = record
            if (record != null) {
                val images = mutableListOf(CapturedImage(record.imagePath.toUri(), "Palm"))
                images.addAll(
                    repository.getFingerCaptures(record.sessionId).map {
                        CapturedImage(it.imagePath.toUri(), it.fingerType.displayName)
                    }
                )
                _capturedImagesList.clear()
                _capturedImagesList.addAll(images)
                _capturedImages.value = images
            }
        }
    }

    fun resetError() {
        val currentState = _uiState.value
        if (currentState is DetectionUiState.Error) {
            _uiState.value = if (enrolledPalmId == null) {
                DetectionUiState.Idle
            } else {
                DetectionUiState.FingerScanning(currentFingerIndex + 1, totalFingers, enrolledHandType)
            }
        }
    }

    fun continueFingerScanning() {
        if (enrolledPalmId != null) {
            _uiState.value = DetectionUiState.FingerScanning(currentFingerIndex + 1, totalFingers, enrolledHandType)
        }
    }

    private fun isQualityReady(result: HandDetectionResult): Boolean {
        return result.handType != HandType.UNKNOWN &&
            !result.isDorsal &&
            result.isCentered &&
            result.confidence >= 0.45f &&
            lastLuma in 40.0..200.0 &&
            lastBlurScore >= BlurAnalyzer.BLUR_THRESHOLD &&
            focusStable
    }

    private fun canCaptureNow(): Boolean {
        return System.currentTimeMillis() - lastCaptureAt > CAPTURE_COOLDOWN_MS
    }

    companion object {
        private const val REQUIRED_STABLE_FRAMES = 4
        private const val CAPTURE_COOLDOWN_MS = 1_800L
    }
}
