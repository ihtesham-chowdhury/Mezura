package rocks.ndot.widgets.instruments.folio

import android.graphics.Paint
import android.graphics.Typeface
import rocks.ndot.widgets.instruments.folio.shelf.cache.ShelfTypography
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.cos
import kotlin.math.sin

enum class BookcaseWallStyle(val label: String, val isDark: Boolean) {
    DARK_OAK("Warm Espresso Obsidian", true),
    WALNUT_PANELLING("Walnut Panelling", true),
    DARK_WOOD("Dark Wood", true),
    WARM_TIMBER("Warm Timber", true),
    ANTIQUE_DAMASK("Antique Damask", false),
    SAGE("Midnight Forest", true),
    PARCHMENT("Smoked Umber", true),
    BOTANICAL("Obsidian Slate", true);

    companion object {
        fun fromSavedOrDefault(name: String): BookcaseWallStyle {
            return try {
                valueOf(name)
            } catch (_: Exception) {
                DARK_OAK
            }
        }
    }
}

enum class BookcaseLedgeStyle(val label: String) {
    CLASSIC("Classic"),
    WALNUT("Walnut"),
    OAK("Oak"),
    MAHOGANY("Mahogany");

    companion object {
        fun fromSavedOrDefault(name: String): BookcaseLedgeStyle {
            return try {
                valueOf(name)
            } catch (_: Exception) {
                CLASSIC
            }
        }
    }
}

enum class BookcaseLayoutPreset(val label: String, val subtitle: String) {
    READING_ROOM("Nook", "Covers, cloth spines and a planted shelf"),
    COLLECTED_LIBRARY("Collector Case", "Curated asymmetry, varied spines, covers & stacks"),
    SPINE_COLLECTION("Spine", "Book-heavy runs with rhythmic height variation"),
    COVER_GALLERY("Gallery", "Three covers aligned on each shelf"),
    STACKS_AND_VOLUMES("Stacks", "Rich horizontal book stacks balanced by upright volumes"),
    MINIMAL_DISPLAY("Quiet", "Varied covers, stacks and spines in each bay"),

    // Backward-compatibility aliases
    SLOWREAD_SIGNATURE("Collected Library", "Curated asymmetry, varied spines, covers & stacks"),
    CLASSIC_UPRIGHT("Spine Collection", "Book-heavy runs with rhythmic height variation"),
    FACEOUT_SHOWCASE("Cover Bookshelf", "3 front covers per bay with 3D side walls (Moon+ Reader style)");

    companion object {
        fun fromSavedOrDefault(name: String): BookcaseLayoutPreset {
            return when (name) {
                "READING_ROOM" -> READING_ROOM
                "COLLECTED_LIBRARY", "SLOWREAD_SIGNATURE" -> MINIMAL_DISPLAY
                "SPINE_COLLECTION", "CLASSIC_UPRIGHT" -> SPINE_COLLECTION
                "COVER_GALLERY", "FACEOUT_SHOWCASE" -> COVER_GALLERY
                "STACKS_AND_VOLUMES" -> STACKS_AND_VOLUMES
                "MINIMAL_DISPLAY" -> MINIMAL_DISPLAY
                else -> MINIMAL_DISPLAY
            }
        }
    }
}

enum class BookcaseFigurineType(val label: String) {
    NONE("None"),
    CALICO_CAT("Calico Cat"),
    PILLAR_CANDLE("Pillar Candle"),
    BRASS_HOURGLASS("Brass Hourglass"),
    POCKET_WATCH("Desk Clock"),
    BANKERS_LAMP("Banker's Lamp"),
    OWL_BOOKENDS("Tawny Owl"),
    CARAMEL_OWLET("Caramel Owl"),
    GINGER_CAT("Ginger Cat"),
    POTTED_POTHOS("Potted Pothos"),
    // Backward compatibility aliases
    SITTING_CAT("Sitting Cat"),
    CRESCENT_MOON("Crescent Moon");

