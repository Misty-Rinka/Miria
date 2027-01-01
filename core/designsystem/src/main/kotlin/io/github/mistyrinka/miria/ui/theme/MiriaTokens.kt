package io.github.mistyrinka.miria.ui.theme

import android.content.res.Configuration
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import kotlin.math.roundToInt

/**
 * Scale factor mapping 393×852 pt reference canvas to 411×891 dp Android reference phone.
 */
const val PT_TO_DP = 1.0458f

val Int.pt: Dp get() = (this * PT_TO_DP).dp
val Float.pt: Dp get() = (this * PT_TO_DP).dp
val Double.pt: Dp get() = (this.toFloat() * PT_TO_DP).dp

/**
 * Official unmodified Xiaomi MiSans static weights (Fonts: MiSans © Xiaomi).
 */
val MiSansFontFamily: FontFamily = FontFamily(
    Font(R.font.misans_light, FontWeight.Light),
    Font(R.font.misans_regular, FontWeight.Normal),
    Font(R.font.misans_medium, FontWeight.Medium),
    Font(R.font.misans_semibold, FontWeight.SemiBold),
    Font(R.font.misans_bold, FontWeight.Bold),
    Font(R.font.misans_heavy, FontWeight.ExtraBold)
)

private val MiSansWeightLadder = listOf(
    FontWeight.Light,      // 300
    FontWeight.Normal,     // 400
    FontWeight.Medium,     // 500
    FontWeight.SemiBold,   // 600
    FontWeight.Bold,       // 700
    FontWeight.ExtraBold   // 800
)

/**
 * Shifts any baseline FontWeight by the user's selected weight step (-2..+2),
 * clamping safely onto the 6 unmodified static MiSans weights.
 */
fun FontWeight.shiftBy(stepOffset: Int): FontWeight {
    val baseIdx = MiSansWeightLadder.indexOfFirst { it.weight >= this.weight }
        .let { if (it == -1) MiSansWeightLadder.lastIndex else it }
    val targetIdx = (baseIdx + stepOffset).coerceIn(0, MiSansWeightLadder.lastIndex)
    return MiSansWeightLadder[targetIdx]
}

/**
 * Resolves the effective weight shift step (-2..+2), respecting Android's
 * Configuration.fontWeightAdjustment (API 31+) when Follow System is selected.
 */
fun resolveWeightShift(
    setting: MiriaFontWeightSetting,
    systemFontWeightAdjustment: Int
): Int = when (setting) {
    MiriaFontWeightSetting.FOLLOW_SYSTEM -> {
        if (systemFontWeightAdjustment == Configuration.FONT_WEIGHT_ADJUSTMENT_UNDEFINED) {
            0
        } else {
            (systemFontWeightAdjustment / 150f).roundToInt().coerceIn(-2, 2)
        }
    }
    else -> setting.stepOffset
}

val LocalMiriaDark = staticCompositionLocalOf { false }

/** Deep velvety dark canvas used behind every dark-mode screen. */
val MiriaDarkCanvas = Color(0xFF10131B)

object MiriaColors {
    val UserBubble: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF2A2E3C) else Color(0xFFEAE8F0)
    val InputFill: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF232734) else Color(0xFFEBEAEF)
    val Placeholder: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFA6AEBE) else Color(0xFF57565B)
    val BodyText: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF2F4F8) else Color(0xFF191820)
    val BodyDark: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF2F4F8) else Color(0xFF0B0911)
    val SecondaryText: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFA6AEBE) else Color(0xFF585858)
    val FocusedPrevious: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFA6AEBE) else Color(0xFF5B595A)
    val FocusedReply: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF2F4F8) else Color(0xFF0E0B11)
    val DrawerRow: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF0F0D17)
    val SignOut: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFB7BECC) else Color(0xFF515053)
    val Sheet: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF171A24) else Color(0xFFFFFFFF)
    val OptionRow: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF1E2230) else Color(0xFFE5E5ED)
    val QuestionCardFill: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF232734) else Color(0xFFEDECF1)
    val ChipSelectedPurple: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF514A8C) else Color(0xFFB9B2E5)
    val ChipUnselected: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF1E2230) else Color(0xFFE6E6EE)
    val HangupPink: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF5799C) else Color(0xFFF5799C)
    val StatusTime: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFA6AEBE) else Color(0xFF525A66)
    val StatusEvent: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF2F4F8) else Color(0xFF07081B)
    val Ink: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF2F4F8) else Color(0xFF1F1F2C)
    val Gray: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFA6AEBE) else Color(0xFF70737E)
    val TrafficPink: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFF5C1C9) else Color(0xFFF5C1C9)
    val TrafficYellow: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFECE0A9) else Color(0xFFECE0A9)
    val TrafficGreen: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFA8EDAF) else Color(0xFFA8EDAF)
    val CalleeLabel: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFFE2B4C4) else Color(0xFF9F677D)
    val CalleeBubble: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF3A2A33) else Color(0xFFFAEBEF)

    /** Primary screen background: white in light mode, deep dark canvas in dark mode. */
    val Canvas: Color
        @Composable get() = if (LocalMiriaDark.current) MiriaDarkCanvas else Color.White

    /** Card / field surface that is white in light mode. */
    val Card: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF1A1E29) else Color.White

    /** Subtle card surface used by editors. */
    val CardMuted: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0xFF181C26) else Color(0xFFF6F6FA)

    /** Hairline border on cards. */
    val Hairline: Color
        @Composable get() = if (LocalMiriaDark.current) Color(0x22FFFFFF) else Color(0x16000000)
}


