package rocks.ndot.widgets.instruments.folio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicSpineTextEngineTest {

    private val measurer = DeterministicSpineTextMeasurer()

    private val titlesFixture = listOf(
        "Frank Herbert" to "Dune",
        "George Orwell" to "1984",
        "Homer" to "Iliad",
        "Homer" to "Odyssey",
        "Plato" to "Republic",
        "Plato" to "Symposium",
        "Sun Tzu" to "Art of War",
        "Stephen King" to "It",
        "Stephen King" to "Misery",
        "Stephen King" to "Carrie",
        "Franz Kafka" to "The Trial",
        "Franz Kafka" to "The Castle",
        "Albert Camus" to "The Stranger",
        "Albert Camus" to "The Plague",
        "Albert Camus" to "The Fall",
        "Leo Tolstoy" to "Resurrection",
        "Kōbō Abe" to "The Box Man",
        "Kōbō Abe" to "The Ruined Map",
        "Yukio Mishima" to "The Sailor",
        "Haruki Murakami" to "1Q84",
        "Haruki Murakami" to "After Dark",
        "Dan Brown" to "Origin",
        "Dan Brown" to "Inferno",
        "Cormac McCarthy" to "The Road",
        "Cormac McCarthy" to "Blood Meridian",
        "Virginia Woolf" to "The Waves",
        "Virginia Woolf" to "Orlando",
        "James Joyce" to "Ulysses",
        "James Joyce" to "Dubliners",
        "Thomas Mann" to "Death in Venice",
        "Greg McKeown" to "Essentialism",
        "Robert Greene" to "Mastery",
        "Cal Newport" to "Deep Work",
        "Brandon Sanderson" to "The Way of Kings",
        "Brandon Sanderson" to "Words of Radiance",
        "Brandon Sanderson" to "Oathbringer",
        "Brandon Sanderson" to "Rhythm of War",
        "Brandon Sanderson" to "Mistborn",
        "Madeline Miller" to "Circe",
        "Madeline Miller" to "The Song of Achilles",
        "Louisa May Alcott" to "Little Women",
        "Carl Sagan" to "Cosmos",
        "Carl Sagan" to "Pale Blue Dot",
        "Hannah Nicole Maehrer" to "Assistant to the Villain",
        "Christopher Paolini" to "Brisingr",
        "Christopher Paolini" to "Eragon",
        "Christopher Paolini" to "Eldest",
        "Christopher Paolini" to "Inheritance",
        "Stephen King" to "If It Bleeds",
        "Stephen King" to "Pet Sematary",
        "Stephen King" to "The Shining",
        "Stephen King" to "Doctor Sleep",
        "Stephen King" to "The Stand",
        "Thomas Harris" to "The Silence of the Lambs",
        "Thomas Harris" to "Red Dragon",
        "Thomas Harris" to "Hannibal",
        "Jeffery Deaver" to "The Bone Collector",
        "Jeffery Deaver" to "The Coffin Dancer",
        "Lauren Roberts" to "Reckless",
        "Lauren Roberts" to "Powerless",
        "Dan Brown" to "The Da Vinci Code",
        "Dan Brown" to "Angels and Demons",
        "Dan Brown" to "The Lost Symbol",
        "Pierce Brown" to "Red Rising",
        "Pierce Brown" to "Golden Son",
        "Pierce Brown" to "Morning Star",
        "Pierce Brown" to "Iron Gold",
        "Pierce Brown" to "Dark Age",
        "Pierce Brown" to "Light Bringer",
        "Sally Rooney" to "Normal People",
        "Sally Rooney" to "Conversations with Friends",
        "Sally Rooney" to "Beautiful World Where Are You",
        "Rina Kent" to "God of Ruin",
        "Rina Kent" to "God of Wrath",
        "Rina Kent" to "God of Malice",
        "F. Scott Fitzgerald" to "The Great Gatsby",
        "F. Scott Fitzgerald" to "Tender Is the Night",
        "Tahereh Mafi" to "Shatter Me",
        "Tahereh Mafi" to "Unravel Me",
        "Tahereh Mafi" to "Ignite Me",
        "Freida McFadden" to "The Housemaid",
        "Freida McFadden" to "The Housemaid's Secret",
        "Freida McFadden" to "The Teacher",
        "Freida McFadden" to "Dear Debbie",
        "James Patterson" to "Cat and Mouse",
        "James Patterson" to "Along Came a Spider",
        "James Patterson" to "Kiss the Girls",
        "Taylor Jenkins Reid" to "The Seven Husbands of Evelyn Hugo",
        "Taylor Jenkins Reid" to "Daisy Jones and the Six",
        "Taylor Jenkins Reid" to "Malibu Rising",
        "Patricia Cornwell" to "Identity Unknown",
        "Patricia Cornwell" to "Postmortem",
        "Holly Jackson" to "Five Survive",
        "Holly Jackson" to "A Good Girl's Guide to Murder",
        "Daniel Kahneman" to "Thinking Fast and Slow",
        "James Clear" to "Atomic Habits",
        "Jared Diamond" to "Guns Germs and Steel",
        "Jared Diamond" to "Collapse",
        "R.F. Kuang" to "Babel",
        "R.F. Kuang" to "Yellowface",
        "R.F. Kuang" to "The Poppy War",
        "Khaled Hosseini" to "The Kite Runner",
        "Khaled Hosseini" to "A Thousand Splendid Suns",
        "Khaled Hosseini" to "And the Mountains Echoed",
        "Rebecca Yarros" to "Fourth Wing",
        "Rebecca Yarros" to "Iron Flame",
        "Matt Dinniman" to "Dungeon Crawler Carl",
        "Matt Dinniman" to "Carl's Doomsday Scenario",
        "Matt Dinniman" to "The Dungeon Anarchist's Cookbook",
        "Yuval Noah Harari" to "Sapiens",
        "Yuval Noah Harari" to "Homo Deus",
        "Yuval Noah Harari" to "21 Lessons for the 21st Century",
        "Yuval Noah Harari" to "Nexus",
        "Walter Isaacson" to "Steve Jobs",
        "Walter Isaacson" to "Leonardo da Vinci",
        "Walter Isaacson" to "Elon Musk",
        "Walter Isaacson" to "Benjamin Franklin",
        "Walter Isaacson" to "Einstein",
        "David Grann" to "Killers of the Flower Moon",
        "David Grann" to "The Wager",
        "David Grann" to "The Lost City of Z",
        "Malcolm Gladwell" to "Outliers",
        "Malcolm Gladwell" to "Blink",
        "Malcolm Gladwell" to "The Tipping Point",
        "Robert Greene" to "The 48 Laws of Power",
        "Robert Greene" to "The Art of Seduction",
        "Robert Greene" to "The 33 Strategies of War",
        "Robert Greene" to "The Laws of Human Nature",
        "Nassim Nicholas Taleb" to "The Black Swan",
        "Nassim Nicholas Taleb" to "Antifragile",
        "Nassim Nicholas Taleb" to "Fooled by Randomness",
        "Greg McKeown" to "Essentialism: The Disciplined Pursuit of Less",
        "Cal Newport" to "Deep Work: Rules for Focused Success in a Distracted World",
        "Cal Newport" to "Digital Minimalism: Choosing a Focused Life in a Noisy World",
        "Cal Newport" to "So Good They Can't Ignore You: Why Skills Trump Passion",
        "James Clear" to "Atomic Habits: An Easy & Proven Way to Build Good Habits & Break Bad Ones",
        "Jared Diamond" to "Guns, Germs, and Steel: The Fates of Human Societies",
        "R.F. Kuang" to "Babel: Or the Necessity of Violence: An Arcane History",
        "Daniel Kahneman" to "Thinking, Fast and Slow: Intuition and Deliberation",
        "Daniel Goleman" to "Emotional Intelligence: Why It Can Matter More Than IQ",
        "Matthew Walker" to "Why We Sleep: Unlocking the Power of Sleep and Dreams",
        "Bill Bryson" to "A Short History of Nearly Everything: Illustrated Edition",
        "Bill Bryson" to "The Body: A Guide for Occupants",
        "Oliver Sacks" to "The Man Who Mistook His Wife for a Hat: And Other Clinical Tales",
        "Oliver Sacks" to "Awakenings: Stories of Sleep and Return",
        "Oliver Sacks" to "Musicophilia: Tales of Music and the Brain",
        "Siddhartha Mukherjee" to "The Emperor of All Maladies: A Biography of Cancer",
        "Siddhartha Mukherjee" to "The Gene: An Intimate History",
        "Siddhartha Mukherjee" to "The Song of the Cell: An Exploration of Medicine",
        "Robert Sapolsky" to "Behave: The Biology of Humans at Our Best and Worst",
        "Robert Sapolsky" to "Determined: A Science of Life without Free Will",
        "Douglas Hofstadter" to "Gödel, Escher, Bach: An Eternal Golden Braid",
        "Douglas Hofstadter" to "I Am a Strange Loop: Reflections on the Self",
        "David Foster Wallace" to "Infinite Jest: A Novel of Extreme Proportions",
        "David Foster Wallace" to "Consider the Lobster: And Other Essays",
        "David Foster Wallace" to "Brief Interviews with Hideous Men: Stories",
        "David Foster Wallace" to "A Supposedly Fun Thing I'll Never Do Again: Essays",
        "Ray Bradbury" to "Fahrenheit 451: The Temperature at Which Books Burn",
        "Aldous Huxley" to "Brave New World: With the Essay Brave New World Revisited",
        "George Orwell" to "Animal Farm: A Fairy Story with Critical Annotations",
        "Joseph Heller" to "Catch-22: 50th Anniversary Edition with New Material",
        "Kurt Vonnegut" to "Slaughterhouse-Five: Or The Children's Crusade",
        "Kurt Vonnegut" to "Cat's Cradle: A Modern Apocalyptic Parable",
        "Robert Louis Stevenson" to "Strange Case of Dr. Jekyll and Mr. Hyde: Complete",
        "Mary Shelley" to "Frankenstein: Or The Modern Prometheus 1818 Text",
        "Bram Stoker" to "Dracula: The Definitive Norton Critical Edition",
        "Arthur Conan Doyle" to "The Hound of the Baskervilles: Another Adventure of Sherlock Holmes",
        "Arthur Conan Doyle" to "A Study in Scarlet: Being a Reprint from the Reminiscences",
        "Arthur Conan Doyle" to "The Sign of the Four: A Spencer Blackett Edition",
        "Edgar Allan Poe" to "The Fall of the House of Usher: And Other Tales of Mystery",
        "Edgar Allan Poe" to "The Murders in the Rue Morgue: The First Detective Story",
        "H.P. Lovecraft" to "At the Mountains of Madness: An Illustrated Classic",
        "H.P. Lovecraft" to "The Call of Cthulhu: And Other Weird Stories",
        "H.G. Wells" to "The Time Machine: An Invention with Critical Commentary",
        "H.G. Wells" to "The War of the Worlds: Modern Library Classics",
        "H.G. Wells" to "The Invisible Man: A Grotesque Romance",
        "Jules Verne" to "Twenty Thousand Leagues Under the Sea: Unabridged",
        "Jules Verne" to "Journey to the Center of the Earth: Penguin Classics",
        "Jules Verne" to "Around the World in Eighty Days: Illustrated Edition",
        "Alexandre Dumas" to "The Count of Monte Cristo: Complete Five Volumes in One",
        "Alexandre Dumas" to "The Three Musketeers: Oxford World's Classics Edition",
        "Victor Hugo" to "Les Misérables: Translated by Julie Rose",
        "Victor Hugo" to "The Hunchback of Notre-Dame: Everyman's Library Edition",
        "Leo Tolstoy" to "War and Peace: Translated by Louise and Aylmer Maude",
        "Leo Tolstoy" to "Anna Karenina: Translated by Richard Pevear and Larissa Volokhonsky",
        "Fyodor Dostoevsky" to "Crime and Punishment: Pevear and Volokhonsky Translation",
        "Fyodor Dostoevsky" to "The Brothers Karamazov: Modern Library Edition",
        "Fyodor Dostoevsky" to "The Idiot: Everyman's Library Contemporary Classics",
        "Fyodor Dostoevsky" to "Demons: Also Known as The Possessed or The Devils",
        "Fyodor Dostoevsky" to "Notes from Underground: Vintage Classics Edition",
        "Marcel Proust" to "In Search of Lost Time: Volume I Swann's Way",
        "David Foster Wallace" to "The Pale King: An Unfinished Novel by David Foster Wallace Formatted and Arranged by Michael Pietsch with Editorial Notes",
        "Douglas Adams" to "The Hitchhiker's Guide to the Galaxy: The Complete Five Book Trilogy in One Omnibus Volume Featuring Arthur Dent and Ford Prefect",
        "Edward Gibbon" to "The History of the Decline and Fall of the Roman Empire: A Complete Unabridged Six Volume Set in Single Illustrated Edition",
        "Robert Burton" to "The Anatomy of Melancholy: What It Is, with All the Kinds, Causes, Symptoms, Prognostics, and Several Cures of It by Democritus Junior",
        "Laurence Sterne" to "The Life and Opinions of Tristram Shandy, Gentleman: Including the Complete Nine Books in One Single Folio Binding",
        "Miguel de Cervantes" to "The Ingenious Gentleman Don Quixote of La Mancha: The Complete Works Parts One and Two in Modern Classical English",
        "John Milton" to "Paradise Lost and Paradise Regained: Together with Samson Agonistes and Other Poems in Authoritative English Orthography",
        "Dante Alighieri" to "The Divine Comedy: Inferno, Purgatorio, and Paradiso Translated into English Verse with Commentary by Charles Eliot Norton",
        "Geoffrey Chaucer" to "The Canterbury Tales: A New Unabridged Translation into Modern English by Nevill Coghill with Scholarly Apparatus",
        "William Shakespeare" to "The Complete Works of William Shakespeare: Thirty-Seven Plays, Sonnets, and Narrative Poems in Historical Folio Arrangement",
        "David Hume" to "A Treatise of Human Nature: Being an Attempt to Introduce the Experimental Method of Reasoning into Moral Subjects Complete",
        "Immanuel Kant" to "Critique of Pure Reason: Unified Edition with All Variants from the 1781 and 1787 Editions Translated by Norman Kemp Smith",
        "G.W.F. Hegel" to "Phenomenology of Spirit: Translated by A.V. Miller with Analysis of the Text and Foreword by J.N. Findlay",
        "Arthur Schopenhauer" to "The World as Will and Representation: Complete in Two Volumes Translated from the German by E.F.J. Payne with Index",
        "Friedrich Nietzsche" to "Thus Spoke Zarathustra: A Book for All and None Translated by Walter Kaufmann with Extensive Analytical Commentary",
        "Thomas Hobbes" to "Leviathan: Or the Matter, Forme and Power of a Commonwealth Ecclesiasticall and Civil Edited by Richard Tuck",
        "John Locke" to "An Essay Concerning Human Understanding: Complete and Unabridged in Two Volumes with Collated Variants and Notes",
        "Baruch Spinoza" to "Ethics: Proved in Geometrical Order and Divided into Five Parts Translated by R.H.M. Elwes with Introduction",
        "Rene Descartes" to "Meditations on First Philosophy: In Which Are Demonstrated the Existence of God and the Distinction Between Mind and Body",
        "Jean-Jacques Rousseau" to "The Social Contract: Or Principles of Political Right Together with the Discourse on the Origin of Inequality",
        "Adam Smith" to "An Inquiry into the Nature and Causes of the Wealth of Nations: Complete Books One Through Five in One Deluxe Volume",
        "Karl Marx" to "Capital: A Critique of Political Economy: Volume One The Process of Production of Capital Translated by Ben Fowkes",
        "Alexis de Tocqueville" to "Democracy in America: The Complete Two Volumes in One English Translation by Henry Reeve Revised with Notes",
        "Max Weber" to "The Protestant Ethic and the Spirit of Capitalism: Together with Other Writings on the Sociology of Religion",
        "Hannah Arendt" to "The Origins of Totalitarianism: Antisemitism, Imperialism, and Totalitarian Movements in Twentieth Century World Politics",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "পথের পাঁচালী",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "অপরাজিত",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "আরণ্যক",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "চাঁদের পাহাড়",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "ইছামতী",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "আদর্শ হিন্দু হোটেল",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "দৃষ্টিপ্রদীপ",
        "বিভূতিভূষণ বন্দ্যোপাধ্যায়" to "দেবযান",
        "মাইকেল মধুসূদন দত্ত" to "মেঘনাদবধ কাব্য",
        "মাইকেল মধুসূদন দত্ত" to "শর্মিষ্ঠা",
        "মাইকেল মধুসূদন দত্ত" to "পদ্মাবতী",
        "মাইকেল মধুসূদন দত্ত" to "বীরাঙ্গনা কাব্য",
        "হুমায়ূন আহমেদ" to "শঙ্খনীল কারাগার",
        "হুমায়ূন আহমেদ" to "নন্দিত নরকে",
        "হুমায়ূন আহমেদ" to "জোছনা ও জননীর গল্প",
        "হুমায়ূন আহমেদ" to "দেবী",
        "হুমায়ূন আহমেদ" to "নিশীথিনী",
        "হুমায়ূন আহমেদ" to "ময়ূরাক্ষী",
        "হুমায়ূন আহমেদ" to "দরজার ওপাশে",
        "হুমায়ূন আহমেদ" to "হিমু",
        "হুমায়ূন আহমেদ" to "পারাপার",
        "হুমায়ূন আহমেদ" to "আজ হিমুর বিয়ে",
        "হুমায়ূন আহমেদ" to "মিসির আলির অমীমাংসিত রহস্য",
        "হুমায়ূন আহমেদ" to "অনিল বাগচীর একদিন",
        "শীর্ষেন্দু মুখোপাধ্যায়" to "দূরবীন",
        "শীর্ষেন্দু মুখোপাধ্যায়" to "মানবজমিন",
        "শীর্ষেন্দু মুখোপাধ্যায়" to "পার্থিব",
        "শীর্ষেন্দু মুখোপাধ্যায়" to "যাওয়া আসার মাঝে",
        "শীর্ষেন্দু মুখোপাধ্যায়" to "ঘুণপোকা",
        "সৈয়দ ওয়ালীউল্লাহ" to "লালসালু",
        "সৈয়দ ওয়ালীউল্লাহ" to "চাঁদের অমাবস্যা",
        "সৈয়দ ওয়ালীউল্লাহ" to "কাঁদো নদী কাঁদো",
        "মানিক বন্দ্যোপাধ্যায়" to "পদ্মানদীর মাঝি",
        "মানিক বন্দ্যোপাধ্যায়" to "পুতুলনাচের ইতিকথা",
        "মানিক বন্দ্যোপাধ্যায়" to "জননী",
        "মানিক বন্দ্যোপাধ্যায়" to "চিহ্ন",
        "কালীপ্রসন্ন সিংহ" to "হুতুম প্যাঁচার নক্শা",
        "রবীন্দ্রনাথ ঠাকুর" to "গীতাঞ্জলি",
        "রবীন্দ্রনাথ ঠাকুর" to "চোখের বালি",
        "রবীন্দ্রনাথ ঠাকুর" to "গোরা",
        "রবীন্দ্রনাথ ঠাকুর" to "ঘরে বাইরে",
        "রবীন্দ্রনাথ ঠাকুর" to "শেষের কবিতা",
        "রবীন্দ্রনাথ ঠাকুর" to "নৌকাডুবি",
        "রবীন্দ্রনাথ ঠাকুর" to "যোগাযোগ",
        "রবীন্দ্রনাথ ঠাকুর" to "চতুরঙ্গ",
        "রবীন্দ্রনাথ ঠাকুর" to "ডাকঘর",
        "রবীন্দ্রনাথ ঠাকুর" to "রক্তকরবী",
        "তারাশঙ্কর বন্দ্যোপাধ্যায়" to "কবি",
        "তারাশঙ্কর বন্দ্যোপাধ্যায়" to "গণদেবতা",
        "তারাশঙ্কর বন্দ্যোপাধ্যায়" to "পঞ্চগ্রাম",
        "তারাশঙ্কর বন্দ্যোপাধ্যায়" to "হাঁসুলী বাঁকের উপকথা",
        "শরৎচন্দ্র চট্টোপাধ্যায়" to "দেবদাস",
        "শরৎচন্দ্র চট্টোপাধ্যায়" to "শ্রীকান্ত",
        "শরৎচন্দ্র চট্টোপাধ্যায়" to "চরিত্রহীন",
        "শরৎচন্দ্র চট্টোপাধ্যায়" to "গৃহদাহ",
        "শরৎচন্দ্র চট্টোপাধ্যায়" to "দত্তা",
        "মুহম্মদ জাফর ইকবাল" to "দীপু নাম্বার টু",
        "মুহম্মদ জাফর ইকবাল" to "কপোট্রনিক সুখ দুঃখ",
        "মুহম্মদ জাফর ইকবাল" to "বৃষ্টির ঠিকানা",
        "সুনীল গঙ্গোপাধ্যায়" to "সেই সময়",
        "সুনীল গঙ্গোপাধ্যায়" to "প্রথম আলো",
        "সুনীল গঙ্গোপাধ্যায়" to "পূর্ব পশ্চিম",
        "আকরাম হোসাইন ও আবু তালহা সাজিদ" to "কসবি",
        "Reader" to "SlowRead Guide & Journal",
        "Reader" to "Mezura Folio ডিজাইন ও স্থাপত্য ম্যানুয়াল",
        "Programming Hero" to "Python প্রোগ্রামিং নির্দেশিকা",
        "Programming Hero" to "JavaScript ও ওয়েব ডেভেলপমেন্ট গাইড",
        "Mezura Labs" to "Mezura 1.0 বাংলা ম্যানুয়াল",
        "Tech Books" to "Android 15 Architecture ও গাইড",
        "Tech Books" to "Kotlin Coroutines এবং Flow নির্দেশিকা",
        "Tech Books" to "Jetpack Compose আর্কিটেকচার বুক",
        "Open Source Community" to "Linux ও ওপেন সোর্স পরিচিতি",
        "Data Science BD" to "Machine Learning এবং ডিপ লার্নিং নির্দেশিকা",
        "AI Guild" to "Prompt Engineering এবং LLM সিস্টেম ডিজাইন",
        "History House" to "World War II এর ইতিহাস ও প্রেক্ষাপট",
        "Science Society" to "Quantum Physics এর সহজ পাঠ",
        "Nature Circle" to "Climate Change এবং পৃথিবীর ভবিষ্যৎ",
        "Philosophy Dept" to "Western Philosophy এর সংক্ষিপ্ত ইতিহাস",
        "Literary Circle" to "Shakespeare এর নির্বাচিত ট্র্যাজেডি",
        "Poetry Club" to "Rumi এর প্রেম ও প্রজ্ঞার কবিতা",
        "Novel Readers" to "Harry Potter এবং দার্শনিকের পাথর",
        "Novel Readers" to "Harry Potter এবং রহস্যময় পাতালকুঠুরি",
        "Fantasy Hub" to "The Lord of the Rings: আংটির বন্ধন",
        "Fantasy Hub" to "Game of Thrones এর সিংহাসনের লড়াই",
        "Classic Reads" to "Sherlock Holmes এর সমগ্র গোয়েন্দা কাহিনী",
        "Agatha Christie Fan" to "Hercule Poirot এর বিখ্যাত রহস্য মামলা",
        "Space Frontier" to "James Webb Space Telescope ও মহাবিশ্বের শুরু",
        "Digital Nomad BD" to "Remote Work এবং ফ্রিল্যান্সিং এর খুঁটিনাটি",
        "Productivity Hub" to "Time Management এবং ফোকাসড কাজের কৌশল",
        "Finance Club" to "Personal Finance ও বিনিয়োগের প্রথম পাঠ",
        "Startup BD" to "Zero to One: স্টার্টআপ ও নতুন ভাবনা",
        "Leadership Forum" to "Good to Great: প্রতিষ্ঠানের সাফল্যের সূত্র",
        "Design Guild" to "UI UX Design সিস্টেমের মূলনীতি",
    )

    private val dimensionsFixture = listOf(
        // (widthDp, heightDp)
        Pair(30f, 160f),  // Tall Thick
        Pair(24f, 145f),  // Standard Tall
        Pair(20f, 138f),  // Standard Standard
        Pair(17f, 120f),  // Medium
        Pair(15f, 108f),  // Medium Thin
        Pair(18f, 96f),   // Short Standard
        Pair(14f, 88f),   // Short Thin
        Pair(13f, 80f)    // Pocket Micro
    )

    @Test
    fun testFitVerticalSpineZeroEllipsisAndContainmentAcrossAllFixtures() {
        val density = 2.75f
        var testCount = 0

        for ((author, title) in titlesFixture) {
            for ((wDp, hDp) in dimensionsFixture) {
                testCount++
                val spineWidthPx = wDp * density
                val spineHeightPx = hDp * density

                val result = DynamicSpineTextEngine.fitVerticalSpine(
                    rawTitle = title,
                    rawAuthor = author,
                    spineWidthPx = spineWidthPx,
                    spineHeightPx = spineHeightPx,
                    density = density,
                    fontScale = 1.0f,
                    ornamentHeadFootReservePx = 0f,
                    measurer = measurer
                )

                // 1. Must fit within bounds or flag autoPromote (Phase 4 auto-promotion)
                assertTrue("Book '$title' ($wDp x $hDp dp) must fit bounds or autoPromote", result.fitsWithinBounds || result.autoPromote)

                // 2. ZERO ellipsis in title lines
                assertTrue("Title lines must not be empty", result.titleLines.isNotEmpty())
                for (line in result.titleLines) {
                    assertFalse("Title line '$line' must not contain '...' or '…'", line.contains("...") || line.contains("…"))
                }

                // 3. ZERO ellipsis in author text
                result.authorText?.let { aText ->
                    assertFalse("Author text '$aText' must not contain ellipsis", aText.contains("...") || aText.contains("…"))
                }

                // 4. Height & Thickness policy verification
                if (hDp < 85f || wDp < 14.5f) {
                    assertEquals("Thin/short book must omit author", null, result.authorText)
                    assertEquals("Thin/short book must be 1 line only", 1, result.titleLines.size)
                } else if (hDp < 105f) {
                    assertEquals("Short book (<105dp) must omit author", null, result.authorText)
                }

                // 5. Bengali script integrity
                if (result.scriptClass == SpineScriptClass.BENGALI) {
                    val joined = result.titleLines.joinToString(" ")
                    assertTrue("Bengali text must preserve Bengali Unicode chars", joined.any { it in '\u0980'..'\u09FF' })
                }
            }
        }

        assertTrue("Must test at least 200 combinations", testCount >= 200)
    }

    @Test
    fun testBengaliScriptDetection() {
        assertEquals(SpineScriptClass.LATIN, detectScriptClass("Essentialism"))
        assertEquals(SpineScriptClass.BENGALI, detectScriptClass("পথের পাঁচালী"))
        assertEquals(SpineScriptClass.MIXED, detectScriptClass("SlowRead গাইড"))
    }

    @Test
    fun testSpineTextNormalizerSubtitleStripping() {
        val longWithColon = "The Intelligence Trap: Why Smart People Make Dumb Mistakes"
        assertEquals("The Intelligence Trap", SpineTextNormalizer.cleanTitleForSpine(longWithColon))

        val longWithDash = "Guns, Germs, and Steel — The Fates of Human Societies"
        assertEquals("Guns, Germs, and Steel", SpineTextNormalizer.cleanTitleForSpine(longWithDash))

        val shortTitle = "Babel: Or"
        // Short titles (<18 chars) are kept intact
        assertEquals("Babel: Or", SpineTextNormalizer.cleanTitleForSpine(shortTitle))

        // Bengali title kept intact
        val bengali = "পথের পাঁচালী"
        assertEquals("পথের পাঁচালী", SpineTextNormalizer.cleanTitleForSpine(bengali))
    }

    @Test
    fun testSpineTextNormalizerAuthorCompaction() {
        val multi = "Akram Hossain & Abu Talha"
        assertEquals("Akram Hossain", SpineTextNormalizer.cleanAuthorForSpine(multi, compact = false))

        val longAuthor = "Viktor E. Frankl"
        assertEquals("Frankl", SpineTextNormalizer.cleanAuthorForSpine(longAuthor, compact = true))

        val bengaliMulti = "আকরাম হোসাইন ও আবু তালহা সাজিদ"
        assertEquals("আকরাম হোসাইন", SpineTextNormalizer.cleanAuthorForSpine(bengaliMulti, compact = false))
    }

    @Test
    fun testWordSplittingBalanced() {
        val words = listOf("THE", "KITE", "RUNNER")
        val lines2 = DynamicSpineTextEngine.splitWordsBalanced(words, 2)
        assertEquals(2, lines2.size)
        assertEquals("THE KITE", lines2[0])
        assertEquals("RUNNER", lines2[1])

        val words3 = listOf("THE", "SEVEN", "HUSBANDS", "OF", "EVELYN", "HUGO")
        val lines3 = DynamicSpineTextEngine.splitWordsBalanced(words3, 3)
        assertEquals(3, lines3.size)
    }

    @Test
    fun testDeterminismAcrossRuns() {
        val density = 3.0f
        val (wDp, hDp) = Pair(24f, 140f)
        val sample = titlesFixture.take(30)
        
        val firstRunHashes = sample.map { (author, title) ->
            val res = DynamicSpineTextEngine.fitVerticalSpine(
                rawTitle = title,
                rawAuthor = author,
                spineWidthPx = wDp * density,
                spineHeightPx = hDp * density,
                density = density,
                fontScale = 1.0f,
                measurer = measurer
            )
            Triple(res.titleLines, res.titleFontSizePx, res.authorText).hashCode()
        }

        repeat(5) {
            val nextRunHashes = sample.map { (author, title) ->
                val res = DynamicSpineTextEngine.fitVerticalSpine(
                    rawTitle = title,
                    rawAuthor = author,
                    spineWidthPx = wDp * density,
                    spineHeightPx = hDp * density,
                    density = density,
                    fontScale = 1.0f,
                    measurer = measurer
                )
                Triple(res.titleLines, res.titleFontSizePx, res.authorText).hashCode()
            }
            assertEquals("Spine text engine output must be strictly deterministic", firstRunHashes, nextRunHashes)
        }
    }

    @Test
    fun testBengaliSpinesUnder28dpAlwaysProduceOneLine() {
        val density = 3.0f
        val bengaliTitles = titlesFixture.filter { detectScriptClass(it.second) == SpineScriptClass.BENGALI }
        assertTrue("Bengali fixture must have at least 30 titles", bengaliTitles.size >= 30)

        for ((author, title) in bengaliTitles) {
            for (wDp in listOf(22f, 24f, 26f, 27.5f)) {
                val res = DynamicSpineTextEngine.fitVerticalSpine(
                    rawTitle = title,
                    rawAuthor = author,
                    spineWidthPx = wDp * density,
                    spineHeightPx = 135f * density,
                    density = density,
                    measurer = measurer
                )
                assertEquals("Bengali title '$title' on ${wDp}dp spine must produce exactly 1 line", 1, res.titleLines.size)
            }
        }
    }

    @Test
    fun testEveryLineBoundingBoxInsideUsableBounds() {
        val density = 3.0f
        for ((author, title) in titlesFixture.take(100)) {
            val (wDp, hDp) = Pair(26f, 140f)
            val spineWidthPx = wDp * density
            val spineHeightPx = hDp * density
            val res = DynamicSpineTextEngine.fitVerticalSpine(
                rawTitle = title,
                rawAuthor = author,
                spineWidthPx = spineWidthPx,
                spineHeightPx = spineHeightPx,
                density = density,
                measurer = measurer
            )

            val ixPx = 1.5f * density
            val Tmax = spineWidthPx - ixPx * 2f
            val Lmax = spineHeightPx * 0.86f // without bands

            if (res.fitsWithinBounds && !res.autoPromote) {
                for (line in res.titleLines) {
                    val w = measurer.measureWidthPx(line, res.titleFontSizePx, isBold = true, script = res.scriptClass)
                    assertTrue("Line '$line' width ($w px) must be <= Lmax ($Lmax px) + 0.25dp", w <= Lmax + 0.25f * density)
                }
                assertTrue("Font size must be >= 5.8sp", res.titleFontSizePx >= 5.75f * density)
            } else {
                assertTrue("If not fitting bounds, must flag autoPromote", res.autoPromote)
            }
        }
    }
}
