package com.smsintelligence.collector.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import com.smsintelligence.core.data.repository.MessageRepository
import com.smsintelligence.core.engine.SmsHistoryImporter
import com.smsintelligence.core.export.ExportEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
    private val messageRepository: MessageRepository,
    private val exportEngine: ExportEngine,
    private val smsHistoryImporter: SmsHistoryImporter
) : androidx.lifecycle.ViewModel() {

    val isCollectionEnabled = preferencesDataStore.isCollectionEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isSyncEnabled = preferencesDataStore.isSyncEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val retentionDays = preferencesDataStore.retentionDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 365)

    private val _isImporting = MutableStateFlow(false)
    val isImporting = _isImporting.asStateFlow()

    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage = _importMessage.asStateFlow()

    fun importHistory() {
        if (_isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            _importMessage.value = null
            try {
                val result = smsHistoryImporter.importInbox()
                _importMessage.value = when (result.error) {
                    "CONSENT_REQUIRED" -> "ابتدا باید شرایط حریم خصوصی را بپذیرید."
                    "PERMISSION_DENIED" -> "مجوز خواندن پیامک‌ها داده نشده است."
                    null -> {
                        val base = if (result.scanned == 0) {
                            "پیامی برای بررسی پیدا نشد."
                        } else {
                            "تعداد ${result.scanned} پیام بررسی شد؛ ${result.stored} پیام جدید ذخیره شد."
                        }
                        if (result.failed > 0) "$base (${result.failed} مورد رد شد)" else base
                    }
                    else -> "خطا در بررسی پیامک‌ها: ${result.error}"
                }
            } catch (e: Exception) {
                _importMessage.value = "خطا در بررسی پیامک‌ها: ${e.message ?: "نامشخص"}"
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun setCollectionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setCollectionEnabled(enabled)
        }
    }

    fun setSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setSyncEnabled(enabled)
        }
    }

    fun setRetentionDays(days: Int) {
        viewModelScope.launch {
            preferencesDataStore.setRetentionDays(days)
        }
    }

    fun deleteAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            messageRepository.deleteAllData()
            onComplete()
        }
    }

    fun getDatabaseSize(context: Context): Long {
        return exportEngine.getDatabaseSize(context)
    }
}

@Composable
fun SettingsScreen(
    onNavigateToExport: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isCollectionEnabled by viewModel.isCollectionEnabled.collectAsStateWithLifecycle(true)
    val isSyncEnabled by viewModel.isSyncEnabled.collectAsStateWithLifecycle(false)
    val retentionDays by viewModel.retentionDays.collectAsStateWithLifecycle(365)
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle(false)
    val importMessage by viewModel.importMessage.collectAsStateWithLifecycle(null)
    val readSmsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.importHistory()
        } else {
            Toast.makeText(context, "اجازهٔ خواندن پیامک‌های قبلی داده نشد", Toast.LENGTH_SHORT).show()
        }
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    val dbSize = remember { viewModel.getDatabaseSize(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Collection toggle
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "جمع‌آوری پیامک",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "فعال یا غیرفعال کردن جمع‌آوری خودکار",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = isCollectionEnabled,
                    onCheckedChange = { viewModel.setCollectionEnabled(it) }
                )
            }
        }

        // Import existing SMS from the device inbox
        SettingsCard {
            Column {
                Text(
                    text = "بررسی پیامک‌های قبلی",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "همهٔ پیامک‌های موجود در صندوق ورودی بررسی می‌شوند. پیامک‌های شخصی ذخیره نمی‌شوند؛ کد یکبار مصرف و متن تراکنش‌های بانکی حذف می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.READ_SMS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            viewModel.importHistory()
                        } else {
                            readSmsLauncher.launch(Manifest.permission.READ_SMS)
                        }
                    },
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال بررسی پیامک‌ها...")
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("شروع بررسی پیامک‌های قبلی")
                    }
                }
                importMessage?.let { message ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Sync toggle
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "همگام‌سازی",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "همگام‌سازی با سرور مرکزی (غیرفعال)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = isSyncEnabled,
                    onCheckedChange = { viewModel.setSyncEnabled(it) }
                )
            }
        }

        // Retention period
        SettingsCard(onClick = { showRetentionDialog = true }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مدت نگهداری",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (retentionDays == 0) "نامحدود" else "$retentionDays روز",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(Icons.Filled.ChevronLeft, contentDescription = null, tint = TextHint)
            }
        }

        // Database size
        SettingsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "حجم پایگاه داده",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatFileSize(dbSize),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PrimaryBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Export
        SettingsCard(onClick = onNavigateToExport) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "خروجی گرفتن از داده‌ها",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Icon(Icons.Filled.Download, contentDescription = null, tint = PrimaryBlue)
            }
        }

        // Privacy information
        SettingsCard {
            Column {
                Text(
                    text = "حریم خصوصی",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "• پیام‌های شخصی ذخیره نمی‌شوند\n• کد رمزهای یکبار مصرف حذف می‌شود (نام فرستنده می‌ماند)\n• متن تراکنش‌های بانکی حذف می‌شود\n• داده‌ها فقط روی دستگاه شما هستند",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Delete all data
        SettingsCard(onClick = { showDeleteDialog = true }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "حذف تمام داده‌ها",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ErrorRed,
                    fontWeight = FontWeight.Medium
                )
                Icon(Icons.Filled.Delete, contentDescription = null, tint = ErrorRed)
            }
        }

        // Version
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "نسخه ۱.۳.۰",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextHint
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("حذف تمام داده‌ها") },
            text = {
                Text("آیا از حذف تمام داده‌ها اطمینان دارید؟ این عملیات قابل بازگشت نیست.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllData {
                            showDeleteDialog = false
                            Toast.makeText(context, "تمام داده‌ها حذف شدند", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorRed)
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    // Retention dialog
    if (showRetentionDialog) {
        val options = listOf(7, 30, 90, 180, 365, 730, 0)
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            title = { Text("مدت نگهداری پیام‌ها") },
            text = {
                Column {
                    options.forEach { days ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = retentionDays == days,
                                onClick = {
                                    viewModel.setRetentionDays(days)
                                    showRetentionDialog = false
                                }
                            )
                            Text(
                                text = if (days == 0) "نامحدود" else "$days روز",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun SettingsCard(
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick ?: {},
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            content()
        }
    }
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_000_000 -> String.format("%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> String.format("%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }
}
