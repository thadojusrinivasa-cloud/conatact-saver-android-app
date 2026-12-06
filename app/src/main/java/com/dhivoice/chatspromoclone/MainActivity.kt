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
                    ChatspromoMainScreen(this, refreshCountTrigger)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(contactsReceiver)
    }
}

enum class ActiveScreen {
    HOME,
    GROUP_EXTRACTOR,
    ADD_MEMBERS,
    TEMPLATES,
    CONTACTS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatspromoMainScreen(context: Context, refreshTrigger: State<Int>) {
    var activeScreen by remember { mutableStateOf(ActiveScreen.HOME) }

    when (activeScreen) {
        ActiveScreen.HOME -> HomeScreen(context, onNavigate = { activeScreen = it })
        ActiveScreen.GROUP_EXTRACTOR -> GroupExtractorScreen(context, refreshTrigger, onBack = { activeScreen = ActiveScreen.HOME })
        ActiveScreen.ADD_MEMBERS -> AddMembersScreen(context, onBack = { activeScreen = ActiveScreen.HOME })
        ActiveScreen.TEMPLATES -> TemplatesScreen(context, onBack = { activeScreen = ActiveScreen.HOME })
        ActiveScreen.CONTACTS -> ContactsScreen(context, onBack = { activeScreen = ActiveScreen.HOME })
    }
}

@Composable
fun HomeScreen(context: Context, onNavigate: (ActiveScreen) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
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
                    text = "Chatspromo Clone",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF075E54)
                )
            }
            IconButton(onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://web.whatsapp.com"))
                context.startActivity(intent)
            }) {
                Icon(Icons.Default.Link, contentDescription = "Connect", tint = Color(0xFF075E54))
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B665A)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .clickable {
                    val intent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                    if (intent != null) context.startActivity(intent)
                    else Toast.makeText(context, "WhatsApp is not installed", Toast.LENGTH_SHORT).show()
                }
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Connect WhatsApp", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Open WhatsApp to start extracting and messaging", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                }
                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Quick Actions & Tools", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.DarkGray)
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToolCard(
                modifier = Modifier.weight(1f),
                title = "Group Extractor",
                subtitle = "Save numbers from any group to CSV/VCF",
                icon = Icons.Default.CloudDownload,
                iconColor = Color(0xFF1976D2),
                onClick = { onNavigate(ActiveScreen.GROUP_EXTRACTOR) }
            )
            ToolCard(
                modifier = Modifier.weight(1f),
                title = "Add Members",
                subtitle = "Send group invites to extracted numbers",
                icon = Icons.Default.QrCodeScanner,
                iconColor = Color(0xFF7B1FA2),
                onClick = { onNavigate(ActiveScreen.ADD_MEMBERS) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToolCard(
                modifier = Modifier.weight(1f),
                title = "Templates",
                subtitle = "Save messages and reuse anytime",
                icon = Icons.Default.Description,
                iconColor = Color(0xFFF57C00),
                onClick = { onNavigate(ActiveScreen.TEMPLATES) }
            )
            ToolCard(
                modifier = Modifier.weight(1f),
                title = "Contacts",
                subtitle = "Bulk save, export and manage phonebook",
                icon = Icons.Default.Contacts,
                iconColor = Color(0xFF388E3C),
                onClick = { onNavigate(ActiveScreen.CONTACTS) }
            )
        }
    }
}

