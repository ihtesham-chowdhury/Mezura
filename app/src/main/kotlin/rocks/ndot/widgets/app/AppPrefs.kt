package rocks.ndot.widgets.app

import android.content.Context
import rocks.ndot.widgets.instruments.folio.BookcaseFigurineType
import rocks.ndot.widgets.instruments.folio.BookcaseLayoutPreset
import rocks.ndot.widgets.instruments.folio.BookcaseLedgeStyle
import rocks.ndot.widgets.instruments.folio.BookcasePrefs
import rocks.ndot.widgets.instruments.folio.BookcaseWallStyle
import rocks.ndot.widgets.instruments.folio.FigurineHorizontalSlot
import rocks.ndot.widgets.instruments.folio.FigurineLayerMode


/**
 * App-wide preferences for the instruments: which design each one wears, sound and haptics,
 * and the few settings each instrument remembers. Widget settings live elsewhere
 * ([rocks.ndot.widgets.common.Appearance], the engines) and are untouched by this.
 */
object AppPrefs {

    private const val PREFS = "instruments"

    // Universal Default keys for Startup Route, Sub-Styles & Themes
    const val KEY_DEFAULT_STARTUP_ROUTE = "default_startup_route" // "calendar", "habits", "time", "folio", "breathing", "horizon"
    const val KEY_DEFAULT_TIME_INSTRUMENT = "default_time_instrument" // "stopwatch", "pomodoro", "hourglass", "metronome"
    const val KEY_DEFAULT_HOURGLASS_STYLE = "default_hourglass_style" // "dot", "classic", "dusk", "prism"
    const val KEY_DEFAULT_POMODORO_STYLE  = "default_pomodoro_style"  // "module", "slab", "pocket"
    const val KEY_DEFAULT_METRONOME_STYLE = "default_metronome_style" // "studio", "pendulum"
    const val KEY_DEFAULT_CALENDAR_STYLE  = "default_calendar_style"  // "glass", "paper"
    const val KEY_DEFAULT_CALENDAR_SPAN   = "default_calendar_span"   // "month", "year"
    const val KEY_DEFAULT_HORIZON_THEME   = "default_horizon_theme"   // "horizon"
    const val KEY_DEFAULT_BREATH_PROTOCOL = "default_breath_protocol" // "sigh", "coherent", "box", "478"
    const val KEY_DEFAULT_COLOR_THEME     = "default_color_theme"     // "classic", "amber", "crimson", "emerald", "cobalt"
    const val KEY_DEFAULT_FOLIO_TAB       = "default_folio_tab"       // "shelf", "caliper", "stats"
    const val KEY_DEFAULT_HABITS_TAB      = "default_habits_tab"      // "city", "habits"
    const val KEY_DEFAULT_HORIZON_TAB     = "default_horizon_tab"     // "ribbon", "wave"

    // The Bookcase (SlowRead-Inspired Physical Bookshelf View)
    const val KEY_BOOKCASE_VIEW_DEFAULT    = "folio_bookcase_view_default"
    const val KEY_BOOKCASE_WALL_STYLE      = "folio_bookcase_wall_style"
    const val KEY_BOOKCASE_LEDGE_STYLE     = "folio_bookcase_ledge_style"
    const val KEY_BOOKCASE_LAYOUT_PRESET   = "folio_bookcase_layout_preset"
    const val KEY_BOOKCASE_SHELF1_FIGURINE = "folio_bookcase_shelf1_figurine"
    const val KEY_BOOKCASE_SHELF1_LAYER    = "folio_bookcase_shelf1_layer"
    const val KEY_BOOKCASE_SHELF1_SLOT     = "folio_bookcase_shelf1_slot"
    const val KEY_BOOKCASE_SHELF2_FIGURINE = "folio_bookcase_shelf2_figurine"
    const val KEY_BOOKCASE_SHELF2_LAYER    = "folio_bookcase_shelf2_layer"
    const val KEY_BOOKCASE_SHELF2_SLOT     = "folio_bookcase_shelf2_slot"
    const val KEY_BOOKCASE_PLAQUE_TEXT     = "folio_bookcase_plaque_text"
    const val KEY_BOOKCASE_SHOW_SHADOWS    = "folio_bookcase_show_shadows"
    const val KEY_BOOKCASE_SHOW_CAPTIONS   = "folio_bookcase_show_captions"
    const val KEY_BOOKCASE_SHOW_PLAQUE     = "folio_bookcase_show_plaque"
    const val KEY_BOOKCASE_ALIGN_TOPS      = "folio_bookcase_align_tops"
    const val KEY_BOOKCASE_LEANING_PAIR    = "folio_bookcase_leaning_pair"
    const val KEY_BOOKCASE_SHELF_HARMONY   = "folio_bookcase_shelf_harmony" 

