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
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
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
        // Pure Matte Black HyperOS 4 Call Canvas (incall_color_primary = #FF000000)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .layerBackdrop(callBackdrop)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Caller Info Block (HyperOS 4: 72dp avatar, 28.7sp caller name, #99FFFFFF subtitle)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 36.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(AvatarBg)
                        .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (resolvedName ?: state.number).firstOrNull()?.uppercase() ?: "#",
                        color = TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (showDtmfPad && dtmfBuffer.isNotEmpty()) dtmfBuffer else (resolvedName ?: state.number),
                    color = TextPrimary,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (resolvedName != null && (!showDtmfPad || dtmfBuffer.isEmpty())) {
                    Text(
                        text = state.number,
                        color = TextSecondary,
                        fontSize = 15.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Text(
                    text = statusText,
                    color = if (state.state == Call.STATE_ACTIVE) HyperGreen else TextSecondary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Middle: Either HyperOS 4 In-Call DTMF Dialpad (34dp / 9.5dp) OR 3x2 Circular Action Grid
            if (state.state != Call.STATE_RINGING) {
                if (showDtmfPad) {
                    HyperInCallDtmfPad(
                        onDigit = { ch ->
                            dtmfBuffer += ch
                            CallManager.playDtmf(ch)
                        }
                    )
                } else {
                    // Authentic HyperOS 4 3x2 Circular 68dp Action Grid
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            HyperInCallActionButton(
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
                            HyperInCallActionButton(
                                icon = Icons.Default.Pause,
                                label = "Hold",
                                active = state.isHold,
                                onClick = { CallManager.toggleHold() }
                            )
                            HyperInCallActionButton(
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
                            HyperInCallActionButton(
                                icon = if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                label = "Mute",
                                active = state.isMuted,
                                onClick = { CallManager.toggleMute() }
                            )
                            HyperInCallActionButton(
                                icon = Icons.Default.Dialpad,
                                label = "Dialpad",
                                active = showDtmfPad,
                                onClick = { showDtmfPad = true }
                            )
                            HyperInCallActionButton(
                                icon = Icons.AutoMirrored.Filled.VolumeUp,
                                label = "Speaker",
                                active = state.isSpeakerOn,
                                onClick = { CallManager.toggleSpeaker(context) }
                            )
                        }
                    }
                }
            }

            // Bottom Action Row: Incoming (Quick Reply + Decline + Liquid Slide to Answer) vs Ongoing (Hang Up / Hide Dialpad)
            if (state.state == Call.STATE_RINGING) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // HyperOS 4 "Reply with message" Pill
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SurfaceDark)
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable { showQuickReplySheet = true }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Message,
                                contentDescription = "Reply with message",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Message", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }

                        // HyperOS 4 Decline Pill (#FA382E)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(HyperRed.copy(alpha = 0.22f))
                                .border(0.8.dp, HyperRed.copy(alpha = 0.55f), CircleShape)
                                .clickable { CallManager.rejectOrDisconnect() }
                                .padding(horizontal = 22.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallEnd,
                                contentDescription = "Decline",
                                tint = HyperRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Decline", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // Liquid Glass Slide-to-Answer Track (#1DCD3A)
                    LiquidSlideToAnswer(
                        backdrop = callBackdrop,
                        onAnswer = { CallManager.answer() }
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Spacer(modifier = Modifier.size(68.dp))

                    // HyperOS 4 68dp Hangup Button (#FA382E)
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(HyperRed)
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

                    if (showDtmfPad) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable { showDtmfPad = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Hide", color = TextSecondary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(68.dp))
                    }
                }
            }
        }

        // HyperOS 4 Quick Reply Bottom Sheet (exact quick replies extracted from Phone_40.01.63.apk)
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

@Composable
fun HyperInCallActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(if (active) HyperBlue else Color(0xFF1E1E21))
                .border(
                    width = 0.8.dp,
                    color = if (active) HyperBlueLight else Color.White.copy(alpha = 0.12f),
                    shape = CircleShape
                )
                .clickable { onClick() },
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
            color = InCallBtnText,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
fun HyperInCallDtmfPad(onDigit: (Char) -> Unit) {
    val rows = listOf(
        listOf('1' to "", '2' to "ABC", '3' to "DEF"),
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
                            .background(InCallDialpadPressed)
                            .clickable { onDigit(ch) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = ch.toString(),
                                color = TextPrimary,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Normal,
                                lineHeight = 32.sp
                            )
                            if (sub.isNotEmpty()) {
                                Text(
                                    text = sub,
                                    color = TextSecondary,
                                    fontSize = 9.5.sp,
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

@Composable
fun LiquidSlideToAnswer(
    backdrop: Backdrop,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val thumbSizeDp = 64.dp
    val trackPaddingDp = 6.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val trackPaddingPx = with(density) { trackPaddingDp.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val offsetX = remember { Animatable(0f) }
    var answered by remember { mutableStateOf(false) }

    val maxDragPx = (trackWidthPx - thumbSizePx - trackPaddingPx * 2f).coerceAtLeast(1f)
    val progress = (offsetX.value / maxDragPx).coerceIn(0f, 1f)

    val shimmerTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerShift by shimmerTransition.animateFloat(
        initialValue = -200f,
        targetValue = 720f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .realLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                blurRadius = 16.dp,
                refractionHeight = 16.dp,
                refractionAmount = 32.dp,
                surfaceTint = Color(0xCC1C1C1E)
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(trackPaddingDp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(1f - (progress * 1.4f).coerceIn(0f, 1f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "slide to answer",
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.45f),
                            Color.White,
                            Color.White.copy(alpha = 0.45f)
                        ),
                        start = Offset(shimmerShift, 0f),
                        end = Offset(shimmerShift + 180f, 0f)
                    )
                ),
                modifier = Modifier.padding(start = 28.dp)
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(HyperGreen)
                .pointerInput(maxDragPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (!answered) {
                                if (offsetX.value >= maxDragPx * 0.78f) {
                                    answered = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch {
                                        offsetX.animateTo(maxDragPx, spring(stiffness = 600f))
                                        onAnswer()
                                    }
                                } else {
                                    scope.launch {
                                        offsetX.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.65f, stiffness = 420f)
                                        )
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            if (!answered) {
                                scope.launch {
                                    offsetX.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 420f))
                                }
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            if (!answered) {
                                scope.launch {
                                    val target = (offsetX.value + dragAmount).coerceIn(0f, maxDragPx)
                                    offsetX.snapTo(target)
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(44.dp)) {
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

fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
