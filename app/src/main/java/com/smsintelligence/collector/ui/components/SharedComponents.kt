package com.smsintelligence.collector.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smsintelligence.collector.ui.theme.*
import com.smsintelligence.core.domain.model.EngagementSummary
import com.smsintelligence.core.util.PersianUtils

/**
 * Dashboard KPI card component.
 */
@Composable
fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconColor: Color = PrimaryBlue,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

/**
 * Status badge for sender type.
 */
@Composable
fun SenderTypeBadge(type: String) {
    val (bgColor, textColor, label) = when (type) {
        "ORGANIZATIONAL_NUMERIC" -> Triple(
            Color(0xFFE3F2FD), PrimaryBlue, PersianUtils.getSenderTypePersianName(type)
        )
        "SHORT_CODE" -> Triple(
            Color(0xFFE8F5E9), SuccessGreen, PersianUtils.getSenderTypePersianName(type)
        )
        "ALPHANUMERIC" -> Triple(
            Color(0xFFF3E5F5), ChartPurple, PersianUtils.getSenderTypePersianName(type)
        )
        "PERSONAL" -> Triple(
            Color(0xFFFFF3E0), WarningOrange, PersianUtils.getSenderTypePersianName(type)
        )
        "FIXED_LINE" -> Triple(
            Color(0xFFE0F7FA), InfoBlue, PersianUtils.getSenderTypePersianName(type)
        )
        else -> Triple(
            Color(0xFFF5F5F5), TextSecondary, PersianUtils.getSenderTypePersianName(type)
        )
    }

    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Category badge.
 */
@Composable
fun CategoryBadge(category: String) {
    val color = when (category) {
        "بانکی", "Banking" -> ChartBlue
        "تبلیغاتی", "Advertising" -> ChartOrange
        "احراز هویت", "Authentication" -> ChartPurple
        "دولتی", "Government" -> ChartGreen
        "مخابرات", "Telecom" -> ChartTeal
        "حمل و نقل", "Transport" -> InfoBlue
        "بیمه", "Insurance" -> WarningOrange
        "خرید کالا", "خرید و فروشگاهی", "Shopping" -> ChartGreen
        "فرهنگی", "Culture" -> ChartPurple
        "هنری", "Art" -> ChartOrange
        "ارتباطات دیجیتال", "Digital" -> ChartTeal
        "مسکن و املاک", "RealEstate" -> InfoBlue
        "خودرو", "Automotive" -> WarningOrange
        "استخدام و کاریابی", "Jobs" -> ChartBlue
        "ورزش", "Sports" -> SuccessGreen
        "غذا و رستوران", "Food" -> ChartOrange
        "مالی و سرمایه‌گذاری", "Finance" -> ChartGreen
        "نامشخص", "Unknown" -> TextHint
        else -> TextSecondary
    }

    Surface(
        color = color.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = category,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Badge for the action-based / advertising dimension.
 */
@Composable
fun EngagementBadge(type: String) {
    val (background, foreground) = when (type) {
        "ACTION_BASED" -> SuccessGreen to SuccessGreen
        "ADVERTISING" -> WarningOrange to WarningOrange
        "INFORMATIONAL" -> InfoBlue to InfoBlue
        "MIXED" -> ChartPurple to ChartPurple
        else -> TextSecondary to TextSecondary
    }

    Surface(
        color = background.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = PersianUtils.getEngagementTypePersianName(type),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Compact summary of how a sender's messages split between action-based,
 * advertising and informational.
 */
fun engagementSummaryText(summary: EngagementSummary): String {
    val parts = mutableListOf<String>()
    if (summary.actionCount > 0) {
        parts.add("کاربرمحور: ${PersianUtils.formatNumber(summary.actionCount)}")
    }
    if (summary.advertisingCount > 0) {
        parts.add("تبلیغاتی: ${PersianUtils.formatNumber(summary.advertisingCount)}")
    }
    if (summary.informationalCount > 0) {
        parts.add("اطلاع‌رسانی: ${PersianUtils.formatNumber(summary.informationalCount)}")
    }
    if (summary.unknownCount > 0) {
        parts.add("نامشخص: ${PersianUtils.formatNumber(summary.unknownCount)}")
    }
    return parts.joinToString(" · ")
}

/**
 * Confidence indicator bar.
 */
@Composable
fun ConfidenceBar(confidence: Float, modifier: Modifier = Modifier) {
    val color = when {
        confidence >= 0.8f -> SuccessGreen
        confidence >= 0.6f -> WarningOrange
        confidence >= 0.4f -> ChartOrange
        else -> ErrorRed
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LinearProgressIndicator(
            progress = { confidence },
            modifier = Modifier
                .weight(1f)
                .height(6.dp),
            color = color,
            trackColor = DividerColor
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${(confidence * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

/**
 * Empty state placeholder.
 */
@Composable
fun EmptyState(
    icon: ImageVector = Icons.Filled.Inbox,
    message: String = "داده‌ای موجود نیست"
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = TextHint
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
    }
}

/**
 * Info row component.
 */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}