package com.smsintelligence.collector.ui.senders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.smsintelligence.core.database.dao.ExtractedUrlDao
import com.smsintelligence.core.database.dao.SenderOrganizationMappingDao
import com.smsintelligence.core.database.entity.SmsMessage
import com.smsintelligence.core.database.entity.SmsSender
import com.smsintelligence.core.database.entity.ExtractedUrl
import com.smsintelligence.core.database.entity.SenderOrganizationMapping
import com.smsintelligence.core.util.PersianUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class SendersViewModel @Inject constructor(
    private val smsSenderDao: SmsSenderDao
) : androidx.lifecycle.ViewModel() {

    val senders = smsSenderDao.getAllSenders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val organizationalSenders = smsSenderDao.getOrganizationalSenders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun SendersScreen(
    onSenderClick: (Long) -> Unit,
    viewModel: SendersViewModel = hiltViewModel()
) {
    val senders by viewModel.senders.collectAsStateWithLifecycle(emptyList())
    var showAll by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showAll,
                onClick = { showAll = true },
                label = { Text("همه") }
            )
            FilterChip(
                selected = !showAll,
                onClick = { showAll = false },
                label = { Text("سازمانی") }
            )
        }

        val displaySenders = if (showAll) senders else senders.filter {
            it.senderType != "PERSONAL" && it.senderType != "UNKNOWN"
        }

        if (displaySenders.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.People,
                message = "فرستنده‌ای یافت نشد"
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(displaySenders, key = { it.id }) { sender ->
                    SenderCard(
                        sender = sender,
                        onClick = { onSenderClick(sender.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun SenderCard(sender: SmsSender, onClick: () -> Unit) {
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
                    text = sender.senderAddressOriginal,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue
                )
                SenderTypeBadge(type = sender.senderType)
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "پیش‌شماره: ${sender.prefix}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "تعداد: ${PersianUtils.formatNumber(sender.totalMessageCount)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (sender.probableOrganization.isNotEmpty()) {
                Text(
                    text = "سازمان احتمالی: ${sender.probableOrganization}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InfoBlue,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "اولین: ${PersianUtils.formatDateOnly(sender.firstSeenAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextHint
                )
                Text(
                    text = "آخرین: ${PersianUtils.formatDateOnly(sender.lastSeenAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextHint
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            ConfidenceBar(confidence = sender.confidenceScore)
        }
    }
}

// Sender Detail Screen
@HiltViewModel
class SenderDetailViewModel @Inject constructor(
    private val smsMessageDao: SmsMessageDao,
    private val smsSenderDao: SmsSenderDao,
    private val extractedUrlDao: ExtractedUrlDao,
    private val mappingDao: SenderOrganizationMappingDao
) : androidx.lifecycle.ViewModel() {

    private val _senderId = MutableStateFlow(0L)

    fun loadSender(senderId: Long) {
        _senderId.value = senderId
    }

    val sender: StateFlow<SmsSender?> = _senderId.flatMapLatest { id ->
        flow { emit(smsSenderDao.getById(id)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messages: StateFlow<List<SmsMessage>> = _senderId.flatMapLatest { id ->
        smsMessageDao.getMessagesBySender(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val urls: StateFlow<List<ExtractedUrl>> = _senderId.flatMapLatest { id ->
        flow { emit(extractedUrlDao.getUrlsBySenderId(id)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mappings: StateFlow<List<SenderOrganizationMapping>> = _senderId.flatMapLatest { id ->
        flow { emit(mappingDao.getMappingsBySenderId(id)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SenderDetailScreen(
    senderId: Long,
    onBack: () -> Unit,
    viewModel: SenderDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(senderId) {
        viewModel.loadSender(senderId)
    }

    val sender by viewModel.sender.collectAsStateWithLifecycle(null)
    val messages by viewModel.messages.collectAsStateWithLifecycle(emptyList())
    val urls by viewModel.urls.collectAsStateWithLifecycle(emptyList())
    val mappings by viewModel.mappings.collectAsStateWithLifecycle(emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("جزئیات فرستنده") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                }
            )
        }
    ) { padding ->
        sender?.let { s ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Sender Info
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = s.senderAddressOriginal,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SenderTypeBadge(type = s.senderType)
                        Spacer(modifier = Modifier.height(12.dp))
                        InfoRow("نرمال‌سازی شده", s.senderAddressNormalized)
                        InfoRow("پیش‌شماره", s.prefix)
                        InfoRow("فرمت", PersianUtils.getSenderFormatPersianName(s.senderFormat))
                        InfoRow("سازمان احتمالی", s.probableOrganization.ifEmpty { "نامشخص" })
                        InfoRow("وضعیت تأیید", PersianUtils.getVerificationStatusPersianName(s.verificationStatus))
                        InfoRow("تعداد پیام", PersianUtils.formatNumber(s.totalMessageCount))
                        InfoRow("اولین مشاهده", PersianUtils.formatDate(s.firstSeenAt))
                        InfoRow("آخرین مشاهده", PersianUtils.formatDate(s.lastSeenAt))
                        ConfidenceBar(confidence = s.confidenceScore, modifier = Modifier.padding(top = 8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Messages from this sender
                Text(
                    text = "پیام‌های این فرستنده (${PersianUtils.formatNumber(messages.size)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                messages.take(20).forEach { msg ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CategoryBadge(category = msg.mainCategory)
                                if (msg.containsOtp) {
                                    Text("OTP", style = MaterialTheme.typography.labelSmall,
                                        color = WarningOrange)
                                }
                            }
                            Text(
                                text = msg.messageBody,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2
                            )
                            Text(
                                text = PersianUtils.formatDate(msg.receivedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextHint
                            )
                        }
                    }
                }

                // URLs
                if (urls.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "لینک‌های استخراج شده (${urls.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    urls.take(10).forEach { url ->
                        Text(
                            text = url.normalizedDomain.ifEmpty { url.originalUrl },
                            style = MaterialTheme.typography.bodySmall,
                            color = InfoBlue,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }

                // Organization mappings
                if (mappings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "نگاشت‌های سازمانی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    mappings.forEach { m ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "${m.organizationName} ${if (m.brandName.isNotEmpty()) "- ${m.brandName}" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                InfoRow("نوع ارتباط", m.relationshipType)
                                InfoRow("امتیاز", "${(m.confidenceScore * 100).toInt()}%")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        } ?: run {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}
