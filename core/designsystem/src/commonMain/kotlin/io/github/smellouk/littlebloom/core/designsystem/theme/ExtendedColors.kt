package io.github.smellouk.littlebloom.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * One semantic colour family (DESIGN_SYSTEM.md §2.3).
 *
 * @property accent icons, chart lines, outlines (≥ 3:1 against surfaces).
 * @property container chip / icon-bubble / tinted-card background.
 * @property onContainer text and icons on [container] (≥ 4.5:1).
 */
@Immutable
public data class LbColorRole(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

/**
 * Extended semantic tokens that Material 3 has no role for. Read them through
 * `LittleBloomTheme.colors`.
 *
 * Colour is never the only cue: every record type also has its own icon and text label.
 *
 * @property emergency the only loud colour; [LbColorRole.accent] is the filled "Call 112" red,
 *   [onEmergency] its content colour. Use the container pair everywhere else.
 * @property warning permission/delivery problems (never error red).
 * @property isNight true when the Night theme is active (e.g. to hide illustrations, add photo scrims).
 */
@Immutable
public data class LittleBloomColors(
    val feeding: LbColorRole,
    val diaperWet: LbColorRole,
    val diaperDirty: LbColorRole,
    val sleep: LbColorRole,
    val symptom: LbColorRole,
    val growth: LbColorRole,
    val emergency: LbColorRole,
    val onEmergency: Color,
    val warning: LbColorRole,
    val isNight: Boolean,
) {
    /** Colour family for a record type, so components can take an [LbRecordType] instead of raw colours. */
    public fun forType(type: LbRecordType): LbColorRole =
        when (type) {
            LbRecordType.Feeding -> feeding
            LbRecordType.DiaperWet -> diaperWet
            LbRecordType.DiaperDirty -> diaperDirty
            LbRecordType.Sleep -> sleep
            LbRecordType.Symptom -> symptom
            LbRecordType.Growth -> growth
        }
}

/** Record types with their own semantic colour family. */
public enum class LbRecordType { Feeding, DiaperWet, DiaperDirty, Sleep, Symptom, Growth }

internal val LightExtendedColors =
    LittleBloomColors(
        feeding = LbColorRole(Color(0xFF9A3F6A), Color(0xFFFFD8E7), Color(0xFF3D0022)),
        diaperWet = LbColorRole(Color(0xFF21628A), Color(0xFFCCE5FF), Color(0xFF001D31)),
        diaperDirty = LbColorRole(Color(0xFF7B5800), Color(0xFFFFE08F), Color(0xFF261A00)),
        sleep = LbColorRole(Color(0xFF4A5A9C), Color(0xFFDDE1FF), Color(0xFF00164E)),
        symptom = LbColorRole(Color(0xFF2B6A64), Color(0xFFBCEDE5), Color(0xFF00201D)),
        growth = LbColorRole(Color(0xFF4A6A2C), Color(0xFFCCEFAB), Color(0xFF0F2000)),
        emergency = LbColorRole(Color(0xFFB71C1C), Color(0xFFFFE2DE), Color(0xFF5F0B0B)),
        onEmergency = Color(0xFFFFFFFF),
        warning = LbColorRole(Color(0xFF7A5900), Color(0xFFFFEFC7), Color(0xFF261A00)),
        isNight = false,
    )

internal val DarkExtendedColors =
    LittleBloomColors(
        feeding = LbColorRole(Color(0xFFFFAFD0), Color(0xFF7B2852), Color(0xFFFFD8E7)),
        diaperWet = LbColorRole(Color(0xFF93CCFA), Color(0xFF004A6E), Color(0xFFCCE5FF)),
        diaperDirty = LbColorRole(Color(0xFFEDC14E), Color(0xFF5C4200), Color(0xFFFFE08F)),
        sleep = LbColorRole(Color(0xFFB8C4FF), Color(0xFF324282), Color(0xFFDDE1FF)),
        symptom = LbColorRole(Color(0xFFA0D1C9), Color(0xFF0F504B), Color(0xFFBCEDE5)),
        growth = LbColorRole(Color(0xFFB0D391), Color(0xFF335117), Color(0xFFCCEFAB)),
        emergency = LbColorRole(Color(0xFFD32F2F), Color(0xFF5C1414), Color(0xFFFFDAD6)),
        onEmergency = Color(0xFFFFFFFF),
        warning = LbColorRole(Color(0xFFF0C04A), Color(0xFF4A3800), Color(0xFFFFEFC7)),
        isNight = false,
    )

internal val NightExtendedColors =
    LittleBloomColors(
        feeding = LbColorRole(Color(0xFFD79A9A), Color(0xFF3A1F1F), Color(0xFFE8BDB8)),
        diaperWet = LbColorRole(Color(0xFF9FB0A8), Color(0xFF1F2624), Color(0xFFC3CFC8)),
        diaperDirty = LbColorRole(Color(0xFFC9A76A), Color(0xFF32270F), Color(0xFFE0C796)),
        sleep = LbColorRole(Color(0xFFB1A2C0), Color(0xFF2A2230), Color(0xFFD0C3DA)),
        symptom = LbColorRole(Color(0xFFA7B08A), Color(0xFF262A17), Color(0xFFCBD2AE)),
        growth = LbColorRole(Color(0xFFBFAE7C), Color(0xFF2E2814), Color(0xFFDCCD9F)),
        emergency = LbColorRole(Color(0xFFB83A2C), Color(0xFF3E120D), Color(0xFFF4B4A6)),
        onEmergency = Color(0xFFFFE3DC),
        warning = LbColorRole(Color(0xFFD7AE5A), Color(0xFF3A2C0E), Color(0xFFE9CB8E)),
        isNight = true,
    )

/** Provided by `LittleBloomTheme`; defaults to Light so previews without the theme still render. */
public val LocalLittleBloomColors: androidx.compose.runtime.ProvidableCompositionLocal<LittleBloomColors> =
    staticCompositionLocalOf { LightExtendedColors }
