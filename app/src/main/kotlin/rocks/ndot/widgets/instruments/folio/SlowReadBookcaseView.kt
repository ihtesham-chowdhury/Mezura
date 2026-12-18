package rocks.ndot.widgets.instruments.folio

import android.content.Context

import android.graphics.Bitmap

import android.graphics.Paint

import android.graphics.Rect

import android.graphics.Typeface

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.clickable

import androidx.compose.foundation.gestures.detectTapGestures

import androidx.compose.foundation.layout.Arrangement

import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.BoxWithConstraints

import androidx.compose.foundation.layout.Column

import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.layout.Spacer

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.layout.height

import androidx.compose.foundation.layout.offset

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.layout.width

import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.foundation.text.BasicText

import androidx.compose.foundation.verticalScroll

import androidx.compose.runtime.Composable

import androidx.compose.runtime.remember

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.draw.clip

import androidx.compose.ui.geometry.CornerRadius

import androidx.compose.ui.geometry.Offset

import androidx.compose.ui.geometry.Size

import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.ui.graphics.drawscope.DrawScope

import androidx.compose.ui.graphics.nativeCanvas

import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.platform.LocalDensity

import androidx.compose.ui.text.TextStyle

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.Dp

import androidx.compose.ui.unit.IntOffset

import androidx.compose.ui.unit.IntSize

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import rocks.ndot.widgets.app.AppPrefs

import rocks.ndot.widgets.kit.Fonts

import rocks.ndot.widgets.kit.Ink

import rocks.ndot.widgets.kit.rememberFrameTicker
import rocks.ndot.widgets.instruments.folio.shelf.cache.ShelfTypography
import rocks.ndot.widgets.instruments.folio.shelf.cache.CoverBitmapCache
import rocks.ndot.widgets.instruments.folio.shelf.render.ShelfCanvas

internal object ShelfPaints {
    val spineTitlePaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        isLinearText = true
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val spineAuthorPaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        isLinearText = true
        textAlign = Paint.Align.CENTER
    }
    val fallbackCoverPaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        isLinearText = true
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val leaningTitlePaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        isLinearText = true
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    val leaningAuthorPaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        isLinearText = true
        textAlign = Paint.Align.CENTER
    }
}

private fun getBengaliTypeface(context: Context): Typeface? {
    return ShelfTypography.getBengaliTypeface(context)
}

private fun isBengaliText(str: String): Boolean = str.any { it in '\u0980'..'\u09FF' }

/**
 * LRU cache of rendered vertical spine bitmaps (Task T2).
 * Key: "${book.id}_${w}x${h}_${book.shelfPosture}_${bookcaseRevision}"
 * Automatically invalidates when bookcaseRevision changes.
 */
object SpineBitmapCache {
    private val cache = object : android.util.LruCache<String, android.graphics.Bitmap>(120) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap): Int = value.byteCount / 1024
    }

    fun get(key: String): android.graphics.Bitmap? {
        val b = cache.get(key)
        return if (b != null && !b.isRecycled) b else null
    }

    fun put(key: String, bitmap: android.graphics.Bitmap) {
        cache.put(key, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }
}

/**

 * Convenient overload reading current preferences from AppPrefs.

 */

@Composable

fun SlowReadBookcaseView(

    books: List<BookItem>,

    modifier: Modifier = Modifier,

    bookcasePrefs: BookcasePrefs = AppPrefs.getBookcasePrefs(LocalContext.current),

    bookcaseRevision: Int = 0,

    isScrollable: Boolean = false,

    onSelectBook: (BookItem) -> Unit,

    onBookLongClick: (BookItem) -> Unit,

    onEditPlaque: () -> Unit,

    onOpenStudio: () -> Unit = {}

) {

    SlowReadBookcaseView(

        books = books,

        wallStyle = bookcasePrefs.wallStyle,

        ledgeStyle = bookcasePrefs.ledgeStyle,

        layoutPreset = bookcasePrefs.layoutPreset,

        shelf1Figurine = bookcasePrefs.shelf1Figurine,

        shelf1Layer = bookcasePrefs.shelf1Layer,

        shelf1Slot = bookcasePrefs.shelf1Slot,

        shelf2Figurine = bookcasePrefs.shelf2Figurine,

        shelf2Layer = bookcasePrefs.shelf2Layer,

        shelf2Slot = bookcasePrefs.shelf2Slot,

        plaqueText = bookcasePrefs.plaqueText,

        showShadows = bookcasePrefs.showShadows,

        bookcaseRevision = bookcaseRevision,

        isScrollable = isScrollable,

        onSelectBook = onSelectBook,

        onBookLongClick = onBookLongClick,

        onEditPlaque = onEditPlaque,

        onOpenStudio = onOpenStudio,

        modifier = modifier

    )

}

/**

 * "The Bookcase" (SlowRead-Inspired Curated Physical Bookshelf View)

 * Displays your library across real physical wooden ledges, mixing upright leather/cloth

 * spines, face-out front covers, horizontal book stacks, and procedural HD figurines.

 */

@Composable

