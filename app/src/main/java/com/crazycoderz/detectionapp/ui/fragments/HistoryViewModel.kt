package com.crazycoderz.detectionapp.ui.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.crazycoderz.detectionapp.data.local.entities.CaptureSessionEntity
import com.crazycoderz.detectionapp.data.local.entities.FingerCaptureEntity
import com.crazycoderz.detectionapp.domain.models.HandType
import com.crazycoderz.detectionapp.domain.models.PalmMetadata
import com.crazycoderz.detectionapp.domain.repository.PalmRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: PalmRepository
) : ViewModel() {
    private val query = MutableStateFlow("")

    val sessions: StateFlow<List<HistoryCaptureItem>> = repository.observeSessions()
        .combine(repository.getAllPalmRecords()) { sessions, palms ->
            val palmsBySession = palms.associateBy { it.sessionId }
            sessions.map { session ->
                val palm = palmsBySession[session.id]
                HistoryCaptureItem(
                    sessionId = session.id,
                    imagePath = palm?.imagePath.orEmpty(),
                    handType = session.handType,
                    address = session.address,
                    latitude = session.latitude,
                    longitude = session.longitude,
                    blurScore = palm?.blurScore ?: 0.0,
                    brightnessScore = palm?.brightnessScore ?: 0.0,
                    timestamp = session.startedAt,
                    matchStatus = session.status
                )
            }
        }
        .combine(query) { sessions, filter ->
            if (filter.isBlank()) {
                sessions
            } else {
                sessions.filter { item ->
                    item.handType.name.contains(filter, ignoreCase = true) ||
                        item.address.contains(filter, ignoreCase = true) ||
                        item.matchStatus.contains(filter, ignoreCase = true)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _detail = MutableStateFlow<CaptureDetail?>(null)
    val detail: StateFlow<CaptureDetail?> = _detail

    fun updateSearch(value: String) {
        query.value = value
    }

    fun loadDetail(sessionId: Long) {
        viewModelScope.launch {
            val session = repository.getSession(sessionId)
            val palm = session?.palmCaptureId?.let { repository.getPalmRecord(it) }
            val fingers = repository.getFingerCaptures(sessionId)
            _detail.value = if (session != null) CaptureDetail(session, palm, fingers) else null
        }
    }
}

data class CaptureDetail(
    val session: CaptureSessionEntity,
    val palm: PalmMetadata?,
    val fingers: List<FingerCaptureEntity>
)

data class HistoryCaptureItem(
    val sessionId: Long,
    val imagePath: String,
    val handType: HandType,
    val address: String,
    val latitude: Double?,
    val longitude: Double?,
    val blurScore: Double,
    val brightnessScore: Double,
    val timestamp: Long,
    val matchStatus: String
)
