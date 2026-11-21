package com.hwt.temayapici.export

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import com.hwt.temayapici.model.IconFrameStyle
import com.hwt.temayapici.model.PopupCorner
import java.io.ByteArrayOutputStream

internal const val HWT_WALLPAPER_FALLBACK_WIDTH = 1080
internal const val HWT_WALLPAPER_FALLBACK_HEIGHT = 1920

class ImageTransformer(private val contentResolver: ContentResolver) {
    fun replacementFor(source: Uri, targetBytes: ByteArray, targetPath: String): ByteArray {
        val target = BitmapFactory.decodeByteArray(targetBytes, 0, targetBytes.size)
        if (target == null || target.width <= 0 || target.height <= 0) {
            // Bozuk/boş kaynak duvar kâğıdı tüm export'u düşürmesin.
            target?.recycle()
            return replacementFor(
                source,
                HWT_WALLPAPER_FALLBACK_WIDTH,
                HWT_WALLPAPER_FALLBACK_HEIGHT,
                targetPath,
            )
        }
        val width = target.width
        val height = target.height
        target.recycle()
        val encoded = replacementFor(source, width, height, targetPath)
        return if (targetPath.endsWith(".9.png", ignoreCase = true)) {
            PngChunkPreserver.preserve(targetBytes, encoded)
        } else {
            encoded
        }
    }

    /** Replaces an optional image even when the source HWT did not contain that resource. */
    fun replacementFor(source: Uri, targetWidth: Int, targetHeight: Int, targetPath: String): ByteArray {
        val input = decode(source)
        val rendered = try {
            if (targetPath.endsWith(".9.png", ignoreCase = true)) {
                renderNinePatch(input, targetWidth, targetHeight)
            } else {
                renderCenterCrop(input, targetWidth, targetHeight)
            }
        } finally {
            input.recycle()
        }
        return try {
            encode(rendered, targetPath)
        } finally {
            rendered.recycle()
        }
    }

    fun iconPng(source: Uri, frameMask: ByteArray? = null): ByteArray {
        val bitmap = decode(source)
        val rendered = renderIcon(bitmap, ICON_SIZE)
        return try {
            frameMask?.let { applyAlphaMask(rendered, it) }
            ByteArrayOutputStream().use { output ->
                check(rendered.compress(Bitmap.CompressFormat.PNG, 100, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
            rendered.recycle()
        }
    }

    /** Creates a Huawei-compatible 192×192 alpha mask for the selected shape. */
    fun iconMaskPng(style: IconFrameStyle, customImage: Uri?): ByteArray {
        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            if (style == IconFrameStyle.NONE) {
                canvas.drawRect(
                    0f,
                    0f,
                    ICON_SIZE.toFloat(),
                    ICON_SIZE.toFloat(),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE },
                )
                return encode(output, "icon_mask.png")
            }
            if (style == IconFrameStyle.CUSTOM) {
                requireNotNull(customImage) { "Özel ikon çerçevesi için şeffaf PNG seçin." }
                val source = decode(customImage)
                try {
                    canvas.drawBitmap(
                        source,
                        null,
                        RectF(0f, 0f, ICON_SIZE.toFloat(), ICON_SIZE.toFloat()),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                    )
                } finally {
                    source.recycle()
                }
            } else {
                // EMUI, ikon resmini arka planın içine biraz boşluk bırakarak
                // yerleştirir. Maskeyi tüm 192×192 alana yayarsak şekil seçimi
                // gerçek temada bozuk görünür.
                drawFrameShape(
                    canvas = canvas,
                    style = style,
                    paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE },
                    inset = MASK_INSET,
                )
            }
            return encode(output, "icon_mask.png")
        } finally {
            output.recycle()
        }
    }

