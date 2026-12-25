package rocks.ndot.widgets.instruments.breathing

enum class BreathPhaseType { INHALE, INHALE_TOPUP, HOLD, EXHALE }

data class BreathPhase(
    val type: BreathPhaseType,
    val durationMs: Long,
    val label: String,
)

data class BreathingProtocol(
    val id: String,
    val name: String,
    val subtitle: String,
    val defaultDurationSeconds: Long,
    val evidencePill: String,
    val evidenceSheetText: String,
    val phases: List<BreathPhase>,
) {
    val cycleDurationMs: Long get() = phases.sumOf { it.durationMs }
}

object BreathingProtocols {

    val CYCLIC_SIGH = BreathingProtocol(
        id = "physiological_sigh",
        name = "Cyclic Sigh",
        subtitle = "Stress & Mood Reset",
        defaultDurationSeconds = 300L, // 5 minutes
        evidencePill = "STANFORD · BALBAN ET AL. 2023 · 5 MIN",
        evidenceSheetText = "A randomized study compared brief daily breathing exercises with mindfulness over one month. The group practicing longer exhalations showed improvements in mood and breathing rate. Balban et al. (2023), PMID 36630953.",
        phases = listOf(
            BreathPhase(BreathPhaseType.INHALE, 2000L, "INHALE"),
            BreathPhase(BreathPhaseType.INHALE_TOPUP, 1000L, "TOP-UP"),
            BreathPhase(BreathPhaseType.EXHALE, 6000L, "EXHALE"),
        ),
    )

    val COHERENT = BreathingProtocol(
        id = "coherent",
        name = "Coherent 5.5",
        subtitle = "Autonomic Resonance",
        defaultDurationSeconds = 600L, // 10 minutes
        evidencePill = "RESONANCE · LABORDE 2022 · 5.5/MIN",
        evidenceSheetText = "Slow breathing has been associated with changes in heart rate variability. Keep the rhythm comfortable. Laborde et al. (2022), PMID 35623448.",
        phases = listOf(
            BreathPhase(BreathPhaseType.INHALE, 5500L, "INHALE"),
            BreathPhase(BreathPhaseType.EXHALE, 5500L, "EXHALE"),
        ),
    )

    val BOX = BreathingProtocol(
        id = "box",
        name = "Box 4-4-4-4",
        subtitle = "Equal-Phase Focus",
        defaultDurationSeconds = 300L, // 5 minutes
        evidencePill = "EQUAL-PHASE · ZACCARO ET AL. 2018",
        evidenceSheetText = "Breathe in, pause, breathe out, and pause again at a comfortable pace. Box breathing was included in a study comparing breathing techniques. Balban et al. (2023), PMID 36630953.",
        phases = listOf(
            BreathPhase(BreathPhaseType.INHALE, 4000L, "INHALE"),
            BreathPhase(BreathPhaseType.HOLD, 4000L, "HOLD"),
            BreathPhase(BreathPhaseType.EXHALE, 4000L, "EXHALE"),
            BreathPhase(BreathPhaseType.HOLD, 4000L, "HOLD"),
        ),
    )

    val RELAX_478 = BreathingProtocol(
        id = "relax_478",
        name = "4-7-8",
        subtitle = "Wind-Down Pattern",
        defaultDurationSeconds = 300L, // 5 minutes
        evidencePill = "EXTENDED EXHALE · VIERRA 2022",
        evidenceSheetText = "A study tested short-term measures including heart rate variability in healthy young adults. It did not establish faster sleep onset. Vierra et al. (2022), PMID 35822447.",
        phases = listOf(
            BreathPhase(BreathPhaseType.INHALE, 4000L, "INHALE"),
            BreathPhase(BreathPhaseType.HOLD, 7000L, "HOLD"),
            BreathPhase(BreathPhaseType.EXHALE, 8000L, "EXHALE"),
        ),
    )

    val ALL = listOf(CYCLIC_SIGH, COHERENT, BOX, RELAX_478)

    fun byId(id: String?): BreathingProtocol =
        ALL.firstOrNull { it.id == id } ?: CYCLIC_SIGH
}