object MiriaMotion {
    val Easing: Easing = CubicBezierEasing(0.22f, 0.72f, 0.2f, 1f)

    const val DRAWER_OPEN_MS = 480
    const val DRAWER_CLOSE_MS = 480
    const val BROWSER_COLLAPSE_MS = 500
    const val BROWSER_EXPAND_MS = 500
    const val FOCUSED_IN_MS = 500
    const val FOCUSED_OUT_MS = 470
    const val QUESTION_SHEET_MS = 450
    const val SUMMARY_MS = 430
    const val PICKER_TO_CHAT_MS = 500
    const val MESSAGE_APPEAR_MS = 250
}

@Immutable
data class MiriaCharacterPalette(
    val id: String,
    val name: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgLower: Color,
    val tileColor: Color,
    val accentPill: Color,
    val micGlow: Color,
    val micStroke: Color,
    val avatarPrimary: Color,
    val avatarSecondary: Color,
    val avatarBlush: Color,
    val avatarEye: Color
) {
    fun chatBackgroundBrush(): Brush = Brush.verticalGradient(
        0.00f to bgTop,
        0.14f to bgMid,
        0.24f to bgLower,
        0.34f to Color(0xFFF5F3FA),
        0.44f to Color.White,
        1.00f to Color.White
    )

    fun focusedBackgroundBrush(): Brush = Brush.verticalGradient(
        0.00f to bgTop,
        0.28f to bgMid,
        0.52f to bgLower,
        0.72f to Color.White,
        1.00f to Color.White
    )

    /** Soft character-tinted wash at the top that melts into the deep dark canvas. */
    fun darkChatBackgroundBrush(): Brush = Brush.verticalGradient(
        0.00f to lerp(MiriaDarkCanvas, bgTop, 0.30f),
        0.16f to lerp(MiriaDarkCanvas, bgMid, 0.18f),
        0.32f to lerp(MiriaDarkCanvas, bgLower, 0.08f),
        0.46f to MiriaDarkCanvas,
        1.00f to MiriaDarkCanvas
    )

    fun darkFocusedBackgroundBrush(): Brush = Brush.verticalGradient(
        0.00f to lerp(MiriaDarkCanvas, bgTop, 0.34f),
        0.30f to lerp(MiriaDarkCanvas, bgMid, 0.18f),
        0.58f to lerp(MiriaDarkCanvas, bgLower, 0.07f),
        0.80f to MiriaDarkCanvas,
        1.00f to MiriaDarkCanvas
    )

    @Composable
    fun chatBackground(): Brush = if (LocalMiriaDark.current) darkChatBackgroundBrush() else chatBackgroundBrush()

    @Composable
    fun focusedBackground(): Brush = if (LocalMiriaDark.current) darkFocusedBackgroundBrush() else focusedBackgroundBrush()
}

object MiriaPalettes {
    val Sprout = MiriaCharacterPalette(
        id = "sprout", name = "Sprout",
        bgTop = Color(0xFFC2E9C5), bgMid = Color(0xFFD6F1D8), bgLower = Color(0xFFECF8ED),
        tileColor = Color(0xFFC2E9C5), accentPill = Color(0xFFB3DFB7),
        micGlow = Color(0xFFC2E9C5), micStroke = Color(0xFF1F3B27),
        avatarPrimary = Color(0xFFA7DFA9), avatarSecondary = Color(0xFFDDF5DE),
        avatarBlush = Color(0xFFF4C5C9), avatarEye = Color(0xFF285535)
    )

