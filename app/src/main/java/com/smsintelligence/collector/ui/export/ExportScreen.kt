package com.smsintelligence.collector.ui.export

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.export.ExportEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExportViewModel @Inject constructor(
    private val exportEngine: ExportEngine
) : androidx.lifecycle.ViewModel() {

    private val _isExporting = MutableStateFlow(false)
    val isExporting = _isExporting.asStateFlow()

    private val _exportResult = MutableStateFlow<ExportEngine.ExportResult?>(null)
    val exportResult = _exportResult.asStateFlow()

    fun export(context: Context, format: ExportEngine.ExportFormat, scope: ExportEngine.ExportScope) {
        _isExporting.value = true
        viewModelScope.launch {
            val result = exportEngine.export(context, format, scope)
            _exportResult.value = result
            _isExporting.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    onBack: () -> Unit,
    viewModel: ExportViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle(false)
    val exportResult by viewModel.exportResult.collectAsStateWithLifecycle(null)

    var selectedFormat by remember { mutableStateOf(ExportEngine.ExportFormat.CSV) }
    var selectedScope by remember { mutableStateOf(ExportEngine.ExportScope.COMPLETE) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("خروجی گرفتن") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Warning card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = WarningOrange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "هشدار: فایل خروجی شامل محتوای پیام‌ها خواهد بود. " +
                                "لطفاً آن را در محل امنی نگهداری کنید و با افراد غیرمجاز به اشتراک نگذارید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            // Format selection
            Text(
                text = "فرمت خروجی",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormatChip(
                    label = "CSV",
                    selected = selectedFormat == ExportEngine.ExportFormat.CSV,
                    onClick = { selectedFormat = ExportEngine.ExportFormat.CSV }
                )
                FormatChip(
                    label = "JSON",
                    selected = selectedFormat == ExportEngine.ExportFormat.JSON,
                    onClick = { selectedFormat = ExportEngine.ExportFormat.JSON }
                )
                FormatChip(
                    label = "XLSX",
                    selected = selectedFormat == ExportEngine.ExportFormat.XLSX,
                    onClick = { selectedFormat = ExportEngine.ExportFormat.XLSX }
                )
            }

            // Scope selection
            Text(
                text = "محدوده داده",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ScopeRadioRow("مجموعه کامل داده‌ها", ExportEngine.ExportScope.COMPLETE,
                    selectedScope) { selectedScope = it }
                ScopeRadioRow("فقط فرستندگان", ExportEngine.ExportScope.SENDERS_ONLY,
                    selectedScope) { selectedScope = it }
                ScopeRadioRow("فقط پیام‌ها", ExportEngine.ExportScope.MESSAGES,
                    selectedScope) { selectedScope = it }
                ScopeRadioRow("دسته‌بندی‌ها", ExportEngine.ExportScope.CATEGORIES,
                    selectedScope) { selectedScope = it }
                ScopeRadioRow("نگاشت‌های فرستنده-سازمان", ExportEngine.ExportScope.SENDER_ORG_MAPPINGS,
                    selectedScope) { selectedScope = it }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Export button
            Button(
                onClick = {
                    viewModel.export(context, selectedFormat, selectedScope)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isExporting
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("در حال خروجی...")
                } else {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("شروع خروجی")
                }
            }

            // Result
            exportResult?.let { result ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.success) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (result.success) "خروجی با موفقیت ذخیره شد" else "خطا در ایجاد خروجی",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        result.filePath?.let { path ->
                            Text(
                                text = "مسیر: $path",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        result.error?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FormatChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null
    )
}

@Composable
fun ScopeRadioRow(label: String, scope: ExportEngine.ExportScope,
                   selected: ExportEngine.ExportScope, onSelect: (ExportEngine.ExportScope) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected == scope,
            onClick = { onSelect(scope) }
        )
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}


