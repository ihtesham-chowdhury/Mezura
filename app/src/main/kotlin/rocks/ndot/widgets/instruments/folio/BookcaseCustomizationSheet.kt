package rocks.ndot.widgets.instruments.folio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rocks.ndot.widgets.app.AppPrefs
import rocks.ndot.widgets.kit.Feedback
import rocks.ndot.widgets.kit.Fonts
import rocks.ndot.widgets.kit.Ink
import rocks.ndot.widgets.kit.NdotSegmented
import rocks.ndot.widgets.kit.NdotSheet
import rocks.ndot.widgets.kit.Toggle

/**
 * The "Bookcase Studio" Customization Atelier (MEZURA Phase 4).
 * Curated material swatches rendered from real engine shaders, live 180dp shelf preview,
 * visual figurine catalogue, and arrangement behavior selector.
 */
@Composable
fun BookcaseCustomizationSheet(
    currentPrefs: BookcasePrefs = AppPrefs.getBookcasePrefs(LocalContext.current),
    onUpdatePrefs: (BookcasePrefs) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0: APPEARANCE, 1: FIGURES, 2: LAYOUT, 3: DETAILS

    var currentWall by remember(currentPrefs.wallStyle) {
        mutableStateOf(currentPrefs.wallStyle)
    }
    var currentLedge by remember(currentPrefs.ledgeStyle) {
        mutableStateOf(currentPrefs.ledgeStyle)
    }
    var currentLayout by remember(currentPrefs.layoutPreset) {
        mutableStateOf(currentPrefs.layoutPreset)
    }
    var shelf1Fig by remember(currentPrefs.shelf1Figurine) {
        mutableStateOf(currentPrefs.shelf1Figurine)
    }
    var shelf1Layer by remember(currentPrefs.shelf1Layer) {
        mutableStateOf(currentPrefs.shelf1Layer)
    }
    var shelf1Slot by remember(currentPrefs.shelf1Slot) {
        mutableStateOf(currentPrefs.shelf1Slot)
    }
    var shelf2Fig by remember(currentPrefs.shelf2Figurine) {
        mutableStateOf(currentPrefs.shelf2Figurine)
    }
    var shelf2Layer by remember(currentPrefs.shelf2Layer) {
        mutableStateOf(currentPrefs.shelf2Layer)
    }
    var shelf2Slot by remember(currentPrefs.shelf2Slot) {
        mutableStateOf(currentPrefs.shelf2Slot)
    }
    var plaqueText by remember(currentPrefs.plaqueText) {
        mutableStateOf(currentPrefs.plaqueText)
    }
    var showPlaque by remember(currentPrefs.showPlaque) {
        mutableStateOf(currentPrefs.showPlaque)
    }
    var alignTops by remember(currentPrefs.alignTops) {
        mutableStateOf(currentPrefs.alignTops)
    }
    var leaningPair by remember(currentPrefs.leaningPair) {
        mutableStateOf(currentPrefs.leaningPair)
    }
    var showShadows by remember(currentPrefs.showShadows) {
        mutableStateOf(currentPrefs.showShadows)
    }
    var showCoverCaptions by remember(currentPrefs.showCoverCaptions) {
        mutableStateOf(currentPrefs.showCoverCaptions)
    }
    var isOpenByDefault by remember {
        mutableStateOf(AppPrefs.isBookcaseViewDefault(context))
    }
    var lightWarmth by remember {
        mutableIntStateOf(0) // 0: WARM 2700K, 1: NEUTRAL 5000K
    }
    var darkSurround by remember {
        mutableStateOf(true)
    }

    var harmony by remember(currentPrefs.shelfHarmony) { mutableStateOf(currentPrefs.shelfHarmony) }
    var roomNote by remember(currentPrefs.roomNote) { mutableStateOf(currentPrefs.roomNote) }
    var roomNoteTwo by remember(currentPrefs.roomNoteTwo) { mutableStateOf(currentPrefs.roomNoteTwo) }

    fun emitUpdate(
        wall: BookcaseWallStyle = currentWall,
        ledge: BookcaseLedgeStyle = currentLedge,
        layout: BookcaseLayoutPreset = currentLayout,
        s1Fig: BookcaseFigurineType = shelf1Fig,
        s1Layer: FigurineLayerMode = shelf1Layer,
        s1Slot: FigurineHorizontalSlot = shelf1Slot,
        s2Fig: BookcaseFigurineType = shelf2Fig,
        s2Layer: FigurineLayerMode = shelf2Layer,
        s2Slot: FigurineHorizontalSlot = shelf2Slot,
        plaque: String = plaqueText,
        plaqueVisible: Boolean = showPlaque,
        alignTopsVal: Boolean = alignTops,
        leaningPairVal: Boolean = leaningPair,
        shadows: Boolean = showShadows,
        captions: Boolean = showCoverCaptions,
        defaultView: Boolean = isOpenByDefault
    ) {
        val updated = BookcasePrefs(
            wallStyle = wall,
            ledgeStyle = ledge,
            layoutPreset = layout,
            shelf1Figurine = s1Fig,
            shelf1Layer = s1Layer,
            shelf1Slot = s1Slot,
            shelf2Figurine = s2Fig,
            shelf2Layer = s2Layer,
            shelf2Slot = s2Slot,
            plaqueText = plaque,
            showPlaque = plaqueVisible,
            alignTops = alignTopsVal,
            leaningPair = leaningPairVal,
            shelfHarmony = harmony,
            roomNote = roomNote,
            roomNoteTwo = roomNoteTwo,
            showShadows = shadows,
            isDefaultView = defaultView,
            showCoverCaptions = captions
        )
        AppPrefs.saveBookcasePrefs(context, updated)
        onUpdatePrefs(updated)
    }

    NdotSheet(onDismiss = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 76.dp)
            ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    BasicText(
                        text = "SHELF APPEARANCE",
                        style = TextStyle(
                            color = Ink.BRASS,
                            fontSize = 13.sp,
                            fontFamily = Fonts.mono,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )
                    Spacer(Modifier.height(3.dp))
                    BasicText(
                        text = "Curated library materials, figures and arrangement",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 11.sp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // TOP LIVE MINI PREVIEW CARD (~180dp tall, real shelf renderer)
            val isCoverGallery = currentLayout == BookcaseLayoutPreset.COVER_GALLERY
            val previewWall = currentWall
            val previewLedgeHeight = if (isCoverGallery) 12.dp else 22.dp
            val previewBottomPad = if (isCoverGallery) 12.dp else 22.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(14.dp))
                    .semantics { contentDescription = "Live shelf preview" }
            ) {
                // Live Wall Backdrop Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    BookcaseThemeEngine.drawShelfWall(this, previewWall, size, isCoverGallery)
                    if (lightWarmth == 0) {
                        // Subtle warm keylight overlay from top-left (135°)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x22FFE099), Color.Transparent),
                                center = Offset(size.width * 0.25f, size.height * 0.2f),
                                radius = size.width * 0.9f
                            )
                        )
                    }
                }

                // Sample books and objects resting on the ledge
                if (isCoverGallery) {
                    // Moon+ Reader Pro 3-Cover Gallery Display
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .align(Alignment.BottomCenter)
                            .padding(bottom = previewBottomPad),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        MiniCover(Color(0xFF243B4A), 62.dp, 94.dp)
                        MiniCover(Color(0xFF8A3428), 62.dp, 94.dp)
                        MiniCover(Color(0xFF2E5339), 62.dp, 94.dp)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .align(Alignment.BottomCenter)
                            .padding(bottom = previewBottomPad),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Left 3 vertical spines with cylindrical shading & ribs
                        Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), verticalAlignment = Alignment.Bottom) {
                            MiniSpine(Color(0xFF1B263B), 16.dp, 98.dp, hasRibs = true)
                            MiniSpine(Color(0xFF4A1521), 18.dp, 106.dp, hasRibs = false)
                            MiniSpine(Color(0xFF6B3E26), 15.dp, 100.dp, hasRibs = true)
                        }

                        Spacer(Modifier.width(6.dp))

                        // 3D Face-out cover
                        MiniCover(Color(0xFF243B4A), 52.dp, 88.dp)

                        Spacer(Modifier.width(6.dp))

                        // Horizontal stack of 3
                        Column(
                            modifier = Modifier.width(66.dp),
                            verticalArrangement = Arrangement.spacedBy(0.5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            MiniStackSpine(Color(0xFF1C3A27), 13.dp, 60.dp)
                            MiniStackSpine(Color(0xFF2B2625), 14.dp, 63.dp)
                            MiniStackSpine(Color(0xFF7A301E), 14.dp, 66.dp)
                        }

                        Spacer(Modifier.width(6.dp))

                        // Right 2 vertical spines
                        Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), verticalAlignment = Alignment.Bottom) {
                            MiniSpine(Color(0xFF1F2F38), 16.dp, 102.dp, hasRibs = false)
                            MiniSpine(Color(0xFF785128), 15.dp, 96.dp, hasRibs = true)
                        }
                    }
                }

                if (!isCoverGallery && shelf1Fig != BookcaseFigurineType.NONE) {
                    val figureAlignment = when (shelf1Slot) {
                        FigurineHorizontalSlot.LEFT_END -> Alignment.BottomStart
                        FigurineHorizontalSlot.MIDDLE -> Alignment.BottomCenter
                        FigurineHorizontalSlot.RIGHT_END -> Alignment.BottomEnd
                    }
                    Canvas(Modifier.align(figureAlignment).padding(horizontal = 7.dp)
                        .padding(bottom = previewBottomPad).size(38.dp, 58.dp)) {
                        BookcaseFigurinesRenderer.drawFigurine(this, shelf1Fig, 0f, 0f, size.width, size.height, showShadows, context = context)
                    }
                }

                // Live Wooden Ledge & Plaque Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewLedgeHeight + 10.dp)
                        .align(Alignment.BottomCenter)
                ) {
                    BookcaseThemeEngine.drawWoodenLedge(
                        this, currentLedge, 0f, previewLedgeHeight.toPx(), size.width, showShadows,
                        isSlimLedge = isCoverGallery
                    )
                    if (showPlaque && plaqueText.isNotBlank() && !isCoverGallery) {
                        BookcaseThemeEngine.drawBrassPlaque(
                            this, plaqueText, size.width / 2f, previewLedgeHeight.toPx() * 0.65f, 96f, 15f
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 4 Segmented Tabs
            NdotSegmented(
                options = listOf("Look", "Figures", "Layout", "Options"),
                selectedIndex = selectedTab,
                onSelect = {
                    selectedTab = it
                    Feedback.tick(context)
                }
            )

            Spacer(Modifier.height(16.dp))

            // TAB CONTENT
            when (selectedTab) {
                0 -> { // APPEARANCE Tab (Walls, Wood Ledges, Light, Surround, Shadows)
                    BasicText(
                        "WALL FINISH & ATMOSPHERE",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    val allWalls = listOf(
                        BookcaseWallStyle.DARK_OAK to "Dark Oak",
                        BookcaseWallStyle.PARCHMENT to "Parchment",
                        BookcaseWallStyle.BOTANICAL to "Botanical Linen",
                        BookcaseWallStyle.SAGE to "Sage Linen"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allWalls.chunked(2).forEach { rowPair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowPair.forEach { (wall, desc) ->
                                    val isSel = currentWall == wall
                                    val springBorderAlpha by animateFloatAsState(
                                        targetValue = if (isSel) 1f else 0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Ink.SURFACE_2)
                                            .border(
                                                width = if (isSel) 1.5.dp else 1.dp,
                                                color = if (isSel) Ink.BRASS.copy(alpha = springBorderAlpha.coerceAtLeast(0.3f)) else Ink.HAIRLINE_V4,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                currentWall = wall
                                                emitUpdate(wall = wall)
                                                Feedback.tick(context)
                                            }
                                            .semantics { contentDescription = "Wall style $desc, ${if (isSel) "selected" else "not selected"}" }
                                            .padding(6.dp)
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    BookcaseThemeEngine.drawWallBackground(this, wall, size)
                                                }
                                                if (isSel) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(4.dp)
                                                            .size(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(Ink.BRASS)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            BasicText(
                                                text = desc,
                                                style = TextStyle(
                                                    color = if (isSel) Ink.BRASS else Ink.TEXT_WARM,
                                                    fontSize = 11.sp,
                                                    fontFamily = Fonts.mono,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    BasicText(
                        "WOODEN SHELF FINISH",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    val allLedges = listOf(
                        BookcaseLedgeStyle.CLASSIC to "Classic Oak",
                        BookcaseLedgeStyle.WALNUT to "Smoked Walnut",
                        BookcaseLedgeStyle.OAK to "Honey Oak",
                        BookcaseLedgeStyle.MAHOGANY to "Dark Mahogany"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        allLedges.chunked(2).forEach { rowPair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                rowPair.forEach { (ledge, desc) ->
                                    val isSel = currentLedge == ledge
                                    val springBorderAlpha by animateFloatAsState(
                                        targetValue = if (isSel) 1f else 0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Ink.SURFACE_2)
                                            .border(
                                                width = if (isSel) 1.5.dp else 1.dp,
                                                color = if (isSel) Ink.BRASS.copy(alpha = springBorderAlpha.coerceAtLeast(0.3f)) else Ink.HAIRLINE_V4,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                currentLedge = ledge
                                                emitUpdate(ledge = ledge)
                                                Feedback.tick(context)
                                            }
                                            .semantics { contentDescription = "Shelf wood $desc, ${if (isSel) "selected" else "not selected"}" }
                                            .padding(6.dp)
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF201610))
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    BookcaseThemeEngine.drawWoodenLedge(
                                                        this, ledge, 4f, 20f, size.width, showShadow = true
                                                    )
                                                }
                                                if (isSel) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(4.dp)
                                                            .size(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(Ink.BRASS)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            BasicText(
                                                text = desc,
                                                style = TextStyle(
                                                    color = if (isSel) Ink.BRASS else Ink.TEXT_WARM,
                                                    fontSize = 11.sp,
                                                    fontFamily = Fonts.mono,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Lighting Tone & Surround Controls
                    BasicText(
                        "LIGHTING & SURROUND",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    NdotSegmented(
                        options = listOf("WARM (2700K)", "NEUTRAL (5000K)"),
                        selectedIndex = lightWarmth,
                        onSelect = {
                            lightWarmth = it
                            Feedback.tick(context)
                        }
                    )

                    Spacer(Modifier.height(12.dp))

                    // Dark-mode surround toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Dark-Mode Surround", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Frame warm bookcase interior with dark obsidian surrounding chrome", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = darkSurround,
                            onChange = {
                                darkSurround = it
                                Feedback.tick(context)
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Shadows Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Realistic 3D Drop Shadows", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Cast soft ambient depth onto walls and lower shelves", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = showShadows,
                            onChange = {
                                showShadows = it
                                emitUpdate(shadows = it)
                                Feedback.tick(context)
                            }
                        )
                    }
                }

                1 -> { // FIGURES Tab (True Canvas Rendered Previews!)
                    BasicText(
                        "SHELF 1 OBJECT (TOP SHELF ACCENT)",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    val allFigurines = listOf(
                        BookcaseFigurineType.NONE to "None",
                        BookcaseFigurineType.CALICO_CAT to "Cat",
                        BookcaseFigurineType.PILLAR_CANDLE to "Candle",
                        BookcaseFigurineType.BRASS_HOURGLASS to "Hourglass",
                        BookcaseFigurineType.POCKET_WATCH to "Clock",
                        BookcaseFigurineType.BANKERS_LAMP to "Lamp",
                        BookcaseFigurineType.OWL_BOOKENDS to "Owl",
                        BookcaseFigurineType.POTTED_POTHOS to "Plant"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(allFigurines.take(4), allFigurines.drop(4)).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEach { (fig, label) ->
                                    val isSel = shelf1Fig == fig
                                    val springBorderAlpha by animateFloatAsState(
                                        targetValue = if (isSel) 1f else 0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) Color(0xFF1B1C20) else Ink.SURFACE_2)
                                            .border(
                                                width = if (isSel) 1.25.dp else 1.dp,
                                                color = if (isSel) Ink.BRASS.copy(alpha = springBorderAlpha.coerceAtLeast(0.3f)) else Ink.HAIRLINE_V4,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                shelf1Fig = fig
                                                emitUpdate(s1Fig = fig)
                                                Feedback.tick(context)
                                            }
                                            .semantics { contentDescription = "Shelf 1 figure $label, ${if (isSel) "selected" else "not selected"}" }
                                            .padding(vertical = 6.dp, horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (fig != BookcaseFigurineType.NONE) {
                                                Box(modifier = Modifier.size(28.dp, 36.dp)) {
                                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                                        BookcaseFigurinesRenderer.drawFigurine(
                                                            this, fig, 0f, 0f, size.width, size.height, showShadows, context = context
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(28.dp, 36.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    BasicText("—", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 14.sp))
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            BasicText(
                                                text = label,
                                                style = TextStyle(
                                                    color = if (isSel) Ink.BRASS else Ink.TEXT_WARM,
                                                    fontSize = 9.sp,
                                                    fontFamily = Fonts.mono,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                                )
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size < 4) {
                                    for (k in 0 until (4 - rowItems.size)) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    BasicText(
                        "SHELF 2 OBJECT (LOWER SHELF ACCENT)",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(allFigurines.take(4), allFigurines.drop(4)).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEach { (fig, label) ->
                                    val isSel = shelf2Fig == fig
                                    val springBorderAlpha by animateFloatAsState(
                                        targetValue = if (isSel) 1f else 0f,
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) Color(0xFF1B1C20) else Ink.SURFACE_2)
                                            .border(
                                                width = if (isSel) 1.25.dp else 1.dp,
                                                color = if (isSel) Ink.BRASS.copy(alpha = springBorderAlpha.coerceAtLeast(0.3f)) else Ink.HAIRLINE_V4,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                shelf2Fig = fig
                                                emitUpdate(s2Fig = fig)
                                                Feedback.tick(context)
                                            }
                                            .semantics { contentDescription = "Shelf 2 figure $label, ${if (isSel) "selected" else "not selected"}" }
                                            .padding(vertical = 6.dp, horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (fig != BookcaseFigurineType.NONE) {
                                                Box(modifier = Modifier.size(28.dp, 36.dp)) {
                                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                                        BookcaseFigurinesRenderer.drawFigurine(
                                                            this, fig, 0f, 0f, size.width, size.height, showShadows, context = context
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(28.dp, 36.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    BasicText("—", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 14.sp))
                                                }
                                                Spacer(Modifier.height(4.dp))
                                            }
                                            BasicText(
                                                text = label,
                                                style = TextStyle(
                                                    color = if (isSel) Ink.BRASS else Ink.TEXT_WARM,
                                                    fontSize = 9.sp,
                                                    fontFamily = Fonts.mono,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                                )
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size < 4) {
                                    for (k in 0 until (4 - rowItems.size)) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    BasicText(
                        "OBJECT DEPTH LAYERING",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    NdotSegmented(
                        options = listOf("Between", "In front"),
                        selectedIndex = when (shelf1Layer) {
                            FigurineLayerMode.BETWEEN_BOOKS -> 0
                            FigurineLayerMode.IN_FRONT_OF_BOOKS -> 1
                        },
                        onSelect = {
                            val mode = when (it) {
                                1 -> FigurineLayerMode.IN_FRONT_OF_BOOKS
                                else -> FigurineLayerMode.BETWEEN_BOOKS
                            }
                            shelf1Layer = mode
                            shelf2Layer = mode
                            emitUpdate(s1Layer = mode, s2Layer = mode)
                            Feedback.tick(context)
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    BasicText(
                        "FIGURE HORIZONTAL SLOT",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    NdotSegmented(
                        options = listOf("Left", "Middle", "Right"),
                        selectedIndex = when (shelf1Slot) {
                            FigurineHorizontalSlot.LEFT_END -> 0
                            FigurineHorizontalSlot.MIDDLE -> 1
                            FigurineHorizontalSlot.RIGHT_END -> 2
                        },
                        onSelect = {
                            val slot = when (it) {
                                0 -> FigurineHorizontalSlot.LEFT_END
                                1 -> FigurineHorizontalSlot.MIDDLE
                                else -> FigurineHorizontalSlot.RIGHT_END
                            }
                            shelf1Slot = slot
                            shelf2Slot = slot
                            emitUpdate(s1Slot = slot, s2Slot = slot)
                            Feedback.tick(context)
                        }
                    )
                }

                2 -> { // LAYOUT Tab (Density, Leaning Pair, Align Tops, Plaque, Captions)
                    BasicText(
                        "LIBRARY DENSITY & ARRANGEMENT PRESETS",
                        style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    )
                    Spacer(Modifier.height(10.dp))

                    val presets = listOf(
                        BookcaseLayoutPreset.READING_ROOM,
                        BookcaseLayoutPreset.SPINE_COLLECTION,
                        BookcaseLayoutPreset.COVER_GALLERY,
                        BookcaseLayoutPreset.STACKS_AND_VOLUMES,
                        BookcaseLayoutPreset.MINIMAL_DISPLAY
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            val isSel = currentLayout == preset
                            val springBorderAlpha by animateFloatAsState(
                                targetValue = if (isSel) 1f else 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) Color(0xFF1B1C20) else Ink.SURFACE_2)
                                    .border(
                                        width = if (isSel) 1.25.dp else 1.dp,
                                        color = if (isSel) Ink.BRASS.copy(alpha = springBorderAlpha.coerceAtLeast(0.3f)) else Ink.HAIRLINE_V4,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        currentLayout = preset
                                        emitUpdate(layout = preset)
                                        Feedback.tick(context)
                                    }
                                    .semantics { contentDescription = "Preset ${preset.label}, ${if (isSel) "selected" else "not selected"}" }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(
                                            text = preset.label,
                                            style = TextStyle(
                                                color = if (isSel) Ink.BRASS else Ink.TEXT_WARM,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        BasicText(
                                            text = preset.subtitle,
                                            style = TextStyle(
                                                color = Ink.TEXT_MUTED_V4,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp, 36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF0F1014))
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawLayoutSilhouette(this, preset)
                                        }
                                        if (isSel) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(3.dp)
                                                    .size(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Ink.BRASS)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Leaning book pair toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Leaning Book Pairs", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Let pairs of spines lean at the ends of Nook shelves", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = leaningPair,
                            onChange = {
                                leaningPair = it
                                emitUpdate(leaningPairVal = it)
                                Feedback.tick(context)
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Align tops toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Align Book Tops", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Align spines along top datum rather than ledge resting baseline", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = alignTops,
                            onChange = {
                                alignTops = it
                                emitUpdate(alignTopsVal = it)
                                Feedback.tick(context)
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        Modifier.fillMaxWidth().clickable { harmony = !harmony; emitUpdate() }.padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            BasicText("Curate book arrangement", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 13.sp))
                            BasicText(if (harmony) "Mix colors, covers and spines" else "Follow the selected sort order",
                                style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 11.sp))
                        }
                        BasicText(if (harmony) "ON" else "OFF", style = TextStyle(color = Ink.BRASS, fontSize = 12.sp))
                    }

                    // Show plaque toggle in Layout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Show Engraved Brass Plaque", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Display personalized brass plaque on shelf fascia", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = showPlaque,
                            onChange = {
                                showPlaque = it
                                emitUpdate(plaqueVisible = it)
                                Feedback.tick(context)
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Show cover captions toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Show Captions on Cover Shelf", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Display 2-line title & author below books in Cover Bookshelf", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = showCoverCaptions,
                            onChange = {
                                showCoverCaptions = it
                                emitUpdate(captions = it)
                                Feedback.tick(context)
                            }
                        )
                    }
                }

                3 -> { // DETAILS Tab (Plaque Text, Default View, Settings)
                    BasicText("SHELF DETAILS & DECORATION", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
                    Spacer(Modifier.height(10.dp))

                    if (currentLayout == BookcaseLayoutPreset.READING_ROOM) {
                        listOf(roomNote, roomNoteTwo).forEachIndexed { index, value ->
                            BasicText("Shelf inscription ${index + 1}", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp))
                            BasicTextField(
                                value = value,
                                onValueChange = {
                                    if (index == 0) roomNote = it.take(64) else roomNoteTwo = it.take(64)
                                    emitUpdate()
                                },
                                textStyle = TextStyle(color = Ink.BRASS, fontSize = 14.sp),
                                cursorBrush = SolidColor(Ink.BRASS),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().background(Ink.SURFACE_2).padding(12.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    // Engraved Brass Nameplate Text Field
                    BasicText("ENGRAVED BRASS PLAQUE TEXT", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        BasicTextField(
                            value = plaqueText,
                            onValueChange = {
                                plaqueText = it
                                emitUpdate(plaque = it)
                            },
                            textStyle = TextStyle(
                                color = Ink.BRASS,
                                fontSize = 13.sp,
                                fontFamily = Fonts.mono,
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(Ink.BRASS),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (plaqueText.isEmpty()) {
                            BasicText("e.g. READER or READER", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 13.sp))
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Default View on Open (Shelf vs Grid)
                    BasicText("DEFAULT VIEW ON OPEN", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp, fontFamily = Fonts.mono, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp))
                    Spacer(Modifier.height(8.dp))

                    NdotSegmented(
                        options = listOf("🏛 SHELF", "⊞ GRID"),
                        selectedIndex = if (isOpenByDefault) 0 else 1,
                        onSelect = {
                            val isDefaultShelf = (it == 0)
                            isOpenByDefault = isDefaultShelf
                            AppPrefs.setBookcaseViewDefault(context, isDefaultShelf)
                            emitUpdate(defaultView = isDefaultShelf)
                            Feedback.tick(context)
                        }
                    )

                    Spacer(Modifier.height(14.dp))

                    // Open by default toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Ink.SURFACE_2)
                            .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText("Open Bookcase View by Default", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                            BasicText("Show the physical bookcase whenever visiting Library", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 10.sp))
                        }
                        Toggle(
                            checked = isOpenByDefault,
                            onChange = {
                                isOpenByDefault = it
                                AppPrefs.setBookcaseViewDefault(context, it)
                                emitUpdate(defaultView = it)
                                Feedback.tick(context)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        // Sticky Pinned Brass "DONE" Footer (Phase 5 Task T7: Never scrolls off-screen!)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xF2121110), Color(0xFF121110)),
                        startY = 0f,
                        endY = 40f
                    )
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFE8B25C), Color(0xFFC48A2C))
                        )
                    )
                    .clickable {
                        emitUpdate()
                        Feedback.success(context)
                        onDismiss()
                    }
                    .semantics { contentDescription = "Done, close shelf appearance sheet" },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "DONE",
                    style = TextStyle(
                        color = Color(0xFF1E1712),
                        fontSize = 13.sp,
                        fontFamily = Fonts.mono,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                )
            }
        }
    }
}
}

private fun drawLayoutSilhouette(
    drawScope: androidx.compose.ui.graphics.drawscope.DrawScope,
    preset: BookcaseLayoutPreset
) {
    val w = drawScope.size.width
    val h = drawScope.size.height

    // Shelf base plank
    val isLightLedge = (preset == BookcaseLayoutPreset.COVER_GALLERY || preset == BookcaseLayoutPreset.FACEOUT_SHOWCASE)
    val ledgeColor = if (isLightLedge) Color(0xFFCFC9BE) else Color(0xFF8E5C31)
    val ledgeTopColor = if (isLightLedge) Color(0xFFE8E4DC) else Color(0xFFA56D3B)
    drawScope.drawRect(ledgeColor, topLeft = Offset(0f, h - 5f), size = Size(w, 5f))
    drawScope.drawRect(ledgeTopColor, topLeft = Offset(0f, h - 5f), size = Size(w, 1.5f))

    val spineColor = Color(0xFFC7B198)
    val coverColor = Color(0xFFDF9B52)
    val stackColor = Color(0xFF9E8268)

    when (preset) {
        BookcaseLayoutPreset.COLLECTED_LIBRARY,
        BookcaseLayoutPreset.SLOWREAD_SIGNATURE -> {
            // 4 spines + 1 cover + 5 stacked books + 3 spines
            drawScope.drawRect(spineColor, topLeft = Offset(2f, h - 23f), size = Size(3.5f, 18f))
            drawScope.drawRect(spineColor, topLeft = Offset(6.5f, h - 26f), size = Size(3.5f, 21f))
            drawScope.drawRect(spineColor, topLeft = Offset(11f, h - 24f), size = Size(3.5f, 19f))
            drawScope.drawRect(spineColor, topLeft = Offset(15.5f, h - 22f), size = Size(3.5f, 17f))

            drawScope.drawRect(coverColor, topLeft = Offset(21f, h - 28f), size = Size(13f, 23f))

            drawScope.drawRect(stackColor, topLeft = Offset(36f, h - 8f), size = Size(14f, 2.5f))
            drawScope.drawRect(stackColor, topLeft = Offset(36.5f, h - 11.5f), size = Size(13f, 2.5f))
            drawScope.drawRect(stackColor, topLeft = Offset(37f, h - 15f), size = Size(12f, 2.5f))
            drawScope.drawRect(stackColor, topLeft = Offset(37.5f, h - 18.5f), size = Size(11f, 2.5f))
            drawScope.drawRect(stackColor, topLeft = Offset(38f, h - 22f), size = Size(10f, 2.5f))

            drawScope.drawRect(spineColor, topLeft = Offset(53f, h - 25f), size = Size(3.5f, 20f))
            drawScope.drawRect(spineColor, topLeft = Offset(57.5f, h - 27f), size = Size(3.5f, 22f))
            drawScope.drawRect(spineColor, topLeft = Offset(62f, h - 23f), size = Size(3.5f, 18f))
        }
        BookcaseLayoutPreset.SPINE_COLLECTION,
        BookcaseLayoutPreset.CLASSIC_UPRIGHT -> {
            // 14 varied-height vertical spines packed across ledge
            val heights = listOf(20f, 24f, 22f, 26f, 21f, 25f, 23f, 26f, 22f, 24f, 27f, 21f, 25f, 23f)
            var x = 3f
            heights.forEach { sh ->
                drawScope.drawRect(spineColor, topLeft = Offset(x, h - sh - 5f), size = Size(3.6f, sh))
                x += 4.5f
            }
        }
        BookcaseLayoutPreset.COVER_GALLERY,
        BookcaseLayoutPreset.READING_ROOM,
                    BookcaseLayoutPreset.FACEOUT_SHOWCASE -> {
            // 3 large upright portrait front covers evenly spaced across slim light ledge (Moon+ Pro style)
            val coverW = 16f
            val coverH = 24f
            drawScope.drawRect(coverColor, topLeft = Offset(4f, h - coverH - 5f), size = Size(coverW, coverH))
            drawScope.drawRect(coverColor, topLeft = Offset(26f, h - coverH - 5f), size = Size(coverW, coverH))
            drawScope.drawRect(coverColor, topLeft = Offset(48f, h - coverH - 5f), size = Size(coverW, coverH))
            drawScope.drawRect(Color(0xFFEDE6D6), topLeft = Offset(4f + coverW, h - coverH - 4f), size = Size(1.5f, coverH - 1f))
            drawScope.drawRect(Color(0xFFEDE6D6), topLeft = Offset(26f + coverW, h - coverH - 4f), size = Size(1.5f, coverH - 1f))
            drawScope.drawRect(Color(0xFFEDE6D6), topLeft = Offset(48f + coverW, h - coverH - 4f), size = Size(1.5f, coverH - 1f))
        }
        BookcaseLayoutPreset.STACKS_AND_VOLUMES -> {
            // 2 horizontal book stacks flanked by upright spines
            drawScope.drawRect(spineColor, topLeft = Offset(3f, h - 24f), size = Size(3.5f, 19f))
            drawScope.drawRect(spineColor, topLeft = Offset(7.5f, h - 26f), size = Size(3.5f, 21f))

            drawScope.drawRect(stackColor, topLeft = Offset(13f, h - 8f), size = Size(18f, 3f))
            drawScope.drawRect(stackColor, topLeft = Offset(14f, h - 12f), size = Size(16f, 3f))
            drawScope.drawRect(stackColor, topLeft = Offset(15f, h - 16f), size = Size(14f, 3f))

            drawScope.drawRect(stackColor, topLeft = Offset(35f, h - 8f), size = Size(18f, 3f))
            drawScope.drawRect(stackColor, topLeft = Offset(36f, h - 12f), size = Size(16f, 3f))
            drawScope.drawRect(stackColor, topLeft = Offset(37f, h - 16f), size = Size(14f, 3f))

            drawScope.drawRect(spineColor, topLeft = Offset(57f, h - 25f), size = Size(3.5f, 20f))
            drawScope.drawRect(spineColor, topLeft = Offset(61.5f, h - 27f), size = Size(3.5f, 22f))
        }
        BookcaseLayoutPreset.MINIMAL_DISPLAY -> {
            // Spaced spine groups + center figurine with open breathing room
            drawScope.drawRect(spineColor, topLeft = Offset(8f, h - 25f), size = Size(4.5f, 20f))
            drawScope.drawRect(spineColor, topLeft = Offset(14f, h - 27f), size = Size(4.5f, 22f))

            drawScope.drawRoundRect(Color(0xFFC49A45), topLeft = Offset(30f, h - 10f), size = Size(8f, 5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5f, 1.5f))
            drawScope.drawCircle(Color(0xFFFAF5ED), radius = 3.5f, center = Offset(34f, h - 14f))

            drawScope.drawRect(coverColor, topLeft = Offset(46f, h - 27f), size = Size(14f, 22f))
        }
    }
}

@Composable
private fun MiniSpine(color: Color, width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp, hasRibs: Boolean) {
    Box(
        modifier = Modifier
            .size(width, height)
            .background(color)
            .border(0.5.dp, Color(0x35000000))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle 3D cylindrical belly
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color(0x50000000), Color.Transparent, Color(0x25FFFFFF), Color(0x60000000))
                )
            )
            // Headband
            drawRect(Color(0xFFE8DFCC), topLeft = Offset.Zero, size = Size(size.width, 3f))
            // Ribs
            if (hasRibs) {
                val y1 = size.height * 0.25f
                val y2 = size.height * 0.75f
                drawLine(Color(0x35FFFFFF), Offset(1f, y1), Offset(size.width - 1f, y1), 1f)
                drawLine(Color(0x35FFFFFF), Offset(1f, y2), Offset(size.width - 1f, y2), 1f)
            }
        }
    }
}

@Composable
private fun MiniCover(color: Color, width: androidx.compose.ui.unit.Dp, height: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(width, height)
            .background(color)
            .border(1.dp, Color(0xFFD4AF37), RoundedCornerShape(2.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 3D paper block edge on right
            drawRect(Color(0xFFEDE6D6), topLeft = Offset(size.width - 4f, 0f), size = Size(4f, size.height))
            // Spine crease
            drawRect(
                Brush.horizontalGradient(listOf(Color(0x50000000), Color.Transparent)),
                topLeft = Offset.Zero,
                size = Size(6f, size.height)
            )
        }
    }
}

@Composable
private fun MiniStackSpine(color: Color, height: androidx.compose.ui.unit.Dp, width: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .background(color)
            .border(0.5.dp, Color(0x35000000))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0x25FFFFFF), Color.Transparent, Color(0x40000000))
                )
            )
        }
    }
}
