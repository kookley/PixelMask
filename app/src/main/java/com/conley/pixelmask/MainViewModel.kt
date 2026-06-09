package com.conley.pixelmask

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    /** 打码模式 */
    enum class MaskMode { MOSAIC, BLUR }

    /** 检测类型 */
    enum class DetectType { FACE, TEXT, ALL }

    /** 页面状态 */
    sealed class UiState {
        data object Idle : UiState()
        data object Loading : UiState()
        data class Ready(
            val originalBitmap: Bitmap,
            val processedBitmap: Bitmap,
            val faceRegions: List<Rect>,
            val textRegions: List<Rect>,
            val customRegions: List<Rect>,
            val faceEnabled: Boolean,
            val textEnabled: Boolean,
            val maskMode: MaskMode,
            val maskStrength: Float,
            val canUndo: Boolean
        ) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _saveEvent = MutableSharedFlow<String>()
    val saveEvent: SharedFlow<String> = _saveEvent.asSharedFlow()

    // 缓存检测结果，切换模式时无需重新检测
    private var originalBitmap: Bitmap? = null
    private var faceRegions: List<Rect> = emptyList()
    private var textRegions: List<Rect> = emptyList()
    private val customStrokes = mutableListOf<List<Rect>>()
    private var faceEnabled = true
    private var textEnabled = true
    private var maskMode = MaskMode.MOSAIC
    private var maskStrength = 0.35f

    /**
     * 从 Uri 加载图片并执行检测
     */
    fun loadAndDetect(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    } ?: throw IllegalStateException(context.getString(R.string.error_read_bitmap_failed))
                }

                originalBitmap = bitmap

                val result = withContext(Dispatchers.Default) {
                    PrivacyDetector.detectAll(bitmap)
                }
                customStrokes.clear()
                faceRegions = result.faceRegions
                textRegions = result.textRegions
                faceEnabled = true
                textEnabled = true
                maskMode = MaskMode.MOSAIC
                maskStrength = 0.35f

                reprocess()
            } catch (e: Exception) {
                _uiState.value = UiState.Error(context.getString(R.string.toast_detect_failed, e.message ?: ""))
            }
        }
    }

    /** 切换人脸打码开关 */
    fun toggleFace() {
        faceEnabled = !faceEnabled
        reprocess()
    }

    /** 切换文字打码开关 */
    fun toggleText() {
        textEnabled = !textEnabled
        reprocess()
    }

    /** 切换打码模式 */
    fun switchMaskMode(mode: MaskMode) {
        maskMode = mode
        reprocess()
    }

    /** 更新打码强度 */
    fun updateStrength(strength: Float) {
        maskStrength = strength
        reprocess()
    }

    private var reprocessJob: Job? = null

    /** 重新应用打码效果 */
    private fun reprocess() {
        val source = originalBitmap ?: return
        reprocessJob?.cancel()
        reprocessJob = viewModelScope.launch {
            val regions = mutableListOf<Rect>()
            if (faceEnabled) regions.addAll(faceRegions)
            if (textEnabled) regions.addAll(textRegions)
            customStrokes.forEach { regions.addAll(it) }

            val processed = withContext(Dispatchers.Default) {
                if (regions.isEmpty()) {
                    source.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    when (maskMode) {
                        MaskMode.MOSAIC -> {
                            // 强度 0.0 -> 8px, 1.0 -> 80px
                            val blockSize = (8 + maskStrength * 72).toInt()
                            BitmapProcessor.applyMosaic(source, regions, blockSize)
                        }
                        MaskMode.BLUR -> {
                            // 强度 0.0 -> 2, 1.0 -> 30
                            val blurStrength = (2 + maskStrength * 28).toInt()
                            BitmapProcessor.applyBlur(source, regions, blurStrength)
                        }
                    }
                }
            }

            _uiState.value = UiState.Ready(
                originalBitmap = source,
                processedBitmap = processed,
                faceRegions = faceRegions,
                textRegions = textRegions,
                customRegions = customStrokes.flatten(),
                faceEnabled = faceEnabled,
                textEnabled = textEnabled,
                maskMode = maskMode,
                maskStrength = maskStrength,
                canUndo = customStrokes.isNotEmpty()
            )
        }
    }

    /**
     * 保存打码后的图片到相册
     */
    fun saveResult(context: Context) {
        val state = _uiState.value
        if (state !is UiState.Ready) return

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val filename = "PixelMask_${System.currentTimeMillis()}.jpg"
                    val contentValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PixelMask")
                        }
                    }

                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                        ?: throw IllegalStateException("无法创建文件")

                    resolver.openOutputStream(uri)?.use { out ->
                        state.processedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                    }
                }
                _saveEvent.emit(context.getString(R.string.toast_saved_success))
            } catch (e: Exception) {
                _saveEvent.emit(context.getString(R.string.toast_save_failed, e.message ?: ""))
            }
        }
    }

    /** 回到初始状态 */
    fun reset() {
        originalBitmap = null
        faceRegions = emptyList()
        textRegions = emptyList()
        customStrokes.clear()
        _uiState.value = UiState.Idle
    }

    /** 添加自定义打码画笔/矩形划定 */
    fun addCustomStroke(rects: List<Rect>) {
        if (rects.isNotEmpty()) {
            customStrokes.add(rects)
            reprocess()
        }
    }

    /** 撤销上一步手动打码 */
    fun undoCustomRegion() {
        if (customStrokes.isNotEmpty()) {
            customStrokes.removeAt(customStrokes.lastIndex)
            reprocess()
        }
    }

    /** 清空手动打码 */
    fun clearCustomRegions() {
        if (customStrokes.isNotEmpty()) {
            customStrokes.clear()
            reprocess()
        }
    }
}
