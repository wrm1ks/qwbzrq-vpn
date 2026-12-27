package dev.qwbzrq.vpn

import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URI

private enum class Mode { BYPASS, VPN }
private data class ServerConfig(
    val id: String,
    val title: String,
    val protocol: String,
    val address: String,
    val raw: String
)

private fun sourceFor(mode: Mode) = if (mode == Mode.BYPASS)
    "https://raw.githubusercontent.com/zieng2/wl/main/vless_universal.txt"
else "https://vpn.enot.dev/234d24ae-a506-4943-995a-c179d5b594e0"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QwbzrqApp() }
    }
}

@Composable
private fun QwbzrqApp() {
    var mode by remember { mutableStateOf(Mode.BYPASS) }
    var bypassConfigs by remember { mutableStateOf(emptyList<ServerConfig>()) }
    var vpnConfigs by remember { mutableStateOf(emptyList<ServerConfig>()) }
    var selectedBypass by remember { mutableIntStateOf(-1) }
    var selectedVpn by remember { mutableIntStateOf(-1) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Нажми «Обновить конфигурации»") }
    var error by remember { mutableStateOf<String?>(null) }
    var showConnectInfo by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val configs = if (mode == Mode.BYPASS) bypassConfigs else vpnConfigs
    val selectedIndex = if (mode == Mode.BYPASS) selectedBypass else selectedVpn
    val selectedConfig = configs.getOrNull(selectedIndex)

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF9B7BFF), background = Color(0xFF0D0B14),
        surface = Color(0xFF191522)
    )) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF0D0B14)) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("qwbzrq", fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("VPN", fontSize = 12.sp, letterSpacing = 5.sp, color = Color(0xFFAA9BCB))
                Spacer(Modifier.height(22.dp))

                Row(Modifier.fillMaxWidth().background(Color(0xFF191522), RoundedCornerShape(18.dp)).padding(5.dp)) {
                    ModeTab("Обход глушилок", mode == Mode.BYPASS, true, Modifier.weight(1f)) {
                        mode = Mode.BYPASS; status = "Режим обхода"; error = null
                    }
                    ModeTab("Обычный VPN", mode == Mode.VPN, false, Modifier.weight(1f)) {
                        mode = Mode.VPN; status = "Обычный VPN"; error = null
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("СЕРВЕРЫ", color = Color(0xFFD8C9FF), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${configs.size} шт.", color = Color(0xFF8F849F), fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))

                if (configs.isEmpty()) {
                    Box(
                        Modifier.fillMaxWidth().height(116.dp)
                            .background(Color(0xFF191522), RoundedCornerShape(16.dp))
                            .border(1.dp, Color(0xFF30283D), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (loading) "Получаем список серверов…" else "Список пока пуст
Нажми «Обновить конфигурации»",
                            color = Color(0xFF9E94B0), fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().weight(1f, fill = true),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(configs) { index, item ->
                            ConfigRow(item, index == selectedIndex) {
                                if (mode == Mode.BYPASS) selectedBypass = index else selectedVpn = index
                                status = "Выбран: ${item.title}"
                            }
                        }
                    }
                }

                if (configs.isEmpty()) Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showConnectInfo = true },
                    enabled = selectedConfig != null && !loading,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(15.dp)
                ) { Text("ПОДКЛЮЧИТЬСЯ", fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                Spacer(Modifier.height(9.dp))
                OutlinedButton(
                    onClick = {
                        loading = true; error = null; status = "Загружаем список…"
                        val requestedMode = mode
                        scope.launch {
                            try {
                                val downloaded = withContext(Dispatchers.IO) { downloadText(sourceFor(requestedMode)) }
                                val parsed = parseConfigs(downloaded)
                                if (requestedMode == Mode.BYPASS) {
                                    bypassConfigs = parsed
                                    selectedBypass = if (parsed.isEmpty()) -1 else 0
                                } else {
                                    vpnConfigs = parsed
                                    selectedVpn = if (parsed.isEmpty()) -1 else 0
                                }
                                status = if (parsed.isEmpty()) "Сервер ответил, но конфигурации не распознаны" else "Загружено: ${parsed.size}"
                            } catch (e: Exception) {
                                error = e.message ?: "Неизвестная ошибка"
                                status = "Не удалось загрузить конфигурации"
                            } finally { loading = false }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(15.dp)
                ) { Text(if (loading) "ЗАГРУЗКА…" else "ОБНОВИТЬ КОНФИГУРАЦИИ") }

                Spacer(Modifier.height(8.dp))
                Text(status, color = Color(0xFFBDB3CE), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                error?.let { Text(it, color = Color(0xFFFF8B8B), fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                if (mode == Mode.BYPASS) {
                    Spacer(Modifier.height(7.dp))
                    Text("BETA", color = Color(0xFFFFC56D), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(Color(0xFF3B2C1C), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp))
                }
                Spacer(Modifier.height(5.dp))
                Text("qwbzrq VPN • 0.2.0 Alpha", color = Color(0xFF6F667E), fontSize = 10.sp)
            }
        }
    }

    if (showConnectInfo) {
        AlertDialog(
            onDismissRequest = { showConnectInfo = false },
            title = { Text("Подключение") },
            text = { Text("Конфигурация «${selectedConfig?.title}» выбрана. Сейчас в приложении ещё нет встроенного Xray VPN-движка, поэтому запуск туннеля пока недоступен. Я не буду показывать фиктивное подключение — следующий этап добавит настоящий VPN-сервис.") },
            confirmButton = { TextButton(onClick = { showConnectInfo = false }) { Text("Понятно") } }
        )
    }
}

@Composable
private fun ConfigRow(item: ServerConfig, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) Color(0xFF302347) else Color(0xFF191522), RoundedCornerShape(14.dp))
            .border(1.dp, if (selected) Color(0xFF8E6CE0) else Color(0xFF30283D), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).background(if (selected) Color(0xFFB69AFF) else Color(0xFF62576F), CircleShape))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.protocol}  •  ${item.address}", color = Color(0xFF9E94B0), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) Text("✓", color = Color(0xFFB69AFF), fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ModeTab(title: String, selected: Boolean, beta: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.background(if (selected) Color(0xFF382A55) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 11.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = if (selected) Color.White else Color(0xFF9E94B0), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        if (beta) Text("BETA", color = Color(0xFFFFC56D), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

private fun parseConfigs(response: String): List<ServerConfig> {
    val candidates = linkedSetOf<String>()
    fun collect(text: String) {
        text.lineSequence().forEach { line ->
            val cleaned = line.trim().removePrefix("\uFEFF").trim('"', '\'', ',', '[', ']', ' ')
            if (cleaned.startsWith("vless://", true) || cleaned.startsWith("vmess://", true) ||
                cleaned.startsWith("trojan://", true) || cleaned.startsWith("ss://", true)) {
                candidates.add(cleaned)
            }
        }
    }
    collect(response)
    if (candidates.isEmpty()) {
        val compact = response.trim().replace("\\s".toRegex(), "")
        val decoded = try { String(Base64.decode(compact, Base64.DEFAULT), Charsets.UTF_8) } catch (_: Exception) { "" }
        if (decoded.isNotBlank()) collect(decoded)
    }
    return candidates.mapIndexed { index, raw ->
        val protocol = raw.substringBefore("://").uppercase()
        val label = try {
            val fragment = raw.substringAfter('#', "").takeIf { it.isNotBlank() }
            if (fragment != null) java.net.URLDecoder.decode(fragment, "UTF-8") else null
        } catch (_: Exception) { null }
        val host = try { URI(raw.substringBefore('#')).host } catch (_: Exception) { null }
        val address = host ?: "сервер"
        ServerConfig(raw.hashCode().toString(), label ?: "$protocol • $address", protocol, address, raw)
    }
}

private fun downloadText(address: String): String {
    val connection = URL(address).openConnection() as HttpURLConnection
    connection.connectTimeout = 20000
    connection.readTimeout = 30000
    connection.requestMethod = "GET"
    connection.instanceFollowRedirects = true
    connection.setRequestProperty("User-Agent", "qwbzrq-vpn/0.2")
    connection.setRequestProperty("Accept", "text/plain, */*")
    return try {
        val code = connection.responseCode
        if (code !in 200..299) error("HTTP $code")
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally { connection.disconnect() }
}
