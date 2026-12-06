package com.example.chatspromoclone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.chatspromoclone.data.DataManager
import com.example.chatspromoclone.service.MyAccessibilityService
import com.example.chatspromoclone.ui.HomeScreen
import com.example.chatspromoclone.ui.theme.ChatspromoTheme
import com.example.chatspromoclone.util.ExportManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingExportAction: (() -> Unit)? = null

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            pendingExportAction?.invoke()
        } else {
            Toast.makeText(
                this,
                "Storage permission denied. Using app-private storage instead.",
                Toast.LENGTH_SHORT
            ).show()
            pendingExportAction?.invoke()
        }
        pendingExportAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DataManager.init(applicationContext)

        setContent {
            ChatspromoTheme {
                val coroutineScope = rememberCoroutineScope()
                val extractedNumbers by DataManager.extractedNumbersFlow.collectAsState()
                var isServiceEnabled by remember {
                    mutableStateOf(MyAccessibilityService.isServiceEnabled(this))
                }
                var isExporting by remember { mutableStateOf(false) }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            isServiceEnabled = MyAccessibilityService.isServiceEnabled(this@MainActivity)
                            DataManager.refreshFromDisk(applicationContext)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                HomeScreen(
                    extractedNumbers = extractedNumbers.sorted(),
                    isServiceEnabled = isServiceEnabled,
                    isExporting = isExporting,
                    onEnableExtractorClick = {
                        openAccessibilitySettings()
                    },
                    onExportCsvClick = {
                        ensureStoragePermissionThen {
                            if (extractedNumbers.isEmpty()) {
                                Toast.makeText(
                                    this,
                                    "No extracted numbers to export yet.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@ensureStoragePermissionThen
                            }
                            isExporting = true
                            coroutineScope.launch {
                                val result = ExportManager.exportToCsv(
                                    context = applicationContext,
                                    numbers = extractedNumbers
                                )
                                isExporting = false
                                result.onSuccess { file ->
                                    Toast.makeText(
                                        this@MainActivity,
                                        "CSV saved: ${file.absolutePath}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure { error ->
                                    Toast.makeText(
                                        this@MainActivity,
                                        "CSV export failed: ${error.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    onExportVcfClick = {
                        ensureStoragePermissionThen {
                            if (extractedNumbers.isEmpty()) {
                                Toast.makeText(
                                    this,
                                    "No extracted numbers to export yet.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@ensureStoragePermissionThen
                            }
                            isExporting = true
                            coroutineScope.launch {
                                val result = ExportManager.exportToVcf(
                                    context = applicationContext,
                                    numbers = extractedNumbers
                                )
                                isExporting = false
                                result.onSuccess { file ->
                                    Toast.makeText(
                                        this@MainActivity,
                                        "VCF saved: ${file.absolutePath}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }.onFailure { error ->
                                    Toast.makeText(
                                        this@MainActivity,
                                        "VCF export failed: ${error.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    onShareGroupLinkClick = { inviteLink ->
                        shareWhatsAppGroupLink(inviteLink)
                    },
                    onClearDataClick = {
                        DataManager.clearNumbers(applicationContext)
                        Toast.makeText(
                            this,
                            "All extracted numbers cleared.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }
    }

    private fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
        Toast.makeText(
            this,
            "Enable 'Chatspromo Clone Tools' under Downloaded Apps.",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun shareWhatsAppGroupLink(link: String) {
        val trimmed = link.trim()
        if (!trimmed.startsWith("https://chat.whatsapp.com/")) {
            Toast.makeText(
                this,
                "Please enter a valid WhatsApp group invite link (https://chat.whatsapp.com/...).",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "WhatsApp Group Invite")
            putExtra(Intent.EXTRA_TEXT, "Join our WhatsApp group: $trimmed")
        }
        startActivity(Intent.createChooser(shareIntent, "Share Group Invite Link"))
    }

    private fun ensureStoragePermissionThen(action: () -> Unit) {
        // Android 10 (API 29) and above do not require legacy external storage permissions
        // for writing to getExternalFilesDir().
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            action()
            return
        }

        val requiredPermissions = arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        )
        val missingPermissions = requiredPermissions.filter { permission ->
            ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isEmpty()) {
            action()
        } else {
            pendingExportAction = action
            storagePermissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }
}
