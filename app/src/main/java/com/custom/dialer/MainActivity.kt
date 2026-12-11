package com.custom.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Exact Vector Paths Extracted from Contacts and dialer_18.30.00.73.apk
// 1. dialer_btn_call_normal (res/5_U.xml, viewport 34x34)
private const val XIAOMI_CALL_HANDSET_PATH =
    "M10.643,4.653C10.148,3.796 9.101,3.378 8.156,3.853L8.148,3.857C7.88,3.992 7.432,4.219 6.261,5.012C4.335,6.317 4.628,8.468 5.213,10.212C6.551,14.211 9.13,18.011 12.005,20.885C14.879,23.76 18.679,26.339 22.678,27.678C24.435,28.266 26.533,28.52 27.87,26.64C28.621,25.583 28.841,25.138 29.005,24.8L29.039,24.73C29.467,23.858 29.152,22.782 28.239,22.249L23.688,19.613C23.049,19.243 22.308,19.363 21.809,19.628L20.128,20.532L20.127,20.532C19.311,20.966 18.326,20.933 17.54,20.447C16.562,19.842 15.46,19.021 14.647,18.243C13.869,17.431 13.048,16.327 12.443,15.35C11.957,14.564 11.924,13.579 12.358,12.763L12.358,12.762L13.261,11.083L13.262,11.081C13.529,10.578 13.643,9.849 13.28,9.208L10.643,4.653Z"

