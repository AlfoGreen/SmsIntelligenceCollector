package com.smsintelligence.collector.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val title: String) {
    object Onboarding : Screen("onboarding", "شروع")
    object Dashboard : Screen("dashboard", "داشبورد")
    object Messages : Screen("messages", "پیام‌ها")
    object Senders : Screen("senders", "فرستندگان")
    object SenderDetail : Screen("sender_detail/{senderId}", "جزئیات فرستنده") {
        fun createRoute(senderId: Long) = "sender_detail/$senderId"
    }
    object UnknownSenders : Screen("unknown_senders", "ناشناخته‌ها")
    object Categories : Screen("categories", "دسته‌بندی‌ها")
    object Export : Screen("export", "خروجی")
    object Settings : Screen("settings", "تنظیمات")
}

data class BottomNavItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Dashboard, Icons.Filled.Dashboard, "داشبورد"),
    BottomNavItem(Screen.Messages, Icons.Filled.Email, "پیام‌ها"),
    BottomNavItem(Screen.Senders, Icons.Filled.People, "فرستندگان"),
    BottomNavItem(Screen.UnknownSenders, Icons.Filled.Help, "ناشناخته"),
    BottomNavItem(Screen.Settings, Icons.Filled.Settings, "تنظیمات")
)