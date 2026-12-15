package com.smsintelligence.collector.ui.categories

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
import com.smsintelligence.collector.ui.components.CategoryBadge
import com.smsintelligence.collector.ui.components.EmptyState
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.database.dao.MessageCategoryDao
import com.smsintelligence.core.database.dao.SmsMessageDao
import com.smsintelligence.core.database.entity.MessageCategory
import com.smsintelligence.core.util.PersianUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categoryDao: MessageCategoryDao,
    private val smsMessageDao: SmsMessageDao
) : androidx.lifecycle.ViewModel() {

    val mainCategories = categoryDao.getMainCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // This map stores counts per category name
    val categoryDistribution = smsMessageDao.getCategoryDistribution()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel = hiltViewModel()
) {
    val mainCategories by viewModel.mainCategories.collectAsStateWithLifecycle(emptyList())
    val distribution by viewModel.categoryDistribution.collectAsStateWithLifecycle(emptyList())

    if (mainCategories.isEmpty() && distribution.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.Category,
            message = "دسته‌بندی یافت نشد"
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // If we have stored categories, show them with counts
            if (mainCategories.isNotEmpty()) {
                items(mainCategories) { category ->
                    CategoryCard(category = category, distribution = distribution)
                }
            } else {
                // Show from actual data
                items(distribution) { dist ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(category = dist.main_category)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = dist.main_category,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = PersianUtils.formatNumber(dist.cnt),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryCard(
    category: MessageCategory,
    distribution: List<com.smsintelligence.core.database.dao.CategoryCount>
) {
    val count = distribution.find {
        it.main_category.equals(category.name, ignoreCase = true) ||
        it.main_category.equals(category.nameFa, ignoreCase = true)
    }?.cnt ?: 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = category.nameFa.ifEmpty { category.name },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                if (category.keywords.isNotEmpty()) {
                    Text(
                        text = "کلمات کلیدی: ${category.keywords.take(60)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextHint
                    )
                }
            }
            Text(
                text = PersianUtils.formatNumber(count),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryBlue
            )
        }
    }
}
