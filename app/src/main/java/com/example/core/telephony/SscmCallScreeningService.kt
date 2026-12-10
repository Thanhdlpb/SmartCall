package com.example.core.telephony

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import android.util.Log
import com.example.SscmApplication
import com.example.core.domain.model.ScreeningAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Official Android CallScreeningService implementation.
 * Evaluates incoming calls strictly offline against Room DB within the 5-second
 * system deadline (hard-capped at 3500ms) and fails open on any timeout or error.
 */
class SscmCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val presentation = callDetails.handlePresentation
        val rawNumber = when {
            presentation != TelecomManager.PRESENTATION_ALLOWED -> "PRIVATE"
            else -> callDetails.handle?.schemeSpecificPart
        }

        val appContainer = (applicationContext as? SscmApplication)?.container
        if (appContainer == null) {
            Log.w(TAG, "AppContainer unavailable; failing open.")
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        serviceScope.launch {
            val decision = try {
                withTimeoutOrNull(SCREENING_DEADLINE_MS) {
                    appContainer.repository.screenIncomingCall(
                        rawNumber = rawNumber,
                        recordEvent = true
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error screening call; failing open", e)
                null
            }

            if (decision == null) {
                Log.w(TAG, "Screening timed out or failed; returning safe fail-open response.")
                respondToCall(callDetails, CallResponse.Builder().build())
                return@launch
            }

            val responseBuilder = CallResponse.Builder()
            when (decision.action) {
                ScreeningAction.BLOCKED_REJECTED -> {
                    responseBuilder
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(decision.shouldSkipCallLog)
                        .setSkipNotification(true)
                }
                ScreeningAction.BLOCKED_SILENT -> {
                    responseBuilder
                        .setDisallowCall(true)
                        .setRejectCall(false)
                        .setSilenceCall(true)
                        .setSkipCallLog(decision.shouldSkipCallLog)
                        .setSkipNotification(true)
                }
                ScreeningAction.WARNED, ScreeningAction.ALLOWED -> {
                    responseBuilder
                        .setDisallowCall(false)
                        .setRejectCall(false)
                        .setSilenceCall(false)
                }
            }

            respondToCall(callDetails, responseBuilder.build())
            NotificationHelper.postScreeningNotification(applicationContext, rawNumber, decision)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "SscmCallScreening"
        private const val SCREENING_DEADLINE_MS = 3500L
    }
}