fun SlowReadBookcaseView(

    books: List<BookItem>,

    wallStyle: BookcaseWallStyle,

    ledgeStyle: BookcaseLedgeStyle,

    layoutPreset: BookcaseLayoutPreset,

    shelf1Figurine: BookcaseFigurineType,

    shelf1Layer: FigurineLayerMode,

    shelf1Slot: FigurineHorizontalSlot,

    shelf2Figurine: BookcaseFigurineType,

    shelf2Layer: FigurineLayerMode,

    shelf2Slot: FigurineHorizontalSlot,

    plaqueText: String,

    showShadows: Boolean,

    bookcaseRevision: Int = 0,

    isScrollable: Boolean = false,

    onSelectBook: (BookItem) -> Unit,

    onBookLongClick: (BookItem) -> Unit,

    onEditPlaque: () -> Unit,

    onOpenStudio: () -> Unit = {},

    modifier: Modifier = Modifier

) {

    val context = LocalContext.current

    val bookcasePrefs = remember(context, bookcaseRevision) { AppPrefs.getBookcasePrefs(context) }
    val bengaliTf = remember(context) { getBengaliTypeface(context) }

    val frameTicker = rememberFrameTicker(shelf1Figurine == BookcaseFigurineType.PILLAR_CANDLE || shelf2Figurine == BookcaseFigurineType.PILLAR_CANDLE)

    val flamePhase = (frameTicker.longValue % 1_000_000_000L).toFloat() / 150_000_000f
    val density = LocalDensity.current
    val isCoverGallery = (layoutPreset == BookcaseLayoutPreset.COVER_GALLERY)
    val effectiveWall = wallStyle

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val screenW = maxWidth
        val safeRowW = (screenW - 16.dp).coerceAtLeast(240.dp)

        // Partition books into shelf rows based on architectural composition algorithm
        val shelfRows = remember(books, layoutPreset, shelf1Figurine, shelf2Figurine, shelf1Layer, shelf2Layer, plaqueText, safeRowW, bookcaseRevision, bookcasePrefs.shelfHarmony, bookcasePrefs.leaningPair) {
            ShelfCompositionEngine.packShelves(
                books = books,
                behavior = layoutPreset,
                shelf1Figurine = shelf1Figurine,
                shelf1Layer = shelf1Layer,
                shelf2Figurine = shelf2Figurine,
                shelf2Layer = shelf2Layer,
                plaqueText = plaqueText,
                maxRowWidthDp = safeRowW,
                leaningPairEnabled = bookcasePrefs.leaningPair,
                strictOrder = !bookcasePrefs.shelfHarmony
            )
        }

        // Pre-fetch covers for visible ±2 rows
        LaunchedEffect(shelfRows) {
            val faceOutBooks = shelfRows.flatMap { row ->
                row.items.filterIsInstance<ShelfItemPlan.FaceOutCover>().map { it.book }
            }.take(12)
            val targetW = with(density) { 91.dp.roundToPx() }
            val targetH = with(density) { 136.dp.roundToPx() }
            faceOutBooks.forEach { book ->
                CoverBitmapCache.getOrRequest(context, book, targetW, targetH) {}
            }
        }

        // T10.3: Full-height procedural wall backdrop (guarantees overscroll shows warm wall, not empty void)
        Canvas(modifier = Modifier.matchParentSize()) {
            BookcaseThemeEngine.drawShelfWall(this, effectiveWall, size, isCoverGallery)
        }

        val colModifier = if (isScrollable) {
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }

        Column(modifier = colModifier) {
            // T10.1: Top ledge ceiling plank anchoring the top of the shelf bay
            val topLedgeH = if (isCoverGallery) 11.dp else 18.dp
            val topLedgeHpx = with(density) { topLedgeH.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topLedgeH)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    BookcaseThemeEngine.drawShelfWall(this, effectiveWall, size, isCoverGallery)
                    BookcaseThemeEngine.drawWoodenLedge(
                        drawScope = this,
                        style = ledgeStyle,
                        yTop = 0f,
                        ledgeHeight = topLedgeHpx,
                        width = size.width,
                        showShadow = showShadows && !isCoverGallery,
                        isSlimLedge = isCoverGallery
                    )
                }
            }

            if (shelfRows.isEmpty()) {
                // Empty bookcase: render 2 empty wooden ledges with figurines, plaque, and central mono label
                EmptyBookcaseShelfRow(
                    shelfIdx = 0,
                    width = screenW,
                    wallStyle = effectiveWall,
                    ledgeStyle = ledgeStyle,
                    figurine = shelf1Figurine,
                    showShadows = showShadows,
                    flamePhase = flamePhase,
                    plaqueText = "",
                    onEditPlaque = onEditPlaque,
                    onOpenStudio = onOpenStudio
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = "Your shelf is empty. Add a book to begin.",
                        style = TextStyle(
                            color = Ink.TEXT_MUTED_V4,
                            fontSize = 11.sp,
                            fontFamily = Fonts.mono
                        )
                    )
                }

                EmptyBookcaseShelfRow(
                    shelfIdx = 1,
                    width = screenW,
                    wallStyle = effectiveWall,
                    ledgeStyle = ledgeStyle,
                    figurine = shelf2Figurine,
                    showShadows = showShadows,
                    flamePhase = flamePhase,
                    plaqueText = plaqueText,
                    onEditPlaque = onEditPlaque,
                    onOpenStudio = onOpenStudio
                )
            } else {
                shelfRows.forEachIndexed { idx, rowPlan ->
                    val figType = if (idx == 0) shelf1Figurine else if (idx == 1) shelf2Figurine else BookcaseFigurineType.NONE
                    val figLayer = if (idx == 0) shelf1Layer else shelf2Layer
                    val figSlot = if (idx == 0) shelf1Slot else shelf2Slot
                    val currentPlaque = if (rowPlan.hasPlaque) plaqueText else ""

                    BookcaseShelfRow(
                        rowPlan = rowPlan,
                        shelfIdx = idx,
                        width = screenW,
                        wallStyle = effectiveWall,
                        ledgeStyle = ledgeStyle,
                        layoutPreset = layoutPreset,
                        figurineType = figType,
                        figurineLayer = figLayer,
                        figurineSlot = figSlot,
                        plaqueText = currentPlaque,
                        showShadows = showShadows,
                        flamePhase = flamePhase,
                        bengaliTypeface = bengaliTf,
                        bookcaseRevision = bookcaseRevision,
                        onSelectBook = onSelectBook,
                        onBookLongClick = onBookLongClick,
                        onEditPlaque = onEditPlaque,
                        onOpenStudio = onOpenStudio
                    )
                    if (layoutPreset == BookcaseLayoutPreset.READING_ROOM && idx == 0) {
                        ReadingRoomDecor(effectiveWall, ledgeStyle, bookcasePrefs, onOpenStudio)
                    }
                }
            }

            // T10.2: 56dp Plinth (wood base / wall continuation running to the bottom of the viewport)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    BookcaseThemeEngine.drawShelfWall(this, effectiveWall, size, isCoverGallery)

                    // Baseboard contact shadow / floor trim at the very bottom
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x35000000), Color(0x75000000)),
                            startY = 0f,
                            endY = size.height
                        ),
                        topLeft = Offset.Zero,
                        size = size
                    )
                }
            }
        }

        // T10.1: 28dp fade from header background (Ink.GROUND) into the wall (no hard cut)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Ink.GROUND, Color.Transparent),
                        startY = 0f,
                        endY = with(density) { 28.dp.toPx() }
                    )
                )
        )
    }
}

@Composable

