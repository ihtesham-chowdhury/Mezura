package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ShelfCompositionEngineTest {

    @Test
    fun nookHonorsLeaningInStrictOrder() {
        val books = createDummyBooks(36)
        fun plan(enabled: Boolean) = ShelfCompositionEngine.packShelves(
            books, BookcaseLayoutPreset.READING_ROOM, leaningPairEnabled = enabled, strictOrder = true
        ).flatMap { it.items }
        assertTrue(plan(true).any { it is ShelfItemPlan.LeaningPair })
        assertFalse(plan(false).any { it is ShelfItemPlan.LeaningPair })
    }

    @Test
    fun stacksRequireThreeOrFourAdjacentBooks() {
        val books = createDummyBooks(34).mapIndexed { index, book ->
            book.copy(shelfPosture = when {
                index == 0 -> BookShelfPosture.HORIZONTAL_STACK
                index == 1 -> BookShelfPosture.FRONT_COVER
                else -> BookShelfPosture.AUTO
            })
        }
        val items = ShelfCompositionEngine.packShelves(
            books, BookcaseLayoutPreset.STACKS_AND_VOLUMES, strictOrder = true
        ).flatMap { it.items }
        assertTrue(items.first() is ShelfItemPlan.VerticalSpine)
        val stacks = items.filterIsInstance<ShelfItemPlan.HorizontalStack>()
        assertTrue(stacks.isNotEmpty())
        assertTrue(stacks.all { it.books.size in 3..4 })
    }

    @Test
    fun spineLayoutUsesSpinesEvenWithSavedCoverAndStackOverrides() {
        val books = createDummyBooks(40).mapIndexed { index, book ->
            book.copy(shelfPosture = if (index % 2 == 0) BookShelfPosture.FRONT_COVER else BookShelfPosture.HORIZONTAL_STACK)
        }
        for (strict in listOf(false, true)) {
            val rows = ShelfCompositionEngine.packShelves(books, BookcaseLayoutPreset.SPINE_COLLECTION, strictOrder = strict)
            assertTrue(rows.flatMap { it.items }.all { it is ShelfItemPlan.VerticalSpine || it is ShelfItemPlan.OrganicSpacer })
            assertEquals(books, rows.flatMap { row -> row.items.filterIsInstance<ShelfItemPlan.VerticalSpine>().map { it.book } })
        }
    }

    @Test
    fun strictShelfKeepsInputOrderAcrossMixedPostures() {
        val books = createDummyBooks(35).mapIndexed { index, book ->
            book.copy(shelfPosture = BookShelfPosture.entries[index % BookShelfPosture.entries.size])
        }
        for (preset in listOf(BookcaseLayoutPreset.COLLECTED_LIBRARY, BookcaseLayoutPreset.READING_ROOM,
            BookcaseLayoutPreset.SPINE_COLLECTION, BookcaseLayoutPreset.COVER_GALLERY)) {
            val ordered = ShelfCompositionEngine.packShelves(books, preset, strictOrder = true)
                .flatMap { row ->
                    row.items.flatMap { item ->
                        when (item) {
                            is ShelfItemPlan.VerticalSpine -> listOf(item.book.id)
                            is ShelfItemPlan.FaceOutCover -> listOf(item.book.id)
                            is ShelfItemPlan.HorizontalStack -> item.books.map { it.id }
                            is ShelfItemPlan.LeaningPair -> item.books.map { it.id }
                            else -> emptyList()
                        }
                    }
                }
            assertEquals(preset.name, books.map { it.id }, ordered)
        }
    }

    private fun createDummyBooks(count: Int): List<BookItem> {
        return (1..count).map { idx ->
            BookItem(
                id = "book-$idx",
                title = "Book Title $idx",
                author = "Author Name $idx",
                totalPages = 100 + (idx * 25),
                currentPage = 40,
                rating = (idx % 5) + 1,
                status = if (idx == 1) BookStatus.READING else BookStatus.COMPLETED,
                shelfPosture = BookShelfPosture.AUTO
            )
        }
    }

    @Test
    fun testAntiRepetitionAcrossConsecutiveShelves() {
        val books = createDummyBooks(85)
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            plaqueText = "READER",
            maxRowWidthDp = 370.dp
        )

        assertTrue("Should produce at least 6 shelves", shelves.size >= 6)

        for (i in 1 until shelves.size) {
            assertNotEquals(
                "Adjacent shelf ${i-1} and $i must not have the same grammar",
                shelves[i-1].grammar,
                shelves[i].grammar
            )

            if (i >= 2) {
                assertNotEquals(
                    "Shelves ${i-2} and $i must not have the same grammar (no A/B/A/B cycle)",
                    shelves[i-2].grammar,
                    shelves[i].grammar
                )
            }
        }
    }

    @Test
    fun testNoRowWidthOverflow() {
        val books = createDummyBooks(50)
        val maxW = 360.dp
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            plaqueText = "READER",
            maxRowWidthDp = maxW
        )

        shelves.forEachIndexed { idx, shelf ->
            assertTrue(
                "Shelf $idx width (${shelf.totalWidthDp.value}dp) must not exceed max ($maxW)",
                shelf.totalWidthDp.value <= maxW.value
            )
        }
    }

    @Test
    fun testPlaqueOnlyOnSignatureShelf() {
        val books = createDummyBooks(45)
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            plaqueText = "READER",
            maxRowWidthDp = 370.dp
        )

        assertTrue(shelves.size >= 3)
        assertFalse("Shelf 0 should not have plaque", shelves[0].hasPlaque)
        assertTrue("Shelf 1 (signature shelf) must have plaque", shelves[1].hasPlaque)
        for (i in 2 until shelves.size) {
            assertFalse("Shelf $i must not repeat the plaque", shelves[i].hasPlaque)
        }
    }

    @Test
    fun testExplicitPostureRespected() {
        val baseBooks = createDummyBooks(10).toMutableList()
        val explicitFace = baseBooks[0].copy(shelfPosture = BookShelfPosture.FRONT_COVER)
        val explicitStack = baseBooks[1].copy(shelfPosture = BookShelfPosture.HORIZONTAL_STACK)
        baseBooks[0] = explicitFace
        baseBooks[1] = explicitStack

        val shelves = ShelfCompositionEngine.packShelves(
            books = baseBooks,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            maxRowWidthDp = 370.dp
        )

        val allItems = shelves.flatMap { it.items }
        val faceOutItem = allItems.filterIsInstance<ShelfItemPlan.FaceOutCover>().firstOrNull { it.book.id == explicitFace.id }
        val stackItem = allItems.filterIsInstance<ShelfItemPlan.HorizontalStack>().firstOrNull { it.books.any { b -> b.id == explicitStack.id } }

        assertNotNull("Explicit FRONT_COVER book must be rendered as FaceOutCover", faceOutItem)
        assertNotNull("Explicit HORIZONTAL_STACK book must be rendered in HorizontalStack", stackItem)
    }

    @Test
    fun testCoverGalleryMode() {
        val books = createDummyBooks(9)
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COVER_GALLERY,
            shelf1Figurine = BookcaseFigurineType.SITTING_CAT,
            shelf2Figurine = BookcaseFigurineType.PILLAR_CANDLE,
            plaqueText = "READER",
            maxRowWidthDp = 370.dp
        )

        // Moon+ Pro clean 3-cover shelf: exactly 3 shelves for 9 books, 3 covers each, zero forced figurines
        assertEquals(3, shelves.size)
        shelves.forEachIndexed { idx, shelf ->
            val covers = shelf.items.filterIsInstance<ShelfItemPlan.FaceOutCover>()
            val figurines = shelf.items.filterIsInstance<ShelfItemPlan.FigurineItem>()
            assertEquals("Shelf $idx should have exactly 3 covers", 3, covers.size)
            assertEquals("Shelf $idx should have no figurines in COVER_GALLERY", 0, figurines.size)
        }
    }

    @Test
    fun testSpineTextNormalizerAndSplitting() {
        // Subtitle stripping on long title
        val raw = "The Intelligence Trap: Why Smart People Make Dumb Mistakes"
        val cleaned = SpineTextNormalizer.cleanTitleForSpine(raw)
        assertEquals("The Intelligence Trap", cleaned)

        // Em-dash subtitle stripping
        val rawDash = "Guns, Germs, and Steel — The Fates of Human Societies"
        assertEquals("Guns, Germs, and Steel", SpineTextNormalizer.cleanTitleForSpine(rawDash))

        // Bengali title kept intact without mutilation
        val bengaliTitle = "পথের পাঁচালী"
        assertEquals("পথের পাঁচালী", SpineTextNormalizer.cleanTitleForSpine(bengaliTitle))

        // Author extraction
        val multiAuthor = "Daniel Kahneman & Amos Tversky"
        val firstAuthor = SpineTextNormalizer.cleanAuthorForSpine(multiAuthor, compact = false)
        assertEquals("Daniel Kahneman", firstAuthor)

        // Compact author uses surname for long names
        val longAuthor = "Viktor E. Frankl"
        val compactAuthor = SpineTextNormalizer.cleanAuthorForSpine(longAuthor, compact = true)
        assertEquals("Frankl", compactAuthor)

        // Word splitting tests for balanced vertical spines
        val words = listOf("THE", "KITE", "RUNNER")
        val lines2 = DynamicSpineTextEngine.splitWordsBalanced(words, 2)
        assertEquals(2, lines2.size)
        assertEquals("THE KITE", lines2[0])
        assertEquals("RUNNER", lines2[1])

        val longWords = listOf("THE", "SEVEN", "HUSBANDS", "OF", "EVELYN", "HUGO")
        val lines3 = DynamicSpineTextEngine.splitWordsBalanced(longWords, 3)
        assertEquals(3, lines3.size)
        assertTrue(lines3.all { it.isNotBlank() })
    }

    @Test
    fun testNoInternalGapWiderThan14Dp() {
        val books = createDummyBooks(235)
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            maxRowWidthDp = 360.dp
        )

        for ((idx, shelf) in shelves.withIndex()) {
            for (item in shelf.items) {
                if (item is ShelfItemPlan.OrganicSpacer) {
                    assertTrue(
                        "Spacer on shelf $idx must not exceed 14dp (found ${item.widthDp.value}dp)",
                        item.widthDp.value <= 14.0f
                    )
                }
            }
        }
    }

    @Test
    fun testSpineCollectionDensity() {
        // Standard trade/novel library page distribution (220-430 pages)
        val books = (1..100).map { idx ->
            BookItem(
                id = "book-$idx",
                title = "Standard Volume $idx",
                author = "Author $idx",
                totalPages = 220 + (idx % 7) * 35,
                currentPage = 40,
                rating = 4,
                status = BookStatus.COMPLETED,
                shelfPosture = BookShelfPosture.AUTO
            )
        }
        val bayW = 336.dp
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.SPINE_COLLECTION,
            maxRowWidthDp = bayW
        )

        val fullShelves = shelves.dropLast(1)
        assertTrue(fullShelves.isNotEmpty())
        for ((idx, shelf) in fullShelves.withIndex()) {
            val spines = shelf.items.filterIsInstance<ShelfItemPlan.VerticalSpine>()
            assertTrue(
                "Shelf $idx spine count (${spines.size}) should be in range 11..12",
                spines.size in 11..12
            )
            assertTrue(
                "Shelf $idx width (${shelf.totalWidthDp.value}dp) must fill >= 90% of bay (${bayW.value}dp)",
                shelf.totalWidthDp.value >= bayW.value * 0.90f
            )
        }
    }

    @Test
    fun testBayEndsAreSpines() {
        val books = createDummyBooks(120)
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            shelf1Figurine = BookcaseFigurineType.NONE,
            shelf2Figurine = BookcaseFigurineType.NONE,
            maxRowWidthDp = 360.dp
        )

        for ((idx, shelf) in shelves.withIndex()) {
            val bookItems = shelf.items.filter {
                it is ShelfItemPlan.VerticalSpine || it is ShelfItemPlan.FaceOutCover ||
                it is ShelfItemPlan.HorizontalStack || it is ShelfItemPlan.LeaningPair
            }
            if (bookItems.size >= 2) {
                val first = bookItems.first()
                val last = bookItems.last()
                assertFalse("First book on shelf $idx should not be FaceOutCover", first is ShelfItemPlan.FaceOutCover)
                assertFalse("Last book on shelf $idx should not be FaceOutCover", last is ShelfItemPlan.FaceOutCover)
            }
        }
    }

    @Test
    fun testAntiRepetitionAcross200Shelves() {
        val books = createDummyBooks(2000)
        val shelves = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COLLECTED_LIBRARY,
            maxRowWidthDp = 360.dp
        ).take(200)

        assertTrue("Should have 200 shelves", shelves.size == 200)
        for (i in 1 until shelves.size) {
            assertNotEquals(
                "Shelves ${i-1} and $i must not have identical grammar",
                shelves[i-1].grammar,
                shelves[i].grammar
            )
        }
    }
}
