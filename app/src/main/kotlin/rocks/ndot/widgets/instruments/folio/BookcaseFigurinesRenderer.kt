package rocks.ndot.widgets.instruments.folio

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import android.graphics.Bitmap
import kotlin.math.cos
import kotlin.math.sin

/**
 * MEZURA Phase 4 — Premium Crafted Bookcase Figurines Renderer.
 *
 * All 4 figurines are crafted with single-light top-left shading (135°):
 * 1. Calico Cat: Seated three-quarter view, round head, soft body, 3 color zones
 *    (cream, ginger, black) with 2dp feathered masks, fine fur strokes at 4% alpha,
 *    almond green eyes with 2 catchlights, rounded ears with inner pink gradient,
 *    and contact shadow under paws/tail that NEVER falls below the ledge.
 * 2. Pillar Candle: Vertical wax cylinder gradient, horizontal growth lines, soft drip,
 *    concave melt pool, curved wick, 3-layer flame with 12 fps 4-frame flicker animation,
 *    radial ambient glow (Screen blend), and contact shadow on ledge.
 * 3. Crescent Moon: 4-stop brass gradient, engraved rim, diagonal specular streak,
 *    hammered texture stipples, standing on walnut & brass plinth.
 * 4. Brass Hourglass: Two turned brass plates, 3 baluster rods, double clear glass bulbs,
 *    partially filled top sand funnel, 1dp falling sand stream, bottom sand pyramid.
 */
object BookcaseFigurinesRenderer {
    private val ornamentBounds = mapOf(
        BookcaseFigurineType.POCKET_WATCH to android.graphics.Rect(65, 119, 578, 582),
        BookcaseFigurineType.BRASS_HOURGLASS to android.graphics.Rect(786, 50, 1105, 587),
        BookcaseFigurineType.PILLAR_CANDLE to android.graphics.Rect(132, 763, 499, 1156),
        BookcaseFigurineType.POTTED_POTHOS to android.graphics.Rect(640, 661, 1197, 1188)
    )
    private var ornamentAtlas: ImageBitmap? = null
    private val companionCache = mutableMapOf<ShelfArt.Kind, ShelfArt?>()

