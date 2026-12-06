package com.example.chatspromoclone.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chatspromoclone.ui.theme.DangerRed
import com.example.chatspromoclone.ui.theme.DarkOutline
import com.example.chatspromoclone.ui.theme.DarkSurface
import com.example.chatspromoclone.ui.theme.DarkSurfaceVariant
import com.example.chatspromoclone.ui.theme.TextPrimary
import com.example.chatspromoclone.ui.theme.TextSecondary
import com.example.chatspromoclone.ui.theme.WhatsAppDeepForest
import com.example.chatspromoclone.ui.theme.WhatsAppEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    extractedNumbers: List<String>,
    isServiceEnabled: Boolean,
    isExporting: Boolean,
    onEnableExtractorClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onExportVcfClick: () -> Unit,
    onShareGroupLinkClick: (String) -> Unit,
    onClearDataClick: () -> Unit
) {
    var groupInviteLink by rememberSaveable { mutableStateOf("") }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }

    val isLinkValid = groupInviteLink.isBlank() ||
        groupInviteLink.trim().startsWith("https://chat.whatsapp.com/")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Chatspromo Clone Tools",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WhatsAppDeepForest,
                    titleContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (isExporting) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = WhatsAppEmerald,
                    trackColor = DarkSurfaceVariant
                )
            }

            // 1. Status Card
            StatusSummaryCard(
                extractedCount = extractedNumbers.size,
                isServiceEnabled = isServiceEnabled
            )

            // 2. WhatsApp Group Invite Link Input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "WhatsApp Group Invite Link",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = groupInviteLink,
                    onValueChange = { groupInviteLink = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "https://chat.whatsapp.com/...",
                            color = TextSecondary
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = "Group Invite Link",
                            tint = WhatsAppEmerald
                        )
                    },
                    singleLine = true,
                    isError = !isLinkValid,
                    supportingText = {
                        if (!isLinkValid) {
                            Text(
                                text = "Link must start with https://chat.whatsapp.com/",
                                color = DangerRed
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WhatsAppEmerald,
                        unfocusedBorderColor = DarkOutline,
                        focusedContainerColor = DarkSurface,
                        unfocusedContainerColor = DarkSurface,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = WhatsAppEmerald
                    )
                )
            }

            // 3. Quick Action Buttons Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        title = "Enable Group Extractor",
                        subtitle = if (isServiceEnabled) "Service active" else "Open Accessibility",
                        icon = Icons.Outlined.AccessibilityNew,
                        accentColor = WhatsAppEmerald,
                        onClick = onEnableExtractorClick,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        title = "Export to CSV",
                        subtitle = "Spreadsheet format",
                        icon = Icons.Outlined.TableChart,
                        accentColor = WhatsAppEmerald,
                        onClick = onExportCsvClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionCard(
                        title = "Export to VCF",
                        subtitle = "Contacts vCard",
                        icon = Icons.Outlined.Contacts,
                        accentColor = WhatsAppEmerald,
                        onClick = onExportVcfClick,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionCard(
                        title = "Share Group Link",
                        subtitle = "Send invite URL",
                        icon = Icons.Outlined.Share,
                        accentColor = WhatsAppEmerald,
                        onClick = { onShareGroupLinkClick(groupInviteLink) },
                        modifier = Modifier.weight(1f)
                    )
                }

                QuickActionCard(
                    title = "Clear Extracted Data",
                    subtitle = "Remove all ${extractedNumbers.size} saved numbers",
                    icon = Icons.Outlined.DeleteOutline,
                    accentColor = DangerRed,
                    onClick = {
                        if (extractedNumbers.isNotEmpty()) {
                            showClearDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 4. Extracted Numbers Preview Section
            ExtractedNumbersSection(numbers = extractedNumbers)

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = DarkSurfaceVariant,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Clear Extracted Data?") },
            text = {
                Text(
                    "This will permanently delete all ${extractedNumbers.size} extracted phone numbers stored in SharedPreferences."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearDataClick()
                    }
                ) {
                    Text("Clear", color = DangerRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun StatusSummaryCard(
    extractedCount: Int,
    isServiceEnabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Extraction Status",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isServiceEnabled) "Extractor Enabled" else "Extractor Disabled",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isServiceEnabled) WhatsAppEmerald else TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            HorizontalDivider(color = DarkOutline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = extractedCount.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Extracted Phone Numbers",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Text(
                    text = "Package: com.whatsapp",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = DarkSurface),
        border = BorderStroke(1.dp, DarkOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(26.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExtractedNumbersSection(numbers: List<String>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkOutline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Captured Contacts (${numbers.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            if (numbers.isEmpty()) {
                Text(
                    text = "No phone numbers captured yet. Enable the Group Extractor and scroll through a WhatsApp group info screen to capture numbers automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                numbers.take(25).forEachIndexed { index, phone ->
                    if (index > 0) {
                        HorizontalDivider(color = DarkOutline)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Contact ${index + 1}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = phone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                if (numbers.size > 25) {
                    Text(
                        text = "+ ${numbers.size - 25} more numbers included in CSV/VCF export",
                        style = MaterialTheme.typography.bodySmall,
                        color = WhatsAppEmerald
                    )
                }
            }
        }
    }
}
