package com.custom.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private var initialDialNumber by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        extractDialUri(intent)

        setContent {
            DialerTheme {
                MainDialerApp(
                    initialNumber = initialDialNumber,
                    onConsumeInitialNumber = { initialDialNumber = "" }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractDialUri(intent)
    }

    private fun extractDialUri(intent: Intent?) {
        if (intent?.data?.scheme == "tel") {
            initialDialNumber = intent.data?.schemeSpecificPart ?: ""
        }
    }
}

@Composable
fun MainDialerApp(
    initialNumber: String,
    onConsumeInitialNumber: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Recents, 1 = Contacts
    var showKeypad by remember { mutableStateOf(true) }
    var dialedNumber by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var isDefaultDialer by remember { mutableStateOf(checkIsDefaultDialer(context)) }
    var bannerDismissed by remember { mutableStateOf(false) }
    var callLogs by remember { mutableStateOf<List<CallLogEntry>>(emptyList()) }
    var contacts by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }

    val requiredPermissions = arrayOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.ANSWER_PHONE_CALLS
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        callLogs = DataRepository.loadCallLogs(context)
        contacts = DataRepository.loadContacts(context)
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultDialer = checkIsDefaultDialer(context)
    }

    LaunchedEffect(initialNumber) {
        if (initialNumber.isNotEmpty()) {
            dialedNumber = initialNumber
            selectedTab = 0
            showKeypad = true
            onConsumeInitialNumber()
        }
    }

    LaunchedEffect(Unit) {
        val missing = requiredPermissions.any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            permissionLauncher.launch(requiredPermissions)
        } else {
            callLogs = DataRepository.loadCallLogs(context)
            contacts = DataRepository.loadContacts(context)
        }
    }

    val contentBackdrop = rememberLayerBackdrop {
        drawRect(MatteBlack)
        drawContent()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        // LAYER 1 (BACKDROP SOURCE): Pure Matte Black + Scrollable Lists ONLY.
        // Strictly no drawBackdrop() calls inside this subtree so RenderThread never hits a cyclic layer draw!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .layerBackdrop(contentBackdrop)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            val activeFilter = if (dialedNumber.isNotEmpty() && showKeypad) dialedNumber else searchQuery
            if (selectedTab == 0) {
                HyperRecentsList(
                    backdrop = contentBackdrop,
                    logs = callLogs,
                    filter = activeFilter,
                    extraTopPadding = 112.dp,
                    extraBottomPadding = if (showKeypad) 425.dp else 110.dp,
                    onCall = { CallManager.placeCall(context, it) },
                    onMessage = { num ->
                        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$num"))
                        runCatching { context.startActivity(intent) }
                    }
                )
            } else {
                HyperContactsList(
                    backdrop = contentBackdrop,
                    contacts = contacts,
                    filter = activeFilter,
                    extraTopPadding = 112.dp,
                    extraBottomPadding = if (showKeypad) 425.dp else 110.dp,
                    onCall = { CallManager.placeCall(context, it) }
                )
            }
        }

        // LAYER 2A (SIBLING TOP BAR + GLASS SEARCH PILL): Safely samples contentBackdrop from outside!
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MatteBlack,
                            MatteBlack.copy(alpha = 0.88f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectedTab == 0) "Recents" else "Contacts",
                    color = TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isDefaultDialer && !bannerDismissed) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(HyperGreen.copy(alpha = 0.18f))
                                .border(0.8.dp, HyperGreen.copy(alpha = 0.5f), CircleShape)
                                .clickable { requestDefaultDialerRole(context, roleLauncher) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Set Default", color = HyperGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(SearchFieldBg)
                            .clickable {
                                callLogs = DataRepository.loadCallLogs(context)
                                contacts = DataRepository.loadContacts(context)
                                if (!isDefaultDialer) bannerDismissed = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Glass Search Pill (sibling above contentBackdrop -> refracts scrolling rows cleanly!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .realLiquidGlass(
                        backdrop = contentBackdrop,
                        shape = CircleShape,
                        blurRadius = 14.dp,
                        refractionHeight = 14.dp,
                        refractionAmount = 24.dp,
                        surfaceTint = Color(0xCC1C1C20),
                        disableShadow = true
                    )
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Search contacts & numbers", color = TextSecondary, fontSize = 14.5.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.5.sp),
                        cursorBrush = SolidColor(HyperGreen),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        // LAYER 2: Floating HyperOS 4 Glass Dialpad Card
        AnimatedVisibility(
            visible = showKeypad,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = 86.dp)
        ) {
            HyperFloatingKeypadCard(
                backdrop = contentBackdrop,
                number = dialedNumber,
                onNumberChange = { dialedNumber = it },
                onCall = { num ->
                    if (num.isNotBlank()) {
                        CallManager.placeCall(context, num)
                    } else if (callLogs.isNotEmpty()) {
                        dialedNumber = callLogs.first().number
                    }
                },
                onAddContact = { num ->
                    val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                        type = ContactsContract.RawContacts.CONTENT_TYPE
                        putExtra(ContactsContract.Intents.Insert.PHONE, num)
                    }
                    runCatching { context.startActivity(intent) }
                }
            )
        }

        // LAYER 3: Slidable 2-Tab Liquid Glass Pill + Circular Keypad Button
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SlidableLiquidTabPill(
                backdrop = contentBackdrop,
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    selectedTab = tab
                    if (tab == 0) callLogs = DataRepository.loadCallLogs(context)
                    if (tab == 1) contacts = DataRepository.loadContacts(context)
                },
                modifier = Modifier.weight(1f)
            )

            val haptic = LocalHapticFeedback.current
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .realLiquidGlassCircle(
                        backdrop = contentBackdrop,
                        blurRadius = 16.dp,
                        refractionHeight = 18.dp,
                        refractionAmount = 34.dp,
                        surfaceTint = if (showKeypad) Color(0xCC2C2C32) else Color(0xB818181C)
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f))
                        ),
                        shape = CircleShape
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showKeypad = !showKeypad
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (showKeypad) Icons.Default.KeyboardArrowDown else Icons.Default.Dialpad,
                    contentDescription = "Toggle Keypad",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun SlidableLiquidTabPill(
    backdrop: Backdrop,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val paddingDp = 5.dp
    val paddingPx = with(density) { paddingDp.toPx() }

    var pillWidthPx by remember { mutableFloatStateOf(0f) }
    val tabWidthPx = ((pillWidthPx - paddingPx * 2f) / 2f).coerceAtLeast(1f)

    val thumbOffsetX = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "thumbScale"
    )

    LaunchedEffect(selectedTab, tabWidthPx) {
        if (!isDragging && pillWidthPx > 0f) {
            thumbOffsetX.animateTo(
                targetValue = selectedTab * tabWidthPx,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
            )
        }
    }

    Box(
        modifier = modifier
            .height(62.dp)
            .onSizeChanged { pillWidthPx = it.width.toFloat() }
            .realLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                blurRadius = 16.dp,
                refractionHeight = 18.dp,
                refractionAmount = 34.dp,
                surfaceTint = Color(0xB816161A)
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                ),
                shape = CircleShape
            )
            .pointerInput(tabWidthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        val targetTab = if (thumbOffsetX.value >= tabWidthPx * 0.5f) 1 else 0
                        if (targetTab != selectedTab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(targetTab)
                        }
                        scope.launch {
                            thumbOffsetX.animateTo(
                                targetValue = targetTab * tabWidthPx,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                            )
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        scope.launch {
                            thumbOffsetX.animateTo(
                                targetValue = selectedTab * tabWidthPx,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f)
                            )
                        }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        scope.launch {
                            val clamped = (thumbOffsetX.value + dragAmount).coerceIn(0f, tabWidthPx)
                            thumbOffsetX.snapTo(clamped)
                        }
                    }
                )
            }
            .padding(paddingDp)
    ) {
        if (pillWidthPx > 0f) {
            val thumbWidthDp = with(density) { tabWidthPx.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX.value.roundToInt(), 0) }
                    .width(thumbWidthDp)
                    .fillMaxHeight()
                    .scale(thumbScale)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDragging) 0.34f else 0.24f),
                                Color.White.copy(alpha = if (isDragging) 0.18f else 0.12f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.65f),
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.35f)
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple(0, "Recents", Icons.Default.Schedule),
                Triple(1, "Contacts", Icons.Default.People)
            )
            tabs.forEach { (idx, label, icon) ->
                val active = if (isDragging) {
                    (idx == 0 && thumbOffsetX.value < tabWidthPx * 0.5f) ||
                            (idx == 1 && thumbOffsetX.value >= tabWidthPx * 0.5f)
                } else {
                    selectedTab == idx
                }
                val color by animateColorAsState(
                    targetValue = if (active) Color.White else TextSecondary,
                    label = "tabLabelColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (selectedTab != idx) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(idx)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = color,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = color,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HyperFloatingKeypadCard(
    backdrop: Backdrop,
    number: String,
    onNumberChange: (String) -> Unit,
    onCall: (String) -> Unit,
    onAddContact: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val keys = listOf(
        listOf("1" to "∞", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("*" to "", "0" to "+", "#" to "")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .realLiquidGlass(
                backdrop = backdrop,
                shape = RoundedCornerShape(32.dp),
                blurRadius = 18.dp,
                refractionHeight = 16.dp,
                refractionAmount = 30.dp,
                surfaceTint = Color(0xDC18181C)
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .padding(top = 14.dp, bottom = 18.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (number.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp, start = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(HyperBlue.copy(alpha = 0.18f))
                        .clickable { onAddContact(number) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Add Contact",
                        tint = HyperBlueLight,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Text(
                    text = number,
                    color = TextPrimary,
                    fontSize = if (number.length > 13) 24.sp else 30.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.size(34.dp))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { (digit, sub) ->
                        HyperDialKey(
                            digit = digit,
                            letters = sub,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNumberChange(number + digit)
                            },
                            onLongClick = {
                                if (digit == "0") {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNumberChange("$number+")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF39E553), HyperGreen)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCall(number)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Call",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (number.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNumberChange(number.dropLast(1))
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNumberChange("")
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Delete",
                            tint = TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HyperDialKey(
    digit: String,
    letters: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 550f),
        label = "keyScale"
    )

    Box(
        modifier = modifier
            .height(58.dp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(if (pressed) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                color = TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 30.sp
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = letters,
                    color = TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

@Composable
fun HyperRecentsList(
    backdrop: Backdrop,
    logs: List<CallLogEntry>,
    filter: String,
    extraTopPadding: androidx.compose.ui.unit.Dp,
    extraBottomPadding: androidx.compose.ui.unit.Dp,
    onCall: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val filtered = remember(logs, filter) {
        if (filter.isBlank()) logs
        else {
            val cleanDigits = filter.filter { it.isDigit() }
            logs.filter { log ->
                (log.name?.contains(filter, ignoreCase = true) == true) ||
                        log.number.contains(filter) ||
                        (cleanDigits.isNotEmpty() && log.name != null && matchesT9(log.name, cleanDigits))
            }
        }
    }

    if (filtered.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 120.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No recent calls", color = TextSecondary, fontSize = 15.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = extraTopPadding, bottom = extraBottomPadding)
        ) {
            items(filtered, key = { it.id }) { log ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceDark)
                        .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                        .clickable { onCall(log.number) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dirIcon = when (log.type) {
                        CallLog.Calls.MISSED_TYPE -> Icons.AutoMirrored.Filled.CallMissed
                        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade
                        else -> Icons.AutoMirrored.Filled.CallReceived
                    }
                    val dirTint = when (log.type) {
                        CallLog.Calls.MISSED_TYPE -> HyperRed
                        CallLog.Calls.OUTGOING_TYPE -> HyperGreen
                        else -> HyperBlueLight
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AvatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (log.name?.takeIf { it.isNotBlank() } ?: log.number).firstOrNull()?.uppercase() ?: "#",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.name?.takeIf { it.isNotBlank() } ?: log.number,
                            color = if (log.type == CallLog.Calls.MISSED_TYPE) HyperRed else TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(dirIcon, contentDescription = null, tint = dirTint, modifier = Modifier.size(14.dp))
                            val relativeTime = DateUtils.getRelativeTimeSpanString(
                                log.date,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS
                            )
                            Text(
                                text = "${log.number} • $relativeTime",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onMessage(log.number) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Message,
                            contentDescription = "Message",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HyperContactsList(
    backdrop: Backdrop,
    contacts: List<ContactEntry>,
    filter: String,
    extraTopPadding: androidx.compose.ui.unit.Dp,
    extraBottomPadding: androidx.compose.ui.unit.Dp,
    onCall: (String) -> Unit
) {
    val filtered = remember(contacts, filter) {
        if (filter.isBlank()) contacts
        else {
            val cleanDigits = filter.filter { it.isDigit() }
            contacts.filter { contact ->
                contact.name.contains(filter, ignoreCase = true) ||
                        contact.number.contains(filter) ||
                        (cleanDigits.isNotEmpty() && matchesT9(contact.name, cleanDigits))
            }
        }
    }

    if (filtered.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 120.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No contacts found", color = TextSecondary, fontSize = 15.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = extraTopPadding, bottom = extraBottomPadding)
        ) {
            items(filtered, key = { "${it.id}_${it.number}" }) { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceDark)
                        .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                        .clickable { onCall(contact.number) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AvatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contact.name.firstOrNull()?.uppercase() ?: "#",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = contact.name,
                            color = TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = contact.number,
                            color = TextSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(HyperGreen.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call",
                            tint = HyperGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

fun checkIsDefaultDialer(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
    } else {
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        telecom.defaultDialerPackage == context.packageName
    }
}

fun requestDefaultDialerRole(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
            launcher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    } else {
        val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
            putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
        }
        launcher.launch(intent)
    }
}

fun matchesT9(name: String, digits: String): Boolean {
    val t9Map = mapOf(
        'a' to '2', 'b' to '2', 'c' to '2',
        'd' to '3', 'e' to '3', 'f' to '3',
        'g' to '4', 'h' to '4', 'i' to '4',
        'j' to '5', 'k' to '5', 'l' to '5',
        'm' to '6', 'n' to '6', 'o' to '6',
        'p' to '7', 'q' to '7', 'r' to '7', 's' to '7',
        't' to '8', 'u' to '8', 'v' to '8',
        'w' to '9', 'x' to '9', 'y' to '9', 'z' to '9'
    )
    val converted = name.lowercase().mapNotNull { t9Map[it] }.joinToString("")
    return converted.contains(digits)
}