private fun BookcaseShelfRow(

    rowPlan: ShelfRowPlan,

    shelfIdx: Int,

    width: Dp,

    wallStyle: BookcaseWallStyle,

    ledgeStyle: BookcaseLedgeStyle,

    layoutPreset: BookcaseLayoutPreset,

    figurineType: BookcaseFigurineType,

    figurineLayer: FigurineLayerMode,

    figurineSlot: FigurineHorizontalSlot,

    plaqueText: String,

    showShadows: Boolean,

    flamePhase: Float,

    bengaliTypeface: Typeface?,

    bookcaseRevision: Int = 0,

    onSelectBook: (BookItem) -> Unit,

    onBookLongClick: (BookItem) -> Unit,

    onEditPlaque: () -> Unit,

    onOpenStudio: () -> Unit

) {

    val context = LocalContext.current

    val density = LocalDensity.current

    val isCoverGallery = (layoutPreset == BookcaseLayoutPreset.COVER_GALLERY)

    val bookcasePrefs = remember(bookcaseRevision) { AppPrefs.getBookcasePrefs(context) }

    val ledgeHeight = if (isCoverGallery) 11.dp else 24.dp
    val underShelfShadowDp = if (isCoverGallery) 14.dp else 16.dp
    val shelfLedgeTopOffset = ledgeHeight + underShelfShadowDp
    val rowHeight = if (isCoverGallery) 173.dp else 200.dp

    val isDarkWall = wallStyle == BookcaseWallStyle.DARK_OAK ||

            wallStyle == BookcaseWallStyle.WALNUT_PANELLING ||

            wallStyle == BookcaseWallStyle.DARK_WOOD

    Box(

        modifier = Modifier

            .fillMaxWidth()

            .height(rowHeight)

    ) {

        // 1. Procedural Wall Backdrop & Moon+ Reader 3D Bay Canvas

        Canvas(modifier = Modifier.fillMaxSize()) {

            val effectiveWall = wallStyle
            BookcaseThemeEngine.drawShelfWall(this, effectiveWall, size, isCoverGallery)

            if (isCoverGallery) {

                val pillarW = 12.dp.toPx()

                val shadowW = 14.dp.toPx()

                // Left wooden pillar

                drawRect(

                    brush = BookcaseThemeEngine.getPillarBrush(ledgeStyle),

                    topLeft = Offset.Zero,

                    size = Size(pillarW, size.height)

                )

                drawLine(

                    color = Color(0x40FFFFFF),

                    start = Offset(pillarW - 1f, 0f),

                    end = Offset(pillarW - 1f, size.height),

                    strokeWidth = 1f

                )

                // Left inner depth shadow

                drawRect(

                    brush = Brush.horizontalGradient(

                        colors = listOf(Color(0x60000000), Color(0x25000000), Color.Transparent),

                        startX = pillarW,

                        endX = pillarW + shadowW

                    ),

                    topLeft = Offset(pillarW, 0f),

                    size = Size(shadowW, size.height)

                )

                // Right wooden pillar

                val rightPillarX = size.width - pillarW

                drawRect(

                    brush = BookcaseThemeEngine.getPillarBrush(ledgeStyle),

                    topLeft = Offset(rightPillarX, 0f),

                    size = Size(pillarW, size.height)

                )

                drawLine(

                    color = Color(0x50000000),

                    start = Offset(rightPillarX, 0f),

                    end = Offset(rightPillarX, size.height),

                    strokeWidth = 1f

                )

                // Right inner depth shadow

                drawRect(

                    brush = Brush.horizontalGradient(

                        colors = listOf(Color.Transparent, Color(0x25000000), Color(0x60000000)),

                        startX = rightPillarX - shadowW,

                        endX = rightPillarX

                    ),

                    topLeft = Offset(rightPillarX - shadowW, 0f),

                    size = Size(shadowW, size.height)

                )

            }

        }

        // 3. Books Row Container (resting precisely on the top of the wooden ledge)

        val inlineFigure = rowPlan.items.filterIsInstance<ShelfItemPlan.FigurineItem>().firstOrNull()
            ?.takeIf { figurineLayer == FigurineLayerMode.BETWEEN_BOOKS && !isCoverGallery }
        val horizontalPadding = if (isCoverGallery) 20.dp else 8.dp
        val displayItems = rowPlan.items.filterNot { it is ShelfItemPlan.FigurineItem }.toMutableList()
        if (inlineFigure != null) {
            val index = when (figurineSlot) {
                FigurineHorizontalSlot.LEFT_END -> 0
                FigurineHorizontalSlot.MIDDLE -> displayItems.size / 2
                FigurineHorizontalSlot.RIGHT_END -> displayItems.size
            }
            displayItems.add(index, inlineFigure)
        }

        Row(

            modifier = Modifier

                .fillMaxWidth()

                .padding(horizontal = horizontalPadding)

                .align(Alignment.BottomCenter)

                .padding(bottom = shelfLedgeTopOffset),

            horizontalArrangement = when {
                inlineFigure != null && figurineSlot == FigurineHorizontalSlot.LEFT_END -> Arrangement.Start
                inlineFigure != null && figurineSlot == FigurineHorizontalSlot.RIGHT_END -> Arrangement.End
                else -> Arrangement.Center
            },

            verticalAlignment = Alignment.Bottom

        ) {

            displayItems.forEachIndexed { position, item ->

                when (item) {

                    is ShelfItemPlan.VerticalSpine -> {

                        VerticalSpineItem(

                            book = item.book,
                            plannedWidth = item.widthDp,
                            heightOffset = if (layoutPreset == BookcaseLayoutPreset.SPINE_COLLECTION) {
                                listOf(3.dp, 0.dp, (-6).dp, 5.dp, (-3).dp)[(position / 2 + shelfIdx) % 5]
                            } else 0.dp,

                            bengaliTypeface = ShelfTypography.getBengaliTypeface(context),

                            bookcaseRevision = bookcaseRevision,
                            alignTops = bookcasePrefs.alignTops,

                            onClick = { onSelectBook(item.book) },

                            onLongClick = { onBookLongClick(item.book) }

                        )

                    }

                    is ShelfItemPlan.FaceOutCover -> {

                        FaceOutBookItem(

                            book = item.book,

                            slotWidth = item.widthDp,

                            isCoverGallery = isCoverGallery,

                            showCaptions = false,

                            onClick = { onSelectBook(item.book) },

                            onLongClick = { onBookLongClick(item.book) }

                        )

                    }

                    is ShelfItemPlan.HorizontalStack -> {

                        HorizontalStackItem(

                            books = item.books,
                            stackWidth = item.widthDp,

                            bengaliTypeface = bengaliTypeface,

                            onSelectBook = onSelectBook,

                            onBookLongClick = onBookLongClick

                        )

                    }

                    is ShelfItemPlan.LeaningPair -> {

                        LeaningPairItem(

                            books = item.books,

                            leanLeft = item.leanLeft,
                            slotWidth = item.widthDp,

                            bengaliTypeface = ShelfTypography.getBengaliTypeface(context),

                            bookcaseRevision = bookcaseRevision,

                            alignTops = bookcasePrefs.alignTops,

                            onClick = onSelectBook,

                            onLongClick = onBookLongClick

                        )

                    }

                    is ShelfItemPlan.FigurineItem -> {

                        if (!isCoverGallery && figurineLayer == FigurineLayerMode.BETWEEN_BOOKS) {

                            Box(

                                modifier = Modifier

                                    .size(item.widthDp, if (layoutPreset == BookcaseLayoutPreset.READING_ROOM) 76.dp else 84.dp)

                                    .align(Alignment.Bottom)

                                    .clickable { onOpenStudio() }

                            ) {

                                Canvas(modifier = Modifier.fillMaxSize()) {

                                    BookcaseFigurinesRenderer.drawFigurine(

                                        drawScope = this,

                                        type = item.type,

                                        x = 0f,

                                        y = 0f,

                                        width = size.width,

                                        height = size.height,

                                        showShadow = showShadows,

                                        flameTick = flamePhase,

                                        hasBacklight = isDarkWall,

                                        context = context

                                    )

                                }

                            }

                        }

                    }

                    is ShelfItemPlan.OrganicSpacer -> {

                        Spacer(Modifier.width(item.widthDp))

                    }

                }

            }

        }

        // 4. Wooden Ledge & Engraved Brass Nameplate Canvas

        val ledgeHpx = with(density) { ledgeHeight.toPx() }

        Canvas(

            modifier = Modifier

                .fillMaxWidth()

                .height(shelfLedgeTopOffset)

                .align(Alignment.BottomCenter)

        ) {

            val yLedgeTop = 0f

            BookcaseThemeEngine.drawWoodenLedge(

                drawScope = this,

                style = ledgeStyle,

                yTop = yLedgeTop,

                ledgeHeight = ledgeHpx,

                width = size.width,

                showShadow = showShadows && !isCoverGallery,

                isSlimLedge = isCoverGallery

            )

            if (bookcasePrefs.showPlaque && rowPlan.hasPlaque && plaqueText.isNotBlank() && !isCoverGallery) {

                val plaqueWdp = (plaqueText.length * 11.5f + 76f).coerceIn(136f, 175f).dp

                val plaqueW = plaqueWdp.toPx()

                val plaqueH = 34.dp.toPx()

                val plaqueY = yLedgeTop + (ledgeHpx * 0.58f)

                BookcaseThemeEngine.drawBrassPlaque(

                    drawScope = this,

                    text = plaqueText,

                    centerX = size.width / 2f,

                    centerY = plaqueY,

                    width = plaqueW,

                    height = plaqueH,

                    typeface = bengaliTypeface ?: Typeface.SERIF

                )

            }

        }

        // Clickable brass nameplate area

        if (bookcasePrefs.showPlaque && rowPlan.hasPlaque && plaqueText.isNotBlank() && !isCoverGallery) {

            Box(

                modifier = Modifier

                    .align(Alignment.BottomCenter)

                    .size(180.dp, 36.dp)

                    .offset(y = -(underShelfShadowDp) + (ledgeHeight * 0.08f))

                    .clickable { onEditPlaque() }

            )

        }

        // 5. IN_FRONT_OF_BOOKS Figurine (Composed AFTER the wooden ledge so paws rest squarely on top plane)
        if (!isCoverGallery && figurineType != BookcaseFigurineType.NONE && figurineLayer == FigurineLayerMode.IN_FRONT_OF_BOOKS) {

            FigurineSlotView(

                figurineType = figurineType,

                slot = figurineSlot,
                compact = layoutPreset == BookcaseLayoutPreset.READING_ROOM,

                showShadows = showShadows,

                flamePhase = flamePhase,

                rowHeight = rowHeight,

                ledgeHeight = ledgeHeight,

                isDarkWall = isDarkWall,

                onClick = onOpenStudio,

                modifier = Modifier.fillMaxSize()

            )

        }

    }

}