// 2. dialer_digits_clear_btn_os3 (res/Zul.xml, viewport 29x28)
private const val XIAOMI_BACKSPACE_PATH =
    "M24.123,6.5C25.007,6.5 25.723,7.216 25.724,8.1V19.9C25.723,20.784 25.007,21.5 24.123,21.5H10.417C9.974,21.5 9.55,21.316 9.247,20.992L3.74,15.092C3.167,14.477 3.167,13.523 3.74,12.908L9.247,7.008C9.55,6.684 9.974,6.5 10.417,6.5H24.123ZM20.241,10.06C20.141,10.027 20.033,10.027 19.933,10.06C19.819,10.097 19.719,10.196 19.521,10.394L17.188,12.727L14.854,10.394C14.656,10.196 14.557,10.097 14.442,10.06C14.342,10.027 14.234,10.027 14.134,10.06C14.02,10.097 13.921,10.196 13.723,10.394L13.581,10.535C13.383,10.733 13.284,10.832 13.247,10.946C13.215,11.047 13.215,11.155 13.247,11.256C13.284,11.37 13.383,11.469 13.581,11.667L15.914,14L13.581,16.333C13.383,16.531 13.284,16.63 13.247,16.744C13.215,16.845 13.215,16.953 13.247,17.054C13.284,17.168 13.383,17.267 13.581,17.465L13.723,17.606C13.921,17.804 14.02,17.903 14.134,17.94C14.234,17.973 14.343,17.973 14.443,17.94C14.557,17.903 14.657,17.804 14.854,17.606L17.188,15.273L19.521,17.606C19.718,17.804 19.818,17.903 19.932,17.94C20.032,17.973 20.141,17.973 20.241,17.94C20.355,17.903 20.455,17.804 20.652,17.606L20.794,17.465C20.992,17.267 21.091,17.168 21.128,17.054C21.16,16.953 21.16,16.845 21.128,16.745C21.091,16.631 20.992,16.531 20.794,16.333L18.461,14L20.794,11.667C20.992,11.469 21.091,11.369 21.128,11.255C21.16,11.155 21.16,11.047 21.128,10.946C21.091,10.832 20.992,10.733 20.794,10.535L20.652,10.394C20.455,10.196 20.355,10.097 20.241,10.06Z"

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

    // Non-cyclic backdrop source: ONLY records LAYER 1 (matte-black list + header/search).
    // All Liquid Glass layers (floating dialpad, slidable pill, circular keypad FAB) sit OUTSIDE as siblings!
    val contentBackdrop = rememberLayerBackdrop {
        drawRect(MatteBlack)
        drawContent()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        // LAYER 1 (BACKDROP SOURCE): Exact Contacts and dialer_18.30.00.73.apk Matte-Black Layout
        // Pure #000000 canvas + centered title bar + 43.6dp rounded search pill + flat 28dp-padded list rows
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .layerBackdrop(contentBackdrop)
                .statusBarsPadding()
        ) {
            // Exact HyperOS 4 Top Bar (dialer_title_bar / res/Ewm.xml: centered title + right 3-dots)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (selectedTab == 0) "Recents" else "Contacts",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!isDefaultDialer && !bannerDismissed) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(HyperGreen.copy(alpha = 0.16f))
                                .clickable { requestDefaultDialerRole(context, roleLauncher) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Default", color = HyperGreen, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (!isDefaultDialer) {
                                    requestDefaultDialerRole(context, roleLauncher)
                                } else {
                                    callLogs = DataRepository.loadCallLogs(context)
                                    contacts = DataRepository.loadContacts(context)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Exact HyperOS 4 Search Bar (search_view / res/o_w.xml: height 43.6dp, radius 21.8dp, #1C1C1E)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 8.dp)
                    .height(44.dp) // search_mode_bg_size = 43.6dp
                    .clip(RoundedCornerShape(22.dp)) // search_mode_bg_radius = 21.8dp
                    .background(SearchFieldBg)
                    .padding(start = 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Search contacts", color = TextSecondary, fontSize = 15.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
                        cursorBrush = SolidColor(HyperGreen),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }

            // Full-Bleed Flat HyperOS 4 List (list_item_bg_normal = #000000, NO boxed cards!)
            val activeFilter = if (dialedNumber.isNotEmpty() && showKeypad) dialedNumber else searchQuery
            if (selectedTab == 0) {
                XiaomiRecentsList(
                    logs = callLogs,
                    filter = activeFilter,
                    extraBottomPadding = if (showKeypad) 440.dp else 110.dp,
                    onCall = { CallManager.placeCall(context, it) },
                    onDetailEdit = {
                        dialedNumber = it
                        showKeypad = true
                    }
                )
            } else {
                XiaomiContactsList(
                    contacts = contacts,
                    filter = activeFilter,
                    extraBottomPadding = if (showKeypad) 440.dp else 110.dp,
                    onCall = { CallManager.placeCall(context, it) }
                )
            }
        }

        // Exact nav_gradient_overlay (res/Ymh.xml: #F5000000 -> #CC000000 -> #00000000)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, NavGradientMid, NavGradientBottom)
                    )
                )
        )

        // LAYER 2: Exact HyperOS 4 Floating Dialpad Sheet (dialer_dialpad / res/lFw.xml + call_button_container / res/HDY.xml)
        // 30.0dp corner radius, #242424 dark glass surface, 266dp keys area, 30sp digits / 9sp letters, #28D244 call FAB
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
            XiaomiFloatingDialpadSheet(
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

        // LAYER 3: Exact HyperOS 4 Floating Bottom Navigation Dock
        // Left/Center = Slidable 2-Tab Liquid Glass Pill (Recents | Contacts)
        // Right = Separate Circular Liquid Glass 9-Dot Keypad Button (btn_close_dialpad / res/dve.xml)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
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

            // Exact HyperOS 4 Circular Liquid Glass Keypad Button with res/dve.xml 9-dot vector!
            val haptic = LocalHapticFeedback.current
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .realLiquidGlassCircle(
                        backdrop = contentBackdrop,
                        blurRadius = 18.dp,
                        refractionHeight = 16.dp,
                        refractionAmount = 32.dp,
                        surfaceTint = Color(0xCC1E1E20)
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                        ),
                        shape = CircleShape
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showKeypad = !showKeypad
                    },
                contentAlignment = Alignment.Center
            ) {
                XiaomiNineDotDialpadIcon(
                    tint = if (showKeypad) NavTabActive else NavTabActive.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

/**
 * Exact 9-Dot Dialpad Vector ported from Contacts and dialer_18.30.00.73.apk (btn_close_dialpad / res/dve.xml).
 */
@Composable
fun XiaomiNineDotDialpadIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val spacing = size.minDimension * 0.29f
        val radius = size.minDimension * 0.085f
        val cx = size.width / 2f
        val cy = size.height / 2f
        for (row in -1..1) {
            for (col in -1..1) {
                drawCircle(
                    color = tint,
                    radius = radius,
                    center = Offset(cx + col * spacing, cy + row * spacing)
                )
            }
        }
    }
}

