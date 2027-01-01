package io.github.mistyrinka.miria.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Scale factor mapping 393×852 pt reference canvas to 411×891 dp Android reference phone.
 * 411 / 393 = 1.04580; 891 / 852 = 1.04577.
 */
const val PT_TO_DP = 1.0458f

val Int.pt: Dp get() = (this * PT_TO_DP).dp
val Float.pt: Dp get() = (this * PT_TO_DP).dp
val Double.pt: Dp get() = (this.toFloat() * PT_TO_DP).dp

object MiriaColors {
    // Global neutrals
    val UserBubble = Color(0xFFEAE8F0)
    val InputFill = Color(0xFFEBEAEF)
    val Placeholder = Color(0xFF57565B)
    val BodyText = Color(0xFF191820)
    val BodyDark = Color(0xFF0B0911)
    val SecondaryText = Color(0xFF585858)
    val FocusedPrevious = Color(0xFF5B595A)
    val FocusedReply = Color(0xFF0E0B11)
    val DrawerRow = Color(0xFF0F0D17)
    val SignOut = Color(0xFF515053)
    val Sheet = Color(0xFFFFFFFF)
    val OptionRow = Color(0xFFE5E5ED)
    val QuestionCardFill = Color(0xFFEDECF1)
    val ChipSelectedPurple = Color(0xFFB9B2E5)
    val ChipUnselected = Color(0xFFE6E6EE)
    val HangupPink = Color(0xFFF5799C)
    val StatusTime = Color(0xFF525A66)
    val StatusEvent = Color(0xFF07081B)
    val Ink = Color(0xFF1F1F2C)
    val Gray = Color(0xFF70737E)

    // Traffic dots (pastel)
    val TrafficPink = Color(0xFFF5C1C9)
    val TrafficYellow = Color(0xFFECE0A9)
    val TrafficGreen = Color(0xFFA8EDAF)

    // Call callee bubble
    val CalleeLabel = Color(0xFF9F677D)
    val CalleeBubble = Color(0xFFFAEBEF)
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

    fun previewCardBrush(): Brush = Brush.verticalGradient(
        0.00f to tileColor,
        0.55f to bgMid,
        1.00f to bgLower
    )
}

object MiriaPalettes {
    val Sprout = MiriaCharacterPalette(
        id = "sprout",
        name = "Sprout",
        bgTop = Color(0xFFC2E9C5),
        bgMid = Color(0xFFD6F1D8),
        bgLower = Color(0xFFECF8ED),
        tileColor = Color(0xFFC2E9C5),
        accentPill = Color(0xFFB3DFB7),
        micGlow = Color(0xFFC2E9C5),
        micStroke = Color(0xFF1F3B27),
        avatarPrimary = Color(0xFFA7DFA9),
        avatarSecondary = Color(0xFFDDF5DE),
        avatarBlush = Color(0xFFF4C5C9),
        avatarEye = Color(0xFF285535)
    )

    val Lemon = MiriaCharacterPalette(
        id = "lemon",
        name = "Lemon",
        bgTop = Color(0xFFFCEAA3),
        bgMid = Color(0xFFFDF0BE),
        bgLower = Color(0xFFFEF7DF),
        tileColor = Color(0xFFFCEAA3),
        accentPill = Color(0xFFF5DF8A),
        micGlow = Color(0xFFFCEAA3),
        micStroke = Color(0xFF453A14),
        avatarPrimary = Color(0xFFFBE17D),
        avatarSecondary = Color(0xFFFFF5CC),
        avatarBlush = Color(0xFFF8B9AD),
        avatarEye = Color(0xFF2D5E86)
    )

    val DawnMist = MiriaCharacterPalette(
        id = "dawn_mist",
        name = "Dawn Mist",
        bgTop = Color(0xFFCED6F6),
        bgMid = Color(0xFFD7DBF8),
        bgLower = Color(0xFFE7E8F8),
        tileColor = Color(0xFFAFCFE9),
        accentPill = Color(0xFFB9CCF0),
        micGlow = Color(0xFFC5D0F3),
        micStroke = Color(0xFF2A364E),
        avatarPrimary = Color(0xFFA5C8EC),
        avatarSecondary = Color(0xFFDCE6FA),
        avatarBlush = Color(0xFFF6C1CC),
        avatarEye = Color(0xFF244D6C)
    )