    /** İkon PNG'lerinin opaklığını %0-%100 arası ayarlar. 100 = değişiklik yok. */
    fun applyOpacity(bytes: ByteArray, opacityPercent: Float): ByteArray {
        if (opacityPercent >= 99.9f) return bytes
        val alpha = (255 * opacityPercent / 100f).toInt().coerceIn(0, 255)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val col = bitmap.getPixel(x, y)
                val a = (Color.alpha(col) * alpha / 255f).toInt().coerceIn(0, 255)
                output.setPixel(x, y, Color.argb(a, Color.red(col), Color.green(col), Color.blue(col)))
            }
        }
        bitmap.recycle()
        return try {
            ByteArrayOutputStream().use { os ->
                check(output.compress(Bitmap.CompressFormat.PNG, 100, os))
                os.toByteArray()
            }
        } finally {
            output.recycle()
        }
    }

    /** Scales the generated background to a secondary layer's native size. */
    fun iconBackgroundPng(style: IconFrameStyle, customImage: Uri?, targetBytes: ByteArray): ByteArray {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(targetBytes, 0, targetBytes.size, options)
        val width = options.outWidth.takeIf { it > 0 } ?: ICON_SIZE
        val height = options.outHeight.takeIf { it > 0 } ?: ICON_SIZE
        return iconBackgroundPng(style, customImage, width, height)
    }

    fun iconBackgroundPng(style: IconFrameStyle, customImage: Uri?, width: Int, height: Int): ByteArray {
        val base = iconBackgroundPng(style, customImage)
        if (width == ICON_SIZE && height == ICON_SIZE) return base
        val decoded = BitmapFactory.decodeByteArray(base, 0, base.size) ?: return base
        val scaled = Bitmap.createScaledBitmap(decoded, width, height, true)
        return try {
            encode(scaled, "icon_background_01.png")
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
    }

    /**
     * Huawei launcher'da görünen ikon siluetini bu yarım saydam katman çizer.
     * Sadece maskeyi değiştirip bunu korursak daire/yuvarlatılmış seçimi
     * dışa aktarılan temada görünmez.
     */
    fun iconBackgroundPng(style: IconFrameStyle, customImage: Uri?): ByteArray {
        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            if (style == IconFrameStyle.NONE) {
                return encode(output, "icon_background_01.png")
            }
            if (style == IconFrameStyle.CUSTOM) {
                requireNotNull(customImage) { "Özel ikon çerçevesi için şeffaf PNG seçin." }
                val source = decode(customImage)
                val mask = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
                try {
                    Canvas(mask).drawBitmap(
                        source,
                        null,
                        RectF(0f, 0f, ICON_SIZE.toFloat(), ICON_SIZE.toFloat()),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                    )
                    canvas.drawColor(Color.argb(26, 0, 0, 0))
                    canvas.drawBitmap(
                        mask,
                        0f,
                        0f,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                        },
                    )
                } finally {
                    source.recycle()
                    mask.recycle()
                }
            } else {
                drawFrameShape(
                    canvas = canvas,
                    style = style,
                    paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(26, 0, 0, 0) },
                    inset = BACKGROUND_INSET,
                )
            }
            return encode(output, "icon_background_01.png")
        } finally {
            output.recycle()
        }
    }

    /** Şekil uygulanırken arka plan kartını yok saymak için tamamen saydam katman. */
    fun blankIconBackgroundPng(): ByteArray = ByteArrayOutputStream().use { output ->
        val bitmap = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        try {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
            output.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    fun blankIconBackgroundPng(targetBytes: ByteArray): ByteArray {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(targetBytes, 0, targetBytes.size, options)
        val width = options.outWidth.takeIf { it > 0 } ?: ICON_SIZE
        val height = options.outHeight.takeIf { it > 0 } ?: ICON_SIZE
        if (width == ICON_SIZE && height == ICON_SIZE) return blankIconBackgroundPng()
        val blank = blankIconBackgroundPng()
        val decoded = BitmapFactory.decodeByteArray(blank, 0, blank.size) ?: return blank
        val scaled = Bitmap.createScaledBitmap(decoded, width, height, true)
        return try {
            encode(scaled, "icon_background_01.png")
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
    }

    /**
     * Optional Huawei outline. Off by default: the source theme's border layer is
     * empty, and a full-canvas stroke covers the icon edges. When enabled, the
     * line hugs the selected shape instead.
     */
    fun iconBorderPng(style: IconFrameStyle, color: String, drawOutline: Boolean): ByteArray {
        val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            if (drawOutline && style != IconFrameStyle.CUSTOM && style != IconFrameStyle.NONE) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor(color)
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                drawFrameShape(canvas, style, paint, inset = BACKGROUND_INSET)
            }
            return encode(output, "icon_border.png")
        } finally {
            output.recycle()
        }
    }

    /**
     * Maske sistemi olmayan temalar (ör. Xiaomi) için şekli PNG'nin içine
     * işler: 192×192 saydam zeminde seçili şekle kırpır, varsa çerçeve
     * rengiyle kontur çizer. Özel PNG maske olarak uygulanır.
     */
    fun shapedIconPng(
        source: Uri,
        style: IconFrameStyle,
        frameColor: String,
        customImage: Uri?,
        drawOutline: Boolean,
    ): ByteArray {
        if (style == IconFrameStyle.NONE) return iconPng(source)
        if (style == IconFrameStyle.CUSTOM) {
            if (customImage == null) return iconPng(source)
            val mask = iconMaskPng(style, customImage)
            return iconPng(source, mask)
        }
        val bitmap = decode(source)
        val rendered = renderIcon(bitmap, ICON_SIZE)
        return try {
            val output = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(output)
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                framePath(style, 0f)?.let { path ->
                    canvas.save()
                    canvas.clipPath(path)
                    canvas.drawBitmap(
                        rendered,
                        null,
                        RectF(0f, 0f, ICON_SIZE.toFloat(), ICON_SIZE.toFloat()),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                    )
                    canvas.restore()
                } ?: canvas.drawBitmap(rendered, 0f, 0f, null)
                if (drawOutline) {
                    runCatching { Color.parseColor(frameColor) }.getOrNull()
                        ?.takeIf { Color.alpha(it) != 0 }
                        ?.let { border ->
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = border
                                this.style = Paint.Style.STROKE
                                strokeWidth = 2f
                            }
                            drawFrameShape(canvas, style, paint, inset = 4f)
                        }
                }
                encode(output, "shaped_icon.png")
            } finally {
                output.recycle()
            }
        } finally {
            bitmap.recycle()
            rendered.recycle()
        }
    }

    private fun framePath(style: IconFrameStyle, inset: Float): Path? {
        val rect = RectF(inset, inset, ICON_SIZE - inset, ICON_SIZE - inset)
        return Path().apply {
            when (style) {
                IconFrameStyle.SQUARE -> addRect(rect, Path.Direction.CW)
                IconFrameStyle.ROUNDED -> addRoundRect(
                    rect,
                    frameCornerRadius(style, inset),
                    frameCornerRadius(style, inset),
                    Path.Direction.CW,
                )
                IconFrameStyle.CIRCLE -> addCircle(
                    ICON_SIZE / 2f,
                    ICON_SIZE / 2f,
                    ICON_SIZE / 2f - inset,
                    Path.Direction.CW,
                )
                IconFrameStyle.SQUIRCLE -> addRoundRect(
                    rect,
                    frameCornerRadius(style, inset),
                    frameCornerRadius(style, inset),
                    Path.Direction.CW,
                )
                IconFrameStyle.CUSTOM -> return null
                IconFrameStyle.NONE -> return null
            }
        }
    }

    private fun applyAlphaMask(target: Bitmap, maskBytes: ByteArray) {
        val mask = BitmapFactory.decodeByteArray(maskBytes, 0, maskBytes.size)
            ?: error("İkon çerçevesi çözülemedi.")
        val scaled = if (mask.width == target.width && mask.height == target.height) {
            mask
        } else {
            Bitmap.createScaledBitmap(mask, target.width, target.height, true)
        }
        try {
            Canvas(target).drawBitmap(
                scaled,
                0f,
                0f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                },
            )
        } finally {
            if (scaled !== mask) scaled.recycle()
            mask.recycle()
        }
    }

    private fun drawFrameShape(canvas: Canvas, style: IconFrameStyle, paint: Paint, inset: Float) {
        val left = inset
        val top = inset
        val right = ICON_SIZE - inset
        val bottom = ICON_SIZE - inset
        when (style) {
            IconFrameStyle.SQUARE -> canvas.drawRect(left, top, right, bottom, paint)
            IconFrameStyle.ROUNDED -> canvas.drawRoundRect(
                RectF(left, top, right, bottom),
                frameCornerRadius(style, inset),
                frameCornerRadius(style, inset),
                paint,
            )
            IconFrameStyle.CIRCLE -> canvas.drawCircle(
                ICON_SIZE / 2f,
                ICON_SIZE / 2f,
                ICON_SIZE / 2f - inset,
                paint,
            )
            IconFrameStyle.SQUIRCLE -> canvas.drawRoundRect(
                RectF(left, top, right, bottom),
                frameCornerRadius(style, inset),
                frameCornerRadius(style, inset),
                paint,
            )
            IconFrameStyle.CUSTOM -> Unit
            IconFrameStyle.NONE -> Unit
        }
    }

    /** Keeps corner radii proportional when the shape is inset for mask/background layers. */
    private fun frameCornerRadius(style: IconFrameStyle, inset: Float): Float {
        val available = (ICON_SIZE - 2f * inset).coerceAtLeast(1f)
        return when (style) {
            IconFrameStyle.ROUNDED -> 28f * available / ICON_SIZE
            IconFrameStyle.SQUIRCLE -> 48f * available / ICON_SIZE
            else -> 0f
        }
    }

    /**
     * Builds the common popup style at each target resource's native resolution.
     * The 8:7 canvas proportions follow the supplied reference while keeping EMUI resource sizes intact.
     */
    fun popupDecoration(
        targetBytes: ByteArray,
        targetPath: String,
        backgroundColor: String?,
        cornerImages: Map<PopupCorner, Uri>,
    ): ByteArray {
        val target = BitmapFactory.decodeByteArray(targetBytes, 0, targetBytes.size)
            ?: error("Hedef görsel çözülemedi: $targetPath")
        try {
            val isNinePatch = targetPath.endsWith(".9.png", ignoreCase = true)
            val inset = if (isNinePatch) 1 else 0
            val width = target.width - inset * 2
            val height = target.height - inset * 2
            require(width > 0 && height > 0) { "Hedef görsel çok küçük: $targetPath" }

            val output = Bitmap.createBitmap(target.width, target.height, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(output)
                val content = Rect(inset, inset, inset + width, inset + height)
                when {
                    backgroundColor != null -> drawPopupCard(canvas, content, Color.parseColor(backgroundColor))
                    else -> canvas.drawBitmap(
                        target,
                        Rect(inset, inset, target.width - inset, target.height - inset),
                        content,
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                    )
                }

                drawCornerImages(canvas, content, cornerImages)
                if (isNinePatch) addNinePatchMarkers(canvas, target.width, target.height)
                val encoded = encode(output, targetPath)
                return if (isNinePatch) PngChunkPreserver.preserve(targetBytes, encoded) else encoded
            } finally {
                output.recycle()
            }
        } finally {
            target.recycle()
        }
    }

    private fun decode(uri: Uri): Bitmap {
        val decoded = requireNotNull(contentResolver.openInputStream(uri)) { "Görsel açılamadı: $uri" }
            .use(BitmapFactory::decodeStream)
        return requireNotNull(decoded) { "Görsel çözülemedi: $uri" }
    }

    private fun renderCenterCrop(input: Bitmap, width: Int, height: Int): Bitmap {
        require(width > 0 && height > 0) { "Hedef boyutu geçersiz." }
        val scale = maxOf(width.toFloat() / input.width, height.toFloat() / input.height)
        val sourceWidth = width / scale
        val sourceHeight = height / scale
        val left = ((input.width - sourceWidth) / 2f).coerceAtLeast(0f)
        val top = ((input.height - sourceHeight) / 2f).coerceAtLeast(0f)
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { output ->
            Canvas(output).drawBitmap(
                input,
                android.graphics.Rect(
                    left.toInt(),
                    top.toInt(),
                    (left + sourceWidth).toInt().coerceAtMost(input.width),
                    (top + sourceHeight).toInt().coerceAtMost(input.height),
                ),
                android.graphics.Rect(0, 0, width, height),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
        }
    }

    private fun renderIcon(input: Bitmap, size: Int): Bitmap = Bitmap.createBitmap(
        size,
        size,
        Bitmap.Config.ARGB_8888,
    ).also { output ->
        val scale = minOf(size.toFloat() / input.width, size.toFloat() / input.height)
        val width = input.width * scale
        val height = input.height * scale
        val left = (size - width) / 2f
        val top = (size - height) / 2f
        Canvas(output).drawBitmap(
            input,
            null,
            RectF(left, top, left + width, top + height),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
    }

    private fun drawPopupCard(canvas: Canvas, content: Rect, color: Int) {
        canvas.drawColor(Color.TRANSPARENT)
        val width = content.width().toFloat()
        val height = content.height().toFloat()
        val card = RectF(
            content.left + width * 0.10f,
            content.top + height * 0.14f,
            content.left + width * 0.88f,
            content.top + height * 0.84f,
        )
        val radius = minOf(width, height) * 0.22f
        canvas.drawRoundRect(card, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun drawCornerImages(canvas: Canvas, content: Rect, cornerImages: Map<PopupCorner, Uri>) {
        val side = minOf(content.width(), content.height()) * 0.48f
        cornerImages.forEach { (corner, uri) ->
            val slot = when (corner) {
                PopupCorner.TOP_START -> RectF(
                    content.left - side * 0.10f,
                    content.top - side * 0.12f,
                    content.left + side * 0.90f,
                    content.top + side * 0.88f,
                )

                PopupCorner.TOP_END -> RectF(
                    content.right - side * 0.90f,
                    content.top - side * 0.12f,
                    content.right + side * 0.10f,
                    content.top + side * 0.88f,
                )

                PopupCorner.BOTTOM_START -> RectF(
                    content.left - side * 0.10f,
                    content.bottom - side * 0.88f,
                    content.left + side * 0.90f,
                    content.bottom + side * 0.12f,
                )

                PopupCorner.BOTTOM_END -> RectF(
                    content.right - side * 0.90f,
                    content.bottom - side * 0.88f,
                    content.right + side * 0.10f,
                    content.bottom + side * 0.12f,
                )
            }
            val bitmap = decode(uri)
            try {
                drawContain(canvas, bitmap, slot)
            } finally {
                bitmap.recycle()
            }
        }
    }

    private fun drawContain(canvas: Canvas, bitmap: Bitmap, slot: RectF) {
        val scale = minOf(slot.width() / bitmap.width, slot.height() / bitmap.height)
        val width = bitmap.width * scale
        val height = bitmap.height * scale
        val left = slot.centerX() - width / 2f
        val top = slot.centerY() - height / 2f
        canvas.drawBitmap(
            bitmap,
            null,
            RectF(left, top, left + width, top + height),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
    }

    private fun renderNinePatch(input: Bitmap, width: Int, height: Int): Bitmap {
        require(width >= 3 && height >= 3) { "Nine-patch hedefi çok küçük." }
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.TRANSPARENT)
        val content = renderCenterCrop(input, width - 2, height - 2)
        canvas.drawBitmap(content, 1f, 1f, Paint(Paint.FILTER_BITMAP_FLAG))
        content.recycle()

        addNinePatchMarkers(canvas, width, height)
        return output
    }

    private fun addNinePatchMarkers(canvas: Canvas, width: Int, height: Int) {
        // Full-content stretch markers make the newly generated .9.png valid for Android theme parsing.
        val marker = Paint().apply { color = Color.BLACK; strokeWidth = 1f }
        canvas.drawLine(1f, 0f, (width - 2).toFloat(), 0f, marker)
        canvas.drawLine(0f, 1f, 0f, (height - 2).toFloat(), marker)
    }

    private fun encode(bitmap: Bitmap, targetPath: String): ByteArray = ByteArrayOutputStream().use { output ->
        val format = when {
            targetPath.endsWith(".jpg", true) || targetPath.endsWith(".jpeg", true) -> Bitmap.CompressFormat.JPEG
            @Suppress("DEPRECATION") targetPath.endsWith(".webp", true) -> Bitmap.CompressFormat.WEBP
            else -> Bitmap.CompressFormat.PNG
        }
        val quality = if (format == Bitmap.CompressFormat.JPEG) 95 else 100
        check(bitmap.compress(format, quality, output)) { "Görsel yazılamadı: $targetPath" }
        output.toByteArray()
    }

    private companion object {
        const val ICON_SIZE = 192
        const val MASK_INSET = 48f
        const val BACKGROUND_INSET = 20f
    }
}
