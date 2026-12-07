package com.dhivoice.chatspromoclone

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private val contactsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshCountTrigger.value++
        }
    }

    private val refreshCountTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val filter = IntentFilter(WhatsAppAccessibilityService.ACTION_CONTACTS_UPDATED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(contactsReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(contactsReceiver, filter)
        }

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF075E54),
                    secondary = Color(0xFF128C7E),
                    background = Color(0xFFF7F8FA)
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ChatspromoSuiteApp(this, refreshCountTrigger)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(contactsReceiver)
    }
}

enum class AppRoute {
    HOME,
    SEND_MESSAGES,
    CAMPAIGNS,
    GROUP_EXTRACTOR,
    ADD_MEMBERS,
    TEMPLATES,
    CONTACTS
}

data class CampaignItem(
    val id: String,
    val title: String,
    val type: String,
    val message: String,
    val recipientCount: Int,
    val status: String
)

@Composable
fun ChatspromoSuiteApp(context: Context, refreshTrigger: State<Int>) {
    var currentRoute by remember { mutableStateOf(AppRoute.HOME) }
    val campaigns = remember { mutableStateListOf<CampaignItem>() }

    when (currentRoute) {
        AppRoute.HOME -> HomeDashboard(context, onNavigate = { currentRoute = it })
        AppRoute.SEND_MESSAGES -> SendMessagesScreen(
            context = context,
            onBack = { currentRoute = AppRoute.HOME },
            onCampaignCreated = { camp ->
                campaigns.add(0, camp)
                currentRoute = AppRoute.CAMPAIGNS
            }
        )
        AppRoute.CAMPAIGNS -> CampaignsScreen(
            campaigns = campaigns,
            onBack = { currentRoute = AppRoute.HOME },
            onCreateNew = { currentRoute = AppRoute.SEND_MESSAGES }
        )
        AppRoute.GROUP_EXTRACTOR -> GroupExtractorScreen(context, refreshTrigger, onBack = { currentRoute = AppRoute.HOME })
        AppRoute.ADD_MEMBERS -> AddMembersScreen(context, onBack = { currentRoute = AppRoute.HOME })
        AppRoute.TEMPLATES -> TemplatesScreen(context, onBack = { currentRoute = AppRoute.HOME })
        AppRoute.CONTACTS -> ContactsScreen(context, onBack = { currentRoute = AppRoute.HOME })
    }
}

@Composable
fun HomeDashboard(context: Context, onNavigate: (AppRoute) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = null,
                    tint = Color(0xFF128C7E),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Chatspromo",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF075E54)
                )
            }
            IconButton(onClick = {
                val intent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                if (intent != null) context.startActivity(intent)
            }) {
                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color(0xFF333333))
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A6A5E)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clickable {
                    val intent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                    if (intent != null) context.startActivity(intent)
                    else Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
                }
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Connect WhatsApp", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text("Link your number to start using Chatspromo", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                }
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("Quick Actions & Tools", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Send Messages",
                subtitle = "Send messages to many numbers in bulk.",
                icon = Icons.Default.Send,
                iconBg = Color(0xFFE8F5E9),
                iconTint = Color(0xFF00897B),
                onClick = { onNavigate(AppRoute.SEND_MESSAGES) }
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Campaigns",
                subtitle = "Live Progress and Campaign Status",
                icon = Icons.Default.ShowChart,
                iconBg = Color(0xFFE0F2F1),
                iconTint = Color(0xFF00695C),
                onClick = { onNavigate(AppRoute.CAMPAIGNS) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Group Extractor",
                subtitle = "Label/Group tag, Series, Duplicates & Export.",
                icon = Icons.Default.CloudDownload,
                iconBg = Color(0xFFE3F2FD),
                iconTint = Color(0xFF1565C0),
                onClick = { onNavigate(AppRoute.GROUP_EXTRACTOR) }
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Add Members",
                subtitle = "CSV / VCF / Phone multi-select & group tag.",
                icon = Icons.Default.GroupAdd,
                iconBg = Color(0xFFF3E5F5),
                iconTint = Color(0xFF6A1B9A),
                onClick = { onNavigate(AppRoute.ADD_MEMBERS) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Templates",
                subtitle = "Save messages & Spintax and reuse anytime.",
                icon = Icons.Default.Description,
                iconBg = Color(0xFFFFF3E0),
                iconTint = Color(0xFFEF6C00),
                onClick = { onNavigate(AppRoute.TEMPLATES) }
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Contacts",
                subtitle = "Import Phone / Excel / VCF & manage.",
                icon = Icons.Default.Contacts,
                iconBg = Color(0xFFE8F5E9),
                iconTint = Color(0xFF2E7D32),
                onClick = { onNavigate(AppRoute.CONTACTS) }
            )
        }
    }
}

