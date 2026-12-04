package dev.boksremote.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BluetoothSearching
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalCellularAlt1Bar
import androidx.compose.material.icons.filled.SignalCellularAlt2Bar
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.boksremote.BoksApp
import dev.boksremote.R
import dev.boksremote.protocol.Advertisement
import dev.boksremote.speaker.DemoDevice
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    app: BoksApp,
    demoMode: Boolean,
    onDemoModeChange: (Boolean) -> Unit,
    onOpen: (Advertisement) -> Unit,
    onOpenDemo: (DemoDevice) -> Unit,
) {
    val scanner = app.scanner
    val results by scanner.results.collectAsState()
    val nearby by app.nearby.collectAsState()
    val scanning by scanner.scanning.collectAsState()
    // Scanner.bluetoothEnabled is a plain getter, so bump this to re-read it after the enable prompt returns.
    var bluetoothCheck by remember { mutableIntStateOf(0) }
    val bluetoothOn = remember(bluetoothCheck, scanning) { scanner.bluetoothEnabled }
    val enableBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        bluetoothCheck++
        app.list.scan()
    }
    val pullState = rememberPullToRefreshState()
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            // The menu sits beside the title rather than in a row above it, as in a large app bar.
            Row(
                Modifier.fillMaxWidth().windowInsetsPadding(TopAppBarDefaults.windowInsets).heightIn(min = 80.dp).padding(start = Spacing.l, end = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppMark(40.dp)
                Spacer(Modifier.width(Spacing.m))
                AppTitle(Modifier.weight(1f))
                ScanMenu(demoMode, onDemoModeChange)
            }
        },
    ) { padding ->
        // First-seen order: sorting by live RSSI made rows jump under the user's finger. A connected
        // device stays listed when a new scan misses it, as it may stop advertising once connected.
        val list = nearby.values.map { results[it.address] ?: it.ad } + results.values.filter { it.address !in nearby }
        PullToRefreshBox(
            isRefreshing = false,
            // The scan shows its own progress, so the pull indicator only acknowledges the pull. It
            // never sees isRefreshing change, which is what normally sends it away, so hide it here.
            onRefresh = { app.list.scan(); scope.launch { pullState.animateToHidden() } },
            state = pullState,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            val enableBluetoothNow = { enableBluetooth.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
            when {
                // The dummies scroll with the list, so their quick settings never squeeze the real devices out.
                demoMode || (bluetoothOn && list.isNotEmpty()) -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (demoMode) {
                        item(key = "demo") { DemoHeader(onTurnOff = { onDemoModeChange(false) }) }
                        items(DemoDevice.entries, key = { it.advert.address }) { device ->
                            DeviceRow(device.advert, Modifier, demo = true, onClick = { onOpenDemo(device) }) {
                                QuickSettings(remember(device) { app.panelOf(app.demoDevice(device)) }, onOpen = { onOpenDemo(device) })
                            }
                        }
                    }
                    if (!bluetoothOn) {
                        item(key = "bluetooth") { ListNote("Bluetooth is off. Turn it on to find speakers and lights nearby.", "Turn on Bluetooth", enableBluetoothNow) }
                        return@LazyColumn
                    }
                    item(key = "header") { ScanHeader(scanning, onScan = scanner::start) }
                    items(list, key = { it.address }) { ad ->
                        val device = nearby[ad.address]?.device
                        DeviceRow(ad, Modifier.animateItem(), onClick = { onOpen(ad) }) {
                            if (device != null) QuickSettings(remember(device) { app.panelOf(device) }, onOpen = { onOpen(ad) })
                        }
                    }
                    when {
                        list.isEmpty() && scanning -> item(key = "hint") { ListNote("Make sure your SOUNDBOKS or Lightboks is switched on and close by.") }
                        list.isEmpty() -> item(key = "hint") { ListNote("No speakers or lights found. Check that yours is on, then scan again.") }
                        !scanning -> item(key = "hint") { ListNote("Don't see yours? Switch it on, bring the phone closer and scan again.", modifier = Modifier.animateItem()) }
                    }
                }
                !bluetoothOn -> EmptyState(
                    icon = Icons.Default.BluetoothDisabled,
                    title = "Bluetooth is off",
                    body = "Turn on Bluetooth to find speakers and lights nearby.",
                    action = "Turn on Bluetooth",
                    onAction = enableBluetoothNow,
                )
                scanning -> EmptyState(
                    icon = Icons.AutoMirrored.Filled.BluetoothSearching,
                    title = "Looking for speakers and lights…",
                    body = "Make sure your SOUNDBOKS or Lightboks is switched on and close by.",
                    searching = true,
                )
                else -> EmptyState(
                    icon = Icons.Default.Speaker,
                    title = "No speakers or lights found",
                    body = "Check that your speaker or Lightboks is on, then scan again.",
                    action = "Scan again",
                    onAction = scanner::start,
                )
            }
        }
    }
}

/** A line under the list, centred, with an optional button. */
@Composable
private fun ListNote(text: String, action: String? = null, onAction: () -> Unit = {}, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

/** "Nearby" over the list, with the scan's state where the old full-width progress bar was. */
@Composable
private fun ScanHeader(scanning: Boolean, onScan: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Nearby", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        if (scanning) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.5.dp, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
            Spacer(Modifier.width(Spacing.s))
            Text("Scanning", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = Spacing.m))
        } else {
            TextButton(onClick = onScan) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.s))
                Text("Scan again")
            }
        }
    }
}