    @Synchronized
    private fun loadAtlas(context: Context): ImageBitmap? {
        if (ornamentAtlas == null) {
            ornamentAtlas = runCatching {
                context.assets.open("folio/shelf_ornaments.png").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
        return ornamentAtlas
    }

    @Synchronized
    private fun loadCompanion(context: Context, kind: ShelfArt.Kind): ShelfArt? {
        if (companionCache.containsKey(kind)) return companionCache[kind]
        val fileName = when (kind) {
            ShelfArt.Kind.CREAM -> "folio/companions/cream_white_cat_hd.png"
            ShelfArt.Kind.GINGER -> "folio/companions/ginger_tabby_cat_hd.png"
            ShelfArt.Kind.EDISON -> "folio/companions/amber_edison_lamp_hd.png"
        }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val loaded = runCatching {
            context.assets.open(fileName).use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.let { ShelfArt(kind, it) }
            }
        }.getOrNull()
        companionCache[kind] = loaded
        return loaded
    }

    private fun drawCompanionAsset(
        scope: DrawScope,
        context: Context,
        type: BookcaseFigurineType,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean,
        motion: ShelfMotion?
    ): Boolean {
        val kind = when (type) {
            BookcaseFigurineType.CALICO_CAT, BookcaseFigurineType.SITTING_CAT ->
                ShelfArt.Kind.CREAM
            BookcaseFigurineType.GINGER_CAT -> ShelfArt.Kind.GINGER
            BookcaseFigurineType.BANKERS_LAMP -> ShelfArt.Kind.EDISON
            else -> return false
        }
        val art = loadCompanion(context, kind) ?: return false
        val nc = scope.drawContext.canvas.nativeCanvas
        val slotX = x + width / 2f
        val baseY = y + height
        val boxPx = when (kind) {
            ShelfArt.Kind.CREAM -> maxOf(width * 1.35f, height * 1.22f)
            ShelfArt.Kind.GINGER -> maxOf(width * 1.28f, height * 1.15f)
            ShelfArt.Kind.EDISON -> maxOf(width * 1.15f, height * 1.18f)
        }
        if (kind == ShelfArt.Kind.EDISON) {
            art.light(nc, slotX, baseY, boxPx)
        }
        art.draw(
            c = nc,
            x = slotX,
            baseY = baseY,
            boxPx = boxPx,
            topY = baseY - (5.28f * scope.density),
            fasciaY = baseY + (15.36f * scope.density),
            shadows = showShadow,
            motion = motion,
            mirror = false
        )
        return true
    }

    private data class OwlAsset(val image: ImageBitmap, val bounds: android.graphics.Rect)
    private val owlCache = mutableMapOf<BookcaseFigurineType, OwlAsset?>()

    private fun drawOwlAsset(
        scope: DrawScope, context: Context, type: BookcaseFigurineType,
        x: Float, y: Float, width: Float, height: Float, showShadow: Boolean, lids: Float
    ): Boolean {
        val name = when (type) {
            BookcaseFigurineType.OWL_BOOKENDS -> "tawny_owl.png"
            BookcaseFigurineType.CARAMEL_OWLET -> "caramel_owlet.png"
            else -> return false
        }
        val asset = owlCache.getOrPut(type) {
            runCatching {
                context.assets.open("folio/companions/$name").use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 2 })
                        ?: return@use null
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    var left = bitmap.width
                    var right = 0
                    var top = bitmap.height
                    var bottom = 0
                    for (row in 0 until bitmap.height) {
                        for (column in 0 until bitmap.width) {
                            if (pixels[row * bitmap.width + column] ushr 24 < 128) continue
                            left = minOf(left, column)
                            right = maxOf(right, column + 1)
                            top = minOf(top, row)
                            bottom = maxOf(bottom, row + 1)
                        }
                    }
                    if (right <= left || bottom <= top) null
                    else OwlAsset(bitmap.asImageBitmap(), android.graphics.Rect(left, top, right, bottom))
                }
            }.getOrNull()
        } ?: return false
        val bounds = asset.bounds
        val scale = minOf(width / bounds.width(), height / bounds.height())
        val w = (bounds.width() * scale).roundToInt().coerceAtLeast(1)
        val h = (bounds.height() * scale).roundToInt().coerceAtLeast(1)
        val floor = y + height
        val left = x + (width - w) / 2f
        if (showShadow) scope.drawOval(Color(0x650F0905), Offset(left + w * .2f, floor - scope.density),
            Size(w * .60f, 2f * scope.density))
        scope.drawImage(asset.image,
            srcOffset = IntOffset(bounds.left, bounds.top),
            srcSize = IntSize(bounds.width(), bounds.height()),
            dstOffset = IntOffset(left.roundToInt(), floor.roundToInt() - h),
            dstSize = IntSize(w, h), filterQuality = FilterQuality.High)
        if(lids > 0f) {
            val tawny = type == BookcaseFigurineType.OWL_BOOKENDS
            val canvas = scope.drawContext.canvas.nativeCanvas
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            for (side in 0..1) {
                val ex = left + w * (if(tawny) if(side==0) .38f else .67f else if(side==0) .245f else .535f)
                val ey = floor-h + h * (if(tawny) if(side==0) .337f else .281f else if(side==0) .25f else .209f)
                val r = w * if(tawny) .09f else .08f
                canvas.save()
                canvas.translate(ex,ey)
                val edge = r*(lids*1.4f-1.15f)
                val mask = android.graphics.Path().apply { addOval(-r,-r,r,r,android.graphics.Path.Direction.CW) }
                canvas.clipPath(mask)
                paint.color=if(tawny) 0xFFBB7642.toInt() else 0xFF846043.toInt()
                canvas.drawRect(-r,-r,r,edge,paint)
                canvas.drawRect(-r, r*(1f-lids*.8f),r,r,paint)
                paint.color=0xFF412919.toInt()
                paint.strokeWidth=r*.17f
                canvas.drawLine(-r,edge,r,edge,paint)
                canvas.restore()
            }
        }
        return true
    }

    private fun drawOrnament(
        scope: DrawScope, context: Context, type: BookcaseFigurineType,
        x: Float, y: Float, width: Float, height: Float, showShadow: Boolean
    ): Boolean {
        val source = ornamentBounds[type] ?: return false
        val atlas = loadAtlas(context) ?: return false
        val scale = minOf(width / source.width(), height / source.height())
        val renderedWidth = (source.width() * scale).roundToInt().coerceAtLeast(1)
        val renderedHeight = (source.height() * scale).roundToInt().coerceAtLeast(1)
        val left = x + (width - renderedWidth) / 2
        val floor = y + height
        if (showShadow) {
            val contactWidth = renderedWidth * if (type == BookcaseFigurineType.PILLAR_CANDLE) .22f else .70f
            scope.drawOval(Color(0x770C0907),
                Offset(x + (width - contactWidth) / 2f, floor - scope.density * .8f),
                Size(contactWidth, scope.density * 1.6f))
        }
        scope.drawImage(atlas, srcOffset = IntOffset(source.left, source.top),
            srcSize = IntSize(source.width(), source.height()),
            dstOffset = IntOffset(left.roundToInt(), (floor - renderedHeight + if (type == BookcaseFigurineType.PILLAR_CANDLE) scope.density * .65f else if(type == BookcaseFigurineType.POTTED_POTHOS) scope.density * .45f else 0f).roundToInt()),
            dstSize = IntSize(renderedWidth, renderedHeight), filterQuality = FilterQuality.High)
        return true
    }


    fun drawFigurine(
        drawScope: DrawScope,
        type: BookcaseFigurineType,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean,
        flameTick: Float = 0f,
        hasBacklight: Boolean = false,
        isBehindBooks: Boolean = false,
        context: Context? = null,
        motion: ShelfMotion? = null
    ) {
        if (type == BookcaseFigurineType.NONE) return
        if (context != null && drawCompanionAsset(drawScope, context, type, x, y, width, height, showShadow, motion)) return
        if (context != null && drawOwlAsset(drawScope, context, type, x, y, width, height, showShadow, motion?.lids ?: 0f)) return
        if (PremiumShelfFigures.draw(drawScope, type, x, y, width, height, showShadow)) return
        if (context != null && drawOrnament(drawScope, context, type, x, y, width, height, showShadow)) return

        val cx = x + width / 2f
        val bottomY = y + height

        // 1. Subtle warm backlight behind figures on dark wood (#26FFD08A, radius 44dp)
        if (hasBacklight) {
            val glowRadius = (width * 0.95f).coerceAtLeast(height * 0.70f)
            val glowCenterY = y + height * 0.42f
            drawScope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x38FFD08A), Color(0x18FFD08A), Color.Transparent),
                    center = Offset(cx, glowCenterY),
                    radius = glowRadius
                ),
                center = Offset(cx, glowCenterY),
                radius = glowRadius
            )
        }

        // 2. Pedestal riser when BEHIND_BOOKS
        var actualY = y
        var actualH = height
        if (isBehindBooks) {
            val riserH = height * 0.20f
            val riserW = width * 0.74f
            val riserX = cx - riserW / 2f
            val riserY = bottomY - riserH

            // 3D carved wood/brass pedestal riser
            drawScope.drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFC49A45), Color(0xFF8B6420), Color(0xFF5A3C10)),
                    startY = riserY,
                    endY = bottomY
                ),
                topLeft = Offset(riserX, riserY),
                size = Size(riserW, riserH),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawScope.drawLine(
                color = Color(0x60FFE8A8),
                start = Offset(riserX + 2f, riserY + 1f),
                end = Offset(riserX + riserW - 2f, riserY + 1f),
                strokeWidth = 1.2f
            )
            actualH = height - riserH * 0.85f
            actualY = y - riserH * 0.15f
        }

        when (type) {
            BookcaseFigurineType.NONE -> Unit
            BookcaseFigurineType.POTTED_POTHOS -> drawPothos(drawScope, x, actualY, width, actualH)
            BookcaseFigurineType.CALICO_CAT,
            BookcaseFigurineType.GINGER_CAT,
            BookcaseFigurineType.SITTING_CAT -> drawSittingCat(drawScope, x, actualY, width, actualH, showShadow)
            BookcaseFigurineType.PILLAR_CANDLE -> drawAmberCandle(drawScope, x, actualY, width, actualH, flameTick)
            BookcaseFigurineType.BRASS_HOURGLASS,
            BookcaseFigurineType.CRESCENT_MOON -> drawBrassHourglass(drawScope, x, actualY, width, actualH, showShadow)
            BookcaseFigurineType.POCKET_WATCH -> drawDeskClock(drawScope, x, actualY, width, actualH)
            BookcaseFigurineType.BANKERS_LAMP -> drawBankersLamp(drawScope, x, actualY, width, actualH, showShadow)
            BookcaseFigurineType.CARAMEL_OWLET,
            BookcaseFigurineType.OWL_BOOKENDS -> drawOwlBookends(drawScope, x, actualY, width, actualH, showShadow)
        }
    }

    // =========================================================================
    // 1. SITTING CALICO LIBRARY CAT (Section 9.1)
    // =========================================================================
    private fun drawDeskClock(scope: DrawScope, x: Float, y: Float, width: Float, height: Float) = with(scope) {
        val bottom = y + height
        val left = x + width * .08f
        val bodyWidth = width * .84f
        val top = bottom - height * .70f
        val corner = CornerRadius(width * .13f)
        val center = Offset(left + bodyWidth * .49f, top + height * .34f)
        val radius = bodyWidth * .34f
        drawOval(Color(0x700C0805), Offset(left - width * .06f, bottom - height * .06f), Size(bodyWidth * 1.12f, height * .09f))
        drawRoundRect(Color(0xFF492C20), Offset(left + width * .06f, top + height * .025f), Size(bodyWidth, height * .64f), corner)
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFAB7953), Color(0xFF68402E), Color(0xFF392419)), Offset(left, top), Offset(left + bodyWidth, bottom)),
            Offset(left, top), Size(bodyWidth, height * .64f), corner)
        drawRoundRect(Color(0xFF37231A), Offset(left - width * .025f, bottom - height * .10f), Size(bodyWidth + width * .05f, height * .10f), CornerRadius(width * .035f))
        drawCircle(Color(0xFF35241A), radius * 1.18f, center)
        drawCircle(Brush.linearGradient(listOf(Color(0xFFF6D99A), Color(0xFF9F6C34), Color(0xFFDDAC66)), center - Offset(radius, radius), center + Offset(radius, radius)), radius * 1.10f, center)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFEF4D9), Color(0xFFDECC9E)), center - Offset(radius * .25f, radius * .25f), radius * 1.4f), radius * .91f, center)
        repeat(12) { tick ->
            val angle = Math.PI * tick / 6
            val vector = Offset(sin(angle).toFloat(), -cos(angle).toFloat())
            drawLine(Color(0xFF3D3529), center + vector * (radius * (if (tick % 3 == 0) .63f else .72f)),
                center + vector * (radius * .82f), width * .021f)
        }
        drawLine(Color(0xFF342B22), center, center + Offset(-radius * .38f, -radius * .27f), width * .038f)
        drawLine(Color(0xFF342B22), center, center + Offset(radius * .52f, -radius * .43f), width * .023f)
        drawLine(Color(0xFFAB583B), center, center + Offset(radius * .09f, radius * .65f), width * .011f)
        drawCircle(Color(0xFF7C5133), width * .035f, center)
    }

    private fun drawAmberCandle(scope: DrawScope, x: Float, y: Float, width: Float, height: Float, phase: Float) = with(scope) {
        val center = x + width * .5f
        val floor = y + height
        val glassWidth = width * .62f
        val left = center - glassWidth / 2
        val top = floor - height * .54f
        val lip = height * .12f
        val flameHeight = height * (.20f + .016f * sin(phase * 3f))
        val wick = Offset(center, top + lip * .56f)
        drawOval(Color(0x630B0804), Offset(left - width * .07f, floor - height * .065f), Size(glassWidth + width * .14f, height * .08f))
        drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF5B3119), Color(0xFFC48647), Color(0xFF9D5525), Color(0xFF4B2A1A)), left, left + glassWidth),
            Offset(left, top + lip * .38f), Size(glassWidth, floor - top - lip * .38f), CornerRadius(width * .10f))
        drawOval(Color(0xFF663A23), Offset(left, top), Size(glassWidth, lip))
        drawOval(Color(0xFFF4D8A6), Offset(left + glassWidth * .07f, top + lip * .12f), Size(glassWidth * .86f, lip * .72f))
        drawOval(Color(0xC5FFE2A7), Offset(left, top), Size(glassWidth, lip), style = Stroke(width * .023f))
        drawLine(Color(0xFF41271D), wick, wick - Offset(0f, flameHeight * .16f), width * .04f)
        val flame = Path().apply {
            moveTo(wick.x, wick.y - flameHeight * .05f)
            cubicTo(wick.x - width * .14f, wick.y - flameHeight * .35f, wick.x - width * .04f, wick.y - flameHeight * .83f, wick.x + width * .045f, wick.y - flameHeight)
            cubicTo(wick.x + width * .015f, wick.y - flameHeight * .63f, wick.x + width * .19f, wick.y - flameHeight * .36f, wick.x, wick.y - flameHeight * .05f)
            close()
        }
        drawCircle(Brush.radialGradient(listOf(Color(0x55FFC564), Color.Transparent), wick - Offset(0f, flameHeight * .5f), width * .48f),
            width * .48f, wick - Offset(0f, flameHeight * .5f))
        drawPath(flame, Brush.verticalGradient(listOf(Color(0xFFFFBD62), Color(0xFFFFF5C6), Color(0xFFE96A31)), wick.y - flameHeight, wick.y))
        drawLine(Color(0x78FFD28B), Offset(left + glassWidth * .19f, top + lip), Offset(left + glassWidth * .19f, floor - lip * .55f), width * .026f)
        drawOval(Color(0x55E7B474), Offset(left + glassWidth * .08f, floor - lip * .58f), Size(glassWidth * .84f, lip * .54f), style = Stroke(width * .014f))
    }

    internal fun drawPothos(scope: DrawScope, x: Float, y: Float, width: Float, height: Float) = with(scope) {
        val center = x + width * .54f
        val bottom = y + height
        val rim = bottom - height * .29f
        drawOval(Color(0x550A0805), Offset(x + width * .14f, bottom - height * .05f), Size(width * .78f, height * .05f))
        val pot = Path().apply {
            moveTo(center - width * .26f, rim)
            lineTo(center + width * .26f, rim)
            quadraticTo(center + width * .21f, bottom, center + width * .14f, bottom)
            lineTo(center - width * .14f, bottom)
            quadraticTo(center - width * .21f, bottom, center - width * .26f, rim)
            close()
        }
        drawPath(pot, Brush.horizontalGradient(listOf(Color(0xFF74452F), Color(0xFFD49E71), Color(0xFF815239)), center - width * .26f, center + width * .26f))
        drawOval(Color(0xFF523B29), Offset(center - width * .26f, rim - height * .03f), Size(width * .52f, height * .06f))
        drawOval(Color(0xFFC7956F), Offset(center - width * .26f, rim - height * .034f), Size(width * .52f, height * .07f), style = Stroke(width * .025f))
        val tips = listOf(.13f to .36f, .24f to .12f, .49f to .05f, .68f to .17f, .86f to .36f, .90f to .56f, .20f to .62f)
        tips.forEachIndexed { index, (lx, ly) ->
            val tip = Offset(x + lx * width, y + ly * height)
            val bend = Offset((tip.x + center) / 2f, tip.y - height * .10f)
            val stem = Path().apply { moveTo(center, rim); quadraticTo(bend.x, bend.y, tip.x, tip.y) }
            drawPath(stem, Color(0xFF485936), style = Stroke(width * .018f))
            val leafW = width * .21f
            val leafH = height * .19f
            val leaf = Path().apply {
                moveTo(tip.x, tip.y - leafH * .4f)
                cubicTo(tip.x - leafW, tip.y - leafH, tip.x - leafW * .76f, tip.y + leafH * .30f, tip.x, tip.y + leafH * .66f)
                cubicTo(tip.x + leafW * .85f, tip.y + leafH * .26f, tip.x + leafW * .72f, tip.y - leafH, tip.x, tip.y - leafH * .4f)
                close()
            }
            val light = if (index % 2 == 0) Color(0xFFA5A361) else Color(0xFF749358)
            drawPath(leaf, Brush.linearGradient(listOf(light, Color(0xFF324B32)), tip, tip + Offset(leafW, leafH)))
            drawLine(Color(0x55DACD89), tip - Offset(0f, leafH * .36f), tip + Offset(0f, leafH * .48f), width * .009f)
        }
    }

    fun drawSittingCat(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean
    ) {
        val cx = x + width / 2f
        val bottomY = y + height

        // Contact drop shadow on shelf ledge: 3.5dp tall under contact points, strictly <= bottomY
        if (showShadow) {
            val shadowH = height * 0.055f
            drawScope.drawOval(
                color = Color(0x75000000), // 46% dark contact shadow
                topLeft = Offset(cx - width * 0.40f, bottomY - shadowH),
                size = Size(width * 0.80f, shadowH)
            )
        }

        // Soft ambient wall shadow behind cat (key light top-left -> offset right 2dp, down 3dp)
        if (showShadow) {
            drawScope.drawOval(
                color = Color(0x28000000),
                topLeft = Offset(cx - width * 0.32f + 4f, y + height * 0.20f + 5f),
                size = Size(width * 0.68f, height * 0.70f)
            )
        }

        // A. Cat body base (warm ivory bib & belly with 3-quarter directional shading)
        val bodyPath = Path().apply {
            moveTo(cx - width * 0.28f, bottomY - height * 0.04f)
            cubicTo(
                cx - width * 0.40f, bottomY - height * 0.26f,
                cx - width * 0.34f, bottomY - height * 0.54f,
                cx - width * 0.18f, bottomY - height * 0.62f
            )
            lineTo(cx + width * 0.18f, bottomY - height * 0.62f)
            cubicTo(
                cx + width * 0.38f, bottomY - height * 0.54f,
                cx + width * 0.44f, bottomY - height * 0.26f,
                cx + width * 0.30f, bottomY - height * 0.04f
            )
            close()
        }
        val ivoryBodyBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFFFFDF7), // Lit left belly
                Color(0xFFFAF5ED), // Mid belly
                Color(0xFFE8DFCD), // Right body shadow
                Color(0xFFD4C7B2)  // Underside occlusion
            ),
            startX = cx - width * 0.40f,
            endX = cx + width * 0.40f
        )
        drawScope.drawPath(bodyPath, ivoryBodyBrush)

        // B. Calico Ginger / Amber patches (left flank & shoulder) with 3-stop gradient
        val gingerFlankPath = Path().apply {
            moveTo(cx - width * 0.20f, bottomY - height * 0.60f)
            cubicTo(
                cx - width * 0.40f, bottomY - height * 0.48f,
                cx - width * 0.38f, bottomY - height * 0.24f,
                cx - width * 0.19f, bottomY - height * 0.12f
            )
            lineTo(cx - width * 0.07f, bottomY - height * 0.24f)
            cubicTo(
                cx - width * 0.14f, bottomY - height * 0.42f,
                cx - width * 0.09f, bottomY - height * 0.52f,
                cx - width * 0.20f, bottomY - height * 0.60f
            )
            close()
        }
        val gingerBrush = Brush.radialGradient(
            colors = listOf(Color(0xFFE27C38), Color(0xFFC86A2E), Color(0xFF984514)),
            center = Offset(cx - width * 0.22f, bottomY - height * 0.38f),
            radius = width * 0.35f
        )
        drawScope.drawPath(gingerFlankPath, gingerBrush)

        // C. Espresso / Dark Chocolate patch (right shoulder & back) with 3-stop gradient
        val espressoFlankPath = Path().apply {
            moveTo(cx + width * 0.09f, bottomY - height * 0.58f)
            cubicTo(
                cx + width * 0.30f, bottomY - height * 0.52f,
                cx + width * 0.42f, bottomY - height * 0.34f,
                cx + width * 0.29f, bottomY - height * 0.10f
            )
            lineTo(cx + width * 0.16f, bottomY - height * 0.14f)
            cubicTo(
                cx + width * 0.22f, bottomY - height * 0.34f,
                cx + width * 0.15f, bottomY - height * 0.46f,
                cx + width * 0.09f, bottomY - height * 0.58f
            )
            close()
        }
        val espressoBrush = Brush.radialGradient(
            colors = listOf(Color(0xFF3E281C), Color(0xFF281911), Color(0xFF140B07)),
            center = Offset(cx + width * 0.24f, bottomY - height * 0.36f),
            radius = width * 0.35f
        )
        drawScope.drawPath(espressoFlankPath, espressoBrush)

        // D. Fine painterly fur strokes (4% alpha) along flank contours
        val lightFurStroke = Color(0x0CFFFFFF)
        val darkFurStroke = Color(0x0C000000)
        drawScope.drawLine(lightFurStroke, Offset(cx - width * 0.24f, bottomY - height * 0.45f), Offset(cx - width * 0.20f, bottomY - height * 0.40f), 1f)
        drawScope.drawLine(lightFurStroke, Offset(cx - width * 0.28f, bottomY - height * 0.35f), Offset(cx - width * 0.23f, bottomY - height * 0.30f), 1f)
        drawScope.drawLine(darkFurStroke, Offset(cx + width * 0.22f, bottomY - height * 0.42f), Offset(cx + width * 0.26f, bottomY - height * 0.37f), 1f)
        drawScope.drawLine(darkFurStroke, Offset(cx + width * 0.25f, bottomY - height * 0.32f), Offset(cx + width * 0.29f, bottomY - height * 0.27f), 1f)

        // E. Front Paws (two small rounded ovals resting flush on ledge)
        val pawW = width * 0.13f
        val pawH = height * 0.09f
        val leftPawX = cx - width * 0.14f
        val rightPawX = cx + width * 0.01f
        val pawY = bottomY - pawH

        val pawBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFAF5ED), Color(0xFFDFD5C2)),
            startY = pawY,
            endY = bottomY
        )
        drawScope.drawRoundRect(pawBrush, topLeft = Offset(leftPawX, pawY), size = Size(pawW, pawH), cornerRadius = CornerRadius(5f, 5f))
        drawScope.drawRoundRect(pawBrush, topLeft = Offset(rightPawX, pawY), size = Size(pawW, pawH), cornerRadius = CornerRadius(5f, 5f))

        // 1dp fine toe divider lines
        drawScope.drawLine(Color(0x408C7A65), Offset(leftPawX + pawW * 0.38f, bottomY - pawH * 0.45f), Offset(leftPawX + pawW * 0.38f, bottomY - 1f), 1f)
        drawScope.drawLine(Color(0x408C7A65), Offset(leftPawX + pawW * 0.72f, bottomY - pawH * 0.45f), Offset(leftPawX + pawW * 0.72f, bottomY - 1f), 1f)
        drawScope.drawLine(Color(0x408C7A65), Offset(rightPawX + pawW * 0.38f, bottomY - pawH * 0.45f), Offset(rightPawX + pawW * 0.38f, bottomY - 1f), 1f)
        drawScope.drawLine(Color(0x408C7A65), Offset(rightPawX + pawW * 0.72f, bottomY - pawH * 0.45f), Offset(rightPawX + pawW * 0.72f, bottomY - 1f), 1f)

        // F. Curled Tail wrapping around right paw, ending in an espresso black tip
        val tailPath = Path().apply {
            moveTo(cx + width * 0.26f, bottomY - height * 0.12f)
            cubicTo(
                cx + width * 0.48f, bottomY - height * 0.09f,
                cx + width * 0.44f, bottomY + 1f,
                cx + width * 0.18f, bottomY - 1f
            )
        }
        val tailBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFC86A2E), Color(0xFF8F4218), Color(0xFF281911)),
            start = Offset(cx + width * 0.26f, bottomY - height * 0.12f),
            end = Offset(cx + width * 0.18f, bottomY - 1f)
        )
        drawScope.drawPath(
            tailPath,
            brush = tailBrush,
            style = Stroke(width = width * 0.09f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )

        // G. Cat Head (Round, dimensional, with 6% lighter cheek highlight)
        val headY = y + height * 0.25f
        val headRadius = width * 0.28f

        // Head base radial gradient
        drawScope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFDF8), Color(0xFFFAF5ED), Color(0xFFE4DAC7)),
                center = Offset(cx - headRadius * 0.20f, headY - headRadius * 0.20f),
                radius = headRadius * 1.15f
            ),
            radius = headRadius,
            center = Offset(cx, headY)
        )

        // Cheeks with subtle 6% lighter highlight on lit left side
        drawScope.drawOval(
            color = Color(0x18FFFFFF),
            topLeft = Offset(cx - headRadius * 0.85f, headY - headRadius * 0.10f),
            size = Size(headRadius * 0.70f, headRadius * 0.55f)
        )

        // H. Ears (ROUNDED tips, not triangles!)
        val leftEarPath = Path().apply {
            moveTo(cx - headRadius * 0.88f, headY - headRadius * 0.32f)
            cubicTo(
                cx - headRadius * 0.82f, headY - headRadius * 0.85f,
                cx - headRadius * 0.70f, headY - headRadius * 1.30f,
                cx - headRadius * 0.58f, headY - headRadius * 1.32f // Rounded apex
            )
            cubicTo(
                cx - headRadius * 0.46f, headY - headRadius * 1.25f,
                cx - headRadius * 0.28f, headY - headRadius * 0.90f,
                cx - headRadius * 0.14f, headY - headRadius * 0.72f
            )
            close()
        }
        val gingerEarBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFD97232), Color(0xFFB85A1E)),
            start = Offset(cx - headRadius * 0.58f, headY - headRadius * 1.32f),
            end = Offset(cx - headRadius * 0.50f, headY - headRadius * 0.40f)
        )
        drawScope.drawPath(leftEarPath, gingerEarBrush)

        val rightEarPath = Path().apply {
            moveTo(cx + headRadius * 0.14f, headY - headRadius * 0.72f)
            cubicTo(
                cx + headRadius * 0.28f, headY - headRadius * 0.90f,
                cx + headRadius * 0.46f, headY - headRadius * 1.25f,
                cx + headRadius * 0.58f, headY - headRadius * 1.32f // Rounded apex
            )
            cubicTo(
                cx + headRadius * 0.70f, headY - headRadius * 1.30f,
                cx + headRadius * 0.82f, headY - headRadius * 0.85f,
                cx + headRadius * 0.88f, headY - headRadius * 0.32f
            )
            close()
        }
        val espressoEarBrush = Brush.linearGradient(
            colors = listOf(Color(0xFF38241A), Color(0xFF1E130D)),
            start = Offset(cx + headRadius * 0.58f, headY - headRadius * 1.32f),
            end = Offset(cx + headRadius * 0.50f, headY - headRadius * 0.40f)
        )
        drawScope.drawPath(rightEarPath, espressoEarBrush)

        // Inner pink-ginger ear gradient
        val leftInnerEar = Path().apply {
            moveTo(cx - headRadius * 0.76f, headY - headRadius * 0.38f)
            cubicTo(
                cx - headRadius * 0.68f, headY - headRadius * 0.82f,
                cx - headRadius * 0.60f, headY - headRadius * 1.14f,
                cx - headRadius * 0.56f, headY - headRadius * 1.15f
            )
            cubicTo(
                cx - headRadius * 0.48f, headY - headRadius * 1.08f,
                cx - headRadius * 0.36f, headY - headRadius * 0.80f,
                cx - headRadius * 0.26f, headY - headRadius * 0.68f
            )
            close()
        }
        val innerEarBrush = Brush.linearGradient(
            colors = listOf(Color(0xFFF3ABA5), Color(0xFFDE8278)),
            start = Offset(cx - headRadius * 0.56f, headY - headRadius * 1.15f),
            end = Offset(cx - headRadius * 0.50f, headY - headRadius * 0.45f)
        )
        drawScope.drawPath(leftInnerEar, innerEarBrush)

        // I. Ginger forehead blaze (right side)
        val blazePath = Path().apply {
            moveTo(cx + 1f, headY - headRadius * 0.76f)
            cubicTo(
                cx + headRadius * 0.40f, headY - headRadius * 0.65f,
                cx + headRadius * 0.65f, headY - headRadius * 0.55f,
                cx + headRadius * 0.48f, headY
            )
            cubicTo(
                cx + headRadius * 0.24f, headY - headRadius * 0.12f,
                cx + headRadius * 0.08f, headY - headRadius * 0.32f,
                cx + 1f, headY - headRadius * 0.76f
            )
            close()
        }
        drawScope.drawPath(blazePath, Color(0xFFC86A2E))

        // J. Almond-shaped Eyes with 2-stop green radial iris, pupil, and 2 catchlights
        val eyeW = headRadius * 0.38f
        val eyeH = headRadius * 0.30f
        val leftEyeCenter = Offset(cx - headRadius * 0.42f, headY - headRadius * 0.05f)
        val rightEyeCenter = Offset(cx + headRadius * 0.42f, headY - headRadius * 0.05f)

        for (ec in listOf(leftEyeCenter, rightEyeCenter)) {
            // Almond eye shape
            val eyePath = Path().apply {
                moveTo(ec.x - eyeW / 2f, ec.y)
                cubicTo(ec.x - eyeW * 0.25f, ec.y - eyeH * 0.60f, ec.x + eyeW * 0.25f, ec.y - eyeH * 0.60f, ec.x + eyeW / 2f, ec.y)
                cubicTo(ec.x + eyeW * 0.25f, ec.y + eyeH * 0.60f, ec.x - eyeW * 0.25f, ec.y + eyeH * 0.60f, ec.x - eyeW / 2f, ec.y)
                close()
            }
            // Green iris radial gradient (light emerald centre, dark rim)
            val irisBrush = Brush.radialGradient(
                colors = listOf(Color(0xFF98DB88), Color(0xFF65A856), Color(0xFF336028)),
                center = ec,
                radius = eyeW * 0.62f
            )
            drawScope.drawPath(eyePath, irisBrush)

            // Black vertical almond pupil
            drawScope.drawOval(
                color = Color(0xFF10160F),
                topLeft = Offset(ec.x - eyeW * 0.12f, ec.y - eyeH * 0.42f),
                size = Size(eyeW * 0.24f, eyeH * 0.84f)
            )

            // Two catchlights (white 90% main, secondary lower-right)
            drawScope.drawCircle(Color(0xE6FFFFFF), radius = 1.6f, center = Offset(ec.x - eyeW * 0.14f, ec.y - eyeH * 0.16f))
            drawScope.drawCircle(Color(0x99FFFFFF), radius = 0.9f, center = Offset(ec.x + eyeW * 0.10f, ec.y + eyeH * 0.14f))

            // Eyelid with 1dp soft top line
            val eyelidPath = Path().apply {
                moveTo(ec.x - eyeW / 2f, ec.y)
                cubicTo(ec.x - eyeW * 0.25f, ec.y - eyeH * 0.65f, ec.x + eyeW * 0.25f, ec.y - eyeH * 0.65f, ec.x + eyeW / 2f, ec.y)
            }
            drawScope.drawPath(eyelidPath, Color(0x60140D09), style = Stroke(width = 1.1f))
        }

        // K. Nose & Mouth
        val noseY = headY + headRadius * 0.30f
        val nosePath = Path().apply {
            moveTo(cx - 3.8f, noseY)
            lineTo(cx + 3.8f, noseY)
            lineTo(cx, noseY + 3.6f)
            close()
        }
        drawScope.drawPath(nosePath, Color(0xFFEFA39E))
        drawScope.drawPath(nosePath, Color(0x709C5A56), style = Stroke(width = 0.6f))

        // Two 0.6dp curved mouth lines
        val leftMouth = Path().apply {
            moveTo(cx, noseY + 3.6f)
            cubicTo(cx - 2.5f, noseY + 6.0f, cx - 5.5f, noseY + 5.5f, cx - 7.0f, noseY + 4.5f)
        }
        val rightMouth = Path().apply {
            moveTo(cx, noseY + 3.6f)
            cubicTo(cx + 2.5f, noseY + 6.0f, cx + 5.5f, noseY + 5.5f, cx + 7.0f, noseY + 4.5f)
        }
        drawScope.drawPath(leftMouth, Color(0x603A261D), style = Stroke(width = 0.7f))
        drawScope.drawPath(rightMouth, Color(0x603A261D), style = Stroke(width = 0.7f))

        // L. Whiskers: 0.5dp, cream at 60% alpha, 3 per side arching downward gracefully
        val whiskerColor = Color(0x99FAF5ED)
        // Left whiskers
        drawScope.drawLine(whiskerColor, Offset(cx - 7f, noseY + 4f), Offset(cx - headRadius * 1.25f, noseY + 2f), 0.6f)
        drawScope.drawLine(whiskerColor, Offset(cx - 7f, noseY + 5.5f), Offset(cx - headRadius * 1.30f, noseY + 8f), 0.6f)
        drawScope.drawLine(whiskerColor, Offset(cx - 7f, noseY + 7f), Offset(cx - headRadius * 1.20f, noseY + 14f), 0.6f)
        // Right whiskers
        drawScope.drawLine(whiskerColor, Offset(cx + 7f, noseY + 4f), Offset(cx + headRadius * 1.25f, noseY + 2f), 0.6f)
        drawScope.drawLine(whiskerColor, Offset(cx + 7f, noseY + 5.5f), Offset(cx + headRadius * 1.30f, noseY + 8f), 0.6f)
        drawScope.drawLine(whiskerColor, Offset(cx + 7f, noseY + 7f), Offset(cx + headRadius * 1.20f, noseY + 14f), 0.6f)
    }

    // =========================================================================
    // 2. LIVING WAX PILLAR CANDLE (Section 9.2)
    // =========================================================================
    fun drawPillarCandle(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean,
        flameTick: Float
    ) {
        val cx = x + width / 2f
        val bottomY = y + height
        val candleW = width * 0.68f
        val candleH = height * 0.58f
        val candleTopY = bottomY - candleH

        // Contact shadow strictly <= bottomY
        if (showShadow) {
            val shadowH = 3.5f
            drawScope.drawOval(
                color = Color(0x65000000),
                topLeft = Offset(cx - candleW * 0.48f, bottomY - shadowH),
                size = Size(candleW * 0.96f, shadowH)
            )
        }

        // 12 fps 4-frame flicker animation calculation
        val frameIdx = ((flameTick * 12f).toInt() % 4 + 4) % 4
        val (flameSway, flameScale) = when (frameIdx) {
            0 -> Pair(0f, 1.0f)
            1 -> Pair(1.4f, 1.05f)
            2 -> Pair(-1.1f, 0.96f)
            else -> Pair(0.7f, 1.02f)
        }

        val flameX = cx + flameSway
        val flameBaseY = candleTopY - 3f
        val flameH = height * 0.28f * flameScale
        val flameW = width * 0.25f

        // Warm radial ambient glow behind flame (Screen blend effect)
        drawScope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55FFD08A), Color(0x25FFA834), Color.Transparent),
                center = Offset(flameX, flameBaseY - flameH * 0.5f),
                radius = width * 1.6f
            ),
            radius = width * 1.6f,
            center = Offset(flameX, flameBaseY - flameH * 0.5f)
        )

        // Candle Wax Cylinder (Vertical gradient: light left, base middle, shadow right)
        val candleBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFFAF5EC), // Highlight left (key light 135°)
                Color(0xFFEDE4D4), // Base middle
                Color(0xFFDCD1BD), // Right mid
                Color(0xFFB8A992)  // Right shadow
            ),
            startX = cx - candleW / 2f,
            endX = cx + candleW / 2f
        )
        drawScope.drawRoundRect(
            brush = candleBrush,
            topLeft = Offset(cx - candleW / 2f, candleTopY),
            size = Size(candleW, candleH),
            cornerRadius = CornerRadius(5f, 5f)
        )

        // Faint horizontal growth lines at 6% alpha
        val growthLineColor = Color(0x0F000000)
        drawScope.drawLine(growthLineColor, Offset(cx - candleW * 0.45f, candleTopY + candleH * 0.25f), Offset(cx + candleW * 0.45f, candleTopY + candleH * 0.25f), 0.8f)
        drawScope.drawLine(growthLineColor, Offset(cx - candleW * 0.46f, candleTopY + candleH * 0.50f), Offset(cx + candleW * 0.46f, candleTopY + candleH * 0.50f), 0.8f)
        drawScope.drawLine(growthLineColor, Offset(cx - candleW * 0.45f, candleTopY + candleH * 0.75f), Offset(cx + candleW * 0.45f, candleTopY + candleH * 0.75f), 0.8f)

        // Soft wax drip running down left flank
        val dripPath = Path().apply {
            moveTo(cx - candleW * 0.32f, candleTopY)
            cubicTo(
                cx - candleW * 0.34f, candleTopY + candleH * 0.22f,
                cx - candleW * 0.28f, candleTopY + candleH * 0.38f,
                cx - candleW * 0.30f, candleTopY + candleH * 0.44f
            )
            cubicTo(
                cx - candleW * 0.26f, candleTopY + candleH * 0.42f,
                cx - candleW * 0.24f, candleTopY + candleH * 0.20f,
                cx - candleW * 0.24f, candleTopY
            )
            close()
        }
        drawScope.drawPath(dripPath, Color(0xFFFBF8F0))

        // 1dp darker band at bottom
        drawScope.drawRect(
            color = Color(0x35A89880),
            topLeft = Offset(cx - candleW / 2f, bottomY - 2f),
            size = Size(candleW, 2f)
        )

        // Shallow melt pool: ellipse with warm gradient (#F6D9A0 centre to #D9B17A edge)
        val meltPoolBrush = Brush.radialGradient(
            colors = listOf(Color(0xFFF6D9A0), Color(0xFFD9B17A)),
            center = Offset(cx, candleTopY),
            radius = candleW * 0.48f
        )
        drawScope.drawOval(
            brush = meltPoolBrush,
            topLeft = Offset(cx - candleW * 0.48f, candleTopY - 3f),
            size = Size(candleW * 0.96f, 6.5f)
        )

        // 1.2dp dark curved wick
        val wickPath = Path().apply {
            moveTo(cx, candleTopY + 1f)
            cubicTo(cx - 0.5f, candleTopY - 1.5f, cx + 0.8f, flameBaseY + 1.5f, flameX, flameBaseY)
        }
        drawScope.drawPath(wickPath, Color(0xFF1E140C), style = Stroke(width = 1.3f))

        // Living 3-layer teardrop flame
        // Layer 1: Outer amber flame
        val outerFlamePath = Path().apply {
            moveTo(flameX, flameBaseY - flameH)
            cubicTo(
                flameX + flameW * 0.65f, flameBaseY - flameH * 0.55f,
                flameX + flameW * 0.55f, flameBaseY,
                flameX, flameBaseY
            )
            cubicTo(
                flameX - flameW * 0.55f, flameBaseY,
                flameX - flameW * 0.65f, flameBaseY - flameH * 0.55f,
                flameX, flameBaseY - flameH
            )
            close()
        }
        val outerFlameBrush = Brush.verticalGradient(
            colors = listOf(Color(0xFFE65A1E), Color(0xFFFF9E24), Color(0xFFFFC844)),
            startY = flameBaseY - flameH,
            endY = flameBaseY
        )
        drawScope.drawPath(outerFlamePath, outerFlameBrush)

        // Layer 2: Mid golden yellow flame
        val midFlamePath = Path().apply {
            moveTo(flameX, flameBaseY - flameH * 0.82f)
            cubicTo(
                flameX + flameW * 0.45f, flameBaseY - flameH * 0.45f,
                flameX + flameW * 0.38f, flameBaseY,
                flameX, flameBaseY
            )
            cubicTo(
                flameX - flameW * 0.38f, flameBaseY,
                flameX - flameW * 0.45f, flameBaseY - flameH * 0.45f,
                flameX, flameBaseY - flameH * 0.82f
            )
            close()
        }
        drawScope.drawPath(midFlamePath, Color(0xFFFFE066))

        // Layer 3: Inner brilliant pure white core
        val innerFlamePath = Path().apply {
            moveTo(flameX, flameBaseY - flameH * 0.62f)
            cubicTo(
                flameX + flameW * 0.26f, flameBaseY - flameH * 0.35f,
                flameX + flameW * 0.22f, flameBaseY,
                flameX, flameBaseY
            )
            cubicTo(
                flameX - flameW * 0.22f, flameBaseY,
                flameX - flameW * 0.26f, flameBaseY - flameH * 0.35f,
                flameX, flameBaseY - flameH * 0.62f
            )
            close()
        }
        drawScope.drawPath(innerFlamePath, Color(0xFFFFFFFF))
    }

    // =========================================================================
    // 3. HAMMERED BRASS CRESCENT MOON (Sections 9.3 & 9.5)
    // =========================================================================
    fun drawCrescentMoon(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean
    ) {
        val cx = x + width / 2f
        val bottomY = y + height

        // Contact shadow strictly <= bottomY
        if (showShadow) {
            val shadowH = 3.5f
            drawScope.drawOval(
                color = Color(0x65000000),
                topLeft = Offset(cx - width * 0.38f, bottomY - shadowH),
                size = Size(width * 0.76f, shadowH)
            )
        }

        // Stepped Pedestal Base (Walnut block + brass collar)
        val baseW = width * 0.72f
        val baseH = height * 0.13f
        val baseY = bottomY - baseH
        drawScope.drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF5A3622), Color(0xFF381F12)),
                startY = baseY,
                endY = bottomY
            ),
            topLeft = Offset(cx - baseW / 2f, baseY),
            size = Size(baseW, baseH),
            cornerRadius = CornerRadius(4f, 4f)
        )

        val plinthW = baseW * 0.76f
        val plinthH = height * 0.065f
        val plinthY = baseY - plinthH
        drawScope.drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF4D4), Color(0xFFE2B762), Color(0xFF8A6224)),
                startY = plinthY,
                endY = baseY
            ),
            topLeft = Offset(cx - plinthW / 2f, plinthY),
            size = Size(plinthW, plinthH),
            cornerRadius = CornerRadius(3f, 3f)
        )

        // Sculpted Crescent Moon with 4-stop brass material
        val moonCenterY = y + height * 0.42f
        val outerRadius = width * 0.42f
        val innerRadius = width * 0.36f
        val innerOffsetX = width * 0.18f

        val moonPath = Path().apply {
            arcTo(
                androidx.compose.ui.geometry.Rect(
                    center = Offset(cx - width * 0.04f, moonCenterY),
                    radius = outerRadius
                ),
                startAngleDegrees = -120f,
                sweepAngleDegrees = 240f,
                forceMoveTo = false
            )
            arcTo(
                androidx.compose.ui.geometry.Rect(
                    center = Offset(cx - width * 0.04f + innerOffsetX, moonCenterY),
                    radius = innerRadius
                ),
                startAngleDegrees = 120f,
                sweepAngleDegrees = -240f,
                forceMoveTo = false
            )
            close()
        }

        // 4-stop brass gradient (highlight, mid, dark, rim)
        val moonGradient = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFF4D4), // Specular highlight
                Color(0xFFE2B762), // Mid brass
                Color(0xFF8A6224), // Dark shadow
                Color(0xFF5A3E12)  // Rim bevel
            ),
            center = Offset(cx - outerRadius * 0.35f, moonCenterY - outerRadius * 0.35f),
            radius = outerRadius * 1.25f
        )
        drawScope.drawPath(moonPath, moonGradient)

        // Engraved rim: 1dp inner dark line, 1dp inner light line
        drawScope.drawPath(
            moonPath,
            Color(0x5538240A),
            style = Stroke(width = 1.6f)
        )
        drawScope.drawPath(
            moonPath,
            Color(0x60FFF4D4),
            style = Stroke(width = 0.8f)
        )

        // Diagonal specular streak at 18% alpha
        val streakPath = Path().apply {
            moveTo(cx - outerRadius * 0.50f, moonCenterY - outerRadius * 0.60f)
            lineTo(cx - outerRadius * 0.10f, moonCenterY + outerRadius * 0.20f)
        }
        drawScope.drawPath(streakPath, Color(0x2EFFFFFF), style = Stroke(width = 3.5f, cap = androidx.compose.ui.graphics.StrokeCap.Round))

        // Hammered stipple depressions
        val stippleColor = Color(0x35402A08)
        for (i in 0 until 14) {
            val angle = -1.2f + (i * 0.18f)
            val rad = outerRadius * 0.72f
            val dotX = cx - width * 0.04f + cos(angle) * rad
            val dotY = moonCenterY + sin(angle) * rad
            drawScope.drawCircle(stippleColor, radius = 1.3f, center = Offset(dotX, dotY))
        }
    }

    // =========================================================================
    // 4. HOROLOGICAL BRASS HOURGLASS (Sections 9.3 & 9.4)
    // =========================================================================
    fun drawBrassHourglass(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean
    ) {
        val cx = x + width / 2f
        val bottomY = y + height

        // Contact shadow strictly <= bottomY
        if (showShadow) {
            val shadowH = 3.5f
            drawScope.drawOval(
                color = Color(0x65000000),
                topLeft = Offset(cx - width * 0.38f, bottomY - shadowH),
                size = Size(width * 0.76f, shadowH)
            )
        }

        val plateW = width * 0.72f
        val plateH = height * 0.09f
        val topPlateY = y + height * 0.08f
        val botPlateY = bottomY - plateH

        // 4-stop turned brass plates
        val brassPlateBrush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF5A3E12), Color(0xFF8A6224), Color(0xFFE2B762), Color(0xFFFFF4D4), Color(0xFF8A6224)),
            startX = cx - plateW / 2f,
            endX = cx + plateW / 2f
        )
        // Top plate
        drawScope.drawRoundRect(brassPlateBrush, topLeft = Offset(cx - plateW / 2f, topPlateY), size = Size(plateW, plateH), cornerRadius = CornerRadius(4f, 4f))
        // Bottom plate
        drawScope.drawRoundRect(brassPlateBrush, topLeft = Offset(cx - plateW / 2f, botPlateY), size = Size(plateW, plateH), cornerRadius = CornerRadius(4f, 4f))

        // Turned Brass Baluster Rods
        val rodColor = Color(0xFFE2B762)
        val leftRodX = cx - plateW * 0.40f
        val centerRodX = cx
        val rightRodX = cx + plateW * 0.40f
        val glassTopY = topPlateY + plateH
        val glassBotY = botPlateY

        for (rx in listOf(leftRodX, rightRodX)) {
            drawScope.drawLine(rodColor, Offset(rx, glassTopY), Offset(rx, glassBotY), strokeWidth = 2.2f)
            // Specular streak on rods
            drawScope.drawLine(Color(0x40FFFFFF), Offset(rx - 0.5f, glassTopY + 2f), Offset(rx - 0.5f, glassBotY - 2f), strokeWidth = 0.8f)
        }

        // Double Glass Bulbs narrowing at waist
        val waistY = (glassTopY + glassBotY) / 2f
        val highlight = Color(0xA0E8FAF5)
        val bulbW = plateW * 0.62f

        val topBulbPath = Path().apply {
            moveTo(cx - bulbW / 2f, glassTopY)
            cubicTo(
                cx - bulbW / 2f, waistY - 8f,
                cx - 3.5f, waistY - 2f,
                cx - 2.5f, waistY
            )
            lineTo(cx + 2.5f, waistY)
            cubicTo(
                cx + 3.5f, waistY - 2f,
                cx + bulbW / 2f, waistY - 8f,
                cx + bulbW / 2f, glassTopY
            )
            close()
        }
        val botBulbPath = Path().apply {
            moveTo(cx - 2.5f, waistY)
            cubicTo(
                cx - 3.5f, waistY + 2f,
                cx - bulbW / 2f, waistY + 8f,
                cx - bulbW / 2f, glassBotY
            )
            lineTo(cx + bulbW / 2f, glassBotY)
            cubicTo(
                cx + bulbW / 2f, waistY + 8f,
                cx + 3.5f, waistY + 2f,
                cx + 2.5f, waistY
            )
            close()
        }

        // Clear glass tint
        drawScope.drawPath(topBulbPath, Color(0x25FFFFFF))
        drawScope.drawPath(botBulbPath, Color(0x25FFFFFF))

        // Golden Sand (top chamber funnel, falling trickle, bottom chamber pyramid)
        val topSandPath = Path().apply {
            moveTo(cx - bulbW * 0.42f, glassTopY + (waistY - glassTopY) * 0.45f)
            lineTo(cx + bulbW * 0.42f, glassTopY + (waistY - glassTopY) * 0.45f)
            lineTo(cx + 2f, waistY)
            lineTo(cx - 2f, waistY)
            close()
        }
        drawScope.drawPath(topSandPath, Color(0xFFE6BD60))

        // 1dp pale gold falling sand stream
        drawScope.drawLine(Color(0xFFF3CE74), Offset(cx, waistY), Offset(cx, glassBotY - 12f), strokeWidth = 1.1f)

        // Bottom chamber sand pyramid
        val botSandPath = Path().apply {
            moveTo(cx, glassBotY - 14f)
            lineTo(cx + bulbW * 0.44f, glassBotY - 1f)
            lineTo(cx - bulbW * 0.44f, glassBotY - 1f)
            close()
        }
        drawScope.drawPath(botSandPath, Color(0xFFDFB454))

        // 1dp rim highlight and internal reflection
        drawScope.drawPath(topBulbPath, Color(0x55FFFFFF), style = Stroke(width = 1.1f))
        drawScope.drawPath(botBulbPath, Color(0x55FFFFFF), style = Stroke(width = 1.1f))

        // Center baluster rod
        val meniscus = Path().apply {
            moveTo(cx - bulbW * .32f, glassTopY + height * .045f)
            quadraticTo(cx - bulbW * .24f, waistY - height * .07f, cx - bulbW * .045f, waistY)
            quadraticTo(cx - bulbW * .24f, waistY + height * .08f, cx - bulbW * .31f, glassBotY - height * .04f)
        }
        drawScope.drawPath(meniscus, highlight, style = Stroke((width * .022f).coerceAtLeast(1f)))
        drawScope.drawLine(Color(0xFFE0B978), Offset(cx, waistY), Offset(cx, glassBotY - height * .13f), (width * .012f).coerceAtLeast(.7f))
        drawScope.drawLine(Color(0xB0F5E3BD), Offset(cx - bulbW * .16f, glassTopY + height * .04f), Offset(cx + bulbW * .18f, glassTopY + height * .04f), width * .018f)
    }

    // =========================================================================
    // 5. OPEN POCKET WATCH (Instrument Room)
    // =========================================================================
    fun drawPocketWatch(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean
    ) {
        val cx = x + width * 0.52f
        val bottomY = y + height

        // 1. Soft contact shadow on shelf ledge
        if (showShadow) {
            val shadowH = height * 0.05f
            val shadowW = width * 0.72f
            drawScope.drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99000000), Color(0x35000000), Color.Transparent),
                    center = Offset(cx, bottomY - shadowH * 0.3f),
                    radius = shadowW * 0.5f
                ),
                topLeft = Offset(cx - shadowW * 0.5f, bottomY - shadowH),
                size = Size(shadowW, shadowH)
            )
        }

        val caseRadius = width * 0.34f
        val caseCenter = Offset(cx + width * 0.04f, bottomY - caseRadius - height * 0.06f)

        drawScope.drawCircle(Color(0xFFAF8950), radius = caseRadius * .18f,
            center = Offset(caseCenter.x, caseCenter.y - caseRadius * 1.09f), style = Stroke(caseRadius * .07f))

        // 2. Open Hinged Brass Front Lid (tilted to left at ~65°)
        val lidW = caseRadius * 1.55f
        val lidH = caseRadius * 1.95f
        val lidLeft = caseCenter.x - caseRadius * 1.35f
        val lidTop = caseCenter.y - lidH * 0.5f

        drawScope.drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF8A5A1C), Color(0xFFC79848), Color(0xFFE5BE6C), Color(0xFF7A4E16)),
                start = Offset(lidLeft, lidTop),
                end = Offset(lidLeft + lidW, lidTop + lidH)
            ),
            topLeft = Offset(lidLeft, lidTop),
            size = Size(lidW, lidH)
        )
        // Inner turned lid pattern
        drawScope.drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF5A3810), Color(0xFF9E7430), Color(0xFFD4A852), Color(0xFF5A3810)),
                start = Offset(lidLeft + 2f, lidTop + 2f),
                end = Offset(lidLeft + lidW - 2f, lidTop + lidH - 2f)
            ),
            topLeft = Offset(lidLeft + 2.5f, lidTop + 2.5f),
            size = Size(lidW - 5f, lidH - 5f)
        )

        // Small hinge link connecting lid to case
        drawScope.drawRect(
            color = Color(0xFFC98F47),
            topLeft = Offset(caseCenter.x - caseRadius - 1.5f, caseCenter.y - 3f),
            size = Size(5f, 6f)
        )

        // 3. Main Turned Brass Case
        drawScope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFF7D98B), Color(0xFFC98F47), Color(0xFF8A591E), Color(0xFF52330D)),
                center = Offset(caseCenter.x - caseRadius * 0.3f, caseCenter.y - caseRadius * 0.3f),
                radius = caseRadius
            ),
            center = caseCenter,
            radius = caseRadius
        )

        // Outer brass bezel ring
        drawScope.drawCircle(
            color = Color(0xFF54340E),
            center = caseCenter,
            radius = caseRadius,
            style = Stroke(width = 1.8f)
        )
        drawScope.drawCircle(
            color = Color(0x60FFE8A0),
            center = caseCenter,
            radius = caseRadius - 1.2f,
            style = Stroke(width = 1f)
        )

        // 4. Watch Dial: Warm Ivory Enamel Face
        val dialRadius = caseRadius * 0.82f
        drawScope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFFDF8), Color(0xFFF7F3E6), Color(0xFFE8DFCC)),
                center = Offset(caseCenter.x - dialRadius * 0.2f, caseCenter.y - dialRadius * 0.2f),
                radius = dialRadius
            ),
            center = caseCenter,
            radius = dialRadius
        )

        // Chapter Ring & Hour Ticks
        for (i in 0 until 12) {
            val angle = i * (Math.PI.toFloat() * 2f / 12f) - (Math.PI.toFloat() / 2f)
            val isMajor = (i % 3 == 0)
            val tickLen = if (isMajor) dialRadius * 0.20f else dialRadius * 0.12f
            val rOuter = dialRadius * 0.90f
            val rInner = rOuter - tickLen
            val x1 = caseCenter.x + kotlin.math.cos(angle) * rOuter
            val y1 = caseCenter.y + kotlin.math.sin(angle) * rOuter
            val x2 = caseCenter.x + kotlin.math.cos(angle) * rInner
            val y2 = caseCenter.y + kotlin.math.sin(angle) * rInner
            drawScope.drawLine(
                color = if (isMajor) Color(0xFF1B242C) else Color(0xAA2B343C),
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = if (isMajor) 1.6f else 1.0f
            )
        }

        // Small Seconds Sub-dial at 6 o'clock
        val subRadius = dialRadius * 0.25f
        val subCenter = Offset(caseCenter.x, caseCenter.y + dialRadius * 0.40f)
        drawScope.drawCircle(
            color = Color(0x18000000),
            center = subCenter,
            radius = subRadius
        )
        drawScope.drawCircle(
            color = Color(0x35000000),
            center = subCenter,
            radius = subRadius,
            style = Stroke(width = 0.8f)
        )

        // 5. Blued Steel Hands (showing ~10:10)
        val handColor = Color(0xFF1E3A5F)
        val hourAngle = -Math.PI.toFloat() * 0.68f
        val hourLen = dialRadius * 0.52f
        drawScope.drawLine(
            color = handColor,
            start = caseCenter,
            end = Offset(caseCenter.x + kotlin.math.cos(hourAngle) * hourLen, caseCenter.y + kotlin.math.sin(hourAngle) * hourLen),
            strokeWidth = 2.0f
        )
        val minAngle = -Math.PI.toFloat() * 0.16f
        val minLen = dialRadius * 0.74f
        drawScope.drawLine(
            color = handColor,
            start = caseCenter,
            end = Offset(caseCenter.x + kotlin.math.cos(minAngle) * minLen, caseCenter.y + kotlin.math.sin(minAngle) * minLen),
            strokeWidth = 1.5f
        )
        drawScope.drawCircle(color = Color(0xFF8A591E), center = caseCenter, radius = 2.2f)
        drawScope.drawCircle(color = Color(0xFFFFD57A), center = caseCenter, radius = 1.2f)

        // 6. Top Winding Crown and Bow Ring at 12 o'clock
        val stemTop = caseCenter.y - caseRadius
        val stemW = 5f
        val stemH = 6f
        drawScope.drawRect(
            color = Color(0xFFC98F47),
            topLeft = Offset(caseCenter.x - stemW * 0.5f, stemTop - stemH),
            size = Size(stemW, stemH)
        )
        val crownW = 9f
        val crownH = 5f
        drawScope.drawRoundRect(
            color = Color(0xFFE5B869),
            topLeft = Offset(caseCenter.x - crownW * 0.5f, stemTop - stemH - crownH + 1f),
            size = Size(crownW, crownH),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )
        val ringR = 8.5f
        val ringCenter = Offset(caseCenter.x, stemTop - stemH - crownH - 2f)
        drawScope.drawCircle(
            color = Color(0xFFC98F47),
            center = ringCenter,
            radius = ringR,
            style = Stroke(width = 2.0f)
        )

        // 7. Domed Glass Crystal Specular Glint
        drawScope.drawArc(
            brush = Brush.linearGradient(
                colors = listOf(Color(0x55FFFFFF), Color.Transparent),
                start = Offset(caseCenter.x, caseCenter.y - dialRadius),
                end = Offset(caseCenter.x + dialRadius, caseCenter.y)
            ),
            startAngle = 270f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(caseCenter.x - dialRadius * 0.95f, caseCenter.y - dialRadius * 0.95f),
            size = Size(dialRadius * 1.9f, dialRadius * 1.9f),
            style = Stroke(width = 3.5f)
        )
    }

    // =========================================================================
    // 6. BANKER'S DESK LAMP (Instrument Room)
    // =========================================================================
    fun drawBankersLamp(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean
    ) {
        val cx = x + width * 0.50f
        val bottomY = y + height

        // 1. Base contact drop shadow
        if (showShadow) {
            val shadowH = height * 0.05f
            val shadowW = width * 0.55f
            drawScope.drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x90000000), Color(0x30000000), Color.Transparent),
                    center = Offset(cx, bottomY - shadowH * 0.3f),
                    radius = shadowW * 0.5f
                ),
                topLeft = Offset(cx - shadowW * 0.5f, bottomY - shadowH),
                size = Size(shadowW, shadowH)
            )
        }

        // 2. Stepped Turned Circular Brass Base
        val baseW = width * 0.44f
        val baseH = height * 0.08f
        val baseY = bottomY - baseH

        drawScope.drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF5A3810), Color(0xFFC79848), Color(0xFFF7D98B), Color(0xFF8A591E)),
                startX = cx - baseW * 0.5f,
                endX = cx + baseW * 0.5f
            ),
            topLeft = Offset(cx - baseW * 0.5f, baseY + baseH * 0.35f),
            size = Size(baseW, baseH * 0.65f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        val stepW = baseW * 0.72f
        drawScope.drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF5A3810), Color(0xFFD4A852), Color(0xFFFCE6A8), Color(0xFF7A4E16)),
                startX = cx - stepW * 0.5f,
                endX = cx + stepW * 0.5f
            ),
            topLeft = Offset(cx - stepW * 0.5f, baseY),
            size = Size(stepW, baseH * 0.45f),
            cornerRadius = CornerRadius(2.5f, 2.5f)
        )

        // 3. Slender Curved Brass Gooseneck Arm
        val armTop = y + height * 0.32f
        val armBase = baseY
        val armPath = Path().apply {
            moveTo(cx, armBase)
            cubicTo(
                cx, armBase - height * 0.25f,
                cx - width * 0.15f, armTop + height * 0.10f,
                cx, armTop
            )
        }
        drawScope.drawPath(
            path = armPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFF7D98B), Color(0xFFC98F47), Color(0xFF7A4E16)),
                startY = armTop,
                endY = armBase
            ),
            style = Stroke(width = 4.2f)
        )
        drawScope.drawCircle(
            color = Color(0xFFD4A852),
            center = Offset(cx, armTop),
            radius = 4.5f
        )
        drawScope.drawCircle(
            color = Color(0xFF54340E),
            center = Offset(cx, armTop),
            radius = 4.5f,
            style = Stroke(width = 1f)
        )

        // 4. Emerald Green Cased Glass Cylinder Hood Shade
        val shadeW = width * 0.78f
        val shadeH = height * 0.25f
        val shadeLeft = cx - shadeW * 0.5f
        val shadeTop = armTop - shadeH * 0.2f

        // Warm internal glow under the shade
        drawScope.drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x60FFE8A0), Color(0x20FFD57A), Color.Transparent),
                center = Offset(cx, shadeTop + shadeH * 0.9f),
                radius = shadeW * 0.45f
            ),
            topLeft = Offset(cx - shadeW * 0.45f, shadeTop + shadeH * 0.4f),
            size = Size(shadeW * 0.9f, shadeH * 1.1f)
        )

        // Emerald Hood Outer Shell
        drawScope.drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2E8B57),
                    Color(0xFF0F5A35),
                    Color(0xFF073820),
                    Color(0xFF042012)
                ),
                startY = shadeTop,
                endY = shadeTop + shadeH
            ),
            topLeft = Offset(shadeLeft, shadeTop),
            size = Size(shadeW, shadeH),
            cornerRadius = CornerRadius(shadeH * 0.48f, shadeH * 0.48f)
        )

        // Top glossy specular highlight stripe
        drawScope.drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, Color(0x90FFFFFF), Color(0x30FFFFFF), Color.Transparent),
                startX = shadeLeft + shadeW * 0.15f,
                endX = shadeLeft + shadeW * 0.85f
            ),
            start = Offset(shadeLeft + shadeW * 0.15f, shadeTop + shadeH * 0.20f),
            end = Offset(shadeLeft + shadeW * 0.85f, shadeTop + shadeH * 0.20f),
            strokeWidth = 2.0f
        )

        // Inner white opal glass reflector lip along bottom rim
        drawScope.drawRoundRect(
            color = Color(0xFFE8F5E9),
            topLeft = Offset(shadeLeft + 3f, shadeTop + shadeH - 3.5f),
            size = Size(shadeW - 6f, 3.0f),
            cornerRadius = CornerRadius(1.5f, 1.5f)
        )

        // Brass end brackets
        drawScope.drawCircle(
            color = Color(0xFFC98F47),
            center = Offset(shadeLeft + 4f, shadeTop + shadeH * 0.5f),
            radius = 3.5f
        )
        drawScope.drawCircle(
            color = Color(0xFFC98F47),
            center = Offset(shadeLeft + shadeW - 4f, shadeTop + shadeH * 0.5f),
            radius = 3.5f
        )

        // 5. Slender Brass Pull-Chain with bead dangling on right
        val chainX = cx + shadeW * 0.28f
        val chainStartY = shadeTop + shadeH
        val chainLen = height * 0.22f
        for (i in 0 until 9) {
            val by = chainStartY + i * (chainLen / 9f)
            drawScope.drawCircle(
                color = if (i % 2 == 0) Color(0xFFF7D98B) else Color(0xFFC98F47),
                center = Offset(chainX, by),
                radius = 1.2f
            )
        }
        drawScope.drawOval(
            color = Color(0xFFE5B869),
            topLeft = Offset(chainX - 2.2f, chainStartY + chainLen - 1f),
            size = Size(4.4f, 7.0f)
        )
    }

    // =========================================================================
    // 7. OWL BOOKENDS (Instrument Room)
    // =========================================================================
    fun drawOwlBookends(
        drawScope: DrawScope,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        showShadow: Boolean
    ) {
        val cx = x + width * 0.50f
        val bottomY = y + height

        // 1. Plinth contact drop shadow
        if (showShadow) {
            val shadowH = height * 0.05f
            val shadowW = width * 0.75f
            drawScope.drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99000000), Color(0x35000000), Color.Transparent),
                    center = Offset(cx, bottomY - shadowH * 0.3f),
                    radius = shadowW * 0.5f
                ),
                topLeft = Offset(cx - shadowW * 0.5f, bottomY - shadowH),
                size = Size(shadowW, shadowH)
            )
        }

        // 2. Heavy Antique Bronze L-Shaped Bookend Plinth
        val plinthW = width * 0.70f
        val plinthH = height * 0.09f
        val plinthLeft = cx - plinthW * 0.5f
        val plinthTop = bottomY - plinthH

        drawScope.drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF382515), Color(0xFF7A5432), Color(0xFF9E7044), Color(0xFF382515)),
                startX = plinthLeft,
                endX = plinthLeft + plinthW
            ),
            topLeft = Offset(plinthLeft, plinthTop),
            size = Size(plinthW, plinthH),
            cornerRadius = CornerRadius(2.5f, 2.5f)
        )
        // Bookend vertical support plate on right
        val plateW = width * 0.08f
        val plateH = height * 0.65f
        drawScope.drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF5A3C22), Color(0xFF7A5432), Color(0xFF382515)),
                startY = plinthTop - plateH,
                endY = plinthTop
            ),
            topLeft = Offset(plinthLeft + plinthW - plateW, plinthTop - plateH),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // 3. Perched Carved Owl Body
        val owlW = width * 0.52f
        val owlH = height * 0.66f
        val owlLeft = cx - owlW * 0.55f
        val owlTop = plinthTop - owlH

        // Body Oval
        drawScope.drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF8B643E), Color(0xFF6B4A2C), Color(0xFF4A321B), Color(0xFF2C1C0D)),
                startY = owlTop + owlH * 0.25f,
                endY = plinthTop
            ),
            topLeft = Offset(owlLeft, owlTop + owlH * 0.25f),
            size = Size(owlW, owlH * 0.75f)
        )

        // Layered Breast Feather Scallops
        val breastW = owlW * 0.62f
        val breastH = owlH * 0.48f
        val breastLeft = owlLeft + owlW * 0.19f
        val breastTop = owlTop + owlH * 0.40f
        drawScope.drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD4B082), Color(0xFFB88E5C), Color(0xFF8A6238)),
                startY = breastTop,
                endY = breastTop + breastH
            ),
            topLeft = Offset(breastLeft, breastTop),
            size = Size(breastW, breastH)
        )
        // Feather chevrons
        val fRows = 4
        for (r in 0 until fRows) {
            val fy = breastTop + breastH * (0.22f + r * 0.20f)
            val span = breastW * (0.65f - r * 0.08f)
            drawScope.drawLine(
                color = Color(0xFF5A3C1E),
                start = Offset(cx - span * 0.5f, fy - 2f),
                end = Offset(cx, fy + 2f),
                strokeWidth = 1.2f
            )
            drawScope.drawLine(
                color = Color(0xFF5A3C1E),
                start = Offset(cx, fy + 2f),
                end = Offset(cx + span * 0.5f, fy - 2f),
                strokeWidth = 1.2f
            )
        }

        // Folded Wing on left
        val wingPath = Path().apply {
            moveTo(owlLeft + owlW * 0.25f, owlTop + owlH * 0.32f)
            cubicTo(
                owlLeft - 3f, owlTop + owlH * 0.55f,
                owlLeft, owlTop + owlH * 0.85f,
                owlLeft + owlW * 0.22f, plinthTop - 2f
            )
            lineTo(owlLeft + owlW * 0.35f, owlTop + owlH * 0.65f)
            close()
        }
        drawScope.drawPath(
            path = wingPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF4A321B), Color(0xFF755030)),
                startX = owlLeft,
                endX = owlLeft + owlW * 0.35f
            )
        )

        // 4. Owl Head with Horned Ear Tufts
        val headRadius = owlW * 0.46f
        val headCenter = Offset(cx - owlW * 0.05f, owlTop + headRadius)

        val leftTuft = Path().apply {
            moveTo(headCenter.x - headRadius * 0.70f, headCenter.y - headRadius * 0.40f)
            lineTo(headCenter.x - headRadius * 0.95f, owlTop - 3f)
            lineTo(headCenter.x - headRadius * 0.25f, headCenter.y - headRadius * 0.85f)
            close()
        }
        val rightTuft = Path().apply {
            moveTo(headCenter.x + headRadius * 0.70f, headCenter.y - headRadius * 0.40f)
            lineTo(headCenter.x + headRadius * 0.95f, owlTop - 3f)
            lineTo(headCenter.x + headRadius * 0.25f, headCenter.y - headRadius * 0.85f)
            close()
        }
        drawScope.drawPath(leftTuft, color = Color(0xFF5A3C22))
        drawScope.drawPath(rightTuft, color = Color(0xFF5A3C22))

        // Head Base
        drawScope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF9E7448), Color(0xFF6B4A2C), Color(0xFF382210)),
                center = Offset(headCenter.x - headRadius * 0.2f, headCenter.y - headRadius * 0.2f),
                radius = headRadius
            ),
            center = headCenter,
            radius = headRadius
        )

        // Facial Disc
        val eyeSpacing = headRadius * 0.52f
        val eyeY = headCenter.y
        val discRadius = headRadius * 0.44f
        drawScope.drawCircle(color = Color(0xFFD8B68C), center = Offset(headCenter.x - eyeSpacing, eyeY), radius = discRadius)
        drawScope.drawCircle(color = Color(0xFFD8B68C), center = Offset(headCenter.x + eyeSpacing, eyeY), radius = discRadius)

        // 5. Glowing Luminous Amber Glass Eyes
        val eyeRadius = headRadius * 0.26f
        listOf(headCenter.x - eyeSpacing, headCenter.x + eyeSpacing).forEach { ex ->
            drawScope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B), Color(0xFFB45309)),
                    center = Offset(ex, eyeY),
                    radius = eyeRadius
                ),
                center = Offset(ex, eyeY),
                radius = eyeRadius
            )
            drawScope.drawCircle(
                color = Color(0xFF110C07),
                center = Offset(ex, eyeY),
                radius = eyeRadius * 0.55f
            )
            drawScope.drawCircle(
                color = Color(0xFFFFFFFF),
                center = Offset(ex - eyeRadius * 0.22f, eyeY - eyeRadius * 0.22f),
                radius = 1.4f
            )
        }

        // 6. Curved Raptor Beak
        val beakTop = eyeY - 1f
        val beakPath = Path().apply {
            moveTo(headCenter.x - 3.5f, beakTop)
            lineTo(headCenter.x + 3.5f, beakTop)
            lineTo(headCenter.x, beakTop + headRadius * 0.42f)
            close()
        }
        drawScope.drawPath(beakPath, color = Color(0xFF1C130B))

        // 7. Talons clutching the plinth
        val clawW = 4f
        val clawH = 5f
        for (i in -1..1) {
            drawScope.drawRoundRect(
                color = Color(0xFF26190E),
                topLeft = Offset(cx - owlW * 0.22f + i * 4.5f, plinthTop - 2f),
                size = Size(clawW, clawH),
                cornerRadius = CornerRadius(1f, 1f)
            )
            drawScope.drawRoundRect(
                color = Color(0xFF26190E),
                topLeft = Offset(cx + owlW * 0.12f + i * 4.5f, plinthTop - 2f),
                size = Size(clawW, clawH),
                cornerRadius = CornerRadius(1f, 1f)
            )
        }
    }
}
