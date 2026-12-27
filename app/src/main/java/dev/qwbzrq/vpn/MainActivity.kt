package dev.qwbzrq.vpn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

private enum class Mode { BYPASS, VPN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QwbzrqApp() }
    }
}

@Composable
private fun QwbzrqApp() {
    var mode by remember { mutableStateOf(Mode.BYPASS) }
    var status by remember { mutableStateOf("Конфигурации ещё не загружены") }
    var loading by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val source = if (mode == Mode.BYPASS)
        "https://raw.githubusercontent.com/zieng2/wl/main/vless_universal.txt"
    else "https://vpn.enot.dev/234d24ae-a506-4943-995a-c179d5b594e0"

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF9B7BFF),
            background = Color(0xFF0D0B14),
            surface = Color(0xFF191522)
        )
    ) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF0D0B14)) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(20.dp))
                Text("qwbzrq", fontSize = 34.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("VPN", fontSize = 13.sp, letterSpacing = 5.sp, color = Color(0xFFAA9BCB))
                Spacer(Modifier.height(36.dp))

                Row(
                    Modifier.fillMaxWidth()
                        .background(Color(0xFF191522), RoundedCornerShape(18.dp))
                        .padding(5.dp)
                ) {
                    ModeTab("Обход глушилок", mode == Mode.BYPASS, true,
                        Modifier.weight(1f)) { mode = Mode.BYPASS; count = 0; status = "Выбран режим обхода"; error = null }
                    ModeTab("Обычный VPN", mode == Mode.VPN, false,
                        Modifier.weight(1f)) { mode = Mode.VPN; count = 0; status = "Выбран обычный VPN"; error = null }
                }

                Spacer(Modifier.height(42.dp))
                Box(
                    Modifier.size(150.dp)
                        .background(
                            Brush.radialGradient(listOf(Color(0xFF493477), Color(0xFF1B1528), Color(0xFF111019))),
                            CircleShape
                        )
                        .border(1.dp, Color(0xFF7156A8), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Q", fontSize = 64.sp, fontWeight = FontWeight.Light, color = Color(0xFFD8C9FF))
                }
                Spacer(Modifier.height(22.dp))
                Text("Не подключено", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (mode == Mode.BYPASS) "Режим обхода глушилок" else "Обычное VPN-соединение",
                    color = Color(0xFF9E94B0), fontSize = 13.sp
                )
                Spacer(Modifier.height(30.dp))

                Button(
                    onClick = { status = "Движок VPN будет добавлен следующим этапом"; error = null },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("ПОДКЛЮЧИТЬ", fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }

                Spacer(Modifier.height(22.dp))
                OutlinedButton(
                    onClick = {
                        loading = true
                        error = null
                        status = "Загружаем конфигурации…"
                        scope.launch {
                            try {
                                val text = withContext(Dispatchers.IO) { downloadText(source) }
                                count = text.lineSequence().count { it.trim().startsWith("vless://") || it.trim().startsWith("vmess://") || it.trim().startsWith("trojan://") || it.trim().startsWith("ss://") }
                                status = if (count > 0) "Получено конфигураций: $count" else "Источник ответил, но подходящие конфигурации не найдены"
                            } catch (e: Exception) {
                                error = e.message ?: "Неизвестная ошибка"
                                status = "Не удалось обновить конфигурации"
                            } finally { loading = false }
                        }
                    },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text(if (loading) "ЗАГРУЗКА…" else "ОБНОВИТЬ КОНФИГУРАЦИИ") }

                Spacer(Modifier.height(14.dp))
                Text(status, color = Color(0xFFBDB3CE), fontSize = 13.sp)
                error?.let { Text(it, color = Color(0xFFFF8B8B), fontSize = 12.sp) }
                Spacer(Modifier.weight(1f))
                if (mode == Mode.BYPASS) {
                    Text("BETA", color = Color(0xFFFFC56D), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(Color(0xFF3B2C1C), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text("qwbzrq VPN • 0.1.0 Alpha", color = Color(0xFF6F667E), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ModeTab(title: String, selected: Boolean, beta: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.background(if (selected) Color(0xFF382A55) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 13.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = if (selected) Color.White else Color(0xFF9E94B0), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (beta) Text("BETA", color = Color(0xFFFFC56D), fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

private fun downloadText(address: String): String {
    val connection = URL(address).openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 20000
    connection.requestMethod = "GET"
    connection.setRequestProperty("User-Agent", "qwbzrq-vpn/0.1")
    return try {
        if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally { connection.disconnect() }
}