@Composable
fun ToolCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(150.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconColor.copy(alpha = 0.12f), shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Column {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF212121))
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
    var extractedList by remember { mutableStateOf(listOf<String>()) }

    fun refreshList() {
        val set = prefs.getStringSet("extracted_contacts", emptySet()) ?: emptySet()
        extractedList = set.toList()
    }

    LaunchedEffect(refreshTrigger.value) {
        refreshList()
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val writeGranted = permissions[Manifest.permission.WRITE_CONTACTS] ?: false
        if (writeGranted && extractedList.isNotEmpty()) {
            val saved = ContactHelper.bulkSaveToPhone(context, extractedList)
            Toast.makeText(context, "$saved Contacts added to Phone Contacts successfully!", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Group Extractor") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF075E54),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Extracted Numbers", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = "${extractedList.size} Found",
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF128C7E),
                            fontSize = 18.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "1. Enable Accessibility in Settings\n2. Open WhatsApp Group Info\n3. Slowly scroll participant list to capture",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF075E54))
                ) {
                    Text("1. Enable Service", fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        val intent = context.packageManager.getLaunchIntentForPackage("com.whatsapp")
                        if (intent != null) context.startActivity(intent)
                        else Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E))
                ) {
                    Text("2. Open Group", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (extractedList.isEmpty()) {
                            Toast.makeText(context, "No numbers to export!", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        val pairs = extractedList.mapIndexed { idx, num -> Pair("Extracted_${idx + 1}", num) }
                        val uri = ContactHelper.saveCSVToDownloads(context, "WhatsApp_Group_${System.currentTimeMillis()}.csv", pairs)
                        if (uri != null) {
                            Toast.makeText(context, "CSV exported to Downloads folder!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Failed to save CSV", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export CSV", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        if (extractedList.isEmpty()) {
                            Toast.makeText(context, "No numbers to export!", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        val pairs = extractedList.mapIndexed { idx, num -> Pair("Extracted_${idx + 1}", num) }
                        val uri = ContactHelper.saveVCFToDownloads(context, "WhatsApp_Group_${System.currentTimeMillis()}.vcf", pairs)
                        if (uri != null) {
                            Toast.makeText(context, "VCF exported to Downloads folder!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Failed to save VCF", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export VCF", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (extractedList.isEmpty()) {
                        Toast.makeText(context, "No contacts found to save", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                        val count = ContactHelper.bulkSaveToPhone(context, extractedList)
                        Toast.makeText(context, "$count numbers saved to Phone Contacts directly!", Toast.LENGTH_LONG).show()
                    } else {
                        contactPermissionLauncher.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Bulk Save to Phone Contacts", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(extractedList) { number ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF128C7E))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(number, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMembersScreen(context: Context, onBack: () -> Unit) {
    var groupLink by remember { mutableStateOf("") }
    var inviteMessage by remember { mutableStateOf("Hi! Please join our WhatsApp group using this link:") }
    val prefs = context.getSharedPreferences("ChatspromoPrefs", Context.MODE_PRIVATE)
    val extractedSet = prefs.getStringSet("extracted_contacts", emptySet()) ?: emptySet()
    val numbersList = extractedSet.toList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Members / Group Invite") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF7B1FA2),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = groupLink,
                onValueChange = { groupLink = it },
                label = { Text("WhatsApp Group Invite Link") },
                placeholder = { Text("https://chat.whatsapp.com/...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = inviteMessage,
                onValueChange = { inviteMessage = it },
                label = { Text("Invite Message Text") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(16.dp))

            Text("Select target recipient (${numbersList.size} extracted members available):", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(numbersList) { num ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(num, fontWeight = FontWeight.Medium)
                            Button(
                                onClick = {
                                    val fullMessage = "$inviteMessage\n$groupLink"
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        data = Uri.parse("https://api.whatsapp.com/send?phone=$num&text=${Uri.encode(fullMessage)}")
                                    }
                                    context.startActivity(intent)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B1FA2))
                            ) {
                                Text("Send Invite", fontSize = 12.sp)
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
    var templateList by remember {
        mutableStateOf(prefs.getStringSet("saved_templates", setOf(
            "Namaskaram! Welcome to our community updates.",
            "Special greetings to you and your family!"
        ))?.toList() ?: emptyList())
    }
    var newTemplateText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Message Templates") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF57C00),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = newTemplateText,
                onValueChange = { newTemplateText = it },
                label = { Text("Write new template message") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (newTemplateText.isNotBlank()) {
                        val updated = (templateList + newTemplateText.trim()).distinct()
                        prefs.edit().putStringSet("saved_templates", updated.toSet()).apply()
                        templateList = updated
                        newTemplateText = ""
                        Toast.makeText(context, "Template saved!", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF57C00)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Template")
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Saved Templates (${templateList.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(templateList) { template ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(template, modifier = Modifier.weight(1f), fontSize = 14.sp)
                            IconButton(onClick = {
                                val updated = templateList.filter { it != template }
                                prefs.edit().putStringSet("saved_templates", updated.toSet()).apply()
                                templateList = updated
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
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
fun ContactsScreen(context: Context, onBack: () -> Unit) {
    var phoneContacts by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var isLoading by remember { mutableStateOf(false) }

    val readContactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isLoading = true
            phoneContacts = ContactHelper.readPhoneContacts(context)
            isLoading = false
        } else {
            Toast.makeText(context, "Read Contacts permission needed", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            phoneContacts = ContactHelper.readPhoneContacts(context)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Contacts Manager") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF388E3C),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Phonebook Manager", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Export all existing phone contacts to CSV or VCF directly to Downloads.", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                readContactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Load Contacts", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (phoneContacts.isEmpty()) {
                            Toast.makeText(context, "Click 'Load Contacts' first!", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        val uri = ContactHelper.saveCSVToDownloads(context, "All_Phone_Contacts_${System.currentTimeMillis()}.csv", phoneContacts)
                        if (uri != null) Toast.makeText(context, "Phone contacts exported as CSV to Downloads!", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export All CSV", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        if (phoneContacts.isEmpty()) {
                            Toast.makeText(context, "Click 'Load Contacts' first!", Toast.LENGTH_SHORT).show()
                            return@OutlinedButton
                        }
                        val uri = ContactHelper.saveVCFToDownloads(context, "All_Phone_Contacts_${System.currentTimeMillis()}.vcf", phoneContacts)
                        if (uri != null) Toast.makeText(context, "Phone contacts exported as VCF to Downloads!", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export All VCF", fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("Total Loaded Contacts: ${phoneContacts.size}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(phoneContacts) { contact ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(contact.first, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(contact.second, fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}