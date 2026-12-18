package rocks.ndot.widgets.instruments.folio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rocks.ndot.widgets.app.AppPrefs
import rocks.ndot.widgets.kit.Fonts
import rocks.ndot.widgets.kit.Ink
import rocks.ndot.widgets.kit.Toggle
import java.util.Random

object ShelfFixtures {
    private val sampleEnglishTitles = listOf(
        "Essentialism: The Disciplined Pursuit of Less",
        "Deep Work: Rules for Focused Success in a Distracted World",
        "Mastery",
        "The 48 Laws of Power",
        "Atomic Habits: An Easy & Proven Way to Build Good Habits",
        "Thinking, Fast and Slow",
        "Sapiens: A Brief History of Humankind",
        "Dungeon Crawler Carl",
        "The Great Gatsby",
        "The Housemaid",
        "Cat and Mouse",
        "The Seven Husbands of Evelyn Hugo",
        "Dear Debbie",
        "The Way of Kings",
        "Circe",
        "Little Women",
        "Cosmos",
        "Apprentice to the Villain",
        "Brisingr: Book Three",
        "Lights Out",
        "Kingdom of the Cursed",
        "Pet Sematary",
        "If It Bleeds",
        "The Silence of the Lambs",
        "Reckless",
        "The Da Vinci Code",
        "Red Rising",
        "Normal People",
        "Such a Pretty Smile",
        "You've Reached Sam",
        "A Second Chance at Life: The Incredible Odyssey of One Family Across Three Continents",
        "Common History of the Ancient World",
        "The Infinity Machine",
        "1984",
        "Brave New World",
        "To Kill a Mockingbird",
        "The Catcher in the Rye",
        "Fahrenheit 451",
        "Babel",
        "The Kite Runner",
        "Fourth Wing",
        "Identity Unknown",
        "IT",
        "Five Survive"
    )

    private val sampleEnglishAuthors = listOf(
        "Greg McKeown", "Cal Newport", "Robert Greene", "James Clear",
        "Daniel Kahneman", "Yuval Noah Harari", "Matt Dinniman", "F. Scott Fitzgerald",
        "Freida McFadden", "James Patterson", "Taylor Jenkins Reid", "Brandon Sanderson",
        "Madeline Miller", "Louisa May Alcott", "Carl Sagan", "Hannah Nicole Maehrer",
        "Christopher Paolini", "Navessa Allen", "Kerri Maniscalco", "Stephen King",
        "Thomas Harris", "Jeffery Deaver", "Lauren Roberts", "Dan Brown", "Pierce Brown",
        "Sally Rooney", "Kristi DeMeester", "Dustin Thao", "R.F. Kuang", "Khaled Hosseini",
        "Rebecca Yarros", "Patricia Cornwell", "Holly Jackson"
    )

    private val sampleBengaliTitles = listOf(
        "পথের পাঁচালী",
        "চাঁদের পাহাড়",
        "গোরা",
        "গীতাঞ্জলি",
        "শেষের কবিতা",
        "পদ্মানদীর মাঝি",
        "তিতাস একটি নদীর নাম",
        "লালসালু",
        "হাজার বছর ধরে",
        "সংশপ্তক",
        "চিলেকোঠার সেপাহি",
        "জোছনা ও জননীর গল্প",
        "দেবী",
        "শঙ্খচিল",
        "দৃষ্টিপাত",
        "প্রথম আলো",
        "সেই সময়",
        "পূর্ব-পশ্চিম",
        "অরণ্যের অধিকার",
        "আরণ্যক",
        "ইছামতী",
        "রেইনড্রপস ও রোদেলা দুপুর"
    )

    private val sampleBengaliAuthors = listOf(
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়",
        "রবীন্দ্রনাথ ঠাকুর",
        "মানিক বন্দ্যোপাধ্যায়",
        "অদ্বৈত মল্লবর্মণ",
        "সৈয়দ ওয়ালীউল্লাহ",
        "জহির রায়হান",
        "শহীদুল্লা কায়সার",
        "আখতারুজ্জামান ইলিয়াস",
        "হুমায়ূন আহমেদ",
        "সুনীল গঙ্গোপাধ্যায়",
        "মহাশ্বেতা দেবী",
        "যাযাবর",
        "কাজী নজরুল ইসলাম"
    )