/** The launcher icon, its two layers cropped to the part a launcher shows. */
@Composable
private fun AppMark(size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(30)), contentAlignment = Alignment.Center) {
        // Adaptive icon layers are 108 units with the visible 72 in the middle.
        val layer = Modifier.requiredSize(size * 1.5f)
        Image(painterResource(R.drawable.ic_launcher_bg), contentDescription = null, modifier = layer)
        Image(painterResource(R.drawable.ic_launcher_fg), contentDescription = null, modifier = layer)
    }
}

/** "Boks Remote", with "Remote" in the logo's purples, from its sound waves to the glow beneath. */
@Composable
private fun AppTitle(modifier: Modifier) {
    // The glow's deep purple is too dark to read on the dark theme's page, so there it ends at the waves' purple.
    val dark = isDark
    val waves = remember(dark) {
        Brush.linearGradient(if (dark) listOf(Color(0xFFB5A3FF), Color(0xFF8A6CFF)) else listOf(Color(0xFF8A6CFF), Color(0xFF470FF4)))
    }
    Text(
        buildAnnotatedString {
            append("Boks ")
            withStyle(SpanStyle(brush = waves)) { append("Remote") }
        },
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun ScanMenu(demoMode: Boolean, onDemoModeChange: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    // The menu opens from its parent, so the box keeps it under the button rather than the whole header.
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More options") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Demo mode") },
                onClick = { onDemoModeChange(!demoMode); open = false },
                trailingIcon = { Checkbox(checked = demoMode, onCheckedChange = null) },
            )
        }
    }
}

/** "Demo" over the dummies of each device, whose screens work without one at hand. */
@Composable
private fun DemoHeader(onTurnOff: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Demo", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        TextButton(onClick = onTurnOff) { Text("Turn off") }
    }
}

/**
 * A device's card: who it is, which opens it, over its [quickSettings]. [demo]: a dummy, which has no
 * signal to show.
 */
@Composable
private fun DeviceRow(ad: Advertisement, modifier: Modifier, demo: Boolean = false, onClick: () -> Unit, quickSettings: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardContainer),
    ) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceBadge(ad.family, size = 56.dp)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text(shownName(ad.name) ?: ad.model?.label ?: "SOUNDBOKS device", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val details = listOfNotNull(ad.model?.label?.takeIf { it != ad.name }, ad.firmware?.let { "Firmware $it" })
                    if (details.isNotEmpty()) {
                        Text(
                            details.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (ad.security?.pincodeEnabled == true || ad.security?.locked == true) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = if (ad.security.locked) "Anti-theft locked" else "Pincode protected",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.padding(end = Spacing.s).size(20.dp),
                    )
                }
                if (!demo) {
                    Icon(
                        signalIcon(ad.rssi),
                        contentDescription = "Signal ${ad.rssi} dBm",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.onSurfaceVariant)
            }
            Box(Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.l)) { quickSettings() }
        }
    }
}

/** Rough BLE bands: above -65 dBm is next to the phone, below -85 the link gets unreliable. */
private fun signalIcon(rssi: Int): ImageVector = when {
    rssi > -65 -> Icons.Default.SignalCellularAlt
    rssi > -85 -> Icons.Default.SignalCellularAlt2Bar
    else -> Icons.Default.SignalCellularAlt1Bar
}

/** Scrollable so pull-to-refresh also works on the empty states. While [searching], rings pulse out of the icon. */
@Composable
private fun EmptyState(icon: ImageVector, title: String, body: String, action: String? = null, onAction: () -> Unit = {}, searching: Boolean = false) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(Spacing.xxl))
        Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
            if (searching) Pulse(Modifier.matchParentSize())
            IconBadge(icon, size = 88.dp, iconSize = 40.dp, container = MaterialTheme.colorScheme.secondaryContainer, content = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.height(Spacing.s))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.s))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(Spacing.xl))
            Button(onClick = onAction) { Text(action) }
        }
    }
}

/** Two rings that grow from the 88 dp badge to the edge and fade, half a cycle apart. */
@Composable
private fun Pulse(modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary
    val progress by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "pulse",
    )
    Canvas(modifier) {
        val inner = 44.dp.toPx()
        val outer = size.minDimension / 2
        for (k in 0..1) {
            val f = (progress + k * 0.5f) % 1f
            drawCircle(color.copy(alpha = 0.3f * (1 - f)), radius = inner + (outer - inner) * f)
        }
    }
}

/**
 * After the user denies twice Android stops showing the prompt and the launcher returns at once,
 * so from the second ask on the screen also offers the app's system settings.
 */
@Composable
fun PermissionScreen(askedBefore: Boolean, onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Scaffold { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().padding(Spacing.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            IconBadge(Icons.Default.Bluetooth, size = 88.dp, iconSize = 40.dp)
            Spacer(Modifier.height(Spacing.xl))
            Text("Find your devices", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Spacing.s))
            Text(
                "Boks Remote controls SOUNDBOKS speakers and the Lightboks over Bluetooth. Allow Nearby devices so it can find them. " +
                    "No account or location access is needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.xl))
            Button(onClick = onRequest) { Text("Allow Nearby devices") }
            if (askedBefore) {
                Spacer(Modifier.height(Spacing.s))
                TextButton(onClick = onOpenSettings) { Text("Open app settings") }
            }
        }
    }
}
