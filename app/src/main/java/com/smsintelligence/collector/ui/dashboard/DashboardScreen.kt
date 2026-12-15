package com.smsintelligence.collector.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smsintelligence.collector.ui.components.*
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import com.smsintelligence.core.database.dao.CategoryCount
import com.smsintelligence.core.database.dao.DailyCount
import com.smsintelligence.core.database.dao.SenderMessageCount
import com.smsintelligence.core.database.dao.SenderTypeCount
import com.smsintelligence.core.domain.model.DashboardStats
import com.smsintelligence.core.util.PersianUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val preferencesDataStore: PreferencesDataStore,
    private val messageRepository: com.smsintelligence.core.data.repository.MessageRepository,
    smsMessageDao: com.smsintelligence.core.database.dao.SmsMessageDao,
    smsSenderDao: com.smsintelligence.core.database.dao.SmsSenderDao
) : androidx.lifecycle.ViewModel() {

    val isCollectionEnabled = preferencesDataStore.isCollectionEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val totalMessages = smsMessageDao.getTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val uniqueSenders = smsMessageDao.getUniqueSenderCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val organizationalSenders = smsSenderDao.getOrganizationalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val advertisingCount = smsMessageDao.getAdvertisingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val bankingCount = smsMessageDao.getBankingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val unknownSenders = smsSenderDao.getCountByType("UNKNOWN")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categoryDistribution = smsMessageDao.getCategoryDistribution()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val senderTypeDistribution = smsSenderDao.getSenderTypeDistribution()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSenders = smsMessageDao.getTopSenders(10)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyCounts = smsMessageDao.getDailyCounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val totalMessages by viewModel.totalMessages.collectAsStateWithLifecycle(0)
    val uniqueSenders by viewModel.uniqueSenders.collectAsStateWithLifecycle(0)
    val organizationalSenders by viewModel.organizationalSenders.collectAsStateWithLifecycle(0)
    val advertisingCount by viewModel.advertisingCount.collectAsStateWithLifecycle(0)
    val bankingCount by viewModel.bankingCount.collectAsStateWithLifecycle(0)
    val unknownSenders by viewModel.unknownSenders.collectAsStateWithLifecycle(0)
    val isCollectionEnabled by viewModel.isCollectionEnabled.collectAsStateWithLifecycle(true)
    val categoryDistribution by viewModel.categoryDistribution.collectAsStateWithLifecycle(emptyList())
    val senderTypeDistribution by viewModel.senderTypeDistribution.collectAsStateWithLifecycle(emptyList())
    val topSenders by viewModel.topSenders.collectAsStateWithLifecycle(emptyList())
    val dailyCounts by viewModel.dailyCounts.collectAsStateWithLifecycle(emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Collection Status
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isCollectionEnabled)
                        Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCollectionEnabled) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (isCollectionEnabled) SuccessGreen else WarningOrange
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isCollectionEnabled) "جمع‌آوری فعال است" else "جمع‌آوری غیرفعال است",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // KPI Cards Row 1
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard(
                    title = "کل پیام‌ها",
                    value = PersianUtils.formatNumber(totalMessages),
                    icon = Icons.Filled.Email,
                    iconColor = PrimaryBlue,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "فرستندگان یکتا",
                    value = PersianUtils.formatNumber(uniqueSenders),
                    icon = Icons.Filled.People,
                    iconColor = SecondaryTeal,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // KPI Cards Row 2
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard(
                    title = "سازمانی",
                    value = PersianUtils.formatNumber(organizationalSenders),
                    icon = Icons.Filled.Business,
                    iconColor = ChartPurple,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "تبلیغاتی",
                    value = PersianUtils.formatNumber(advertisingCount),
                    icon = Icons.Filled.Campaign,
                    iconColor = ChartOrange,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // KPI Cards Row 3
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard(
                    title = "بانکی",
                    value = PersianUtils.formatNumber(bankingCount),
                    icon = Icons.Filled.AccountBalance,
                    iconColor = ChartBlue,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "ناشناخته",
                    value = PersianUtils.formatNumber(unknownSenders),
                    icon = Icons.Filled.Help,
                    iconColor = ErrorRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category Distribution
        item {
            SectionHeader(title = "توزیع دسته‌بندی پیام‌ها")
        }
        if (categoryDistribution.isNotEmpty()) {
            items(categoryDistribution.take(10)) { cat ->
                CategoryRow(category = cat)
            }
        } else {
            item {
                Text(
                    text = "داده‌ای برای نمایش وجود ندارد",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextHint,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        // Sender Type Distribution
        item {
            SectionHeader(title = "توزیع نوع فرستندگان")
        }
        if (senderTypeDistribution.isNotEmpty()) {
            items(senderTypeDistribution) { st ->
                DistributionRow(
                    label = PersianUtils.getSenderTypePersianName(st.sender_type),
                    count = st.cnt
                )
            }
        }

        // Top Senders
        item {
            SectionHeader(title = "پرکاربردترین فرستندگان")
        }
        if (topSenders.isNotEmpty()) {
            items(topSenders.take(10)) { sender ->
                TopSenderRow(sender = sender)
            }
        }

        // Daily Chart
        item {
            SectionHeader(title = "پیام‌های جمع‌آوری شده - روزهای اخیر")
        }
        item {
            SimpleBarChart(data = dailyCounts)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun CategoryRow(category: CategoryCount) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(category = category.main_category)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = PersianUtils.formatNumber(category.cnt),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun DistributionRow(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = PersianUtils.formatNumber(count),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun TopSenderRow(sender: SenderMessageCount) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = sender.sender_address_normalized,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = PersianUtils.formatNumber(sender.cnt),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
fun SimpleBarChart(data: List<DailyCount>) {
    if (data.isEmpty()) {
        Text(
            text = "داده‌ای برای ۳۰ روز اخیر موجود نیست",
            style = MaterialTheme.typography.bodySmall,
            color = TextHint,
            modifier = Modifier.padding(8.dp)
        )
        return
    }

    val maxCount = data.maxOfOrNull { it.cnt } ?: 1
    val reversed = data.reversed()

    Column(modifier = Modifier.fillMaxWidth()) {
        reversed.forEach { day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = PersianUtils.toPersianDigits(day.day.takeLast(5)),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(60.dp),
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .height(16.dp)
                        .weight(1f)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction = (day.cnt.toFloat() / maxCount).coerceIn(0.02f, 1f)),
                        color = ChartBlue,
                        shape = MaterialTheme.shapes.extraSmall
                    ) {}
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = PersianUtils.formatNumber(day.cnt),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(40.dp),
                    color = TextSecondary
                )
            }
        }
    }
}