    companion object {
        val selectableTypes: List<BookcaseFigurineType> = listOf(
            NONE,
            CALICO_CAT,
            PILLAR_CANDLE,
            BRASS_HOURGLASS,
            POCKET_WATCH,
            BANKERS_LAMP,
            OWL_BOOKENDS,
            CARAMEL_OWLET,
            GINGER_CAT,
            POTTED_POTHOS
        )

        fun fromSavedOrDefault(name: String, default: BookcaseFigurineType = NONE): BookcaseFigurineType {
            return when (name) {
                "SITTING_CAT", "CALICO_CAT" -> CALICO_CAT
                "PILLAR_CANDLE" -> PILLAR_CANDLE
                "BRASS_HOURGLASS" -> BRASS_HOURGLASS
                "POCKET_WATCH" -> POCKET_WATCH
                "BANKERS_LAMP" -> BANKERS_LAMP
                "OWL_BOOKENDS" -> OWL_BOOKENDS
                "CRESCENT_MOON" -> BRASS_HOURGLASS
                else -> try { valueOf(name) } catch (_: Exception) { default }
            }
        }
    }
}

enum class FigurineLayerMode(val label: String) {
    BETWEEN_BOOKS("Between books"),
    IN_FRONT_OF_BOOKS("In front");

    companion object {
        fun fromSavedOrDefault(name: String): FigurineLayerMode {
            return try {
                if (name == "BEHIND_BOOKS") BETWEEN_BOOKS else valueOf(name)
            } catch (_: Exception) {
                BETWEEN_BOOKS
            }
        }
    }
}

enum class FigurineHorizontalSlot(val label: String) {
    LEFT_END("Left side"),
    MIDDLE("Middle"),
    RIGHT_END("Right side");

    companion object {
        fun fromSavedOrDefault(name: String, default: FigurineHorizontalSlot = RIGHT_END): FigurineHorizontalSlot {
            return try {
                if (name == "LEFT_MIDDLE" || name == "RIGHT_MIDDLE") MIDDLE else valueOf(name)
            } catch (_: Exception) {
                default
            }
        }
    }
}

/**
 * Reactive Bookcase Preferences model hoisted across FolioScreen, Bookcase Studio, and Canvas.
 */
data class BookcasePrefs(
    val wallStyle: BookcaseWallStyle = BookcaseWallStyle.DARK_OAK,
    val ledgeStyle: BookcaseLedgeStyle = BookcaseLedgeStyle.CLASSIC,
    val layoutPreset: BookcaseLayoutPreset = BookcaseLayoutPreset.MINIMAL_DISPLAY,
    val shelf1Figurine: BookcaseFigurineType = BookcaseFigurineType.NONE,
    val shelf1Layer: FigurineLayerMode = FigurineLayerMode.BETWEEN_BOOKS,
    val shelf1Slot: FigurineHorizontalSlot = FigurineHorizontalSlot.RIGHT_END,
    val shelf2Figurine: BookcaseFigurineType = BookcaseFigurineType.NONE,
    val shelf2Layer: FigurineLayerMode = FigurineLayerMode.BETWEEN_BOOKS,
    val shelf2Slot: FigurineHorizontalSlot = FigurineHorizontalSlot.LEFT_END,
    val plaqueText: String = "READER",
    val showPlaque: Boolean = false,
    val alignTops: Boolean = false,
    val leaningPair: Boolean = true,
    val shelfHarmony: Boolean = false,
    val showShadows: Boolean = true,
    val isDefaultView: Boolean = true,
    val showCoverCaptions: Boolean = false,
    val roomNote: String = "A few pages at a time.",
    val roomNoteTwo: String = "Leave room for wonder."
)

/**
 * 100% procedural Canvas rendering engine for Wall Backdrops, Wooden Ledges, and
 * the Engraved Antique Brass Plaque. Zero megabytes of APK asset bloat.
 */
object BookcaseThemeEngine {

