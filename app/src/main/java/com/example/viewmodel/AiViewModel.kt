package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "MinaAiViewModel"

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val partialText: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

class AiViewModel : ViewModel() {

    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private val _messages = MutableStateFlow<List<AiChatMessage>>(
        listOf(
            AiChatMessage(
                id = "welcome",
                fromUser = false,
                text = "سلام دکتر! من دستیار هوشمند مینادنتال هستم. می‌توانم طرح درمان با سیستم پالمر، بررسی تداخل دارویی، متن پیامک پیگیری بیمار و تحلیل آمار مطب را برایتان آماده کنم."
            )
        )
    )
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _state = MutableStateFlow<AiResponseState>(AiResponseState.Idle)
    val state: StateFlow<AiResponseState> = _state.asStateFlow()

    fun sendPrompt(userPrompt: String, clinicContextSummary: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return

        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = trimmed
        )
        _messages.value = _messages.value + userMsg

        viewModelScope.launch {
            _state.value = AiResponseState.Loading
            val accumulated = StringBuilder()
            val fullPrompt = buildString {
                appendLine("تو دستیار تخصصی مدیریت مطب دندانپزشکی «مینادنتال» هستی. به فارسی دقیق، حرفه‌ای، خلاصه و کاربردی پاسخ بده. در صورت اشاره به دندان، از سیستم نام‌گذاری پالمر استفاده کن.")
                appendLine("خلاصه زنده وضعیت مطب:")
                appendLine(clinicContextSummary)
                appendLine("درخواست پزشک/مدیر:")
                appendLine(trimmed)
            }
            try {
                withTimeout(60_000L) {
                    model.generateContentStream(fullPrompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            _state.value = AiResponseState.Streaming(accumulated.toString())
                        }
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isNotEmpty()) {
                    _messages.value = _messages.value + AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = finalText
                    )
                    _state.value = AiResponseState.Idle
                } else {
                    _state.value = AiResponseState.Error("پاسخی از مدل هوشمند دریافت نشد.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Streaming timed out", e)
                _state.value = AiResponseState.Error("زمان پاسخ‌دهی به پایان رسید (۶۰ ثانیه). لطفاً دوباره تلاش کنید.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Firebase AI generation failed", e)
                _state.value = AiResponseState.Error(e.localizedMessage ?: "خطا در ارتباط با سرویس هوش مصنوعی.")
            }
        }
    }

    fun clearError() {
        if (_state.value is AiResponseState.Error) {
            _state.value = AiResponseState.Idle
        }
    }
}