    fun setDefault(context: Context, key: String, value: String, humanLabel: String) {
        prefs(context).edit().putString(key, value).apply()
        rocks.ndot.widgets.kit.Feedback.confirmDefault(context)
        android.widget.Toast.makeText(context, "$humanLabel set as default", android.widget.Toast.LENGTH_SHORT).show()
    }

    fun getDefault(context: Context, key: String, fallback: String): String {
        return prefs(context).getString(key, fallback) ?: fallback
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun sound(context: Context) = prefs(context).getBoolean("sound", true)
    fun setSound(context: Context, on: Boolean) = prefs(context).edit().putBoolean("sound", on).apply()

    fun haptics(context: Context) = prefs(context).getBoolean("haptics", true)
    fun setHaptics(context: Context, on: Boolean) = prefs(context).edit().putBoolean("haptics", on).apply()

    /** Keep the screen on while an instrument is running and on screen. */
    fun keepAwake(context: Context) = prefs(context).getBoolean("keepAwake", true)
    fun setKeepAwake(context: Context, on: Boolean) = prefs(context).edit().putBoolean("keepAwake", on).apply()

    fun design(context: Context, tool: String, default: String): String =
        prefs(context).getString("design.$tool", default) ?: default

    fun setDesign(context: Context, tool: String, design: String) =
        prefs(context).edit().putString("design.$tool", design).apply()

    /** Whether notification permission has been asked for once already - it's never nagged for. */
    fun askedNotifications(context: Context) = prefs(context).getBoolean("askedNotifications", false)
    fun setAskedNotifications(context: Context) = prefs(context).edit().putBoolean("askedNotifications", true).apply()

    /** The last instrument opened, so the drawer can come back to it. */
    fun lastTool(context: Context): String? = prefs(context).getString("lastTool", null)
    fun setLastTool(context: Context, id: String) = prefs(context).edit().putString("lastTool", id).apply()

    // ---- hourglass ----

    private val DEFAULT_PRESETS = listOf(60L, 180L, 300L, 600L, 1500L, 2700L, 3600L)

    /** The hourglass preset buttons, in seconds. The user can add, change and remove them. */
    fun hourglassPresets(context: Context): List<Long> {
        val raw = prefs(context).getString("hourglass.presets", null) ?: return DEFAULT_PRESETS
        val parsed = raw.split(",").mapNotNull { it.trim().toLongOrNull() }.filter { it in 1..(24 * 3600) }
        return if (parsed.isEmpty()) DEFAULT_PRESETS else parsed
    }

    fun setHourglassPresets(context: Context, seconds: List<Long>) =
        prefs(context).edit().putString("hourglass.presets", seconds.distinct().sorted().joinToString(",")).apply()

    // ---- metronome ----

    fun metronomeBpm(context: Context) = prefs(context).getInt("metro.bpm", 100)
    fun metronomeBeats(context: Context) = prefs(context).getInt("metro.beats", 4)
    fun metronomeSubdivision(context: Context) = prefs(context).getInt("metro.sub", 1)
    fun metronomeSound(context: Context) = prefs(context).getString("metro.sound", "click") ?: "click"
    fun metronomeBeatHaptic(context: Context) = prefs(context).getBoolean("metro.haptic", false)

    fun saveMetronome(context: Context, bpm: Int, beats: Int, subdivision: Int, sound: String, beatHaptic: Boolean) {
        prefs(context).edit()
            .putInt("metro.bpm", bpm)
            .putInt("metro.beats", beats)
            .putInt("metro.sub", subdivision)
            .putString("metro.sound", sound)
            .putBoolean("metro.haptic", beatHaptic)
            .apply()
    }

    // Bookcase Preferences Helpers
    fun isBookcaseViewDefault(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_VIEW_DEFAULT, true)
    fun setBookcaseViewDefault(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_VIEW_DEFAULT, on).apply()

    fun bookcaseWallStyle(context: Context) = prefs(context).getString(KEY_BOOKCASE_WALL_STYLE, "DARK_OAK") ?: "DARK_OAK"
    fun setBookcaseWallStyle(context: Context, style: String) = prefs(context).edit().putString(KEY_BOOKCASE_WALL_STYLE, style).apply()

    fun bookcaseLedgeStyle(context: Context) = prefs(context).getString(KEY_BOOKCASE_LEDGE_STYLE, "CLASSIC") ?: "CLASSIC"
    fun setBookcaseLedgeStyle(context: Context, style: String) = prefs(context).edit().putString(KEY_BOOKCASE_LEDGE_STYLE, style).apply()

    fun bookcaseLayoutPreset(context: Context) = prefs(context).getString(KEY_BOOKCASE_LAYOUT_PRESET, "SLOWREAD_SIGNATURE") ?: "SLOWREAD_SIGNATURE"
    fun setBookcaseLayoutPreset(context: Context, preset: String) = prefs(context).edit().putString(KEY_BOOKCASE_LAYOUT_PRESET, preset).apply()

    fun bookcaseShelf1Figurine(context: Context) = prefs(context).getString(KEY_BOOKCASE_SHELF1_FIGURINE, "NONE") ?: "NONE"
    fun setBookcaseShelf1Figurine(context: Context, fig: String) = prefs(context).edit().putString(KEY_BOOKCASE_SHELF1_FIGURINE, fig).apply()

    fun bookcaseShelf1Layer(context: Context) = prefs(context).getString(KEY_BOOKCASE_SHELF1_LAYER, "BETWEEN_BOOKS") ?: "BETWEEN_BOOKS"
    fun setBookcaseShelf1Layer(context: Context, layer: String) = prefs(context).edit().putString(KEY_BOOKCASE_SHELF1_LAYER, layer).apply()

    fun bookcaseShelf1Slot(context: Context) = prefs(context).getString(KEY_BOOKCASE_SHELF1_SLOT, "RIGHT_END") ?: "RIGHT_END"
    fun setBookcaseShelf1Slot(context: Context, slot: String) = prefs(context).edit().putString(KEY_BOOKCASE_SHELF1_SLOT, slot).apply()

    fun bookcaseShelf2Figurine(context: Context) = prefs(context).getString(KEY_BOOKCASE_SHELF2_FIGURINE, "NONE") ?: "NONE"
    fun setBookcaseShelf2Figurine(context: Context, fig: String) = prefs(context).edit().putString(KEY_BOOKCASE_SHELF2_FIGURINE, fig).apply()

    fun bookcaseShelf2Layer(context: Context) = prefs(context).getString(KEY_BOOKCASE_SHELF2_LAYER, "BETWEEN_BOOKS") ?: "BETWEEN_BOOKS"
    fun setBookcaseShelf2Layer(context: Context, layer: String) = prefs(context).edit().putString(KEY_BOOKCASE_SHELF2_LAYER, layer).apply()

    fun bookcaseShelf2Slot(context: Context) = prefs(context).getString(KEY_BOOKCASE_SHELF2_SLOT, "LEFT_END") ?: "LEFT_END"
    fun setBookcaseShelf2Slot(context: Context, slot: String) = prefs(context).edit().putString(KEY_BOOKCASE_SHELF2_SLOT, slot).apply()

    fun bookcasePlaqueText(context: Context) = prefs(context).getString(KEY_BOOKCASE_PLAQUE_TEXT, "READER") ?: "READER"
    fun setBookcasePlaqueText(context: Context, text: String) = prefs(context).edit().putString(KEY_BOOKCASE_PLAQUE_TEXT, text).apply()

    fun bookcaseShowShadows(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_SHOW_SHADOWS, true)
    fun setBookcaseShowShadows(context: Context, show: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_SHOW_SHADOWS, show).apply()

fun bookcaseShowPlaque(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_SHOW_PLAQUE, false)
    fun setBookcaseShowPlaque(context: Context, show: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_SHOW_PLAQUE, show).apply()

    fun bookcaseAlignTops(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_ALIGN_TOPS, false)
    fun setBookcaseAlignTops(context: Context, align: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_ALIGN_TOPS, align).apply()

    fun bookcaseLeaningPair(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_LEANING_PAIR, true)
    fun setBookcaseLeaningPair(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_LEANING_PAIR, on).apply()

    fun bookcaseShelfHarmony(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_SHELF_HARMONY, false)
    fun setBookcaseShelfHarmony(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_SHELF_HARMONY, on).apply()

    fun bookcaseShowCaptions(context: Context) = prefs(context).getBoolean(KEY_BOOKCASE_SHOW_CAPTIONS, false)
    fun setBookcaseShowCaptions(context: Context, show: Boolean) = prefs(context).edit().putBoolean(KEY_BOOKCASE_SHOW_CAPTIONS, show).apply()

    fun getBookcasePrefs(context: Context): BookcasePrefs {
        return BookcasePrefs(
            wallStyle = BookcaseWallStyle.fromSavedOrDefault(bookcaseWallStyle(context)),
            ledgeStyle = BookcaseLedgeStyle.fromSavedOrDefault(bookcaseLedgeStyle(context)),
            layoutPreset = BookcaseLayoutPreset.fromSavedOrDefault(bookcaseLayoutPreset(context)),
            shelf1Figurine = BookcaseFigurineType.fromSavedOrDefault(bookcaseShelf1Figurine(context), BookcaseFigurineType.NONE),
            shelf1Layer = FigurineLayerMode.fromSavedOrDefault(bookcaseShelf1Layer(context)),
            shelf1Slot = FigurineHorizontalSlot.fromSavedOrDefault(bookcaseShelf1Slot(context), FigurineHorizontalSlot.RIGHT_END),
            shelf2Figurine = BookcaseFigurineType.fromSavedOrDefault(bookcaseShelf2Figurine(context), BookcaseFigurineType.NONE),
            shelf2Layer = FigurineLayerMode.fromSavedOrDefault(bookcaseShelf2Layer(context)),
            shelf2Slot = FigurineHorizontalSlot.fromSavedOrDefault(bookcaseShelf2Slot(context), FigurineHorizontalSlot.LEFT_END),
            plaqueText = bookcasePlaqueText(context),
            showPlaque = bookcaseShowPlaque(context),
            alignTops = bookcaseAlignTops(context),
            leaningPair = bookcaseLeaningPair(context),
            shelfHarmony = bookcaseShelfHarmony(context),
            roomNote = prefs(context).getString("folio_room_note", null) ?: BookcasePrefs().roomNote,
            roomNoteTwo = prefs(context).getString("folio_room_note_two", null) ?: BookcasePrefs().roomNoteTwo,
            showShadows = bookcaseShowShadows(context),
            isDefaultView = isBookcaseViewDefault(context),
            showCoverCaptions = bookcaseShowCaptions(context)
        )
    }

    fun saveBookcasePrefs(context: Context, prefs: BookcasePrefs) {
        setBookcaseWallStyle(context, prefs.wallStyle.name)
        setBookcaseLedgeStyle(context, prefs.ledgeStyle.name)
        setBookcaseLayoutPreset(context, prefs.layoutPreset.name)
        setBookcaseShelf1Figurine(context, prefs.shelf1Figurine.name)
        setBookcaseShelf1Layer(context, prefs.shelf1Layer.name)
        setBookcaseShelf1Slot(context, prefs.shelf1Slot.name)
        setBookcaseShelf2Figurine(context, prefs.shelf2Figurine.name)
        setBookcaseShelf2Layer(context, prefs.shelf2Layer.name)
        setBookcaseShelf2Slot(context, prefs.shelf2Slot.name)
        setBookcasePlaqueText(context, prefs.plaqueText)
        setBookcaseShowPlaque(context, prefs.showPlaque)
        setBookcaseAlignTops(context, prefs.alignTops)
        setBookcaseLeaningPair(context, prefs.leaningPair)
        setBookcaseShelfHarmony(context, prefs.shelfHarmony)
        prefs(context).edit().putString("folio_room_note", prefs.roomNote)
            .putString("folio_room_note_two", prefs.roomNoteTwo).apply()
        setBookcaseShowShadows(context, prefs.showShadows)
        setBookcaseViewDefault(context, prefs.isDefaultView)
        setBookcaseShowCaptions(context, prefs.showCoverCaptions)
    }
}
