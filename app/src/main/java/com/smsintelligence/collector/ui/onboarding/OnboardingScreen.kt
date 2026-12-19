package com.smsintelligence.collector.ui.onboarding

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smsintelligence.collector.R
import com.smsintelligence.core.data.datastore.PreferencesDataStore
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    onRequestPermission: () -> Unit,
    onConsent: () -> Unit
) {
    val context = LocalContext.current
    var currentPage by remember { mutableIntStateOf(0) }
    val totalPages = 3

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Progress indicator
        LinearProgressIndicator(
            progress = { (currentPage + 1).toFloat() / totalPages },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        when (currentPage) {
            0 -> WelcomePage(
                onNext = { currentPage = 1 }
            )
            1 -> ConsentPage(
                onNext = { currentPage = 2 },
                onConsent = onConsent
            )
            2 -> PermissionPage(
                onRequestPermission = onRequestPermission,
                onFinish = onComplete
            )
        }
    }
}

@Composable
private fun WelcomePage(onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Security,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.onboarding_title),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.onboarding_subtitle),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Features
        FeatureItem(Icons.Filled.Search, "شناسایی هوشمند فرستندگان سازمانی")
        FeatureItem(Icons.Filled.Category, "طبقه‌بندی خودکار پیام‌ها")
        FeatureItem(Icons.Filled.Shield, "حفظ حریم خصوصی و امنیت داده‌ها")
        FeatureItem(Icons.Filled.Assessment, "داشبورد تحلیلی فارسی")

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("شروع")
        }
    }
}

@Composable
private fun FeatureItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun ConsentPage(onNext: () -> Unit, onConsent: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Icon(
            imageVector = Icons.Filled.VerifiedUser,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "حریم خصوصی و رضایت کاربر",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ConsentItem("✓", "پیامک‌های شخصی (شماره‌های 09xx) هرگز ذخیره نمی‌شوند")
                Spacer(modifier = Modifier.height(8.dp))
                ConsentItem("✓", "رمزهای یکبار مصرف (OTP) ذخیره نمی‌شوند")
                Spacer(modifier = Modifier.height(8.dp))
                ConsentItem("✓", "اطلاعات بانکی و کارت‌های بانکی حذف می‌شوند")
                Spacer(modifier = Modifier.height(8.dp))
                ConsentItem("✓", "داده‌ها به صورت پیش‌فرض روی دستگاه شما می‌مانند")
                Spacer(modifier = Modifier.height(8.dp))
                ConsentItem("✓", "همگام‌سازی نیازمند تأیید صریح شماست")
                Spacer(modifier = Modifier.height(8.dp))
                ConsentItem("✓", "می‌توانید در هر زمان تمام داده‌ها را حذف کنید")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "با ادامه، شما با جمع‌آوری پیامک‌های سازمانی و خدماتی مطابق با شرایط فوق موافقت می‌نمایید.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                onConsent()
                onNext()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("موافقم و ادامه می‌دهم")
        }
    }
}

@Composable
private fun ConsentItem(bullet: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = bullet,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(24.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun PermissionPage(
    onRequestPermission: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Sms,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "دسترسی به پیامک",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "برای شناسایی فرستندگان سازمانی و خدماتی، برنامه نیاز به دسترسی به پیامک‌های دریافتی دارد.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "بدون این دسترسی، برنامه نمی‌تواند پیامک‌های دریافتی را پردازش کند اما می‌توانید اطلاعات موجود را مشاهده کنید.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        OutlinedButton(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Key, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("اعطای دسترسی به پیامک")
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("بعداً انجام می‌دهم")
        }
    }
}