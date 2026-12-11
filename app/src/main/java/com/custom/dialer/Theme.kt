package com.custom.dialer

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Exact HyperOS 4 Extracted Dark-Mode Color Tokens
// Sources: Contacts and dialer_18.30.00.73.apk (com.android.contacts) & Phone_40.01.63.apk (com.android.incallui)
val MatteBlack = Color(0xFF000000)                  // list_item_bg_normal / incall_color_primary
val DialerPadSurface = Color(0xFF242424)            // dialer_open_color (dark)
val SurfaceDark = Color(0xFF161618)                 // Dark subtle overlay
val SearchFieldBg = Color(0xFF1C1C1E)               // Search pill background
val AvatarBg = Color(0xFF1F1F1F)                    // vector_bg_major_color0..7 (dark)
val ContactAvatarBg = Color(0xFF343434)             // contact_photo_view_color0 (dark)
val ListItemPressed = Color(0x26FFFFFF)             // contact_list_item_bg_p (dark)

val HyperGreen = Color(0xFF28D244)                  // dialer_and_contacts_fab_color (dark)
val HyperGreenPressed = Color(0xFF25C13F)           // dialer_accent_color_pressed (dark)
val HyperAnswerGreen = Color(0xFF1DCD3A)            // focus_answer_color_dark (Phone_40.01.63)
val HyperRed = Color(0xFFFA382E)                    // missed_call_text / focus_reject_color
val HyperRedPressed = Color(0xFFE00016)             // incoming_reject_color_p
val HyperBlue = Color(0xFF277AF7)                   // relay_incall_mute_on_color_dark
val HyperBlueLight = Color(0xFF4788FF)              // speaker_icon_on_dark

val DialerDigitColor = Color(0xE6FFFFFF)            // dialer_item_number_color (dark)
val DialerLetterColor = Color(0x80FFFFFF)           // dialer_item_letter_color subtle dark
val NavTabActive = Color(0xF2FFFFFF)                // miuix_navigator_bottom_tab_dark
val NavTabInactive = Color(0x80FFFFFF)              // miuix_navigator_bottom_tab_unchecked_dark
val NavGradientBottom = Color(0xF5000000)           // nav_gradient_bg_color (dark)
val NavGradientMid = Color(0xCC000000)              // nav_gradient_bg_center_color (dark)

val InCallBtnDark = Color(0x59101010)               // incall_action_button_color_dark
val InCallBtnDarkPressed = Color(0x70101010)        // incall_action_button_color_dark_pressed
val InCallBtnText = Color(0xCCFFFFFF)               // incall_action_button_text_color
val InCallDialpadPressed = Color(0x1AFFFFFF)        // bg_incall_dialpad_button_color_p

val TextPrimary = Color(0xFFFFFFFF)                 // v5_list_text_color_light (dark)
val TextSecondary = Color(0x80FFFFFF)               // detail_call_log_dialer_number_color (dark)
val TextTertiary = Color(0x66FFFFFF)                // dialer_digits_location_text_color (dark)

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
