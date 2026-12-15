package com.alharis.security

import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlHarisApp(this) }
    }
}

data class AppFinding(val appName: String, val packageName: String, val risks: List<String>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlHarisApp(activity: ComponentActivity) {
    var selected by remember { mutableStateOf(0) }
    var scanText by remember { mutableStateOf("لم يتم إجراء فحص بعد") }
    var findings by remember { mutableStateOf<List<AppFinding>>(emptyList()) }
    var urlText by remember { mutableStateOf("") }
    var urlResult by remember { mutableStateOf("أدخل رابطاً لفحصه.") }
    var checking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFF20C997),
        background = androidx.compose.ui.graphics.Color(0xFF081522),
        surface = androidx.compose.ui.graphics.Color(0xFF102235)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("الحارس الأمني", style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = { Icon(Icons.Default.Security, contentDescription = null,
                        modifier = Modifier.padding(start = 16.dp)) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(selected == 0, { selected = 0 },
                        icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("الرئيسية") })
                    NavigationBarItem(selected == 1, { selected = 1 },
                        icon = { Icon(Icons.Default.PhoneAndroid, null) }, label = { Text("فحص الجهاز") })
                    NavigationBarItem(selected == 2, { selected = 2 },
                        icon = { Icon(Icons.Default.Wifi, null) }, label = { Text("الشبكة") })
                    NavigationBarItem(selected == 3, { selected = 3 },
                        icon = { Icon(Icons.Default.Public, null) }, label = { Text("فحص الروابط") })
                }
            }
        ) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selected) {
                    0 -> {
                        Text("مرحباً بك في مركز الحماية", style = MaterialTheme.typography.headlineSmall)
                        Card {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Shield, null, tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp))
                                Text("الحماية الأساسية جاهزة", style = MaterialTheme.typography.titleMedium)
                                Text("نفّذ الفحوصات المتاحة لمعرفة مؤشرات المخاطر على جهازك.")
                                Text("الإصدار التجريبي 0.1.0", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        FeatureCard("فحص التطبيقات والأذونات", "تحليل التطبيقات التي يسمح أندرويد للتطبيق برؤيتها.")
                        FeatureCard("فحص شبكة Wi-Fi", "عرض نوع الاتصال ومعلومات الشبكة المتاحة.")
                        FeatureCard("فحص الروابط", "التحقق من النطاق عبر خدمة URLhaus عند توفر الإنترنت.")
                    }
                    1 -> {
                        Text("فحص أمان الجهاز", style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = {
                            findings = scanLaunchableApps(activity)
                            scanText = "اكتمل الفحص المبدئي. التطبيقات الظاهرة: ${findings.size}"
                        }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Search, null); Spacer(Modifier.width(8.dp)); Text("ابدأ فحص التطبيقات")
                        }
                        Text(scanText)
                        if (findings.isEmpty()) {
                            Text("لا توجد نتائج لعرضها بعد. ملاحظة: قد لا تظهر كل تطبيقات الجهاز بسبب قيود خصوصية أندرويد.")
                        } else {
                            findings.forEach { finding ->
                                Card {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(finding.appName, style = MaterialTheme.typography.titleMedium)
                                        Text(finding.packageName, style = MaterialTheme.typography.labelSmall)
                                        if (finding.risks.isEmpty()) Text("لم تُرصد أذونات خطرة ضمن البيانات المتاحة.")
                                        else finding.risks.forEach { Text("• $it") }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        Text("فحص شبكة Wi-Fi", style = MaterialTheme.typography.headlineSmall)
                        val status = remember { getNetworkSummary(activity) }
                        Card {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Wifi, null, tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp))
                                Text(status, style = MaterialTheme.typography.bodyLarge)
                                Text("هذا الإصدار يعرض حالة الاتصال العامة فقط. لا يدّعي اكتشاف كل الأجهزة المتصلة أو اختبار إعدادات الراوتر.")
                            }
                        }
                    }
                    3 -> {
                        Text("فحص المواقع والروابط", style = MaterialTheme.typography.headlineSmall)
                        OutlinedTextField(
                            value = urlText, onValueChange = { urlText = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("أدخل الرابط أو اسم النطاق") },
                            placeholder = { Text("example.com") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            singleLine = true
                        )
                        Button(
                            enabled = !checking && urlText.isNotBlank(),
                            onClick = {
                                checking = true
                                urlResult = "جارٍ الاستعلام..."
                                scope.launch {
                                    urlResult = checkUrlhaus(urlText)
                                    checking = false
                                }
                            }, modifier = Modifier.fillMaxWidth()
                        ) { Text(if (checking) "جارٍ الفحص..." else "افحص الرابط") }
                        Card { Text(urlResult, Modifier.padding(16.dp)) }
                        Text("يعتمد هذا الفحص على واجهة URLhaus العامة لفحص النطاقات. النتيجة غير المعروفة لا تعني أن الموقع آمن، كما أن هذه الخدمة لا تغطي جميع أنواع الاحتيال.")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("الحارس الأمني • الخصوصية أولاً", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun FeatureCard(title: String, description: String) {
    Card {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(12.dp))
            Column { Text(title, style = MaterialTheme.typography.titleMedium); Text(description) }
        }
    }
}

@Suppress("DEPRECATION")
fun scanLaunchableApps(activity: ComponentActivity): List<AppFinding> {
    val pm = activity.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val apps = pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
    val riskyPermissions = mapOf(
        "android.permission.RECORD_AUDIO" to "الميكروفون",
        "android.permission.CAMERA" to "الكاميرا",
        "android.permission.READ_CONTACTS" to "جهات الاتصال",
        "android.permission.ACCESS_FINE_LOCATION" to "الموقع الدقيق",
        "android.permission.READ_SMS" to "الرسائل النصية",
        "android.permission.READ_CALL_LOG" to "سجل المكالمات"
    )
    return apps.distinctBy { it.activityInfo.packageName }.map { item ->
        val pkg = item.activityInfo.packageName
        val info = try { pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS) } catch (_: Exception) { null }
        val perms = info?.requestedPermissions?.toSet() ?: emptySet()
        val risks = riskyPermissions.filterKeys { it in perms }.values.toList()
        val label = try { item.loadLabel(pm).toString() } catch (_: Exception) { pkg }
        AppFinding(label, pkg, risks)
    }.sortedBy { it.appName.lowercase() }
}