    val Lemon = MiriaCharacterPalette(
        id = "lemon", name = "Lemon",
        bgTop = Color(0xFFFCEAA3), bgMid = Color(0xFFFDF0BE), bgLower = Color(0xFFFEF7DF),
        tileColor = Color(0xFFFCEAA3), accentPill = Color(0xFFF5DF8A),
        micGlow = Color(0xFFFCEAA3), micStroke = Color(0xFF453A14),
        avatarPrimary = Color(0xFFFBE17D), avatarSecondary = Color(0xFFFFF5CC),
        avatarBlush = Color(0xFFF8B9AD), avatarEye = Color(0xFF2D5E86)
    )

    val DawnMist = MiriaCharacterPalette(
        id = "dawn_mist", name = "Dawn Mist",
        bgTop = Color(0xFFCED6F6), bgMid = Color(0xFFD7DBF8), bgLower = Color(0xFFE7E8F8),
        tileColor = Color(0xFFAFCFE9), accentPill = Color(0xFFB9CCF0),
        micGlow = Color(0xFFC5D0F3), micStroke = Color(0xFF2A364E),
        avatarPrimary = Color(0xFFA5C8EC), avatarSecondary = Color(0xFFDCE6FA),
        avatarBlush = Color(0xFFF6C1CC), avatarEye = Color(0xFF244D6C)
    )

    val ClearBreath = MiriaCharacterPalette(
        id = "clear_breath", name = "Clear Breath",
        bgTop = Color(0xFFBFD2F1), bgMid = Color(0xFFD4E1F6), bgLower = Color(0xFFEAF0FA),
        tileColor = Color(0xFFBFD2F1), accentPill = Color(0xFFB1C7ED),
        micGlow = Color(0xFFBFD2F1), micStroke = Color(0xFF24344D),
        avatarPrimary = Color(0xFFA9C3EC), avatarSecondary = Color(0xFFE0EAFA),
        avatarBlush = Color(0xFFF3C5CE), avatarEye = Color(0xFF235262)
    )

    val NoonNap = MiriaCharacterPalette(
        id = "noon_nap", name = "Noon Nap",
        bgTop = Color(0xFFEAB7E2), bgMid = Color(0xFFF0B2DA), bgLower = Color(0xFFFADDE2),
        tileColor = Color(0xFFEDB9CE), accentPill = Color(0xFFE5B5D8),
        micGlow = Color(0xFFE8BBE2), micStroke = Color(0xFF481149),
        avatarPrimary = Color(0xFFECAFC8), avatarSecondary = Color(0xFFFCE2EC),
        avatarBlush = Color(0xFFF5A9C1), avatarEye = Color(0xFF56346C)
    )

    val Mocha = MiriaCharacterPalette(
        id = "mocha", name = "Mocha",
        bgTop = Color(0xFFF9C79B), bgMid = Color(0xFFF3B687), bgLower = Color(0xFFFCE8CA),
        tileColor = Color(0xFFC59C8A), accentPill = Color(0xFFD9B6A4),
        micGlow = Color(0xFFF2C6A1), micStroke = Color(0xFF3F3617),
        avatarPrimary = Color(0xFFC9A08C), avatarSecondary = Color(0xFFF3E0D4),
        avatarBlush = Color(0xFFF0B5A5), avatarEye = Color(0xFF4D3426)
    )

    val CallPink = MiriaCharacterPalette(
        id = "call_pink", name = "Call Pink",
        bgTop = Color(0xFFF4ACE0), bgMid = Color(0xFFFACDE8), bgLower = Color(0xFFFCE5F2),
        tileColor = Color(0xFFF4ACE0), accentPill = Color(0xFFF5B7DF),
        micGlow = Color(0xFFF5799C), micStroke = Color(0xFF481149),
        avatarPrimary = Color(0xFFF0B3DA), avatarSecondary = Color(0xFFFCE0F0),
        avatarBlush = Color(0xFFF5A3BC), avatarEye = Color(0xFF5A3378)
    )