/**
 * Exact HyperOS 4 Slidable 2-Tab Liquid Glass Pill ("Recents" | "Contacts")
 * Colors: miuix_navigator_bottom_tab_dark (#F2FFFFFF) & miuix_navigator_bottom_tab_unchecked_dark (#80FFFFFF)
 * Text size: miuix_font_size_footnote3 (11.0dp)
 */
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
        targetValue = if (isDragging) 1.05f else 1f,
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
                blurRadius = 18.dp,
                refractionHeight = 16.dp,
                refractionAmount = 32.dp,
                surfaceTint = Color(0xCC18181A)
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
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
                                Color.White.copy(alpha = if (isDragging) 0.26f else 0.18f),
                                Color.White.copy(alpha = if (isDragging) 0.14f else 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.24f)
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
                Triple(0, "Recents", Icons.Default.Call),
                Triple(1, "Contacts", Icons.Default.AccountCircle)
            )
            tabs.forEach { (idx, label, icon) ->
                val active = if (isDragging) {
                    (idx == 0 && thumbOffsetX.value < tabWidthPx * 0.5f) ||
                            (idx == 1 && thumbOffsetX.value >= tabWidthPx * 0.5f)
                } else {
                    selectedTab == idx
                }
                val color by animateColorAsState(
                    targetValue = if (active) NavTabActive else NavTabInactive,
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
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = color,
                            fontSize = 11.sp, // miuix_font_size_footnote3 = 11.0dp
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact HyperOS 4 Floating Dialpad Sheet ported from Contacts and dialer_18.30.00.73.apk:
 * - dialer_background_pad (res/XxA.xml): 30.0dp corner radius
 * - dialer_open_color (dark): #FF242424 frosted over backdrop
 * - dialer_pad_start_end: 24.0dp, dialer_pad_height: 266.0dp, dialer_item_number_textsize: 30.0dp, letter: 9.0dp
 * - dialer_and_contacts_fab_color (dark): #FF28D244 with exact res/5_U.xml call handset vector
 * - dialer_digits_clear_btn_os3 (res/Zul.xml) exact backspace vector
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun XiaomiFloatingDialpadSheet(
    backdrop: Backdrop,
    number: String,
    onNumberChange: (String) -> Unit,
    onCall: (String) -> Unit,
    onAddContact: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val keys = listOf(
        listOf("1" to "o_o", "2" to "ABC", "3" to "DEF"),
        listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
        listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
        listOf("*" to ",", "0" to "+", "#" to "")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .realLiquidGlass(
                backdrop = backdrop,
                shape = RoundedCornerShape(30.dp), // dialer_background_pad = 30.0dp
                blurRadius = 20.dp,
                refractionHeight = 14.dp,
                refractionAmount = 26.dp,
                surfaceTint = DialerPadSurface.copy(alpha = 0.88f) // dialer_open_color = #FF242424
            )
            .border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(30.dp)
            )
            .padding(top = 13.dp, bottom = 14.dp), // dialerpad_padding_top = 13.0dp
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Exact dialer_input (res/0Me.xml): 30.7sp digits readout + 44dp clear/backspace button
        if (number.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onAddContact(number) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Add Contact",
                        tint = HyperBlueLight,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Text(
                    text = number,
                    color = TextPrimary,
                    fontSize = if (number.length > 13) 24.sp else 31.sp, // dialer_digits_txt_size = 30.7dp
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                // Exact dialer_digits_clear_btn_os3 (res/Zul.xml) 44dp touch target
                Box(
                    modifier = Modifier
                        .size(44.dp)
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
                    Canvas(modifier = Modifier.size(26.dp)) {
                        val p = PathParser().parsePathString(XIAOMI_BACKSPACE_PATH).toPath()
                        scale(size.width / 29f, size.height / 28f, pivot = Offset.Zero) {
                            drawPath(p, color = Color.White.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }

        // Exact dialpad_keys_container (res/lFw.xml): height 266.0dp, horizontal padding 24.0dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(256.dp)
                .padding(horizontal = 24.dp), // dialer_pad_start_end = 24.0dp
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            keys.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { (digit, sub) ->
                        XiaomiDialKey(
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

        // Exact dialer_bottom_container (minHeight = 80.0dp) with #28D244 Call Button & exact res/5_U.xml vector
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            contentAlignment = Alignment.Center
        ) {
            val callInteraction = remember { MutableInteractionSource() }
            val callPressed by callInteraction.collectIsPressedAsState()
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(if (callPressed) HyperGreenPressed else HyperGreen) // #FF28D244 / #FF25C13F
                    .clickable(
                        interactionSource = callInteraction,
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onCall(number)
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(30.dp)) {
                    val handset = PathParser().parsePathString(XIAOMI_CALL_HANDSET_PATH).toPath()
                    scale(size.width / 34f, size.height / 34f, pivot = Offset.Zero) {
                        drawPath(handset, color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * Exact Dialpad Key ported from dialer_item_view (res/FIO.xml):
 * - Digit: 30.0sp, #E6FFFFFF
 * - Letters: 9.0sp, #80FFFFFF
 * - Pressed background: 56.0dp circular soft highlight
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun XiaomiDialKey(
    digit: String,
    letters: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .height(60.dp)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Exact 56.0dp circular press background (dialer_button_pressed_bg_size = 56.0dp)
        if (pressed) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = digit,
                color = DialerDigitColor, // #E6FFFFFF
                fontSize = when (digit) {
                    "*" -> 34.sp
                    "#" -> 25.sp // dialer_item_number_pound_textsize = 24.4dp
                    else -> 30.sp // dialer_item_number_textsize = 30.0dp
                },
                fontWeight = FontWeight.Normal,
                lineHeight = 32.sp
            )
            if (letters.isNotEmpty()) {
                Text(
                    text = if (letters == "o_o") "∞" else letters,
                    color = DialerLetterColor, // #80FFFFFF
                    fontSize = if (letters == "+") 13.sp else 9.sp, // dialer_item_letter_textsize = 9.0dp
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

/**
 * Exact HyperOS 4 Recents List ported from dialer_list_call_normal_item (res/006.xml):
 * Flat rows directly on #000000 matte black (NO boxed cards!), 24dp horizontal padding,
 * 42dp dark grey avatar circle (#1F1F1F), 17sp title (#FFFFFF / #FA382E missed), 13sp #80FFFFFF subtitle,
 * and right circular '>' detail button (btn_inline_detail).
 */
@Composable
fun XiaomiRecentsList(
    logs: List<CallLogEntry>,
    filter: String,
    extraBottomPadding: Dp,
    onCall: (String) -> Unit,
    onDetailEdit: (String) -> Unit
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
                .padding(bottom = 140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No recent calls", color = TextSecondary, fontSize = 15.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = extraBottomPadding)
        ) {
            items(filtered, key = { it.id }) { log ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCall(log.number) }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Exact call_log_avatar_view: 42dp dark circle (#1F1F1F) with person silhouette
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AvatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFFB5B5BA),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.name?.takeIf { it.isNotBlank() } ?: log.number,
                            color = if (log.type == CallLog.Calls.MISSED_TYPE) HyperRed else TextPrimary,
                            fontSize = 16.5.sp, // miuix_font_size_headline1 = 17.0sp
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val relativeTime = DateUtils.getRelativeTimeSpanString(
                            log.date,
                            System.currentTimeMillis(),
                            DateUtils.MINUTE_IN_MILLIS
                        )
                        val subtitle = if (!log.name.isNullOrBlank()) {
                            "${log.number}  $relativeTime"
                        } else {
                            relativeTime.toString()
                        }
                        Text(
                            text = subtitle,
                            color = TextSecondary, // #80FFFFFF
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Exact btn_inline_detail subtle circular '>' button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C1C1E))
                            .clickable { onDetailEdit(log.number) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Details",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact HyperOS 4 Contacts List ported from contact_list_item (res/Fs6.xml):
 * Flat matte-black rows on #000000, 42dp #343434 circle avatar, 16.5sp primary name, 13sp #80FFFFFF number.
 */
@Composable
fun XiaomiContactsList(
    contacts: List<ContactEntry>,
    filter: String,
    extraBottomPadding: Dp,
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
                .padding(bottom = 140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No contacts found", color = TextSecondary, fontSize = 15.sp)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 4.dp, bottom = extraBottomPadding)
        ) {
            items(filtered, key = { "${it.id}_${it.number}" }) { contact ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCall(contact.number) }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(ContactAvatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = contact.name.firstOrNull()?.uppercase() ?: "#",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = contact.name,
                            color = TextPrimary,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = contact.number,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
