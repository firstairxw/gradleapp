package com.custom.dialer

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            DialerTheme {
                InCallScreen(onFinish = { finish() })
            }
        }
    }
}

@Composable
fun InCallScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val state by CallManager.callState.collectAsState()
    var showDtmfPad by remember { mutableStateOf(false) }
    var showQuickReplySheet by remember { mutableStateOf(false) }
    var dtmfBuffer by remember { mutableStateOf("") }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    val resolvedName = remember(state.number, state.callerName) {
        state.callerName ?: DataRepository.resolveContactName(context, state.number)
    }

    LaunchedEffect(state.hasCall, state.state) {
        if (!state.hasCall && state.state == Call.STATE_DISCONNECTED) {
            delay(650)
            onFinish()
        }
    }

    LaunchedEffect(state.state, state.connectTimeMillis) {
        while (state.state == Call.STATE_ACTIVE && state.connectTimeMillis > 0L) {
            elapsedSeconds = (System.currentTimeMillis() - state.connectTimeMillis) / 1000L
            delay(1000)
        }
    }

    val statusText = when (state.state) {
        Call.STATE_RINGING -> "Incoming call"
        Call.STATE_DIALING, Call.STATE_CONNECTING -> "Dialing..."
        Call.STATE_HOLDING -> "On hold"
        Call.STATE_ACTIVE -> formatDuration(elapsedSeconds)
        Call.STATE_DISCONNECTED -> "Call ended"
        else -> "Connecting..."
    }

    val callBackdrop = rememberLayerBackdrop {
        drawRect(MatteBlack)
        drawContent()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Pure Matte Black backdrop source (incall_color_primary = #FF000000)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .layerBackdrop(callBackdrop)
        )

        // Exact Phone_40.01.63.apk single_call_info (res/TK.xml) + call_button_fragment (res/0S1.xml) layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp), // call_margin = 22.3dp
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Caller Banner (res/TK.xml: 34sp name, 17sp number/state, 34dp Message pill)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 76.dp)
            ) {
                Text(
                    text = if (showDtmfPad && dtmfBuffer.isNotEmpty()) dtmfBuffer else (resolvedName ?: state.number),
                    color = TextPrimary, // incall_call_banner_text_color (#FFFFFFFF)
                    fontSize = 34.sp,    // call_info_name_text_size = 34.0sp
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (resolvedName != null && (!showDtmfPad || dtmfBuffer.isEmpty())) {
                    Text(
                        text = state.number,
                        color = TextPrimary.copy(alpha = 0.85f),
                        fontSize = 17.sp, // call_info_label_number_text_size = 17.0sp
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                Text(
                    text = statusText,
                    color = if (state.state == Call.STATE_ACTIVE) HyperGreen else Color(0xCCFFFFFF), // incall_call_desp_text_color
                    fontSize = 17.sp, // call_info_label_state_text_size = 17.0sp
                    modifier = Modifier.padding(top = 6.dp)
                )

                // Exact callCardMessageReject pill from res/TK.xml (height = 34.0dp, #59101010)
                if (state.state == Call.STATE_RINGING) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(InCallBtnDark)
                            .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable { showQuickReplySheet = true }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Message,
                            contentDescription = "Message",
                            tint = InCallBtnText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Message",
                            color = InCallBtnText, // #CCFFFFFF
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            // Middle: Either HyperOS 4 Dialpad (res/Ck.xml: 32.8sp / 9.5dp) OR 3x2 Tools Grid (res/2T.xml: 68dp circles, 36.4dp spacing)
            if (state.state != Call.STATE_RINGING) {
                if (showDtmfPad) {
                    HyperInCallDtmfPad(
                        onDigit = { ch ->
                            dtmfBuffer += ch
                            CallManager.playDtmf(ch)
                        }
                    )
                } else {
                    // Exact call_tools_fragment (res/2T.xml) 3x2 Grid: 68dp circles, 36.4dp vertical spacing
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(36.dp) // call_tools_vertical_spacing = 36.4dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HyperOvalToolButton(
                                backdrop = callBackdrop,
                                icon = Icons.Default.Add,
                                label = "Add call",
                                active = false,
                                onClick = {
                                    val intent = Intent(context, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                            HyperOvalToolButton(
                                backdrop = callBackdrop,
                                icon = Icons.Default.Pause,
                                label = "Hold",
                                active = state.isHold,
                                onClick = { CallManager.toggleHold() }
                            )
                            HyperOvalToolButton(
                                backdrop = callBackdrop,
                                icon = Icons.Default.Person,
                                label = "Contacts",
                                active = false,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HyperOvalToolButton(
                                backdrop = callBackdrop,
                                icon = if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                label = "Mute",
                                active = state.isMuted,
                                onClick = { CallManager.toggleMute() }
                            )
                            HyperOvalToolButton(
                                backdrop = callBackdrop,
                                icon = Icons.Default.PauseCircleOutline,
                                label = "Record",
                                active = false,
                                onClick = { }
                            )
                            HyperOvalToolButton(
                                backdrop = callBackdrop,
                                icon = Icons.Default.NoteAlt,
                                label = "Note",
                                active = false,
                                onClick = { }
                            )
                        }
                    }
                }
            }

            // Bottom Action Area:
            // Incoming -> Exact answer_oper_view (res/jX.xml) Dual 76dp Swipe-Up Circles (Reject #FA382E | Answer #1DCD3A)
            // Ongoing  -> Exact call_button_fragment (res/0S1.xml) 3-Button Row (Speaker | 68dp Red End | Dialpad/Hide)
            if (state.state == Call.STATE_RINGING) {
                HyperIncomingDualCircles(
                    backdrop = callBackdrop,
                    onReject = { CallManager.rejectOrDisconnect() },
                    onAnswer = { CallManager.answer() },
                    modifier = Modifier.padding(bottom = 60.dp) // incoming_operate_btn_margin_bottom = 60.0dp
                )
            } else {
                // Exact call_button_fragment (res/0S1.xml): audioButton | endButton | toolButton
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 60.dp), // call_button_padding_bottom = 60.0dp
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Speaker (audioButton)
                    HyperBottomOvalButton(
                        backdrop = callBackdrop,
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Speaker",
                        active = state.isSpeakerOn,
                        onClick = { CallManager.toggleSpeaker(context) }
                    )

                    // Center: End Call (endButton - #FA382E, 68dp)
                    Box(
                        modifier = Modifier
                            .size(68.dp) // call_oval_item_size = 68.0dp
                            .clip(CircleShape)
                            .background(HyperRed) // #FFFA382E
                            .clickable { CallManager.rejectOrDisconnect() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "Hang up",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // Right: Dialpad / Hide Dialpad (toolButton)
                    HyperBottomOvalButton(
                        backdrop = callBackdrop,
                        icon = if (showDtmfPad) Icons.Default.KeyboardArrowDown else Icons.Default.Dialpad,
                        contentDescription = "Dialpad",
                        active = showDtmfPad,
                        onClick = { showDtmfPad = !showDtmfPad }
                    )
                }
            }
        }

        // HyperOS 4 Quick Reply Bottom Sheet
        AnimatedVisibility(
            visible = showQuickReplySheet && state.state == Call.STATE_RINGING,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val replies = listOf(
                "Can't talk right now, I'll call you back.",
                "Leave at the door",
                "Leave at the reception",
                "Leave in the parcel locker"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xFF1A1A1D))
                    .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reply with message", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { showQuickReplySheet = false }
                    )
                }
                replies.forEach { msg ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF262629))
                            .clickable {
                                showQuickReplySheet = false
                                CallManager.rejectOrDisconnect()
                                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${state.number}")).apply {
                                    putExtra("sms_body", msg)
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                runCatching { context.startActivity(smsIntent) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(msg, color = TextPrimary, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

/**
 * Exact Phone_40.01.63.apk Incoming Call Dual-Circle Control (res/jX.xml + res/W5.xml + res/pA.xml):
 * Two 76.0dp circular buttons (Decline #FA382E on left, Answer #1DCD3A with exact ic_answer vector on right).
 * Supports both single tap and Xiaomi's upward swipe gesture!
 */
@Composable
fun HyperIncomingDualCircles(
    backdrop: Backdrop,
    onReject: () -> Unit,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: 76dp Reject Circle (incoming_reject_color_n = #FFFA382E)
        SwipeOrTapCallCircle(
            backdrop = backdrop,
            fillColor = HyperRed,
            label = "Decline",
            onTrigger = onReject
        ) {
            Icon(
                imageVector = Icons.Default.CallEnd,
                contentDescription = "Decline",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }

        // Right: 76dp Answer Circle (focus_answer_color = #FF1DCD3A + exact res/Yz.xml ic_answer path)
        SwipeOrTapCallCircle(
            backdrop = backdrop,
            fillColor = HyperAnswerGreen,
            label = "Answer",
            onTrigger = onAnswer
        ) {
            Canvas(modifier = Modifier.size(46.dp)) {
                val handsetPath = PathParser().parsePathString(
                    "M42.278,58.227C42.277,58.228 42.277,58.228 42.276,58.228C42.225,58.177 42.174,58.125 42.123,58.074C42.071,58.023 42.02,57.972 41.968,57.92C41.968,57.92 41.969,57.919 41.969,57.919C36.812,52.694 33.636,47.943 32.043,44.357L32.078,44.297C30.082,39.623 28.922,35.275 32.134,32.768C33.805,31.554 36.156,30.026 36.28,30.15L36.885,30.086C37.324,29.986 37.782,30.137 38.075,30.478C38.191,30.557 38.285,30.663 38.349,30.788L38.438,30.907L44.044,41.02L39.628,46.122C41.045,49.06 43.557,51.919 45.897,54.299C48.278,56.64 51.137,59.151 54.074,60.568L59.176,56.153L69.29,61.758L69.409,61.848C69.533,61.911 69.64,62.006 69.718,62.121C70.06,62.414 70.21,62.872 70.11,63.311L70.046,63.917C70.17,64.04 68.642,66.391 67.429,68.062C64.921,71.274 60.573,70.115 55.899,68.118L55.839,68.153C52.254,66.561 47.503,63.384 42.278,58.227L42.278,58.227Z"
                ).toPath()
                scale(size.width / 100f, size.height / 100f, pivot = Offset.Zero) {
                    drawPath(handsetPath, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun SwipeOrTapCallCircle(
    backdrop: Backdrop,
    fillColor: Color,
    label: String,
    onTrigger: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxSwipePx = with(density) { 90.dp.toPx() }
    val offsetY = remember { Animatable(0f) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = Icons.Default.KeyboardArrowUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier
                .size(18.dp)
                .padding(bottom = 2.dp)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .size(76.dp) // incoming_button_size = 76.0dp
                .realLiquidGlassCircle(
                    backdrop = backdrop,
                    blurRadius = 14.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = 28.dp,
                    surfaceTint = fillColor.copy(alpha = 0.85f)
                )
                .background(fillColor.copy(alpha = 0.88f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTrigger()
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (offsetY.value <= -maxSwipePx * 0.55f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTrigger()
                            } else {
                                scope.launch {
                                    offsetY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 420f))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 420f))
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            scope.launch {
                                val next = (offsetY.value + dragAmount).coerceIn(-maxSwipePx, 0f)
                                offsetY.snapTo(next)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            color = InCallBtnText, // #CCFFFFFF
            fontSize = 13.sp
        )
    }
}

/**
 * Exact CallOvalImageButton from call_oval_hyper_view (res/zM.xml):
 * 68.0dp circular Liquid Glass button with oibGlassEnabled="true".
 */
@Composable
fun HyperOvalToolButton(
    backdrop: Backdrop,
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "ovalScale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(68.dp) // call_oval_item_size = 68.0dp
                .scale(scale)
                .realLiquidGlassCircle(
                    backdrop = backdrop,
                    blurRadius = 14.dp,
                    refractionHeight = 14.dp,
                    refractionAmount = 26.dp,
                    surfaceTint = when {
                        active -> HyperBlue
                        pressed -> InCallBtnDarkPressed
                        else -> InCallBtnDark // #59101010
                    }
                )
                .border(
                    width = 0.8.dp,
                    color = if (active) HyperBlueLight else Color.White.copy(alpha = 0.14f),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(27.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = InCallBtnText, // incall_action_button_text_color = #CCFFFFFF
            fontSize = 12.5.sp
        )
    }
}

@Composable
fun HyperBottomOvalButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(68.dp) // call_oval_item_size = 68.0dp
            .realLiquidGlassCircle(
                backdrop = backdrop,
                blurRadius = 14.dp,
                refractionHeight = 14.dp,
                refractionAmount = 26.dp,
                surfaceTint = if (active) HyperBlue else InCallBtnDark
            )
            .border(
                width = 0.8.dp,
                color = if (active) HyperBlueLight else Color.White.copy(alpha = 0.14f),
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun HyperInCallDtmfPad(onDigit: (Char) -> Unit) {
    val rows = listOf(
        listOf('1' to "∞", '2' to "ABC", '3' to "DEF"),
        listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
        listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
        listOf('*' to "", '0' to "+", '#' to "")
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { (ch, sub) ->
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(InCallDialpadPressed) // #1AFFFFFF
                            .clickable { onDigit(ch) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = ch.toString(),
                                color = TextPrimary,
                                fontSize = 33.sp, // dialpad_button_top_text_size = 32.8dp
                                fontWeight = FontWeight.Normal,
                                lineHeight = 34.sp
                            )
                            if (sub.isNotEmpty()) {
                                Text(
                                    text = sub,
                                    color = TextSecondary,
                                    fontSize = 9.5.sp, // dialpad_button_bottom_text_size = 9.5dp
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
