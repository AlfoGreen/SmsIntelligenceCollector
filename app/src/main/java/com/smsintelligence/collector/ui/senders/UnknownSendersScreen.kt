package com.smsintelligence.collector.ui.senders

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smsintelligence.collector.ui.components.*
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.database.dao.SmsMessageDao
import com.smsintelligence.core.database.dao.SmsSenderDao
import com.smsintelligence.core.database.entity.SmsSender
import com.smsintelligence.core.domain.model.EngagementSummary
import com.smsintelligence.core.domain.model.summarizeBySender
import com.smsintelligence.core.util.PersianUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UnknownSendersViewModel @Inject constructor(
    private val smsSenderDao: SmsSenderDao,
    private val smsMessageDao: SmsMessageDao
) : androidx.lifecycle.ViewModel() {

    val unknownSenders: StateFlow<List<SenderWithBehavior>> = combine(
        smsSenderDao.getUnknownSenders(),
        smsMessageDao.getEngagementCountsBySender()
    ) { senders, engagementCounts ->
        val summaries = summarizeBySender(engagementCounts)
        senders.map { sender ->
            val summary = summaries[sender.id] ?: EngagementSummary()
            SenderWithBehavior(
                sender = sender,
                engagement = summary,
                behavior = summary.behaviorType
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSenderType(sender: SmsSender, newType: String) {
        viewModelScope.launch {
            smsSenderDao.update(
                sender.copy(
                    senderType = newType,
                    verificationStatus = "REVIEWED",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateOrganization(sender: SmsSender, organization: String) {
        viewModelScope.launch {
            smsSenderDao.update(
                sender.copy(
                    probableOrganization = organization,
                    verificationStatus = "REVIEWED",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}

@Composable
fun UnknownSendersScreen(
    viewModel: UnknownSendersViewModel = hiltViewModel()
) {
    val senders by viewModel.unknownSenders.collectAsStateWithLifecycle(emptyList())
    var selectedSender by remember { mutableStateOf<SmsSender?>(null) }
    var showClassifyDialog by remember { mutableStateOf(false) }

    if (senders.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.CheckCircle,
            message = "فرستنده ناشناخته‌ای وجود ندارد"
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    text = "${senders.size} فرستنده نیازمند بررسی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "برای طبقه‌بندی هر فرستنده روی آن کلیک کنید",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            items(senders, key = { it.sender.id }) { item ->
                val sender = item.sender
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sender.senderAddressOriginal,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarningOrange
                            )
                            Text(
                                text = "${sender.totalMessageCount} پیام",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        if (sender.prefix.isNotEmpty()) {
                            Text(
                                text = "پیش‌شماره: ${sender.prefix}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EngagementBadge(type = item.behavior)
                            val summaryText = engagementSummaryText(item.engagement)
                            if (summaryText.isNotEmpty()) {
                                Text(
                                    text = summaryText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    viewModel.updateSenderType(sender, "PERSONAL")
                                },
                                label = { Text("شخصی", style = MaterialTheme.typography.labelSmall) }
                            )
                            AssistChip(
                                onClick = {
                                    viewModel.updateSenderType(sender, "ORGANIZATIONAL_NUMERIC")
                                },
                                label = { Text("سازمانی", style = MaterialTheme.typography.labelSmall) }
                            )
                            AssistChip(
                                onClick = {
                                    viewModel.updateSenderType(sender, "ALPHANUMERIC")
                                },
                                label = { Text("خدماتی", style = MaterialTheme.typography.labelSmall) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    viewModel.updateSenderType(sender, "FIXED_LINE")
                                },
                                label = { Text("خط ثابت", style = MaterialTheme.typography.labelSmall) }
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
private fun ClassifyDialog(
    onDismiss: () -> Unit,
    onClassify: (String) -> Unit
) {
    var selectedType by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("طبقه‌بندی فرستنده") },
        text = {
            Column {
                RadioButtonRow("شخصی", "PERSONAL", selectedType) { selectedType = it }
                RadioButtonRow("سازمانی عددی", "ORGANIZATIONAL_NUMERIC", selectedType) { selectedType = it }
                RadioButtonRow("کد کوتاه", "SHORT_CODE", selectedType) { selectedType = it }
                RadioButtonRow("حرفی-عددی", "ALPHANUMERIC", selectedType) { selectedType = it }
                RadioButtonRow("خط ثابت", "FIXED_LINE", selectedType) { selectedType = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (selectedType.isNotEmpty()) {
                        onClassify(selectedType)
                        onDismiss()
                    }
                }
            ) {
                Text("تأیید")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun RadioButtonRow(
    label: String,
    value: String,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected == value,
            onClick = { onSelect(value) }
        )
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