    private val plaqueTextPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        letterSpacing = 0.22f
    }

    private val wallCache = object : LinkedHashMap<String, ShelfWall>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ShelfWall>?): Boolean = size > 16
    }

    private fun isSolWall(style: BookcaseWallStyle): Boolean = when (style) {
        BookcaseWallStyle.DARK_OAK,
        BookcaseWallStyle.BOTANICAL,
        BookcaseWallStyle.SAGE,
        BookcaseWallStyle.PARCHMENT -> true
        else -> false
    }

    fun drawShelfWall(
        drawScope: DrawScope,
        style: BookcaseWallStyle,
        size: Size,
        coverGallery: Boolean,
        bayIndex: Int = 0
    ) {
        drawWallBackground(drawScope, style, size, bayIndex)
    }

    fun drawWallBackground(
        drawScope: DrawScope,
        style: BookcaseWallStyle,
        size: Size,
        bayIndex: Int = 0
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return

        if (isSolWall(style)) {
            val d = drawScope.density
            val cacheKey = "${style.name}:${w.toInt()}:${h.toInt()}:${(d * 100f).toInt()}:$bayIndex"
            val wall = synchronized(wallCache) {
                wallCache.getOrPut(cacheKey) {
                    ShelfWall(style.name, w, h, d, bayIndex)
                }
            }
            wall.draw(drawScope.drawContext.canvas.nativeCanvas)
            return
        }

        when (style) {
            BookcaseWallStyle.PARCHMENT -> {
                // Warm cream archival paper with 6dp woven linen grid & edge vignette
                drawScope.drawRect(Color(0xFFF3EFE2), size = size)
                val gridStep = 18f
                val gridColor = Color(0x22E6DFCE)
                var x = 0f
                while (x <= w) {
                    drawScope.drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += gridStep
                }
                var y = 0f
                while (y <= h) {
                    drawScope.drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += gridStep
                }
                // Vignette around edges
                val vignette = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x22D8CEB8), Color(0x40C7BBA2)),
                    center = Offset(w / 2f, h / 2f),
                    radius = (w * 0.85f).coerceAtLeast(h * 0.6f)
                )
                drawScope.drawRect(vignette, size = size)
            }

            BookcaseWallStyle.ANTIQUE_DAMASK -> {
                // Warm ivory with repeating geometric damask lattice
                drawScope.drawRect(Color(0xFFEFEAD8), size = size)
                val latticeStep = 64f
                val latticeColor = Color(0x30DFD5BE)
                val accentColor = Color(0x44D2C5A8)

                var cy = 0f
                while (cy <= h + latticeStep) {
                    var cx = 0f
                    while (cx <= w + latticeStep) {
                        val path = Path().apply {
                            moveTo(cx, cy - latticeStep * 0.45f)
                            lineTo(cx + latticeStep * 0.45f, cy)
                            lineTo(cx, cy + latticeStep * 0.45f)
                            lineTo(cx - latticeStep * 0.45f, cy)
                            close()
                        }
                        drawScope.drawPath(path, latticeColor)
                        drawScope.drawCircle(accentColor, radius = 2.5f, center = Offset(cx, cy))
                        cx += latticeStep
                    }
                    cy += latticeStep * 0.85f
                }
            }

            BookcaseWallStyle.SAGE -> {
                // Calm botanical archival sage linen
                drawScope.drawRect(Color(0xFFDCE3D6), size = size)
                val fiberColor = Color(0x28CDD6C5)
                var fy = 8f
                while (fy <= h) {
                    drawScope.drawLine(
                        fiberColor,
                        Offset(0f, fy),
                        Offset(w, fy),
                        strokeWidth = if ((fy.toInt() % 16) == 0) 1.5f else 0.8f
                    )
                    fy += 12f
                }
                val cornerVignette = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x26BFCAB6)),
                    center = Offset(w / 2f, h / 2f),
                    radius = w
                )
                drawScope.drawRect(cornerVignette, size = size)
            }

            BookcaseWallStyle.BOTANICAL -> {
                // Warm antique cream base with delicate sage botanical sprigs (SlowRead secondary reference)
                drawScope.drawRect(Color(0xFFEEEADA), size = size)

                // Delicate branch & leaf motifs
                val leafStep = 56f
                val sprigColor = Color(0x207C8D70)
                var by = 16f
                var rowIdx = 0
                while (by <= h + leafStep) {
                    var bx = if (rowIdx % 2 == 0) 18f else 46f
                    while (bx <= w + leafStep) {
                        // Stem
                        drawScope.drawLine(sprigColor, Offset(bx, by), Offset(bx + 14f, by - 18f), strokeWidth = 1.2f)
                        // Left leaf
                        val leafLeft = Path().apply {
                            moveTo(bx + 5f, by - 6f)
                            quadraticTo(bx - 2f, by - 12f, bx + 2f, by - 16f)
                            quadraticTo(bx + 7f, by - 11f, bx + 5f, by - 6f)
                            close()
                        }
                        drawScope.drawPath(leafLeft, sprigColor)
                        // Right leaf
                        val leafRight = Path().apply {
                            moveTo(bx + 10f, by - 12f)
                            quadraticTo(bx + 16f, by - 16f, bx + 18f, by - 22f)
                            quadraticTo(bx + 13f, by - 18f, bx + 10f, by - 12f)
                            close()
                        }
                        drawScope.drawPath(leafRight, sprigColor)

                        bx += leafStep
                    }
                    by += leafStep * 0.75f
                    rowIdx++
                }

                // Laid paper fibers
                var py = 4f
                while (py <= h) {
                    drawScope.drawLine(Color(0x126E7A62), Offset(0f, py), Offset(w, py), strokeWidth = 0.8f)
                    py += 14f
                }
            }

            BookcaseWallStyle.DARK_WOOD -> {
                // Rich horizontal timber planks with dark bevel seams
                drawScope.drawRect(Color(0xFF3B2618), size = size)
                val plankH = 120f
                var py = 0f
                var plankIdx = 0
                while (py <= h) {
                    val tint = if (plankIdx % 2 == 0) Color(0x15FFFFFF) else Color(0x18000000)
                    drawScope.drawRect(tint, topLeft = Offset(0f, py), size = Size(w, plankH))

                    // Plank top highlight & bottom seam groove
                    drawScope.drawLine(Color(0x354C3221), Offset(0f, py), Offset(w, py), strokeWidth = 1.5f)
                    drawScope.drawLine(Color(0x801A100A), Offset(0f, py + plankH - 1.5f), Offset(w, py + plankH - 1.5f), strokeWidth = 2.5f)

                    // Fine horizontal woodgrain striations
                    for (i in 1..4) {
                        val gy = py + (plankH * (i / 5f))
                        drawScope.drawLine(Color(0x222A1A10), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                    }
                    py += plankH
                    plankIdx++
                }
            }

            BookcaseWallStyle.WALNUT_PANELLING -> {
                // Architectural vertical tongue-and-groove walnut wainscoting
                drawScope.drawRect(Color(0xFF442B1B), size = size)
                val slatW = 68f
                var sx = 0f
                var slatIdx = 0
                while (sx <= w) {
                    val slatShade = if (slatIdx % 2 == 0) Color(0x12FFFFFF) else Color(0x14000000)
                    drawScope.drawRect(slatShade, topLeft = Offset(sx, 0f), size = Size(slatW, h))

                    // Left highlight & right recessed groove
                    drawScope.drawLine(Color(0x30563824), Offset(sx + 1f, 0f), Offset(sx + 1f, h), strokeWidth = 1f)
                    drawScope.drawLine(Color(0x8524150B), Offset(sx + slatW - 1.5f, 0f), Offset(sx + slatW - 1.5f, h), strokeWidth = 3f)

                    // Vertical wood fibers
                    drawScope.drawLine(Color(0x1A24150B), Offset(sx + slatW * 0.35f, 0f), Offset(sx + slatW * 0.35f, h), strokeWidth = 0.8f)
                    drawScope.drawLine(Color(0x1A563824), Offset(sx + slatW * 0.70f, 0f), Offset(sx + slatW * 0.70f, h), strokeWidth = 0.8f)

                    sx += slatW
                    slatIdx++
                }
            }

            BookcaseWallStyle.WARM_TIMBER -> {
                // Warm vertical honey-oak timber planks (Moon+ Reader Bookshelf reference)
                drawScope.drawRect(Color(0xFF825838), size = size)
                val plankW = 74f
                var px = 0f
                var plankIdx = 0
                while (px <= w) {
                    val shade = if (plankIdx % 2 == 0) Color(0x10FFFFFF) else Color(0x12000000)
                    drawScope.drawRect(shade, topLeft = Offset(px, 0f), size = Size(plankW, h))

                    // Left highlight & right vertical groove
                    drawScope.drawLine(Color(0x35A6754E), Offset(px + 1f, 0f), Offset(px + 1f, h), strokeWidth = 1f)
                    drawScope.drawLine(Color(0x65432612), Offset(px + plankW - 1.5f, 0f), Offset(px + plankW - 1.5f, h), strokeWidth = 2.5f)

                    // Fine vertical grain lines
                    drawScope.drawLine(Color(0x18432612), Offset(px + plankW * 0.28f, 0f), Offset(px + plankW * 0.28f, h), strokeWidth = 0.8f)
                    drawScope.drawLine(Color(0x14F5C088), Offset(px + plankW * 0.62f, 0f), Offset(px + plankW * 0.62f, h), strokeWidth = 0.8f)

                    px += plankW
                    plankIdx++
                }

                // Ambient vertical gradient for cabinetry depth
                val cabinetDepth = Brush.verticalGradient(
                    colors = listOf(Color(0x40000000), Color.Transparent, Color(0x30000000)),
                    startY = 0f,
                    endY = h
                )
                drawScope.drawRect(cabinetDepth, size = size)
            }

            BookcaseWallStyle.DARK_OAK -> {
                // Deep warm espresso / chocolate oak (SlowRead Signature Hero: #362820 / (54, 40, 32))
                drawScope.drawRect(Color(0xFF34241B), size = size)

                // Vertical grain striations with organic texture
                var gx = 4f
                while (gx <= w) {
                    val gAlpha = if ((gx.toInt() % 24) == 0) 0x2C else 0x14
                    drawScope.drawLine(
                        Color(0xFF22160F).copy(alpha = gAlpha / 255f),
                        Offset(gx, 0f),
                        Offset(gx, h),
                        strokeWidth = if ((gx.toInt() % 24) == 0) 1.5f else 0.8f
                    )
                    gx += 10f
                }
                // Ambient warm radial spotlight in center
                val ambientGlow = Brush.radialGradient(
                    colors = listOf(Color(0x304A3528), Color.Transparent),
                    center = Offset(w / 2f, h * 0.45f),
                    radius = (w * 0.85f).coerceAtLeast(h * 0.55f)
                )
                drawScope.drawRect(ambientGlow, size = size)
            }
        }
    }

    fun getPillarBrush(style: BookcaseLedgeStyle): Brush {
        val palette = when (style) {
            BookcaseLedgeStyle.CLASSIC -> listOf(Color(0xFF8D5B32), Color(0xFF6A4222), Color(0xFF4A2B14))
            BookcaseLedgeStyle.WALNUT -> listOf(Color(0xFF5C3720), Color(0xFF452714), Color(0xFF2E170A))
            BookcaseLedgeStyle.OAK -> listOf(Color(0xFFC0925B), Color(0xFF8C6032), Color(0xFF543719))
            BookcaseLedgeStyle.MAHOGANY -> listOf(Color(0xFF612318), Color(0xFF3C120B), Color(0xFF220804))
        }
        return Brush.horizontalGradient(palette)
    }

    fun drawWoodenLedge(
        drawScope: DrawScope,
        style: BookcaseLedgeStyle,
        yTop: Float,
        ledgeHeight: Float,
        width: Float,
        showShadow: Boolean,
        isSlimLedge: Boolean = false
    ) {
        val (topColor, fasciaStart, fasciaEnd, underLipColor) = if (isSlimLedge) {
            // Moon+ Reader Pro classic light warm-neutral shelf ledge
            LedgePalette(
                top = Color(0xFFF7F2E8),
                fasciaStart = Color(0xFFECE4D4),
                fasciaEnd = Color(0xFFDFD5C2),
                underLip = Color(0xFFC2B69E)
            )
        } else {
            when (style) {
                BookcaseLedgeStyle.CLASSIC -> LedgePalette(
                    Color(0xFF9E683C), Color(0xFF8D5B32), Color(0xFF5A3619), Color(0xFF381F0D)
                )
                BookcaseLedgeStyle.WALNUT -> LedgePalette(
                    Color(0xFF6B452D), Color(0xFF5C3720), Color(0xFF391F11), Color(0xFF221108)
                )
                BookcaseLedgeStyle.OAK -> LedgePalette(
                    Color(0xFFD4AA78), Color(0xFFC0925B), Color(0xFF8C6032), Color(0xFF543719)
                )
                BookcaseLedgeStyle.MAHOGANY -> LedgePalette(
                    Color(0xFF752E22), Color(0xFF612318), Color(0xFF3C120B), Color(0xFF220804)
                )
            }
        }

        val topDepthH = ledgeHeight * LEDGE_TOP_RATIO
        val fasciaH = ledgeHeight * 0.64f
        val lipH = ledgeHeight * 0.14f

        // 1. Top Recessed Surface (where books physically rest)
        val topSurfaceBrush = Brush.verticalGradient(
            colors = listOf(topColor.copy(alpha = 0.85f), topColor),
            startY = yTop,
            endY = yTop + topDepthH
        )
        drawScope.drawRect(
            brush = topSurfaceBrush,
            topLeft = Offset(0f, yTop),
            size = Size(width, topDepthH)
        )
        // Soft contact shadow along top edge of shelf
        val topRimBrush = Brush.verticalGradient(
            colors = listOf(Color(0x38000000), Color.Transparent),
            startY = yTop,
            endY = yTop + topDepthH
        )
        drawScope.drawRect(topRimBrush, topLeft = Offset(0f, yTop), size = Size(width, topDepthH))

        // Front top edge highlight hairline catching overhead light
        val fasciaY = yTop + topDepthH
        drawScope.drawLine(
            Color(0x75FFFFFF),
            Offset(0f, fasciaY),
            Offset(width, fasciaY),
            strokeWidth = 1.2f
        )

        // 2. Front Wood Fascia
        val fasciaBrush = Brush.verticalGradient(
            colors = listOf(fasciaStart, fasciaEnd),
            startY = fasciaY,
            endY = fasciaY + fasciaH
        )
        drawScope.drawRect(fasciaBrush, topLeft = Offset(0f, fasciaY), size = Size(width, fasciaH))

        // Natural organic horizontal woodgrain fibers across the fascia
        val darkGrain = Color(0x301B0E05)
        val lightGrain = Color(0x18F4C88E)
        drawScope.drawLine(darkGrain, Offset(0f, fasciaY + fasciaH * 0.18f), Offset(width, fasciaY + fasciaH * 0.18f), 1.2f)
        drawScope.drawLine(lightGrain, Offset(0f, fasciaY + fasciaH * 0.32f), Offset(width, fasciaY + fasciaH * 0.32f), 1f)
        drawScope.drawLine(darkGrain, Offset(0f, fasciaY + fasciaH * 0.48f), Offset(width, fasciaY + fasciaH * 0.48f), 1.4f)
        drawScope.drawLine(lightGrain, Offset(0f, fasciaY + fasciaH * 0.62f), Offset(width, fasciaY + fasciaH * 0.62f), 0.8f)
        drawScope.drawLine(darkGrain, Offset(0f, fasciaY + fasciaH * 0.78f), Offset(width, fasciaY + fasciaH * 0.78f), 1.2f)
        drawScope.drawLine(Color(0x451B0E05), Offset(0f, fasciaY + fasciaH * 0.90f), Offset(width, fasciaY + fasciaH * 0.90f), 1.2f)

        // 3. Bottom Beveled Lip
        val lipY = fasciaY + fasciaH
        drawScope.drawRect(
            color = underLipColor,
            topLeft = Offset(0f, lipY),
            size = Size(width, lipH)
        )
        drawScope.drawLine(
            Color(0x70000000),
            Offset(0f, yTop + ledgeHeight),
            Offset(width, yTop + ledgeHeight),
            strokeWidth = 1f
        )

        // 4. Soft Ambient Drop Shadow cast onto wall below (SlowRead depth effect)
        if (showShadow) {
            val shadowH = 48f
            val shadowBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0x85000000),
                    Color(0x55000000),
                    Color(0x28000000),
                    Color(0x0E000000),
                    Color.Transparent
                ),
                startY = yTop + ledgeHeight,
                endY = yTop + ledgeHeight + shadowH
            )
            drawScope.drawRect(
                shadowBrush,
                topLeft = Offset(0f, yTop + ledgeHeight),
                size = Size(width, shadowH)
            )
        }
    }

    private data class LedgePalette(
        val top: Color,
        val fasciaStart: Color,
        val fasciaEnd: Color,
        val underLip: Color
    )

    fun drawBrassPlaque(
        drawScope: DrawScope,
        text: String,
        centerX: Float,
        centerY: Float,
        width: Float,
        height: Float,
        typeface: Typeface? = null
    ) {
        if (text.isBlank()) return

        val halfW = width / 2f
        val halfH = height / 2f
        val left = centerX - halfW
        val top = centerY - halfH

        // Plaque contact drop shadow onto fascia and wall below
        drawScope.drawRoundRect(
            color = Color(0x75000000),
            topLeft = Offset(left, top + 2.5f),
            size = Size(width, height + 1f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Metallic brushed satin brass body matching SlowRead reference (#BF943E / #D4A750)
        val brassGradient = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFF2D4), // Specular rim
                Color(0xFFECC278), // Upper highlight
                Color(0xFFD4A750), // Upper satin brass
                Color(0xFFBE933D), // Main rich brass body
                Color(0xFF886022)  // Bottom bevel
            ),
            startY = top,
            endY = top + height
        )
        drawScope.drawRoundRect(
            brush = brassGradient,
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(9f, 9f)
        )

        // 1.2px inner dark bevel border
        val innerPath = Path().apply {
            moveTo(left + 2.5f, top + 2.5f)
            lineTo(left + width - 2.5f, top + 2.5f)
            lineTo(left + width - 2.5f, top + height - 2.5f)
            lineTo(left + 2.5f, top + height - 2.5f)
            close()
        }
        drawScope.drawPath(
            innerPath,
            color = Color(0x50573C14),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f)
        )

        // Corner brass rivets (left & right)
        val rivetRadius = 3.5f
        val rivetLeftX = left + 12f
        val rivetRightX = left + width - 12f
        val rivetY = centerY

        for (rx in listOf(rivetLeftX, rivetRightX)) {
            drawScope.drawCircle(Color(0xFF382508), radius = rivetRadius, center = Offset(rx, rivetY))
            drawScope.drawCircle(Color(0xFFD8B062), radius = rivetRadius * 0.75f, center = Offset(rx, rivetY))
            drawScope.drawCircle(Color(0xFFFFF8E5), radius = rivetRadius * 0.35f, center = Offset(rx - 0.7f, rivetY - 0.7f))
        }

        // Laser-engraved text (with deboss highlight)
        val canvas = drawScope.drawContext.canvas.nativeCanvas
        synchronized(plaqueTextPaint) {
            plaqueTextPaint.textSize = height * 0.44f
            plaqueTextPaint.typeface = typeface ?: ShelfTypography.serifBoldTypeface

            // Bottom deboss warm highlight
            plaqueTextPaint.color = android.graphics.Color.argb(100, 255, 242, 206)
            canvas.drawText(
                text.uppercase(),
                centerX,
                centerY + (plaqueTextPaint.textSize * 0.35f) + 1.2f,
                plaqueTextPaint
            )

            // Main deep engraved charcoal-bronze text
            plaqueTextPaint.color = android.graphics.Color.argb(238, 37, 25, 9)
            canvas.drawText(
                text.uppercase(),
                centerX,
                centerY + (plaqueTextPaint.textSize * 0.35f),
                plaqueTextPaint
            )
        }
    }
}