@Composable

private fun EmptyBookcaseShelfRow(

    shelfIdx: Int,

    width: Dp,

    wallStyle: BookcaseWallStyle,

    ledgeStyle: BookcaseLedgeStyle,

    figurine: BookcaseFigurineType,

    showShadows: Boolean,

    flamePhase: Float,

    plaqueText: String,

    onEditPlaque: () -> Unit,

    onOpenStudio: () -> Unit

) {
    val context = LocalContext.current

    val density = LocalDensity.current

    val rowHeight = 192.dp

    val ledgeHeight = 24.dp

    val isDarkWall = wallStyle == BookcaseWallStyle.DARK_OAK ||

            wallStyle == BookcaseWallStyle.WALNUT_PANELLING ||

            wallStyle == BookcaseWallStyle.DARK_WOOD

    Box(

        modifier = Modifier

            .fillMaxWidth()

            .height(rowHeight)

    ) {

        Canvas(modifier = Modifier.fillMaxSize()) {

            BookcaseThemeEngine.drawWallBackground(this, wallStyle, size)

        }

        if (figurine != BookcaseFigurineType.NONE) {

            Box(

                modifier = Modifier

                    .size(68.dp, 82.dp)

                    .align(Alignment.BottomEnd)

                    .padding(end = 40.dp, bottom = ledgeHeight)

                    .clickable { onOpenStudio() }

            ) {

                Canvas(modifier = Modifier.fillMaxSize()) {

                    BookcaseFigurinesRenderer.drawFigurine(

                        drawScope = this,

                        type = figurine,

                        x = 0f,

                        y = 0f,

                        width = size.width,

                        height = size.height,

                        showShadow = showShadows,

                        flameTick = flamePhase,

                        hasBacklight = isDarkWall,

                        context = context

                    )

                }

            }

        }

        val ledgeHpx = with(density) { ledgeHeight.toPx() }

        Canvas(

            modifier = Modifier

                .fillMaxWidth()

                .height(ledgeHeight + 24.dp)

                .align(Alignment.BottomCenter)

        ) {

            BookcaseThemeEngine.drawWoodenLedge(

                this, ledgeStyle, 0f, ledgeHpx, size.width, showShadows

            )

            if (plaqueText.isNotBlank()) {

                val plaqueWdp = (plaqueText.length * 11.5f + 76f).coerceIn(136f, 175f).dp

                val plaqueW = plaqueWdp.toPx()

                val plaqueH = 34.dp.toPx()

                val plaqueY = 0f + (ledgeHpx * 0.58f)

                BookcaseThemeEngine.drawBrassPlaque(

                    this, plaqueText, size.width / 2f, plaqueY, plaqueW, plaqueH

                )

            }

        }

        if (plaqueText.isNotBlank()) {

            Box(

                modifier = Modifier

                    .align(Alignment.BottomCenter)

                    .size(180.dp, 36.dp)

                    .offset(y = 4.dp)

                    .clickable { onEditPlaque() }

            )

        }

    }

}

/**

 * 3D Cylindrical Vertical Book Spine Item with Dynamic Zero-Ellipsis Typography Engine.

 * Combines subtitle stripping, compact author allocation, 1/2/3 balanced line word-wrapping,

 * continuous font scaling down to 5.8sp, and authentic leather/cloth binding finishes.

 */

@Composable