@Composable
fun DashboardTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(132.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBg, shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, fontSize = 11.sp, color = Color.Gray, maxLines = 2)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupExtractorScreen(context: Context, refreshTrigger: State<Int>, onBack: () -> Unit) {
    val prefs = context.getSharedPreferences("ChatspromoPrefs", Context.MODE_PRIVATE)
    var extractedNumbers by remember { mutableStateOf(listOf<String>()) }
    var groupLabelName by remember { mutableStateOf("WA_Group_1") }
    var seriesName by remember { mutableStateOf("contact") }
    var startFromText by remember { mutableStateOf("1") }
    val selectedNumbers = remember { mutableStateListOf<String>() }
    val existingKeys = remember { mutableStateListOf<String>() }
    var showExportDestinationDialog by remember { mutableStateOf(false) }
    var lastStatusMessage by remember { mutableStateOf("") }

    fun reloadData() {
        val set = prefs.getStringSet("extracted_contacts", emptySet()) ?: emptySet()
        val ordered = set.toList()
        extractedNumbers = ordered
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            existingKeys.clear()
            existingKeys.addAll(ContactHelper.getExistingPhoneNumberKeys(context))
        }
    }

    val readContactsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            existingKeys.clear()
            existingKeys.addAll(ContactHelper.getExistingPhoneNumberKeys(context))
            Toast.makeText(context, "Phone duplicate check enabled!", Toast.LENGTH_SHORT).show()
        }
    }

    val writeContactsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.WRITE_CONTACTS] == true) {
            val startNum = startFromText.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val targets = extractedNumbers.filter { selectedNumbers.contains(it) }.map { Pair(seriesName, it) }
            val outcome = ContactHelper.bulkSaveUniqueToPhone(context, targets, seriesName, startNum, groupLabelName)
            existingKeys.clear()
            existingKeys.addAll(ContactHelper.getExistingPhoneNumberKeys(context))
            lastStatusMessage = "Saved ${outcome.newlySavedCount} under '${outcome.appliedLabel}' | ${outcome.duplicateSkippedCount} duplicates skipped"
            Toast.makeText(context, lastStatusMessage, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(refreshTrigger.value) {
        reloadData()
        if (selectedNumbers.isEmpty() && extractedNumbers.isNotEmpty()) {
            selectedNumbers.addAll(extractedNumbers)
        }
    }

    val startFromInt = startFromText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    var activeSerialCounter = startFromInt

    if (showExportDestinationDialog) {
        val chosenPairs = extractedNumbers
            .filter { selectedNumbers.contains(it) }
            .mapIndexed { idx, num ->
                val fullTitle = ContactHelper.formatLabeledContactName(groupLabelName, seriesName, startFromInt, idx)
                Pair(fullTitle, num)
            }

        AlertDialog(
            onDismissRequest = { showExportDestinationDialog = false },
            title = { Text("Where & How to Save?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${chosenPairs.size} selected | Label: '${groupLabelName.ifBlank { seriesName }}' | Start: $startFromInt",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Button(
                        onClick = {
                            val fileBase = groupLabelName.ifBlank { seriesName }
                            val path = ContactHelper.saveExcelCSVToDownloads(context, fileBase, chosenPairs)
                            showExportDestinationDialog = false
                            if (path.isNotEmpty()) {
                                lastStatusMessage = "CSV saved to Phone Downloads: $path"
                                Toast.makeText(context, lastStatusMessage, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Text("Save CSV to Phone Downloads")
                    }
                    Button(
                        onClick = {
                            val fileBase = groupLabelName.ifBlank { seriesName }
                            val path = ContactHelper.saveVCFToDownloads(context, fileBase, chosenPairs)
                            showExportDestinationDialog = false
                            if (path.isNotEmpty()) {
                                lastStatusMessage = "VCF saved to Phone Downloads: $path"
                                Toast.makeText(context, lastStatusMessage, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                    ) {
                        Text("Save VCF to Phone Downloads")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDestinationDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Group Extractor") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF1565C0), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A6A5E))
                ) {
                    Text("1. Service", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        val launch = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                        if (launch != null) context.startActivity(launch)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E))
                ) {
                    Text("2. WhatsApp", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { readContactsPermission.launch(Manifest.permission.READ_CONTACTS) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Check Dups", fontSize = 11.sp)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupLabelName,
                        onValueChange = { groupLabelName = it },
                        label = { Text("Contact Label / Group Name") },
                        placeholder = { Text("e.g. DhiVoice_Team") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = seriesName,
                            onValueChange = { seriesName = it },
                            label = { Text("Series Name") },
                            modifier = Modifier.weight(2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = startFromText,
                            onValueChange = { startFromText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Start From") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = extractedNumbers.isNotEmpty() && selectedNumbers.size == extractedNumbers.size,
                        onCheckedChange = { checked ->
                            selectedNumbers.clear()
                            if (checked) selectedNumbers.addAll(extractedNumbers)
                        }
                    )
                    Text("${selectedNumbers.size} of ${extractedNumbers.size} selected", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                TextButton(onClick = {
                    val uniqueOnly = extractedNumbers.filter { !existingKeys.contains(ContactHelper.normalizePhoneDigits(it)) }
                    selectedNumbers.clear()
                    selectedNumbers.addAll(uniqueOnly)
                    Toast.makeText(context, "Selected ${uniqueOnly.size} non-duplicate numbers", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Select New Only", fontSize = 12.sp, color = Color(0xFF2E7D32))
                }
            }

            if (lastStatusMessage.isNotEmpty()) {
                Text(lastStatusMessage, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1565C0))
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(extractedNumbers) { num ->
                    val isChecked = selectedNumbers.contains(num)
                    val serialTitle = if (isChecked) {
                        val offset = activeSerialCounter - startFromInt
                        activeSerialCounter++
                        ContactHelper.formatLabeledContactName(groupLabelName, seriesName, startFromInt, offset)
                    } else {
                        "${seriesName.trim().ifBlank { "contact" }} —"
                    }
                    val isDuplicateInPhone = existingKeys.contains(ContactHelper.normalizePhoneDigits(num))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable {
                                if (isChecked) selectedNumbers.remove(num)
                                else selectedNumbers.add(num)
                            },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDuplicateInPhone) Color(0xFFFFF8E1) else Color.White
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(num, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A1A1A))
                                if (isDuplicateInPhone) {
                                    Text("Already saved in Phone Contacts!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD84315))
                                }
                            }
                            Text(
                                text = serialTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0A6A5E),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { c ->
                                    if (c) selectedNumbers.add(num)
                                    else selectedNumbers.remove(num)
                                }
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (selectedNumbers.isEmpty()) {
                                Toast.makeText(context, "Select contacts first!", Toast.LENGTH_SHORT).show()
                            } else {
                                showExportDestinationDialog = true
                            }
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV / VCF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            if (selectedNumbers.isEmpty()) {
                                Toast.makeText(context, "Select contacts first!", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                val targets = extractedNumbers.filter { selectedNumbers.contains(it) }.map { Pair(seriesName, it) }
                                val outcome = ContactHelper.bulkSaveUniqueToPhone(context, targets, seriesName, startFromInt, groupLabelName)
                                existingKeys.clear()
                                existingKeys.addAll(ContactHelper.getExistingPhoneNumberKeys(context))
                                lastStatusMessage = "Saved ${outcome.newlySavedCount} under '${outcome.appliedLabel}' | ${outcome.duplicateSkippedCount} duplicates skipped"
                                Toast.makeText(context, lastStatusMessage, Toast.LENGTH_LONG).show()
                            } else {
                                writeContactsPermission.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                            }
                        },
                        modifier = Modifier.weight(1.2f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A6A5E))
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Contacts", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMembersScreen(context: Context, onBack: () -> Unit) {
    var groupInviteLink by remember { mutableStateOf("") }
    var groupLabel by remember { mutableStateOf("WA_Group_Members") }
    var seriesName by remember { mutableStateOf("contact") }
    var startFromText by remember { mutableStateOf("1") }
    var inviteMessage by remember { mutableStateOf("Hi {name}! You are invited to join our WhatsApp group:") }
    var searchQuery by remember { mutableStateOf("") }

    val loadedCandidatePool = remember { mutableStateListOf<Pair<String, String>>() }
    val selectedMembers = remember { mutableStateListOf<Pair<String, String>>() }
    val existingPhoneKeys = remember { mutableStateListOf<String>() }

    fun refreshExistingKeys() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            existingPhoneKeys.clear()
            existingPhoneKeys.addAll(ContactHelper.getExistingPhoneNumberKeys(context))
        }
    }

    val phoneContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            refreshExistingKeys()
            val phoneList = ContactHelper.readPhoneContacts(context)
            loadedCandidatePool.clear()
            loadedCandidatePool.addAll(phoneList)
            selectedMembers.clear()
            selectedMembers.addAll(phoneList)
            Toast.makeText(context, "Loaded ${phoneList.size} contacts from Phonebook", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Read contacts permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val fileImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { fileUri: Uri? ->
        if (fileUri != null) {
            refreshExistingKeys()
            val importedList = ContactHelper.importContactsFromUri(context, fileUri)
            if (importedList.isNotEmpty()) {
                loadedCandidatePool.clear()
                loadedCandidatePool.addAll(importedList)
                selectedMembers.clear()
                selectedMembers.addAll(importedList)
                Toast.makeText(context, "Imported ${importedList.size} contacts from CSV/VCF!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "No valid contacts found in file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.WRITE_CONTACTS] == true && selectedMembers.isNotEmpty()) {
            val startNum = startFromText.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val outcome = ContactHelper.bulkSaveUniqueToPhone(context, selectedMembers, seriesName, startNum, groupLabel)
            refreshExistingKeys()
            Toast.makeText(
                context,
                "Saved ${outcome.newlySavedCount} under '${outcome.appliedLabel}' | ${outcome.duplicateSkippedCount} duplicates skipped",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        refreshExistingKeys()
    }

    val filteredPool = loadedCandidatePool.filter {
        it.first.contains(searchQuery, ignoreCase = true) || it.second.contains(searchQuery)
    }
    val startFromInt = startFromText.toIntOrNull()?.coerceAtLeast(1) ?: 1
    var serialIdx = startFromInt

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Members (CSV / VCF / Phone)") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF6A1B9A), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { phoneContactsLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00897B))
                ) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Phonebook", fontSize = 11.sp)
                }
                Button(
                    onClick = { fileImportLauncher.launch("*/*") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV / VCF", fontSize = 11.sp)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = groupLabel,
                        onValueChange = { groupLabel = it },
                        label = { Text("Contact Label / Group Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = seriesName,
                            onValueChange = { seriesName = it },
                            label = { Text("Series Name") },
                            modifier = Modifier.weight(2f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = startFromText,
                            onValueChange = { startFromText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Start From") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }

            OutlinedTextField(
                value = groupInviteLink,
                onValueChange = { groupInviteLink = it },
                label = { Text("WhatsApp Group Invite Link (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (selectedMembers.isEmpty()) {
                            Toast.makeText(context, "Select contacts first!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                            val outcome = ContactHelper.bulkSaveUniqueToPhone(context, selectedMembers, seriesName, startFromInt, groupLabel)
                            refreshExistingKeys()
                            Toast.makeText(
                                context,
                                "Saved ${outcome.newlySavedCount} under '${outcome.appliedLabel}' | ${outcome.duplicateSkippedCount} duplicates skipped. Opening WhatsApp...",
                                Toast.LENGTH_LONG
                            ).show()
                            val launchIntent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                            if (launchIntent != null) context.startActivity(launchIntent)
                        } else {
                            writePermissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                        }
                    },
                    modifier = Modifier.weight(1.15f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Save & Add Group", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        if (selectedMembers.isEmpty()) {
                            Toast.makeText(context, "Select contacts first!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val firstMember = selectedMembers.first()
                        val parsed = ContactHelper.parseSpintaxAndPlaceholders(inviteMessage, firstMember.first)
                        val fullText = if (groupInviteLink.isBlank()) parsed else "$parsed\n$groupInviteLink"
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            data = Uri.parse("https://api.whatsapp.com/send?phone=${firstMember.second}&text=${Uri.encode(fullText)}")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(0.85f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A))
                ) {
                    Text("Send Invite", fontSize = 11.sp)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search name or number...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = filteredPool.isNotEmpty() && selectedMembers.containsAll(filteredPool),
                        onCheckedChange = { checked ->
                            if (checked) {
                                filteredPool.forEach { if (!selectedMembers.contains(it)) selectedMembers.add(it) }
                            } else {
                                selectedMembers.removeAll(filteredPool.toSet())
                            }
                        }
                    )
                    Text("${selectedMembers.size} of ${filteredPool.size} selected", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { selectedMembers.clear() }) {
                    Text("Clear Selection", fontSize = 12.sp, color = Color.Red)
                }
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filteredPool) { contact ->
                    val isChecked = selectedMembers.contains(contact)
                    val isDuplicate = existingPhoneKeys.contains(ContactHelper.normalizePhoneDigits(contact.second))
                    val displaySerial = if (isChecked) {
                        val offset = serialIdx - startFromInt
                        serialIdx++
                        ContactHelper.formatLabeledContactName(groupLabel, seriesName, startFromInt, offset)
                    } else {
                        contact.first
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clickable {
                                if (isChecked) selectedMembers.remove(contact)
                                else selectedMembers.add(contact)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDuplicate) Color(0xFFFFF8E1) else Color.White
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.second, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                if (isDuplicate) {
                                    Text("Duplicate in Phonebook", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD84315))
                                } else {
                                    Text(contact.first, fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                            Text(
                                text = displaySerial,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF6A1B9A),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { c ->
                                    if (c) selectedMembers.add(contact)
                                    else selectedMembers.remove(contact)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(context: Context, onBack: () -> Unit) {
    val contacts = remember { mutableStateListOf<Pair<String, String>>() }
    val selectedList = remember { mutableStateListOf<Pair<String, String>>() }
    val existingKeys = remember { mutableStateListOf<String>() }
    var search by remember { mutableStateOf("") }
    var groupLabel by remember { mutableStateOf("WA_Export") }
    var seriesName by remember { mutableStateOf("contact") }
    var startFromText by remember { mutableStateOf("1") }
    var showExportDialog by remember { mutableStateOf(false) }
    var lastStatus by remember { mutableStateOf("") }

    fun loadAll() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            existingKeys.clear()
            existingKeys.addAll(ContactHelper.getExistingPhoneNumberKeys(context))
            val list = ContactHelper.readPhoneContacts(context)
            contacts.clear()
            contacts.addAll(list)
            selectedList.clear()
            selectedList.addAll(list)
        }
    }

    val readLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { g ->
        if (g) loadAll()
    }

    val importFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val imported = ContactHelper.importContactsFromUri(context, uri)
            if (imported.isNotEmpty()) {
                contacts.clear()
                contacts.addAll(imported)
                selectedList.clear()
                selectedList.addAll(imported)
                val dupCount = ContactHelper.findDuplicateKeys(context, imported).size
                lastStatus = "Imported ${imported.size} contacts | $dupCount already exist in phone"
                Toast.makeText(context, lastStatus, Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        loadAll()
    }

    val filtered = contacts.filter {
        it.first.contains(search, ignoreCase = true) || it.second.contains(search)
    }
    val startFromInt = startFromText.toIntOrNull()?.coerceAtLeast(1) ?: 1

    if (showExportDialog) {
        val chosenPairs = selectedList.mapIndexed { idx, item ->
            val title = ContactHelper.formatLabeledContactName(groupLabel, seriesName, startFromInt, idx)
            Pair(title, item.second)
        }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Save Selected Contacts") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${chosenPairs.size} contacts selected. Choose format & save location:")
                    Button(
                        onClick = {
                            val base = groupLabel.ifBlank { seriesName }
                            val path = ContactHelper.saveExcelCSVToDownloads(context, base, chosenPairs)
                            showExportDialog = false
                            if (path.isNotEmpty()) {
                                lastStatus = "CSV saved to Downloads: $path"
                                Toast.makeText(context, lastStatus, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save as CSV (Downloads)") }

                    Button(
                        onClick = {
                            val base = groupLabel.ifBlank { seriesName }
                            val path = ContactHelper.saveVCFToDownloads(context, base, chosenPairs)
                            showExportDialog = false
                            if (path.isNotEmpty()) {
                                lastStatus = "VCF saved to Downloads: $path"
                                Toast.makeText(context, lastStatus, Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save as VCF (Downloads)") }
                }
            },
            confirmButton = { TextButton(onClick = { showExportDialog = false }) { Text("Close") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Contacts (${contacts.size})") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF2E7D32), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { readLauncher.launch(Manifest.permission.READ_CONTACTS) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) { Text("Phone", fontSize = 11.sp) }

                Button(
                    onClick = { importFileLauncher.launch("*/*") },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                ) { Text("CSV / VCF", fontSize = 11.sp) }
            }

            OutlinedTextField(
                value = groupLabel,
                onValueChange = { groupLabel = it },
                label = { Text("Contact Label / Group Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = seriesName,
                    onValueChange = { seriesName = it },
                    label = { Text("Series Name") },
                    modifier = Modifier.weight(2f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = startFromText,
                    onValueChange = { startFromText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Start From") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Search name or number...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = filtered.isNotEmpty() && selectedList.containsAll(filtered),
                        onCheckedChange = { checked ->
                            if (checked) {
                                filtered.forEach { if (!selectedList.contains(it)) selectedList.add(it) }
                            } else {
                                selectedList.removeAll(filtered.toSet())
                            }
                        }
                    )
                    Text("${selectedList.size} of ${filtered.size} selected", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        if (selectedList.isEmpty()) Toast.makeText(context, "Select contacts first!", Toast.LENGTH_SHORT).show()
                        else showExportDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A6A5E))
                ) {
                    Text("Save Format", fontSize = 12.sp)
                }
            }

            if (lastStatus.isNotEmpty()) {
                Text(lastStatus, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(filtered) { c ->
                    val isChecked = selectedList.contains(c)
                    val isDup = existingKeys.contains(ContactHelper.normalizePhoneDigits(c.second))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clickable {
                                if (isChecked) selectedList.remove(c)
                                else selectedList.add(c)
                            },
                        colors = CardDefaults.cardColors(containerColor = if (isDup) Color(0xFFFFF8E1) else Color.White)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.first, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(c.second, color = Color.Gray, fontSize = 12.sp)
                                if (isDup) {
                                    Text("Duplicate number in phone", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD84315))
                                }
                            }
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) selectedList.add(c)
                                    else selectedList.remove(c)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendMessagesScreen(
    context: Context,
    onBack: () -> Unit,
    onCampaignCreated: (CampaignItem) -> Unit
) {
    var campaignName by remember { mutableStateOf("Bulk Campaign") }
    var messageBody by remember { mutableStateOf("{Hi|Hello|Hey} {name}! Greetings from Dhi Voice.") }
    val availableNumbers = remember { mutableStateListOf<Pair<String, String>>() }
    val selectedForCampaign = remember { mutableStateListOf<Pair<String, String>>() }

    val contactLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val loaded = ContactHelper.readPhoneContacts(context)
            availableNumbers.clear()
            availableNumbers.addAll(loaded)
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            val loaded = ContactHelper.readPhoneContacts(context)
            availableNumbers.clear()
            availableNumbers.addAll(loaded)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Send Messages") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A6A5E), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = campaignName, onValueChange = { campaignName = it }, label = { Text("Campaign Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = messageBody, onValueChange = { messageBody = it }, label = { Text("Message Body") }, modifier = Modifier.fillMaxWidth(), minLines = 2)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { contactLauncher.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.weight(1f)) {
                    Text("Load Contacts (${availableNumbers.size})")
                }
                OutlinedButton(onClick = { selectedForCampaign.clear(); selectedForCampaign.addAll(availableNumbers) }, modifier = Modifier.weight(1f)) {
                    Text("Select All")
                }
            }

            Button(
                onClick = {
                    if (selectedForCampaign.isEmpty()) {
                        Toast.makeText(context, "Select contacts first!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val target = selectedForCampaign.first()
                    val pMsg = ContactHelper.parseSpintaxAndPlaceholders(messageBody, target.first)
                    onCampaignCreated(CampaignItem("CAMP_${System.currentTimeMillis()}", campaignName, "Send Messages", pMsg, selectedForCampaign.size, "Finished"))

                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        data = Uri.parse("https://api.whatsapp.com/send?phone=${target.second}&text=${Uri.encode(pMsg)}")
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A6A5E))
            ) {
                Text("Start Sending (${selectedForCampaign.size} selected)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampaignsScreen(campaigns: MutableList<CampaignItem>, onBack: () -> Unit, onCreateNew: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Campaigns") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A6A5E), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Button(onClick = onCreateNew, modifier = Modifier.fillMaxWidth()) { Text("Create New Campaign") }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(campaigns) { item ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(item.title, fontWeight = FontWeight.Bold)
                            Text("${item.recipientCount} recipients • ${item.status}", color = Color.Gray, fontSize = 12.sp)
                            Text(item.message, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(context: Context, onBack: () -> Unit) {
    val prefs = context.getSharedPreferences("ChatspromoPrefs", Context.MODE_PRIVATE)
    var templateText by remember { mutableStateOf("{Hi|Hello} {name}! Welcome to Dhi Voice.") }
    var savedList by remember { mutableStateOf(prefs.getStringSet("templates_v17", setOf("Special Greeting :: {Hi|Hello} {name}! Welcome."))?.toList() ?: emptyList()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Templates") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFEF6C00), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = templateText, onValueChange = { templateText = it }, label = { Text("Message with Spintax & {name}") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            Button(
                onClick = {
                    if (templateText.isNotBlank()) {
                        val updated = (listOf("Tpl :: $templateText") + savedList).distinct()
                        prefs.edit().putStringSet("templates_v17", updated.toSet()).apply()
                        savedList = updated
                        Toast.makeText(context, "Saved template!", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Template") }

            LazyColumn {
                items(savedList) { tpl ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Text(tpl, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                    }
                }
            }
        }
    }
}