    fun createDeterministicFixture(count: Int, seed: Long = 42L): List<BookItem> {
        val rand = Random(seed)
        val list = ArrayList<BookItem>(count)
        for (i in 0 until count) {
            val isBengali = (i % 5 == 0) || (i % 7 == 0)
            val title = if (isBengali) {
                sampleBengaliTitles[rand.nextInt(sampleBengaliTitles.size)]
            } else {
                sampleEnglishTitles[rand.nextInt(sampleEnglishTitles.size)]
            }
            val author = if (isBengali) {
                sampleBengaliAuthors[rand.nextInt(sampleBengaliAuthors.size)]
            } else {
                sampleEnglishAuthors[rand.nextInt(sampleEnglishAuthors.size)]
            }
            val pages = 60 + rand.nextInt(740)
            val curr = if (rand.nextBoolean()) rand.nextInt(pages) else pages
            val posture = when (rand.nextInt(10)) {
                0 -> BookShelfPosture.FRONT_COVER
                1 -> BookShelfPosture.HORIZONTAL_STACK
                2, 3 -> BookShelfPosture.SPINE_VERTICAL
                else -> BookShelfPosture.AUTO
            }
            val status = if (curr >= pages) BookStatus.COMPLETED else BookStatus.READING
            list.add(
                BookItem(
                    id = "fixture_book_$i",
                    title = title,
                    author = author,
                    totalPages = pages,
                    currentPage = curr,
                    status = status,
                    shelfPosture = posture,
                    rating = if (status == BookStatus.COMPLETED) (3 + rand.nextInt(3)) else 0
                )
            )
        }
        return list
    }
}

@Composable
fun ShelfPlaygroundScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var fixtureSize by remember { mutableIntStateOf(235) }
    val books = remember(fixtureSize) {
        ShelfFixtures.createDeterministicFixture(fixtureSize, if (fixtureSize == 235) 42L else 1337L)
    }

    var showDiagnostics by remember { mutableStateOf(BookcaseDebug.showSpineDiagnostics) }
    var bookcasePrefs by remember { mutableStateOf(AppPrefs.getBookcasePrefs(context)) }
    var bookcaseRevision by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink.GROUND)
    ) {
        // Playground Header HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink.SURFACE_1)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Ink.SURFACE_2)
                        .clickable { onBack() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    BasicText("‹ BACK", style = TextStyle(fontFamily = Fonts.mono, fontSize = 11.sp, color = Ink.TEXT_WARM, fontWeight = FontWeight.Bold))
                }
                Spacer(Modifier.width(10.dp))
                BasicText(
                    "SHELF PLAYGROUND (P4)",
                    style = TextStyle(fontFamily = Fonts.mono, fontSize = 12.sp, color = Ink.BRASS, fontWeight = FontWeight.Bold)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                // 235 vs 1000 toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (fixtureSize == 235) Ink.BRASS else Ink.SURFACE_2)
                        .clickable { fixtureSize = 235 }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText("235", style = TextStyle(fontFamily = Fonts.mono, fontSize = 10.sp, color = if (fixtureSize == 235) Color.Black else Ink.TEXT_WARM, fontWeight = FontWeight.Bold))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (fixtureSize == 1000) Ink.BRASS else Ink.SURFACE_2)
                        .clickable { fixtureSize = 1000 }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText("1000", style = TextStyle(fontFamily = Fonts.mono, fontSize = 10.sp, color = if (fixtureSize == 1000) Color.Black else Ink.TEXT_WARM, fontWeight = FontWeight.Bold))
                }

                // Bounds debug toggle
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (showDiagnostics) Color(0xFF6B1D1D) else Ink.SURFACE_2)
                        .clickable {
                            showDiagnostics = !showDiagnostics
                            BookcaseDebug.showSpineDiagnostics = showDiagnostics
                            bookcaseRevision++
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    BasicText(
                        if (showDiagnostics) "BOUNDS ON" else "BOUNDS OFF",
                        style = TextStyle(fontFamily = Fonts.mono, fontSize = 10.sp, color = if (showDiagnostics) Color.White else Ink.Muted, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // Sub-bar with mode selection
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink.SURFACE_2)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Fixture: $fixtureSize books | Layout: ${bookcasePrefs.layoutPreset.label}",
                style = TextStyle(fontFamily = Fonts.mono, fontSize = 10.sp, color = Ink.Muted)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BookcaseLayoutPreset.entries.forEach { preset ->
                    val isSel = bookcasePrefs.layoutPreset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSel) Ink.BRASS else Color.Transparent)
                            .clickable {
                                bookcasePrefs = bookcasePrefs.copy(layoutPreset = preset)
                                bookcaseRevision++
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        BasicText(
                            preset.name.take(4),
                            style = TextStyle(
                                fontFamily = Fonts.mono,
                                fontSize = 9.sp,
                                color = if (isSel) Color.Black else Ink.TEXT_WARM,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                }
            }
        }

        // Shelf render area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            SlowReadBookcaseView(
                books = books,
                bookcasePrefs = bookcasePrefs,
                bookcaseRevision = bookcaseRevision,
                modifier = Modifier.fillMaxSize(),
                isScrollable = true,
                onSelectBook = {},
                onBookLongClick = {},
                onEditPlaque = {},
                onOpenStudio = {}
            )
        }
    }
}