private fun VerticalSpineItem(

    book: BookItem,
    plannedWidth: Dp? = null,
    heightOffset: Dp = 0.dp,

    bengaliTypeface: Typeface?,

    bookcaseRevision: Int = 0,

    alignTops: Boolean = false,

    onClick: () -> Unit,

    onLongClick: () -> Unit

) {

    val context = LocalContext.current

    val density = LocalDensity.current

    val spec = remember(book.id) { BookSpinePaletteExtractor.getSpineSpec(context, book) }

    val isBengali = remember(book.title, book.author) { isBengaliText(book.title) || isBengaliText(book.author) }

    val cleanTitle = remember(book.title) { SpineTextNormalizer.cleanTitleForSpine(book.title) }

    val cleanAuthor = remember(book.author, cleanTitle) {

        SpineTextNormalizer.cleanAuthorForSpine(book.author, compact = cleanTitle.length > 18)

    }

    val readProgressPercent = if (book.totalPages > 0) ((book.currentPage.toFloat() / book.totalPages) * 100).toInt() else 0
    val spineAccessibilityLabel = "${book.title}, ${book.author}, ${if (readProgressPercent > 0) "$readProgressPercent percent read" else "Unread"}"

    Box(

        modifier = Modifier

            .size(width = plannedWidth ?: spec.thicknessDp, height = if (alignTops) 142.dp else (spec.heightDp + heightOffset).coerceAtMost(151.dp))

            .semantics { contentDescription = spineAccessibilityLabel }

            .pointerInput(book.id) {

                detectTapGestures(

                    onTap = { onClick() },

                    onLongPress = { onLongClick() }

                )

            }

    ) {

        Canvas(modifier = Modifier.fillMaxSize()) {

            val w = size.width

            val h = size.height

            // 1. Base cloth/leather color

            drawRect(spec.baseColor, size = size)

            // 2. 3D Cylindrical Shading (Key light top-left: left highlight 14%, centre base, right shadow 28%)
            val cylinderGradient = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x24FFFFFF), // Left highlight (14% alpha)
                    Color(0x10FFFFFF),
                    Color.Transparent, // Centre base
                    Color(0x22000000),
                    Color(0x47000000)  // Right shadow (28% alpha)
                ),
                startX = 0f,
                endX = w
            )
            drawRect(cylinderGradient, size = size)

            // 3. Spine ends separation (1dp darker top and bottom edges)
            drawRect(Color(0x55000000), topLeft = Offset.Zero, size = Size(w, 1.dp.toPx()))
            drawRect(Color(0x55000000), topLeft = Offset(0f, h - 1.dp.toPx()), size = Size(w, 1.dp.toPx()))
            drawLine(Color(0x40000000), Offset(0.5f, 0f), Offset(0.5f, h), strokeWidth = 1f)
            drawLine(Color(0x40000000), Offset(w - 0.5f, 0f), Offset(w - 0.5f, h), strokeWidth = 1f)

            // 4. Page block: cream page edge strip on right for thick books
            val spineWDp = w / density.density
            if (book.totalPages >= 400 && spineWDp >= 26f) {
                drawRect(
                    color = Color(0xB3E5DEC9), // #E5DEC9 at 70% alpha
                    topLeft = Offset(w - 1.dp.toPx(), 2.dp.toPx()),
                    size = Size(1.dp.toPx(), h - 4.dp.toPx())
                )
            }

            // 5. Head and Foot bands (2dp gilt rules at 8% and 92% of height with 1dp darker line beside each for spines >= 26dp)
            val bandGold = spec.accentColor
            val bandH = 2.dp.toPx()
            val darkH = 1.dp.toPx()
            if (spineWDp >= 26f) {
                val topBandY = h * 0.08f
                val botBandY = h * 0.92f

                drawRect(bandGold.copy(alpha = 0.85f), topLeft = Offset(1.5f, topBandY), size = Size(w - 3f, bandH))
                drawRect(Color(0x55000000), topLeft = Offset(1.5f, topBandY + bandH), size = Size(w - 3f, darkH))

                drawRect(bandGold.copy(alpha = 0.85f), topLeft = Offset(1.5f, botBandY), size = Size(w - 3f, bandH))
                drawRect(Color(0x55000000), topLeft = Offset(1.5f, botBandY - darkH), size = Size(w - 3f, darkH))
            } else {
                drawRect(bandGold.copy(alpha = 0.65f), topLeft = Offset(1.5f, h * 0.08f), size = Size(w - 3f, darkH))
                drawRect(bandGold.copy(alpha = 0.65f), topLeft = Offset(1.5f, h * 0.92f), size = Size(w - 3f, darkH))
            }

            // Raised bands for thick collector editions (spines >= 30dp)
            if (spineWDp >= 30f && (spec.bindingStyle == SpineBindingStyle.GILT_LEATHER || spec.numRibs > 0)) {
                val ribPositions = listOf(0.20f, 0.40f, 0.60f, 0.80f)
                val ribH = 2.dp.toPx()
                ribPositions.forEach { pos ->
                    val ry = h * pos
                    drawLine(Color(0x40FFFFFF), Offset(1.5f, ry - ribH * 0.5f), Offset(w - 1.5f, ry - ribH * 0.5f), strokeWidth = 1.2f)
                    drawLine(Color(0x60000000), Offset(1.5f, ry + ribH * 0.5f), Offset(w - 1.5f, ry + ribH * 0.5f), strokeWidth = 1.4f)
                }
            }

            // Ledge contact shadow (2dp tall, 55% black, 0dp gap from ledge)
            drawRect(
                color = Color(0x8C000000),
                topLeft = Offset(0.5f, h - 2.dp.toPx()),
                size = Size(w - 1f, 2.dp.toPx())
            )

            // 6. Rotated Typography (+90° vertical orientation, perfectly centered on spine centerline)

            val nativeCanvas = drawContext.canvas.nativeCanvas

            nativeCanvas.save()

            nativeCanvas.translate(w / 2f, h / 2f)

            nativeCanvas.rotate(90f)

            val baseTypeface = if (isBengali && bengaliTypeface != null) {

                bengaliTypeface

            } else if (spec.bindingStyle == SpineBindingStyle.MODERN_TRADE) {

                ShelfTypography.latinBoldTypeface

            } else {

                ShelfTypography.serifBoldTypeface

            }

            val usableSpineLen = h - with(density) { 20.dp.toPx() }

            val usableThickness = w - with(density) { 4.dp.toPx() }

            val minTitleFontPx = with(density) { 5.8.sp.toPx() }

            val maxTitleFontPx = with(density) { (spec.thicknessDp.value * 0.65f).coerceIn(10.5f, 16.5f).sp.toPx() }

            val titlePaint = ShelfPaints.spineTitlePaint.apply {
                typeface = baseTypeface
                color = android.graphics.Color.argb(
                    (spec.titleColor.alpha * 255).toInt(),
                    (spec.titleColor.red * 255).toInt(),
                    (spec.titleColor.green * 255).toInt(),
                    (spec.titleColor.blue * 255).toInt()
                )
            }

            val authorPaint = ShelfPaints.spineAuthorPaint.apply {
                typeface = baseTypeface
                color = android.graphics.Color.argb(
                    (spec.authorColor.alpha * 255).toInt(),
                    (spec.authorColor.red * 255).toInt(),
                    (spec.authorColor.green * 255).toInt(),
                    (spec.authorColor.blue * 255).toInt()
                )
            }

            val measurer = ShelfTypography.getSpineTextMeasurer(context)

            val spineLayout = DynamicSpineTextEngine.fitVerticalSpine(

                rawTitle = book.title,

                rawAuthor = book.author,

                spineWidthPx = w,

                spineHeightPx = h,

                density = density.density,

                fontScale = density.fontScale,

                ornamentHeadFootReservePx = if (spec.bindingStyle == SpineBindingStyle.GILT_LEATHER) h * 0.12f else 0f,

                measurer = measurer

            )

            // Inner safe bounds clip - mathematically guarantees no glyph escapes spine rect!
            val sideInsetPx = (2.5f * density.density).coerceAtMost(w * 0.14f)
            val headFootPadPx = (6.0f * density.density) + (if (spec.bindingStyle == SpineBindingStyle.GILT_LEATHER) h * 0.06f else 0f)
            val usableL = (h - headFootPadPx * 2f).coerceAtLeast(24f * density.density)
            val usableT = (w - sideInsetPx * 2f).coerceAtLeast(6f * density.density)
            nativeCanvas.clipRect(-usableL / 2f, -usableT / 2f, usableL / 2f, usableT / 2f)

            // Phase 5 Task T2: Draw Title Lines (100% Book Title only vertically, centered)
            titlePaint.textSize = spineLayout.titleFontSizePx
            val lineCount = spineLayout.titleLines.size
            val totalBlockStep = (lineCount - 1) * spineLayout.titleLineStepPx
            val fm = measurer.getFontMetricsPx(spineLayout.titleFontSizePx, isBold = true, script = spineLayout.scriptClass)
            spineLayout.titleLines.forEachIndexed { i, line ->
                val lineCenterY = -totalBlockStep * 0.5f + i * spineLayout.titleLineStepPx
                val baselineY = lineCenterY + fm.centerBaselineOffsetPx
                nativeCanvas.drawText(line, spineLayout.titleZoneCenterOffsetPx, baselineY, titlePaint)
            }

            nativeCanvas.restore()

            // Optional horizontal Author at top cap (0°) if spineWidth >= 26dp
            if (book.author.isNotBlank()) {
                val hAuthorPaint = ShelfPaints.spineAuthorPaint.apply {
                    typeface = if (book.author.any { it in '\u0980'..'\u09ff' } && bengaliTypeface != null) bengaliTypeface else baseTypeface
                    textSize = maxOf(spineLayout.horizontalAuthorFontSizePx, 6.sp.toPx())
                    textAlign = android.graphics.Paint.Align.CENTER
                    color = android.graphics.Color.argb(
                        (spec.authorColor.alpha * 255).toInt(),
                        (spec.authorColor.red * 255).toInt(),
                        (spec.authorColor.green * 255).toInt(),
                        (spec.authorColor.blue * 255).toInt()
                    )
                }
                val capTop = 1.dp.toPx()
                val capBottom = h * .08f - 1.dp.toPx()
                val authorLine = SpineTextNormalizer.cleanAuthorForSpine(book.author, compact = true).substringAfterLast(' ')
                val metrics = hAuthorPaint.fontMetrics
                if (authorLine.isNotBlank() && capBottom > capTop) {
                    val fontRoom = (capBottom - capTop) / (metrics.descent - metrics.ascent)
                    val widthRoom = (w - 3.dp.toPx()) / hAuthorPaint.measureText(authorLine).coerceAtLeast(1f)
                    hAuthorPaint.textSize *= minOf(1f, fontRoom, widthRoom)
                    val fitted = hAuthorPaint.fontMetrics
                    val baseline = (capTop + capBottom - fitted.ascent - fitted.descent) / 2f
                    nativeCanvas.drawText(authorLine, w / 2f, baseline, hAuthorPaint)
                }
            }

        }

    }

}

