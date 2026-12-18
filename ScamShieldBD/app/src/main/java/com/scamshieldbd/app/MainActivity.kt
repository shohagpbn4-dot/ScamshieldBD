package com.scamshieldbd.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SafeGreen = Color(0xFF66BB6A)
private val SuspiciousAmber = Color(0xFFFFA726)
private val ScamRed = Color(0xFFEF5350)

private const val EXAMPLE_SCAM_SMS =
    "জরুরি সতর্কতা! আপনার বিকাশ অ্যাকাউন্ট ২ ঘণ্টার মধ্যে বন্ধ হয়ে যাবে। " +
        "যাচাই করতে আপনার OTP ও PIN পাঠিয়ে দিন: https://bkash-verify123.xyz/login"

class MainActivity : ComponentActivity() {

    private val incomingTextState = mutableStateOf<String?>(null)
    private val incomingSenderState = mutableStateOf<String?>(null)
    private val incomingTokenState = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.ensureChannel(this)

        incomingTextState.value =
            intent.getStringExtra(NotificationHelper.EXTRA_SCAN_TEXT)
        incomingSenderState.value =
            intent.getStringExtra(NotificationHelper.EXTRA_SENDER)

        setContent {
            ScamShieldTheme {
                ScamShieldApp(
                    incomingText = incomingTextState.value,
                    incomingSender = incomingSenderState.value,
                    incomingToken = incomingTokenState.value,
                    onIncomingConsumed = {
                        incomingTextState.value = null
                        incomingSenderState.value = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        incomingTextState.value =
            intent.getStringExtra(NotificationHelper.EXTRA_SCAN_TEXT)
        incomingSenderState.value =
            intent.getStringExtra(NotificationHelper.EXTRA_SENDER)
        incomingTokenState.value += 1
    }
}

@Composable
private fun ScamShieldTheme(
    content: @Composable () -> Unit
) {
    val colors = darkColorScheme(
        primary = Color(0xFF8CE99A),
        onPrimary = Color(0xFF07320F),
        secondary = Color(0xFFFFCA28),
        onSecondary = Color(0xFF2B1B00),
        background = Color(0xFF0D1117),
        onBackground = Color(0xFFE6EDF3),
        surface = Color(0xFF161B22),
        onSurface = Color(0xFFE6EDF3),
        surfaceVariant = Color(0xFF21262D),
        onSurfaceVariant = Color(0xFF9AA4B2),
        error = Color(0xFFFF5252),
        onError = Color.White,
        errorContainer = Color(0xFF4A1113),
        onErrorContainer = Color(0xFFFFB4B4),
        secondaryContainer = Color(0xFF1F2A44),
        onSecondaryContainer = Color(0xFFD6E4FF)
    )

    MaterialTheme(
        colorScheme = colors,
        typography = Typography(),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScamShieldApp(
    incomingText: String?,
    incomingSender: String?,
    incomingToken: Int,
    onIncomingConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var history by remember {
        mutableStateOf(ScanHistoryStore.load(context))
    }
    var inputText by remember { mutableStateOf("") }
    var currentResult by remember { mutableStateOf<ScanResult?>(null) }
    var aiResult by remember { mutableStateOf("") }
    var aiLoading by remember { mutableStateOf(false) }

    var hasSmsPermission by remember {
        mutableStateOf(hasSmsPermission(context))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(hasNotificationPermission(context))
    }
    var hasChatAccess by remember {
        mutableStateOf(hasChatListenerAccess(context))
    }

    var selectedItem by remember {
        mutableStateOf<ScanHistoryItem?>(null)
    }
    var showClearDialog by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        hasSmsPermission = hasSmsPermission(context)
        hasNotificationPermission = hasNotificationPermission(context)
        hasChatAccess = hasChatListenerAccess(context)
    }

    fun refreshHistory() {
        history = ScanHistoryStore.load(context)
    }

    fun performScan(
        rawText: String,
        sender: String = "Manual Check",
        saveToHistory: Boolean = true
    ) {
        val cleanText = rawText.trim()
        if (cleanText.isBlank()) return

        val result = ScamDetector.scan(
            rawText = cleanText,
            sender = sender
        )

        if (saveToHistory) {
            ScanHistoryStore.add(
                context = context,
                result = result,
                senderOverride = sender
            )
        }

        currentResult = result
        aiResult = ""
        refreshHistory()
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            refreshPermissions()
        }

    val permissionsToRequest = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.RECEIVE_SMS,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(Manifest.permission.RECEIVE_SMS)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
                refreshHistory()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(incomingText, incomingToken) {
        if (!incomingText.isNullOrBlank()) {
            inputText = incomingText

            performScan(
                rawText = incomingText,
                sender = incomingSender
                    ?.takeIf { it.isNotBlank() }
                    ?: "SMS",
                saveToHistory = false
            )

            onIncomingConsumed()
        }
    }

    val stats = ScanHistoryStore.stats(history)
    val protectionActive = hasSmsPermission && hasNotificationPermission
    val chatProtectionActive = hasChatAccess && hasNotificationPermission

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF123524)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = Color(0xFF69F0AE),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "ScamShield BD",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "SMS, WhatsApp ও Messenger স্ক্যাম সুরক্ষা",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Protection status
            item(key = "protection_status") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (protectionActive) {
                            Color(0xFF143321)
                        } else {
                            Color(0xFF4A2F00)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (protectionActive) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Warning
                                },
                                contentDescription = null,
                                tint = if (protectionActive) {
                                    SafeGreen
                                } else {
                                    SuspiciousAmber
                                }
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = if (protectionActive) {
                                    "Protection Active • সুরক্ষা সক্রিয়"
                                } else {
                                    "Permission Needed • অনুমতি প্রয়োজন"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (protectionActive) {
                                "আসা প্রতিটি SMS অফলাইনে সঙ্গে সঙ্গে চেক করা হচ্ছে। " +
                                    "ঝুঁকি বেশি হলে লাল সতর্কতা নোটিফিকেশন পাবেন।"
                            } else {
                                "Real-time সুরক্ষার জন্য SMS ও Notification অনুমতি দিন। " +
                                    "অনুমতি না দিলে ব্যাকগ্রাউন্ডে নতুন SMS চেক করা যাবে না।"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (!protectionActive) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        permissionLauncher.launch(
                                            permissionsToRequest
                                        )
                                    }
                                ) {
                                    Text("Grant Permissions • অনুমতি দিন")
                                }

                                OutlinedButton(
                                    onClick = {
                                        val settingsIntent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                        ).apply {
                                            data = Uri.fromParts(
                                                "package",
                                                context.packageName,
                                                null
                                            )
                                        }
                                        context.startActivity(settingsIntent)
                                    }
                                ) {
                                    Text("Settings")
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = buildString {
                                        append("SMS: ")
                                        append(if (hasSmsPermission) "Granted" else "Needed")
                                        append(" • Notifications: ")
                                        append(
                                            if (hasNotificationPermission) {
                                                "Granted"
                                            } else {
                                                "Needed"
                                            }
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = SafeGreen
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "100% offline instant SMS scanning",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // WhatsApp & Messenger Chat Protection status
            item(key = "chat_protection_status") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (chatProtectionActive) {
                            Color(0xFF143321)
                        } else {
                            Color(0xFF2B2412)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (chatProtectionActive) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Notifications
                                },
                                contentDescription = null,
                                tint = if (chatProtectionActive) {
                                    SafeGreen
                                } else {
                                    SuspiciousAmber
                                }
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = if (chatProtectionActive) {
                                    "Chat Guard Active • চ্যাট সুরক্ষা সক্রিয়"
                                } else {
                                    "WhatsApp & Messenger Guard • চ্যাট সুরক্ষা"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = if (chatProtectionActive) {
                                "WhatsApp, Messenger, Telegram ও imo-তে আসা ফিশিং লিংক বা স্ক্যাম মেসেজ অটোমেটিক স্ক্যান হয়ে সতর্কতা নোটিফিকেশন দেবে।"
                            } else if (!hasChatAccess) {
                                "WhatsApp, Messenger, Telegram ও imo-তে কেউ ফিশিং বা উল্টাপাল্টা লিংক পাঠালে অটোমেটিক ধরতে Notification Access চালু করুন।"
                            } else {
                                "সতর্কতা পপআপ পেতে Notification অনুমতি চালু করুন।"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )

                        if (!chatProtectionActive) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!hasChatAccess) {
                                            openNotificationAccessSettings(context)
                                        } else {
                                            permissionLauncher.launch(
                                                permissionsToRequest
                                            )
                                        }
                                    }
                                ) {
                                    Text(
                                        if (!hasChatAccess) {
                                            "Enable Chat Guard • চালু করুন"
                                        } else {
                                            "Allow Notifications • অনুমতি দিন"
                                        }
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val settingsIntent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                                        ).apply {
                                            data = Uri.fromParts(
                                                "package",
                                                context.packageName,
                                                null
                                            )
                                        }
                                        context.startActivity(settingsIntent)
                                    }
                                ) {
                                    Text("App Settings")
                                }
                            }

                            if (!hasChatAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Text(
                                    text = "টিপস (Android 13+): অপশনটি ধূসর/Restricted দেখালে আগে App Settings → ওপরে ৩ ডট (⋮) → Allow restricted settings চালু করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = SafeGreen
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Private offline scan • সাধারণ ব্যক্তিগত চ্যাট সেভ হয় না",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Statistics
            item(key = "stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.History,
                        value = stats.total.toString(),
                        label = "Total Scanned\nমোট চেক",
                        accent = MaterialTheme.colorScheme.secondary
                    )

                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Block,
                        value = stats.blocked.toString(),
                        label = "Blocked (50+)\nব্লক হয়েছে",
                        accent = ScamRed
                    )

                    StatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.CheckCircle,
                        value = stats.safe.toString(),
                        label = "Safe Messages\nনিরাপদ",
                        accent = SafeGreen
                    )
                }
            }

            // Manual scanner
            item(key = "manual_scanner") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Manual Scanner",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "সন্দেহজনক SMS বা লিংক চেক করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text("Suspicious SMS or link • সন্দেহজনক মেসেজ/লিংক")
                            },
                            placeholder = {
                                Text(
                                    "Paste SMS or link here... " +
                                        "উদা: বিকাশ OTP পাঠিয়ে দিন ও লিংকে ক্লিক করুন"
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(16.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    performScan(inputText)
                                },
                                enabled = inputText.isNotBlank(),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Check Now • চেক করুন")
                            }

                            OutlinedButton(
                                onClick = {
                                    inputText = ""
                                    currentResult = null
                                    aiResult = ""
                                },
                                enabled = inputText.isNotEmpty() ||
                                    currentResult != null
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                inputText = EXAMPLE_SCAM_SMS
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Load Example Scam SMS • উদাহরণ দেখুন")
                        }
                    }
                }
            }

            // Current result
            val current = currentResult
            if (current != null) {
                item(key = "current_result") {
                    val result = current
                    val statusColor = colorForStatus(result.status)

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, statusColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(status = result.status)

                                Spacer(modifier = Modifier.weight(1f))

                                Text(
                                    text = result.riskScore.toString(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = statusColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "/100",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = "From: ${
                                    result.sender?.takeIf { it.isNotBlank() }
                                        ?: "Manual Check"
                                } • ${formatTime(result.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            LinearProgressIndicator(
                                progress = {
                                    result.riskScore.coerceIn(0, 100) / 100f
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = statusColor,
                                trackColor = MaterialTheme.colorScheme
                                    .onSurface.copy(alpha = 0.12f)
                            )

                            Text(
                                text = when (result.status) {
                                    ScanStatus.SCAM ->
                                        "উচ্চ ঝুঁকি! এই মেসেজ থেকে সাবধান থাকুন।"
                                    ScanStatus.SUSPICIOUS ->
                                        "মাঝারি ঝুঁকি! ক্লিক বা পেমেন্টের আগে যাচাই করুন।"
                                    ScanStatus.SAFE ->
                                        "কম ঝুঁকি — স্পষ্ট স্ক্যাম প্যাটার্ন পাওয়া যায়নি।"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            if (result.reasons.isEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = SafeGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "কোনো সন্দেহজনক প্যাটার্ন পাওয়া যায়নি • " +
                                            "No suspicious pattern detected",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            } else {
                                result.reasons.forEach { reason ->
                                    Row(
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Warning,
                                            contentDescription = null,
                                            tint = statusColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = reason,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (result.detectedUrls.isNotEmpty()) {
                                Text(
                                    text = "Detected Links • শনাক্ত লিংক",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                result.detectedUrls.forEach { url ->
                                    Row(
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Link,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        SelectionContainer {
                                            Text(
                                                text = url,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (result.status != ScanStatus.SAFE) {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme
                                            .colorScheme.errorContainer
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Error,
                                            contentDescription = null,
                                            tint = MaterialTheme
                                                .colorScheme.onErrorContainer
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "লিংকে ক্লিক করবেন না, OTP/PIN দেবেন না, " +
                                                "অজানা নম্বরে কল বা পেমেন্ট করবেন না।",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme
                                                .colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    if (!aiLoading) {
                                        scope.launch {
                                            aiLoading = true

                                            aiResult =
                                                AiAnalyzer.analyze(result.text)
                                                    .fold(
                                                        onSuccess = { it },
                                                        onFailure = { throwable ->
                                                            "AI Deep Check ব্যর্থ হয়েছে • " +
                                                                "AI check failed.\n" +
                                                                (throwable.message
                                                                    ?: "Unknown error")
                                                        }
                                                    )

                                            aiLoading = false
                                        }
                                    }
                                },
                                enabled = !aiLoading,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (aiLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    if (aiLoading) {
                                        "AI Checking... • AI যাচাই করছে"
                                    } else {
                                        "Deep Check with AI • AI দিয়ে যাচাই করুন"
                                    }
                                )
                            }

                            if (aiResult.isNotBlank()) {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme
                                            .colorScheme.secondaryContainer
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement =
                                            Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment =
                                                Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme
                                                    .colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "AI Explanation • AI ব্যাখ্যা",
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme
                                                    .colorScheme.onSecondaryContainer
                                            )
                                        }

                                        SelectionContainer {
                                            Text(
                                                text = aiResult,
                                                style = MaterialTheme
                                                    .typography.bodyMedium,
                                                color = MaterialTheme
                                                    .colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // History header
            item(key = "history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Recent Scan History • সাম্প্রতিক হিস্টরি",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = {
                            if (history.isNotEmpty()) {
                                showClearDialog = true
                            }
                        },
                        enabled = history.isNotEmpty()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Clear history"
                        )
                    }
                }
            }

            // History list
            if (history.isEmpty()) {
                item(key = "empty_history") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = SafeGreen,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "এখনো কোনো মেসেজ চেক করা হয়নি",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Paste a suspicious SMS above or wait for an incoming SMS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(items = history, key = { it.id }) { histItem ->
                    HistoryItemCard(
                        item = histItem,
                        onClick = {
                            selectedItem = histItem
                        }
                    )
                }
            }

            item(key = "privacy_note") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Offline SMS checks stay on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = {
                showClearDialog = false
            },
            title = {
                Text("Clear scan history?")
            },
            text = {
                Text("সব স্ক্যান হিস্টরি মুছে ফেলা হবে। এই কাজটি পূরণ করা যাবে না।")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ScanHistoryStore.clear(context)
                        history = emptyList()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear • মুছুন")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    selectedItem?.let { histItem ->
        AlertDialog(
            onDismissRequest = {
                selectedItem = null
            },
            title = {
                Text(
                    text = histItem.sender
                        ?.takeIf { it.isNotBlank() }
                        ?: "Scanned Message"
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = histItem.sender
                                ?.takeIf { it.isNotBlank() }
                                ?: "Unknown sender",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Text(
                        text = formatTime(histItem.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = histItem.status)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Risk Score: ${histItem.riskScore}/100",
                            fontWeight = FontWeight.Bold,
                            color = colorForStatus(histItem.status)
                        )
                    }

                    SelectionContainer {
                        Text(
                            text = histItem.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (histItem.reasons.isEmpty()) {
                        Text(
                            text = "কোনো সন্দেহজনক কারণ পাওয়া যায়নি।",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        histItem.reasons.forEach { reason ->
                            Text(
                                text = "• $reason",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (histItem.detectedUrls.isNotEmpty()) {
                        Text(
                            text = "Detected URLs:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        histItem.detectedUrls.forEach { url ->
                            SelectionContainer {
                                Text(
                                    text = url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        inputText = histItem.text
                        currentResult = ScanResult(
                            text = histItem.text,
                            sender = histItem.sender,
                            status = histItem.status,
                            riskScore = histItem.riskScore,
                            reasons = histItem.reasons,
                            detectedUrls = histItem.detectedUrls,
                            timestamp = histItem.timestamp
                        )
                        aiResult = ""
                        selectedItem = null
                    }
                ) {
                    Text("Load in Scanner")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedItem = null
                    }
                ) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatusBadge(status: ScanStatus) {
    val background = colorForStatus(status)
    val foreground = when (status) {
        ScanStatus.SAFE -> Color(0xFF062B12)
        ScanStatus.SUSPICIOUS -> Color(0xFF3A1D00)
        ScanStatus.SCAM -> Color.White
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = status.name,
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryItemCard(
    item: ScanHistoryItem,
    onClick: () -> Unit
) {
    val statusColor = colorForStatus(item.status)

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.sender
                            ?.takeIf { it.isNotBlank() }
                            ?: "Unknown",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = formatTime(item.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                item.reasons.firstOrNull()?.let { reason ->
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = item.riskScore.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = statusColor,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Risk",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun colorForStatus(status: ScanStatus): Color {
    return when (status) {
        ScanStatus.SAFE -> SafeGreen
        ScanStatus.SUSPICIOUS -> SuspiciousAmber
        ScanStatus.SCAM -> ScamRed
    }
}

private fun hasSmsPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECEIVE_SMS
    ) == PackageManager.PERMISSION_GRANTED
}

private fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun hasChatListenerAccess(context: Context): Boolean {
    return try {
        NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)
    } catch (e: Exception) {
        false
    }
}

private fun openNotificationAccessSettings(context: Context) {
    try {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
    }
}

private fun formatTime(timestamp: Long): String {
    return SimpleDateFormat(
        "dd MMM, hh:mm a",
        Locale.US
    ).format(Date(timestamp))
}
