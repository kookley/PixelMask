package com.conley.pixelmask

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * 隐私区域检测器：封装 ML Kit 的人脸检测和文字识别
 */
object PrivacyDetector {

    /**
     * 检测结果
     */
    data class DetectionResult(
        val faceRegions: List<Rect>,
        val textRegions: List<Rect>
    ) {
        val allRegions: List<Rect> get() = faceRegions + textRegions
        val isEmpty: Boolean get() = faceRegions.isEmpty() && textRegions.isEmpty()
    }

    /**
     * 检测图片中的所有人脸区域
     */
    suspend fun detectFaces(bitmap: Bitmap): List<Rect> = suspendCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setMinFaceSize(0.1f) // 检测较小的人脸
            .build()

        FaceDetection.getClient(options).process(image)
            .addOnSuccessListener { faces ->
                val rects = faces.map { face ->
                    // 扩大一点区域确保完全覆盖
                    expandRect(face.boundingBox, 0.15f, bitmap.width, bitmap.height)
                }
                cont.resume(rects)
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }

    /**
     * 检测图片中的所有文字区域
     */
    suspend fun detectTexts(bitmap: Bitmap): List<Rect> = suspendCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val rects = visionText.textBlocks.mapNotNull { block ->
                    block.boundingBox?.let { box ->
                        expandRect(box, 0.05f, bitmap.width, bitmap.height)
                    }
                }
                cont.resume(rects)
            }
            .addOnFailureListener { e ->
                cont.resumeWithException(e)
            }
    }

    /**
     * 一键检测人脸 + 文字
     */
    suspend fun detectAll(bitmap: Bitmap): DetectionResult {
        val faces = try { detectFaces(bitmap) } catch (_: Exception) { emptyList() }
        val texts = try { detectTexts(bitmap) } catch (_: Exception) { emptyList() }
        return DetectionResult(faceRegions = faces, textRegions = texts)
    }

    /**
     * 按比例扩大矩形区域，确保遮罩完全覆盖目标
     */
    private fun expandRect(rect: Rect, ratio: Float, maxW: Int, maxH: Int): Rect {
        val dw = (rect.width() * ratio).toInt()
        val dh = (rect.height() * ratio).toInt()
        return Rect(
            (rect.left - dw).coerceAtLeast(0),
            (rect.top - dh).coerceAtLeast(0),
            (rect.right + dw).coerceAtMost(maxW),
            (rect.bottom + dh).coerceAtMost(maxH)
        )
    }
}