/**

 * Face-Out Book Item (showing front cover with 3D paper block edge and French-joint spine hinge groove).

 */

@Composable
private fun FaceOutBookItem(
    book: BookItem,
    isCoverGallery: Boolean = false,
    slotWidth: Dp = if (isCoverGallery) 91.dp else 88.dp,
    showCaptions: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val spec = remember(book.id) { BookSpinePaletteExtractor.getSpineSpec(context, book) }

    val slotW = slotWidth
    val slotH = if (isCoverGallery) 127.dp else (slotWidth * 1.5f).coerceAtMost(145.dp)

    var highResBitmap by remember(book.id) { mutableStateOf<android.graphics.Bitmap?>(null) }

    val cachedBmp = remember(book.id, slotW, slotH) {
        val dp = density.density
        CoverBitmapCache.getOrRequest(
            context = context,
            book = book,
            targetWidthPx = (slotW.value * dp).toInt(),
            targetHeightPx = (slotH.value * dp).toInt()
        ) { loaded ->
            highResBitmap = loaded
        }
    }

    val activeBmp = highResBitmap ?: cachedBmp ?: spec.coverBitmap

    val readProgressPercent = if (book.totalPages > 0) ((book.currentPage.toFloat() / book.totalPages) * 100).toInt() else 0
    val accessibilityLabel = "${book.title}, ${book.author}, ${if (readProgressPercent > 0) "$readProgressPercent percent read" else "Unread"}"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .semantics { contentDescription = accessibilityLabel }
            .pointerInput(book.id) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            }
    ) {
        Box(
            modifier = Modifier.size(width = slotW, height = slotH)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val slotWpx = size.width
                val slotHpx = size.height

                // Aspect-preserving fit inside 2:3 slot without crop, bottom-anchored (coverRect.bottom = ledgeTopY, 0px gap)
                val bmpW = activeBmp?.width?.toFloat() ?: 2f
                val bmpH = activeBmp?.height?.toFloat() ?: 3f
                val coverAspect = (bmpW / bmpH).coerceIn(0.4f, 1.2f)
                val slotAspect = slotWpx / slotHpx

                val (coverWpx, coverHpx) = if (isCoverGallery) {
                    slotWpx to slotHpx
                } else if (coverAspect <= slotAspect) {
                    val h = slotHpx
                    val w = (h * coverAspect).coerceAtMost(slotWpx)
                    Pair(w, h)
                } else {
                    val w = slotWpx
                    val h = (w / coverAspect).coerceAtMost(slotHpx)
                    Pair(w, h)
                }

                val coverLeft = (slotWpx - coverWpx) * 0.5f
                val coverTop = slotHpx - coverHpx // bottom-anchored!
                val coverRight = coverLeft + coverWpx
                val coverBottom = slotHpx // rests exactly on shelf ledge (0 gap)
                val coverRect = androidx.compose.ui.geometry.Rect(coverLeft, coverTop, coverRight, coverBottom)

                // Shadows: ambient shadow (10dp soft, offset 2dp right, 4dp down) & contact shadow (3dp tall under bottom edge)
                drawRoundRect(
                    color = Color(0x38000000), // 22% alpha
                    topLeft = Offset(coverRect.left + 2.dp.toPx(), coverRect.top + 4.dp.toPx()),
                    size = Size(coverRect.width, coverRect.height),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                drawOval(
                    color = Color(0x8C000000), // 55% alpha contact shadow
                    topLeft = Offset(coverRect.left + 1.dp.toPx(), coverRect.bottom - 2.5.dp.toPx()),
                    size = Size(coverRect.width, 3.dp.toPx())
                )

                // Silhouette clip: rounded-rect containing artwork, inner 2dp page-block edge, and hinge crease
                val cornerRadiusPx = 3.dp.toPx()
                val clipPath = androidx.compose.ui.graphics.Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = coverRect,
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                        )
                    )
                }

                clipPath(clipPath) {
                    val artRect = coverRect

                    // Step C: Crisp cover bitmap (high-res) or procedural fallback (NO blur fill!)
                    if (activeBmp != null) {
                        val trim = (activeBmp.width * .02f).toInt()
                        val sourceWidth = (activeBmp.width - 2 * trim).coerceAtLeast(1)
                        val targetRatio = artRect.width / artRect.height
                        val cropWidth = if (isCoverGallery) minOf(sourceWidth, (activeBmp.height * targetRatio).toInt().coerceAtLeast(1)) else sourceWidth
                        val cropHeight = if (isCoverGallery) minOf(activeBmp.height, (cropWidth / targetRatio).toInt().coerceAtLeast(1)) else activeBmp.height
                        drawImage(
                            image = activeBmp.asImageBitmap(),
                            srcOffset = IntOffset((activeBmp.width - cropWidth) / 2, (activeBmp.height - cropHeight) / 2),
                            srcSize = IntSize(cropWidth, cropHeight),
                            dstOffset = IntOffset(artRect.left.toInt(), artRect.top.toInt()),
                            dstSize = IntSize(artRect.width.toInt(), artRect.height.toInt()),
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium
                        )
                    } else {
                        ShelfCanvas.drawGeneratedCover(
                            drawScope = this,
                            book = book,
                            palette = spec,
                            destRect = artRect,
                            bengaliTypeface = ShelfTypography.getBengaliTypeface(context),
                            latinTypeface = ShelfTypography.latinBoldTypeface
                        )
                    }

                    // Step D: Left 7% French-joint hardcover hinge crease (drawn ON TOP of cover!)
                    val hingeWidth = coverRect.width * 0.07f
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.00f to Color(0x26000000),
                            0.30f to Color(0x12000000),
                            0.70f to Color(0x40000000), // Groove (black 25%)
                            1.00f to Color.Transparent,
                            startX = coverRect.left,
                            endX = coverRect.left + hingeWidth
                        ),
                        topLeft = Offset(coverRect.left, coverRect.top),
                        size = Size(hingeWidth, coverRect.height)
                    )

                    // Step E: Subtle overall bevel outline
                    drawRoundRect(
                        color = Color(0x25000000),
                        topLeft = Offset(coverRect.left, coverRect.top),
                        size = Size(coverRect.width, coverRect.height),
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
                    )

                    // Phase 5 Task T4: For unfinished books in Cover Bookshelf (0 < progress < 1f),
                    // draw subtle 2dp hairline progress along bottom edge of cover
                    val progressFraction = book.progressFraction
                    val isFinished = book.isCompletedBook || progressFraction >= 1f
                    if (isCoverGallery && progressFraction > 0f && !isFinished) {
                        val barH = 2.dp.toPx()
                        val barY = coverRect.bottom - barH
                        drawRect(
                            color = Color(0x44000000),
                            topLeft = Offset(coverRect.left, barY),
                            size = Size(coverRect.width, barH)
                        )
                        drawRect(
                            color = Color(0xFFE8B25C),
                            topLeft = Offset(coverRect.left, barY),
                            size = Size(coverRect.width * progressFraction, barH)
                        )
                    }
                }
            }
        }
    }
}

