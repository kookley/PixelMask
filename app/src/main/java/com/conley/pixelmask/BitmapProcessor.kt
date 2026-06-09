package com.conley.pixelmask

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect

/**
 * 图片像素处理工具：马赛克 & 高斯模糊
 */
object BitmapProcessor {

    /**
     * 对 Bitmap 的指定区域应用马赛克效果
     * @param source 原始图片（会被复制，不修改原图）
     * @param regions 需要打码的矩形区域列表
     * @param blockSize 马赛克块大小（像素），越大越模糊
     * @return 打码后的新 Bitmap
     */
    /**
     * 对 Bitmap 的指定区域应用马赛克效果
     * @param source 原始图片（会被复制，不修改原图）
     * @param regions 需要打码的矩形区域列表
     * @param blockSize 马赛克块大小（像素），越大越模糊
     * @return 打码后的新 Bitmap
     */
    fun applyMosaic(source: Bitmap, regions: List<Rect>, blockSize: Int = 20): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val paint = Paint().apply {
            isFilterBitmap = false // 关键：禁用双线性过滤，使用邻近插值以产生硬角像素格（即马赛克）
            isAntiAlias = false
        }
        val width = result.width
        val height = result.height

        for (region in regions) {
            // 确保区域在图片范围内
            val left = region.left.coerceIn(0, width - 1)
            val top = region.top.coerceIn(0, height - 1)
            val right = region.right.coerceIn(left + 1, width)
            val bottom = region.bottom.coerceIn(top + 1, height)

            val regionWidth = right - left
            val regionHeight = bottom - top
            if (regionWidth <= 0 || regionHeight <= 0) continue

            // 裁剪
            val cropped = Bitmap.createBitmap(result, left, top, regionWidth, regionHeight)
            
            // 缩放到极小（邻近插值）
            val scaleFactor = blockSize.coerceAtLeast(1)
            val smallW = (regionWidth / scaleFactor).coerceAtLeast(1)
            val smallH = (regionHeight / scaleFactor).coerceAtLeast(1)
            
            // filter = false 启用硬像素缩放
            val small = Bitmap.createScaledBitmap(cropped, smallW, smallH, false)
            val mosaic = Bitmap.createScaledBitmap(small, regionWidth, regionHeight, false)

            canvas.drawBitmap(mosaic, left.toFloat(), top.toFloat(), paint)

            cropped.recycle()
            small.recycle()
            mosaic.recycle()
        }
        return result
    }

    /**
     * 对 Bitmap 的指定区域应用快速模糊效果（通过缩放实现）
     */
    fun applyBlur(source: Bitmap, regions: List<Rect>, strength: Int = 8): Bitmap {
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val width = result.width
        val height = result.height

        for (region in regions) {
            val left = region.left.coerceIn(0, width - 1)
            val top = region.top.coerceIn(0, height - 1)
            val right = region.right.coerceIn(left + 1, width)
            val bottom = region.bottom.coerceIn(top + 1, height)

            val regionWidth = right - left
            val regionHeight = bottom - top
            if (regionWidth <= 0 || regionHeight <= 0) continue

            // 裁剪区域
            val cropped = Bitmap.createBitmap(result, left, top, regionWidth, regionHeight)
            // 缩小再放大 = 快速模糊
            val scaleFactor = strength.coerceAtLeast(1)
            val smallW = (regionWidth / scaleFactor).coerceAtLeast(1)
            val smallH = (regionHeight / scaleFactor).coerceAtLeast(1)
            val small = Bitmap.createScaledBitmap(cropped, smallW, smallH, true)
            val blurred = Bitmap.createScaledBitmap(small, regionWidth, regionHeight, true)

            canvas.drawBitmap(blurred, left.toFloat(), top.toFloat(), paint)

            cropped.recycle()
            small.recycle()
            blurred.recycle()
        }
        return result
    }
}