    val ClearBreath = MiriaCharacterPalette(
        id = "clear_breath",
        name = "Clear Breath",
        bgTop = Color(0xFFBFD2F1),
        bgMid = Color(0xFFD4E1F6),
        bgLower = Color(0xFFEAF0FA),
        tileColor = Color(0xFFBFD2F1),
        accentPill = Color(0xFFB1C7ED),
        micGlow = Color(0xFFBFD2F1),
        micStroke = Color(0xFF24344D),
        avatarPrimary = Color(0xFFA9C3EC),
        avatarSecondary = Color(0xFFE0EAFA),
        avatarBlush = Color(0xFFF3C5CE),
        avatarEye = Color(0xFF235262)
    )

    val NoonNap = MiriaCharacterPalette(
        id = "noon_nap",
        name = "Noon Nap",
        bgTop = Color(0xFFEAB7E2),
        bgMid = Color(0xFFF0B2DA),
        bgLower = Color(0xFFFADDE2),
        tileColor = Color(0xFFEDB9CE),
        accentPill = Color(0xFFE5B5D8),
        micGlow = Color(0xFFE8BBE2),
        micStroke = Color(0xFF481149),
        avatarPrimary = Color(0xFFECAFC8),
        avatarSecondary = Color(0xFFFCE2EC),
        avatarBlush = Color(0xFFF5A9C1),
        avatarEye = Color(0xFF56346C)
    )

    val Mocha = MiriaCharacterPalette(
        id = "mocha",
        name = "Mocha",
        bgTop = Color(0xFFF9C79B),
        bgMid = Color(0xFFF3B687),
        bgLower = Color(0xFFFCE8CA),
        tileColor = Color(0xFFC59C8A),
        accentPill = Color(0xFFD9B6A4),
        micGlow = Color(0xFFF2C6A1),
        micStroke = Color(0xFF3F3617),
        avatarPrimary = Color(0xFFC9A08C),
        avatarSecondary = Color(0xFFF3E0D4),
        avatarBlush = Color(0xFFF0B5A5),
        avatarEye = Color(0xFF4D3426)
    )

    val CallPink = MiriaCharacterPalette(
        id = "call_pink",
        name = "Call Pink",
        bgTop = Color(0xFFF4ACE0),
        bgMid = Color(0xFFFACDE8),
        bgLower = Color(0xFFFCE5F2),
        tileColor = Color(0xFFF4ACE0),
        accentPill = Color(0xFFF5B7DF),
        micGlow = Color(0xFFF5799C),
        micStroke = Color(0xFF481149),
        avatarPrimary = Color(0xFFF0B3DA),
        avatarSecondary = Color(0xFFFCE0F0),
        avatarBlush = Color(0xFFF5A3BC),
        avatarEye = Color(0xFF5A3378)
    )

    val SummaryLavender = MiriaCharacterPalette(
        id = "summary_lavender",
        name = "Milky Way",
        bgTop = Color(0xFFB3B0E8),
        bgMid = Color(0xFFC7C5F0),
        bgLower = Color(0xFFE6E4F7),
        tileColor = Color(0xFFB9B2E5),
        accentPill = Color(0xFFB9B2E5),
        micGlow = Color(0xFFB9B2E5),
        micStroke = Color(0xFF2B254A),
        avatarPrimary = Color(0xFFC5C1EC),
        avatarSecondary = Color(0xFFECEAF9),
        avatarBlush = Color(0xFFF0C2D2),
        avatarEye = Color(0xFF433C75)
    )

    val PickerOrder = listOf(
        Sprout,
        Lemon,
        DawnMist,
        ClearBreath,
        NoonNap,
        Mocha
    )
}

val LocalMiriaPalette = staticCompositionLocalOf { MiriaPalettes.DawnMist }

val MiriaTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.015).em,
        color = MiriaColors.BodyDark
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.015).em,
        color = MiriaColors.FocusedReply
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.01).em,
        color = MiriaColors.DrawerRow
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.015).em,
        color = MiriaColors.BodyText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.01).em,
        color = MiriaColors.SecondaryText
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = (-0.01).em,
        color = MiriaColors.SecondaryText
    )
)

private val MiriaLightColorScheme = lightColorScheme(
    primary = MiriaPalettes.DawnMist.accentPill,
    background = Color.White,
    surface = Color.White,
    onBackground = MiriaColors.BodyDark,
    onSurface = MiriaColors.BodyDark
)

@Composable
fun MiriaTheme(
    palette: MiriaCharacterPalette = MiriaPalettes.DawnMist,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalMiriaPalette provides palette) {
        MaterialTheme(
            colorScheme = MiriaLightColorScheme,
            typography = MiriaTypography,
            content = content
        )
    }
}