/**

 * Horizontal Flat Stack Item (books lying flat horizontally on top of each other with pyramid stepping).

 * Left 26% width allocated to compact Author name, Right 70% allocated to 2-line title with DynamicSpineTextEngine.

 */

@Composable

private fun HorizontalStackItem(

    books: List<BookItem>,
    stackWidth: Dp = 148.dp,

    bengaliTypeface: Typeface?,

    onSelectBook: (BookItem) -> Unit,

    onBookLongClick: (BookItem) -> Unit

) {

    val context = LocalContext.current

    val density = LocalDensity.current

    val baseStackW = stackWidth

    val isAnyBengali = books.any { isBengaliText(it.title) || isBengaliText(it.author) }

    val spineH = if (isAnyBengali) 28.dp else 26.dp

    Column(

        modifier = Modifier.width(baseStackW),

        verticalArrangement = Arrangement.spacedBy(0.dp),

        horizontalAlignment = Alignment.CenterHorizontally

    ) {

        books.forEachIndexed { idx, book ->

            val spec = remember(book.id) { BookSpinePaletteExtractor.getSpineSpec(context, book) }

            val isBengali = remember(book.title, book.author) { isBengaliText(book.title) || isBengaliText(book.author) }

            val cleanTitle = remember(book.title) { SpineTextNormalizer.cleanTitleForSpine(book.title) }

            val cleanAuthor = remember(book.author, cleanTitle) {

                SpineTextNormalizer.cleanAuthorForSpine(book.author, compact = true)

            }

            // Pyramid width variation: bottom book is full width, books on top taper slightly

            val stepDown = (books.size - 1 - idx) * 1.5f

            val itemW = (baseStackW.value - stepDown).coerceAtLeast(baseStackW.value - 7f).dp

            val stackReadPercent = if (book.totalPages > 0) ((book.currentPage.toFloat() / book.totalPages) * 100).toInt() else 0
            val stackAccessibilityLabel = "${book.title}, ${book.author}, ${if (stackReadPercent > 0) "$stackReadPercent percent read" else "Unread"}"

            Box(

                modifier = Modifier

                    .width(itemW)

                    .height(spineH)

                    .semantics { contentDescription = stackAccessibilityLabel }

                    .pointerInput(book.id) {

                        detectTapGestures(

                            onTap = { onSelectBook(book) },

                            onLongPress = { onBookLongClick(book) }

                        )

                    }

            ) {

                Canvas(modifier = Modifier.fillMaxSize()) {

                    val w = size.width

                    val h = size.height

                    // 1. Base spine color

                    drawRect(spec.baseColor, size = size)

                    // 2. 3D Stack Lighting: 1dp top specular highlight, 2dp bottom roll-off shadow, 2.5dp contact shadow

                    val horizGradient = Brush.verticalGradient(

                        colors = listOf(

                            Color(0x2EFFFFFF), // Top specular highlight

                            Color(0x10FFFFFF),

                            Color.Transparent, // Belly

                            Color(0x35000000),

                            Color(0x66000000)  // Bottom roll-off shadow

                        ),

                        startY = 0f,

                        endY = h

                    )

                    drawRect(horizGradient, size = size)

                    // 1dp top specular highlight

                    drawRect(Color(0x2EFFFFFF), topLeft = Offset.Zero, size = Size(w, 1.dp.toPx()))

                    // 2.5dp contact drop shadow onto lower book

                    drawRect(

                        brush = Brush.verticalGradient(

                            listOf(Color.Transparent, Color(0x70000000)),

                            startY = h - 2.5.dp.toPx(),

                            endY = h

                        ),

                        topLeft = Offset(0f, h - 2.5.dp.toPx()),

                        size = Size(w, 2.5.dp.toPx())

                    )

                    // Headband edge bars removed in Phase 5 Task T3 (no artificial white edge strips)

                    val canvas = drawContext.canvas.nativeCanvas

                    val baseTypeface = if (isBengali && bengaliTypeface != null) {
                        bengaliTypeface
                    } else {
                        ShelfTypography.serifBoldTypeface
                    }

                    val titlePaint = ShelfPaints.leaningTitlePaint.apply {
                        typeface = baseTypeface
                        color = android.graphics.Color.argb(
                            (spec.titleColor.alpha * 255).toInt(),
                            (spec.titleColor.red * 255).toInt(),
                            (spec.titleColor.green * 255).toInt(),
                            (spec.titleColor.blue * 255).toInt()
                        )
                    }

                    val authorPaint = ShelfPaints.leaningAuthorPaint.apply {
                        typeface = baseTypeface
                        color = android.graphics.Color.argb(
                            (spec.authorColor.alpha * 255).toInt(),
                            (spec.authorColor.red * 255).toInt(),
                            (spec.authorColor.green * 255).toInt(),
                            (spec.authorColor.blue * 255).toInt()
                        )
                    }

                    val stackLayout = DynamicSpineTextEngine.solveHorizontalStackText(

                        rawTitle = book.title,

                        rawAuthor = book.author,

                        edgeWidthPx = w,

                        edgeHeightPx = h,

                        edgeHeightDp = spineH.value,

                        paint = titlePaint,

                        minFontSizePx = with(density) { 6.2.sp.toPx() },

                        maxFontSizePx = with(density) { 11.5.sp.toPx() }

                    )

                    if (!stackLayout.didOmitAuthor && stackLayout.authorLines.isNotEmpty() && stackLayout.authorFontSizePx != null) {

                        authorPaint.textSize = stackLayout.authorFontSizePx

                        val authorZoneW = stackLayout.authorZoneWidthPx

                        val authorCenterX = stackLayout.authorCenterX

                        val aYCenter = (h / 2f) - (authorPaint.ascent() + authorPaint.descent()) / 2f

                        if (stackLayout.authorLines.size >= 2) {

                            val aSp = authorPaint.textSize * 1.05f

                            canvas.drawText(stackLayout.authorLines[0], authorCenterX, aYCenter - aSp * 0.5f, authorPaint)

                            canvas.drawText(stackLayout.authorLines[1], authorCenterX, aYCenter + aSp * 0.5f, authorPaint)

                        } else {

                            canvas.drawText(stackLayout.authorLines[0], authorCenterX, aYCenter, authorPaint)

                        }

                        // Separator rule between Author and Title

                        val divX = authorZoneW

                        drawLine(Color(0x35000000), Offset(divX, 3.5f), Offset(divX, h - 3.5f), strokeWidth = 1f)



                    }

                    // Draw Title Lines

                    titlePaint.textSize = stackLayout.titleFontSizePx

                    val yCenter = (h / 2f) - (titlePaint.ascent() + titlePaint.descent()) / 2f

                    val sp = stackLayout.titleLineSpacingPx

                    val titleCenterX = stackLayout.titleCenterX

                    if (stackLayout.titleLines.size == 1) {

                        canvas.drawText(stackLayout.titleLines[0], titleCenterX, yCenter, titlePaint)

                    } else if (stackLayout.titleLines.size >= 2) {

                        val y0 = yCenter - sp * 0.5f

                        val y1 = yCenter + sp * 0.5f

                        canvas.drawText(stackLayout.titleLines[0], titleCenterX, y0, titlePaint)

                        canvas.drawText(stackLayout.titleLines[1], titleCenterX, y1, titlePaint)

                    }

                }

            }

        }

    }

}