    val SummaryLavender = MiriaCharacterPalette(
        id = "summary_lavender", name = "Milky Way",
        bgTop = Color(0xFFB3B0E8), bgMid = Color(0xFFC7C5F0), bgLower = Color(0xFFE6E4F7),
        tileColor = Color(0xFFB9B2E5), accentPill = Color(0xFFB9B2E5),
        micGlow = Color(0xFFB9B2E5), micStroke = Color(0xFF2B254A),
        avatarPrimary = Color(0xFFC5C1EC), avatarSecondary = Color(0xFFECEAF9),
        avatarBlush = Color(0xFFF0C2D2), avatarEye = Color(0xFF433C75)
    )

    val PickerOrder = listOf(Sprout, Lemon, DawnMist, ClearBreath, NoonNap, Mocha)
}

val LocalMiriaPalette = staticCompositionLocalOf { MiriaPalettes.DawnMist }
val LocalMiriaFontFamily = staticCompositionLocalOf { MiSansFontFamily }
val LocalMiriaWeightShift = staticCompositionLocalOf { 0 }

@Composable
fun miriaWeight(base: FontWeight): FontWeight = base.shiftBy(LocalMiriaWeightShift.current)

fun miriaTypography(fontFamily: FontFamily, weightShift: Int, dark: Boolean = false): Typography {
    val body = if (dark) Color(0xFFF2F4F8) else Color(0xFF0B0911)
    val secondary = if (dark) Color(0xFFA6AEBE) else Color(0xFF585858)
    return Typography(
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold.shiftBy(weightShift),
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.015).em,
        color = body
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold.shiftBy(weightShift),
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.015).em,
        color = body
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold.shiftBy(weightShift),
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.01).em,
        color = body
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium.shiftBy(weightShift),
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.015).em,
        color = body
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium.shiftBy(weightShift),
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.01).em,
        color = secondary
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium.shiftBy(weightShift),
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.01).em,
        color = secondary
    )
)
}

private val MiriaLightColorScheme = lightColorScheme(
    primary = MiriaPalettes.DawnMist.accentPill,
    background = Color.White,
    surface = Color.White,
    onBackground = Color(0xFF0B0911),
    onSurface = Color(0xFF0B0911)
)

private val MiriaDarkColorScheme = darkColorScheme(
    primary = MiriaPalettes.DawnMist.accentPill,
    background = MiriaDarkCanvas,
    surface = MiriaDarkCanvas,
    onBackground = Color(0xFFF2F4F8),
    onSurface = Color(0xFFF2F4F8)
)

@Composable
fun MiriaTheme(
    palette: MiriaCharacterPalette = MiriaPalettes.DawnMist,
    fontWeightSetting: MiriaFontWeightSetting = MiriaFontWeightSetting.FOLLOW_SYSTEM,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val config = LocalConfiguration.current
    val sysWeightAdj = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) config.fontWeightAdjustment else 0
    val weightShift = resolveWeightShift(fontWeightSetting, sysWeightAdj)
    val typography = miriaTypography(MiSansFontFamily, weightShift, darkTheme)

    CompositionLocalProvider(
        LocalMiriaPalette provides palette,
        LocalMiriaDark provides darkTheme,
        LocalMiriaFontFamily provides MiSansFontFamily,
        LocalMiriaWeightShift provides weightShift
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) MiriaDarkColorScheme else MiriaLightColorScheme,
            typography = typography
        ) {
            CompositionLocalProvider(
                LocalTextStyle provides typography.bodyLarge
            ) {
                content()
            }
        }
    }
}

@Composable
fun miriaGlass(alpha: Float): Color =
    if (LocalMiriaDark.current) Color(0xFF1C202B).copy(alpha = alpha.coerceAtMost(0.96f)) else Color.White.copy(alpha = alpha)

/** Deeper, saturated fills for buttons and selected options in Dark Mode. */
val MiriaCharacterPalette.buttonAccent: Color
    @Composable get() {
        if (!LocalMiriaDark.current) return accentPill
        return when (id) {
        "sprout" -> Color(0xFF326F37)
        "lemon" -> Color(0xFF73611F)
        "dawn_mist" -> Color(0xFF2C4D8B)
        "clear_breath" -> Color(0xFF2E508A)
        "noon_nap" -> Color(0xFF7F396C)
        "mocha" -> Color(0xFF7F5139)
        "call_pink" -> Color(0xFF91276B)
        "summary_lavender" -> Color(0xFF413780)
            else -> Color(0xFF354E78)
        }
    }
