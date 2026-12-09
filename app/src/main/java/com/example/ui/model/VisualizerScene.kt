package com.example.ui.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NovaViolet
import com.example.ui.theme.PulsarCyan
import com.example.ui.theme.StarlightAmber
import com.example.ui.theme.SupernovaRose

enum class SceneCategory(val title: String) {
    WMP_CLASSICS("WMP 2000s CLASSICS"),
    DEEP_SPACE("DEEP SPACE & NOVAS"),
    SYNTH_GEOMETRY("SYNTH & GEOMETRY"),
    ORGANIC_ELEMENTAL("ORGANIC & ELEMENTAL")
}

data class VisualizerScene(
    val id: String,
    val index: Int,
    val name: String,
    val subtitle: String,
    val category: SceneCategory,
    val primaryColor: Color,
    val secondaryColor: Color,
    @DrawableRes val previewRes: Int? = null
)

object VisualizerScenes {
    val all: List<VisualizerScene> = listOf(
        VisualizerScene(
            id = "supernova_burst",
            index = 1,
            name = "Supernova Burst",
            subtitle = "Iconic 2000s radial plasma burst with glowing oscilloscope core.",
            category = SceneCategory.WMP_CLASSICS,
            primaryColor = SupernovaRose,
            secondaryColor = NovaViolet,
            previewRes = R.drawable.img_cosmic_nebula_art
        ),
        VisualizerScene(
            id = "alchemy_orbit",
            index = 2,
            name = "Alchemy Orbit",
            subtitle = "Swirling 2000s harmonic plasma ribbons & luminous wave rings.",
            category = SceneCategory.WMP_CLASSICS,
            primaryColor = NovaViolet,
            secondaryColor = ElectricCyan,
            previewRes = R.drawable.img_galaxy_spiral_art
        ),
        VisualizerScene(
            id = "pulsar_scope",
            index = 3,
            name = "Pulsar Scope",
            subtitle = "Twin-trace phosphor waveform & mirrored horizon spectrum bars.",
            category = SceneCategory.WMP_CLASSICS,
            primaryColor = PulsarCyan,
            secondaryColor = AuroraEmerald,
            previewRes = R.drawable.img_pulsar_aurora_art
        ),
        VisualizerScene(
            id = "nebula_drift",
            index = 4,
            name = "Nebula Drift",
            subtitle = "Volumetric interstellar clouds pulsing to low-end sub frequencies.",
            category = SceneCategory.DEEP_SPACE,
            primaryColor = AuroraEmerald,
            secondaryColor = PulsarCyan,
            previewRes = R.drawable.img_pulsar_aurora_art
        ),
        VisualizerScene(
            id = "warp_starfield",
            index = 5,
            name = "Warp Starfield",
            subtitle = "Hyper-speed star streaks accelerating on every beat transient.",
            category = SceneCategory.DEEP_SPACE,
            primaryColor = ElectricCyan,
            secondaryColor = StarlightAmber,
            previewRes = R.drawable.img_galaxy_spiral_art
        ),
        VisualizerScene(
            id = "galaxy_horizon",
            index = 6,
            name = "Galaxy Horizon",
            subtitle = "Dual-arm spiral galaxy particles with circular frequency corona.",
            category = SceneCategory.DEEP_SPACE,
            primaryColor = StarlightAmber,
            secondaryColor = SupernovaRose,
            previewRes = R.drawable.img_cosmic_nebula_art
        ),
        VisualizerScene(
            id = "synthwave_grid",
            index = 7,
            name = "Outrun Grid",
            subtitle = "80s neon sunset over a scrolling perspective grid & horizon peaks.",
            category = SceneCategory.SYNTH_GEOMETRY,
            primaryColor = SupernovaRose,
            secondaryColor = StarlightAmber
        ),
        VisualizerScene(
            id = "cyber_rain",
            index = 8,
            name = "Neon Matrix",
            subtitle = "Cascading digital phosphor rain streams pulsing to the beat.",
            category = SceneCategory.SYNTH_GEOMETRY,
            primaryColor = AuroraEmerald,
            secondaryColor = ElectricCyan
        ),
        VisualizerScene(
            id = "prism_kaleidoscope",
            index = 9,
            name = "Prism Mandala",
            subtitle = "8-fold sacred geometry kaleidoscope refracting across frequency bands.",
            category = SceneCategory.SYNTH_GEOMETRY,
            primaryColor = ElectricCyan,
            secondaryColor = NovaViolet
        ),
        VisualizerScene(
            id = "solar_embers",
            index = 10,
            name = "Ember Storm",
            subtitle = "Warm rising fire sparks & radiant heat plumes driven by bass energy.",
            category = SceneCategory.ORGANIC_ELEMENTAL,
            primaryColor = StarlightAmber,
            secondaryColor = SupernovaRose
        ),
        VisualizerScene(
            id = "ocean_sonar",
            index = 11,
            name = "Abyssal Sonar",
            subtitle = "Deep-sea bioluminescent radar sweeps & harmonic water ripples.",
            category = SceneCategory.ORGANIC_ELEMENTAL,
            primaryColor = PulsarCyan,
            secondaryColor = AuroraEmerald
        ),
        VisualizerScene(
            id = "vinyl_groove",
            index = 12,
            name = "Lo-Fi Vinyl",
            subtitle = "Spinning analog vinyl platter with warm reactive groove waves.",
            category = SceneCategory.ORGANIC_ELEMENTAL,
            primaryColor = StarlightAmber,
            secondaryColor = NovaViolet
        )
    )

    fun byId(id: String): VisualizerScene = all.firstOrNull { it.id == id } ?: all.first()
}

data class EqualizerPreset(
    val name: String,
    val bandLevelsMb: List<Int>
)

object EqualizerPresets {
    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    val all = listOf(
        EqualizerPreset("Flat", listOf(0, 0, 0, 0, 0)),
        EqualizerPreset("Cosmic Bass", listOf(550, 300, -50, 200, 350)),
        EqualizerPreset("Nebula Warmth", listOf(350, 250, 150, -100, -200)),
        EqualizerPreset("Pulsar Clarity", listOf(-100, 50, 250, 450, 550)),
        EqualizerPreset("Galactic Live", listOf(400, 150, -150, 350, 500)),
        EqualizerPreset("Retro 2000s", listOf(450, 100, -200, 300, 450))
    )
}

@DrawableRes
fun artworkDrawableForKey(key: String): Int = when (key) {
    "galaxy" -> R.drawable.img_galaxy_spiral_art
    "pulsar" -> R.drawable.img_pulsar_aurora_art
    else -> R.drawable.img_cosmic_nebula_art
}
