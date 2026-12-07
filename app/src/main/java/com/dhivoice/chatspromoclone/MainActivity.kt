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
                subtitle = "Save numbers from any group to Excel/CSV/VCF.",
                icon = Icons.Default.CloudDownload,
                iconBg = Color(0xFFE3F2FD),
                iconTint = Color(0xFF1565C0),
                onClick = { onNavigate(AppRoute.GROUP_EXTRACTOR) }
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                title = "Add Members",
                subtitle = "Pick from CSV, VCF or Phone to bulk add/invite.",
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
                subtitle = "Import, search, multi-select & export contacts.",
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
fun GroupExtractorScreen(context: Context, refreshTrigger: State<Int>, onBack: () -> Unit) {
    val prefs = context.getSharedPreferences("ChatspromoPrefs", Context.MODE_PRIVATE)
    var extractedNumbers by remember { mutableStateOf(listOf<String>()) }
    var customGroupName by remember { mutableStateOf("WA_Group_Extracted") }
    var showSaveModal by remember { mutableStateOf(false) }

    fun reload() {
        val set = prefs.getStringSet("extracted_contacts", emptySet()) ?: emptySet()
        extractedNumbers = set.toList()
    }

    LaunchedEffect(refreshTrigger.value) { reload() }

    val writeContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.WRITE_CONTACTS] == true && extractedNumbers.isNotEmpty()) {
            val pairs = extractedNumbers.map { Pair("Extracted", it) }
            val saved = ContactHelper.bulkSaveUniqueToPhone(context, pairs, customGroupName, 1, customGroupName).newlySavedCount
            Toast.makeText(context, "$saved numbers saved to Phone Contacts!", Toast.LENGTH_LONG).show()
        }
    }

    if (showSaveModal) {
        AlertDialog(
            onDismissRequest = { showSaveModal = false },
            title = { Text("Save Extracted Numbers") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val pairs = extractedNumbers.mapIndexed { idx, num -> Pair("${customGroupName}_${idx + 1}", num) }
                            val path: String = ContactHelper.saveExcelCSVToDownloads(context, customGroupName, pairs)
                            showSaveModal = false
                            if (path.isNotEmpty()) Toast.makeText(context, "Saved Excel CSV: $path", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Excel CSV (.CSV)") }

                    Button(
                        onClick = {
                            val pairs = extractedNumbers.mapIndexed { idx, num -> Pair("${customGroupName}_${idx + 1}", num) }
                            val path: String = ContactHelper.saveVCFToDownloads(context, customGroupName, pairs)
                            showSaveModal = false
                            if (path.isNotEmpty()) Toast.makeText(context, "Saved vCard: $path", Toast.LENGTH_LONG).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save vCard (.VCF)") }
                }
            },
            confirmButton = { TextButton(onClick = { showSaveModal = false }) { Text("Cancel") } }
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
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Captured Numbers: ${extractedNumbers.size}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Open WhatsApp group and scroll participant list to capture.", fontSize = 12.sp, color = Color.Gray)
                }
            }
            OutlinedTextField(value = customGroupName, onValueChange = { customGroupName = it }, label = { Text("Custom Group Name / Prefix") }, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showSaveModal = true }, modifier = Modifier.weight(1f)) { Text("Export File") }
                Button(
                    onClick = {
                        val pairs = extractedNumbers.map { Pair("Extracted", it) }
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                            ContactHelper.bulkSaveUniqueToPhone(context, pairs, customGroupName, 1, customGroupName).newlySavedCount
                            Toast.makeText(context, "Saved to Phone Contacts!", Toast.LENGTH_SHORT).show()
                        } else {
                            writeContactsLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Bulk Add Phone") }
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(extractedNumbers) { num ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Text(num, modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Medium)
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
    var groupCustomTag by remember { mutableStateOf("MyWhatsAppGroup") }
    var inviteMessage by remember { mutableStateOf("Hi {name}! You are invited to join our WhatsApp group:") }
    var searchQuery by remember { mutableStateOf("") }

    val loadedCandidatePool = remember { mutableStateListOf<Pair<String, String>>() }
    val selectedMembers = remember { mutableStateListOf<Pair<String, String>>() }

    val phoneContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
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
            val importedList = ContactHelper.importContactsFromUri(context, fileUri)
            if (importedList.isNotEmpty()) {
                loadedCandidatePool.clear()
                loadedCandidatePool.addAll(importedList)
                selectedMembers.clear()
                selectedMembers.addAll(importedList)
                Toast.makeText(context, "Imported ${importedList.size} contacts from selected file!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "No contacts could be read from this file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val canWrite = perms[Manifest.permission.WRITE_CONTACTS] == true
        if (canWrite && selectedMembers.isNotEmpty()) {
            val savedCount = ContactHelper.bulkSaveUniqueToPhone(context, selectedMembers, groupCustomTag, 1, groupCustomTag).newlySavedCount
            Toast.makeText(context, "$savedCount contacts saved to Phone Contacts with prefix '$groupCustomTag'!", Toast.LENGTH_LONG).show()
        }
    }

    val filteredPool = loadedCandidatePool.filter {
        it.first.contains(searchQuery, ignoreCase = true) || it.second.contains(searchQuery)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bulk Add Members to Group") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF6A1B9A), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Step 1: Choose Contact Source", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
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
                            Text("Import CSV / VCF", fontSize = 11.sp)
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Step 2: WhatsApp Group Options", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = groupCustomTag,
                        onValueChange = { groupCustomTag = it },
                        label = { Text("Group Tag / Prefix for Contacts") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = groupInviteLink,
                        onValueChange = { groupInviteLink = it },
                        label = { Text("Group Link (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (selectedMembers.isEmpty()) {
                            Toast.makeText(context, "Select contacts to add first!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                            val saved = ContactHelper.bulkSaveUniqueToPhone(context, selectedMembers, groupCustomTag, 1, groupCustomTag).newlySavedCount
                            Toast.makeText(context, "$saved contacts synced to Phonebook! Opening WhatsApp...", Toast.LENGTH_LONG).show()
                            val launchIntent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                            if (launchIntent != null) context.startActivity(launchIntent)
                        } else {
                            writePermissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                        }
                    },
                    modifier = Modifier.weight(1.1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Text("Add to WhatsApp Group", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                    modifier = Modifier.weight(0.9f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A))
                ) {
                    Text("Send Invite", fontSize = 11.sp)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by Name or Number") },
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
                    Text("Select All (${selectedMembers.size}/${filteredPool.size})", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { selectedMembers.clear() }) {
                    Text("Deselect All", fontSize = 12.sp, color = Color.Red)
                }
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredPool) { contact ->
                    val isChecked = selectedMembers.contains(contact)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clickable {
                                if (isChecked) selectedMembers.remove(contact)
                                else selectedMembers.add(contact)
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { c ->
                                    if (c) selectedMembers.add(contact)
                                    else selectedMembers.remove(contact)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.first, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(contact.second, fontSize = 12.sp, color = Color.Gray)
                            }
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
    var savedList by remember { mutableStateOf(prefs.getStringSet("templates_v14", setOf("Special Greeting :: {Hi|Hello} {name}! Welcome."))?.toList() ?: emptyList()) }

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
                        prefs.edit().putStringSet("templates_v14", updated.toSet()).apply()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(context: Context, onBack: () -> Unit) {
    val contacts = remember { mutableStateListOf<Pair<String, String>>() }
    var search by remember { mutableStateOf("") }
    var lastSavedPath by remember { mutableStateOf("") }

    val readLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { g ->
        if (g) {
            val list = ContactHelper.readPhoneContacts(context)
            contacts.clear()
            contacts.addAll(list)
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            contacts.clear()
            contacts.addAll(ContactHelper.readPhoneContacts(context))
        }
    }

    val filtered = contacts.filter { it.first.contains(search, ignoreCase = true) || it.second.contains(search) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Contacts Hub") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF2E7D32), titleContentColor = Color.White, navigationIconContentColor = Color.White)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Search Contact") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { readLauncher.launch(Manifest.permission.READ_CONTACTS) }, modifier = Modifier.fillMaxWidth()) { Text("Reload Phone Contacts (${contacts.size})") }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (filtered.isNotEmpty()) {
                            val p: String = ContactHelper.saveExcelCSVToDownloads(context, "Phone_Contacts", filtered)
                            if (p.isNotEmpty()) {
                                lastSavedPath = p
                                Toast.makeText(context, "CSV Saved: $p", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Export CSV") }

                OutlinedButton(
                    onClick = {
                        if (filtered.isNotEmpty()) {
                            val p: String = ContactHelper.saveVCFToDownloads(context, "Phone_Contacts", filtered)
                            if (p.isNotEmpty()) {
                                lastSavedPath = p
                                Toast.makeText(context, "VCF Saved: $p", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Export VCF") }
            }

            if (lastSavedPath.isNotEmpty()) {
                Text("Saved: $lastSavedPath", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
            }

            LazyColumn {
                items(filtered) { c ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(c.first, fontWeight = FontWeight.Bold)
                            Text(c.second, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}