fun getNetworkSummary(activity: ComponentActivity): String {
    val cm = activity.getSystemService(ConnectivityManager::class.java)
    val network = cm.activeNetwork ?: return "لا يوجد اتصال نشط بالإنترنت."
    val caps = cm.getNetworkCapabilities(network) ?: return "تعذر قراءة معلومات الاتصال."
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "الجهاز متصل بشبكة Wi-Fi."
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "الجهاز متصل ببيانات الهاتف."
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "الجهاز متصل عبر Ethernet."
        else -> "يوجد اتصال بالشبكة، لكن نوعه غير محدد."
    }
}

suspend fun checkUrlhaus(input: String): String = withContext(Dispatchers.IO) {
    try {
        val raw = input.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
            .substringBefore("?").substringBefore("#").lowercase()
        val host = raw.removePrefix("www.")
        if (host.isBlank() || host.contains(" ") || !host.contains(".")) {
            return@withContext "يرجى إدخال اسم نطاق صحيح مثل example.com"
        }
        val conn = (URL("https://urlhaus-api.abuse.ch/v1/host/").openConnection() as HttpURLConnection)
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        conn.outputStream.use { it.write("host=$host".toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() } ?: ""
        conn.disconnect()
        if (code !in 200..299) return@withContext "تعذر إكمال الاستعلام (HTTP $code). حاول لاحقاً."
        val json = JSONObject(body)
        when (json.optString("query_status")) {
            "ok" -> {
                val count = json.optInt("url_count", 0)
                "تحذير: قاعدة URLhaus لديها سجلات مرتبطة بهذا النطاق. عدد السجلات: $count. تجنب فتحه."
            }
            "no_results" -> "لم تُرجع URLhaus سجلات معروفة لهذا النطاق. هذا لا يثبت أنه آمن."
            else -> "لم تتوفر نتيجة حاسمة من قاعدة البيانات."
        }
    } catch (_: Exception) {
        "تعذر الاتصال بخدمة فحص الروابط. تحقق من الإنترنت وحاول لاحقاً."
    }
}
