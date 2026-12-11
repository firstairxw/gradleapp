package com.custom.dialer

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Exact HyperOS 4 (Phone_40.01.63.apk) Extracted Design Tokens
val MatteBlack = Color(0xFF000000)                  // incall_color_primary
val SurfaceDark = Color(0xFF161618)                 // Dark card base
val SearchFieldBg = Color(0xFF1C1C1E)               // Search capsule
val AvatarBg = Color(0xFF2C2C2E)                    // list_item_bg_color

val HyperGreen = Color(0xFF1DCD3A)                  // focus_answer_color / focus_answer_color_dark
val HyperRed = Color(0xFFFA382E)                    // focus_reject_color / incoming_reject_color_n
val HyperRedPressed = Color(0xFFE00016)             // incoming_reject_color_p
val HyperBlue = Color(0xFF277AF7)                   // incall_select_default_sim_text_color / relay_incall_mute_on_color_dark
val HyperBlueLight = Color(0xFF4788FF)              // speaker_icon_on_dark

val InCallBtnDark = Color(0x59101010)               // incall_action_button_color_dark
val InCallBtnDarkPressed = Color(0x70101010)        // incall_action_button_color_dark_pressed
val InCallBtnText = Color(0xCCFFFFFF)               // incall_action_button_text_color
val InCallDialpadPressed = Color(0x1AFFFFFF)        // bg_incall_dialpad_button_color_p

val TextPrimary = Color(0xFFFFFFFF)                 // incall_caller_name_color
val TextSecondary = Color(0x99FFFFFF)               // incall_caller_info_color
val TextTertiary = Color(0x66FFFFFF)                // incall_bubble_duration_color

private val MatteDarkColors = darkColorScheme(
    primary = HyperGreen,
    secondary = HyperBlue,
    background = MatteBlack,
    surface = SurfaceDark,
    onPrimary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun DialerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MatteDarkColors,
        content = content
    )
}
