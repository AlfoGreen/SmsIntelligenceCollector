package com.smsintelligence.collector.ui.messages

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smsintelligence.collector.ui.components.*
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.database.dao.SmsMessageDao
import com.smsintelligence.core.database.entity.SmsMessage
import com.smsintelligence.core.util.PersianUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class MessagesViewModel @Inject constructor(
    smsMessageDao: SmsMessageDao
) : androidx.lifecycle.ViewModel() {

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _showOnlyWithUrl = MutableStateFlow(false)
    val showOnlyWithUrl = _showOnlyWithUrl.asStateFlow()

    val messages: StateFlow<List<SmsMessage>> = combine(
        _selectedCategory, _showOnlyWithUrl
    ) { category, onlyUrl ->
        category to onlyUrl
    }.flatMapLatest { (category, onlyUrl) ->
        when {
            category != null -> smsMessageDao.getMessagesByCategory(category)
            onlyUrl -> smsMessageDao.getMessagesWithUrl()
            else -> smsMessageDao.getAllMessages()
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    fun setCategoryFilter(category: String?) {
        _selectedCategory.value = category
    }

    fun toggleUrlFilter() {
        _showOnlyWithUrl.value = !_showOnlyWithUrl.value
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagesScreen(
    viewModel: MessagesViewModel = hiltViewModel()
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle(emptyList())
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle(null)
    val showOnlyWithUrl by viewModel.showOnlyWithUrl.collectAsStateWithLifecycle(false)

    var showFilterDialog by remember { mutableStateOf(false) }
    var showDetailDialog by remember { mutableStateOf<SmsMessage?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null && !showOnlyWithUrl,
                onClick = { viewModel.setCategoryFilter(null) },
                label = { Text("همه") }
            )
            FilterChip(
                selected = showOnlyWithUrl,
                onClick = { viewModel.toggleUrlFilter() },
                label = { Text("دارای لینک") }
            )
            if (selectedCategory != null) {
                FilterChip(
                    selected = true,
                    onClick = { viewModel.setCategoryFilter(null) },
                    label = { Text(selectedCategory ?: "") },
                    trailingIcon = {
                        Icon(Icons.Filled.Close, contentDescription = "حذف",
                            modifier = Modifier.size(16.dp))
                    }
                )
            }
        }

        if (messages.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Email,
                message = "پیامی یافت نشد"
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageCard(
                        message = message,
                        onClick = { showDetailDialog = message }
                    )
                }
            }
        }
    }

    // Detail dialog
    showDetailDialog?.let { message ->
        AlertDialog(
            onDismissRequest = { showDetailDialog = null },
            title = { Text("جزئیات پیام") },
            text = {
                Column {
                    InfoRow("فرستنده", message.senderAddressOriginal)
                    InfoRow("نرمال‌سازی", message.senderAddressNormalized)
                    InfoRow("دسته‌بندی", message.mainCategory)
                    if (message.subCategory.isNotEmpty()) {
                        InfoRow("زیرمجموعه", message.subCategory)
                    }
                    InfoRow("زمان", PersianUtils.formatDate(message.receivedAt))
                    InfoRow("امتیاز اطمینان", "${(message.classificationConfidence * 100).toInt()}%")
                    InfoRow("روش", message.classificationMethod)
                    InfoRow(
                        "نوع رفتار",
                        PersianUtils.getEngagementTypePersianName(message.engagementType)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "متن پیام:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = message.messageBody,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetailDialog = null }) {
                    Text("بستن")
                }
            }
        )
    }
}

@Composable
fun MessageCard(
    message: SmsMessage,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.senderAddressOriginal,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (message.containsUrl) {
                        Icon(
                            Icons.Filled.Link,
                            contentDescription = "URL",
                            modifier = Modifier.size(14.dp),
                            tint = InfoBlue
                        )
                    }
                    if (message.containsOtp) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "OTP",
                            modifier = Modifier.size(14.dp),
                            tint = WarningOrange
                        )
                    }
                    CategoryBadge(category = message.mainCategory)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = message.messageBody,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = PersianUtils.formatDate(message.receivedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextHint
                )
                EngagementBadge(type = message.engagementType)
            }
        }
    }
}