/**

 * Handles positioning of BEHIND_BOOKS and IN_FRONT_OF_BOOKS figurines.

 */

@Composable
private fun LeaningPairItem(
    books: List<BookItem>,
    leanLeft: Boolean,
    slotWidth: Dp,
    bengaliTypeface: Typeface?,
    bookcaseRevision: Int = 0,
    alignTops: Boolean = false,
    onClick: (BookItem) -> Unit,
    onLongClick: (BookItem) -> Unit
) {
    Row(
        modifier = Modifier.width(slotWidth).height(154.dp)
            .padding(start = if (leanLeft) 22.dp else 0.dp, end = if (leanLeft) 0.dp else 22.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        books.forEachIndexed { index, book ->
            Box(Modifier.graphicsLayer {
                val angle = 8f + index * 1.5f
                rotationZ = if (leanLeft) -angle else angle
                transformOrigin = TransformOrigin(.5f, 1f)
            }) {
                VerticalSpineItem(
                    book = book,
                    plannedWidth = ShelfCompositionEngine.estimateSpineWidth(book),
                    bengaliTypeface = bengaliTypeface,
                    bookcaseRevision = bookcaseRevision,
                    alignTops = alignTops,
                    onClick = { onClick(book) },
                    onLongClick = { onLongClick(book) }
                )
            }
        }
    }
}

@Composable

private fun FigurineSlotView(

    figurineType: BookcaseFigurineType,

    slot: FigurineHorizontalSlot,

    compact: Boolean,

    showShadows: Boolean,

    flamePhase: Float,

    rowHeight: Dp,

    ledgeHeight: Dp,

    isDarkWall: Boolean = false,

    onClick: () -> Unit = {},

    modifier: Modifier = Modifier

) {
    val context = LocalContext.current

    val figW = if (compact) 55.dp else 62.dp

    val figH = if (compact) 76.dp else 84.dp

    val yOffset = 0.dp

    Box(modifier = modifier) {

        val alignment = when (slot) {

            FigurineHorizontalSlot.LEFT_END -> Alignment.BottomStart

            FigurineHorizontalSlot.MIDDLE -> Alignment.BottomCenter

            FigurineHorizontalSlot.RIGHT_END -> Alignment.BottomEnd

        }

        val paddingModifier = when (slot) {

            FigurineHorizontalSlot.LEFT_END -> Modifier.padding(start = 7.dp)
            FigurineHorizontalSlot.MIDDLE -> Modifier
            FigurineHorizontalSlot.RIGHT_END -> Modifier.padding(end = 7.dp)

        }

        val isSlim = (rowHeight < 180.dp)
        val underShadow = if (isSlim) 14.dp else 16.dp
        val topOffset = ledgeHeight + underShadow

        Box(

            modifier = Modifier

                .align(alignment)

                .then(paddingModifier)

                .offset(y = yOffset - topOffset)

                .size(figW, figH)

                .clickable { onClick() }

        ) {

            Canvas(modifier = Modifier.fillMaxSize()) {

                BookcaseFigurinesRenderer.drawFigurine(

                    drawScope = this,

                    type = figurineType,

                    x = 0f,

                    y = 0f,

                    width = size.width,

                    height = size.height,

                    showShadow = showShadows,

                    flameTick = flamePhase,

                    hasBacklight = isDarkWall,

                    context = context

                )

            }

        }

    }

}


@Composable
private fun ReadingRoomDecor(
    wall: BookcaseWallStyle,
    ledge: BookcaseLedgeStyle,
    prefs: BookcasePrefs,
    onEdit: () -> Unit
) {
    val context = LocalContext.current
    Box(Modifier.fillMaxWidth().height(118.dp).clickable(onClick = onEdit)) {
        Canvas(Modifier.matchParentSize()) {
            BookcaseThemeEngine.drawWallBackground(this, wall, size)
            val ledgeHeight = 15.dp.toPx()
            val floor = size.height - ledgeHeight
            val plantWidth = 88.dp.toPx().coerceAtMost(size.width * .28f)
            val plantHeight = 83.dp.toPx()
            BookcaseFigurinesRenderer.drawFigurine(this, BookcaseFigurineType.POTTED_POTHOS,
                size.width - plantWidth - 14.dp.toPx(), floor - plantHeight, plantWidth, plantHeight,
                prefs.showShadows, context = context)
            BookcaseThemeEngine.drawWoodenLedge(this, ledge, floor, ledgeHeight, size.width,
                showShadow = prefs.showShadows)
        }
        Column(
            Modifier.align(Alignment.CenterStart).fillMaxWidth(.64f).padding(start = 28.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val ink = if (wall.isDark) Color(0xFFF2DFC0) else Color(0xFF3F392E)
            if (prefs.roomNote.isNotBlank()) BasicText(prefs.roomNote, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontSize = 15.sp, color = ink, fontFamily = androidx.compose.ui.text.font.FontFamily.Serif))
            if (prefs.roomNoteTwo.isNotBlank()) BasicText(prefs.roomNoteTwo, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontSize = 12.sp, color = ink.copy(alpha = .80f)))
        }
    }
}
