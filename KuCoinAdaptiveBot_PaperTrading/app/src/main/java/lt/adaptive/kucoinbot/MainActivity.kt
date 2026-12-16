package lt.adaptive.kucoinbot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = KucoinRepository()
        val engine = PaperTradingEngine()
        setContent {
            MaterialTheme {
                var quotes by remember { mutableStateOf<List<MarketQuote>>(emptyList()) }
                var snapshot by remember { mutableStateOf(engine.snapshot()) }
                var status by remember { mutableStateOf("Paspausk „Pradėti demonstraciją“.") }
                var running by remember { mutableStateOf(false) }
                var loading by remember { mutableStateOf(false) }

                LaunchedEffect(running) {
                    if (running) {
                        while (isActive) {
                            try {
                                quotes = repository.getQuotes()
                                snapshot = engine.onQuotes(quotes)
                                status = "Rinkos duomenys atnaujinti."
                            } catch (e: Exception) {
                                status = "Ryšio klaida: ${e.message ?: "nepavyko gauti duomenų"}"
                            }
                            delay(5000)
                        }
                    }
                }

                Scaffold { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("KuCoin Adaptive Bot", style = MaterialTheme.typography.headlineSmall)
                        Text("PAPER TRADING · Classic Futures · 3x · Isolated")
                        Text("Tik imitacija. Tikri pavedimai techniškai neįgyvendinti.")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { running = true }, enabled = !running) { Text("Pradėti") }
                            OutlinedButton(onClick = { running = false }, enabled = running) { Text("Sustabdyti") }
                        }
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text("Virtualus balansas", style = MaterialTheme.typography.labelMedium)
                                Text("${fmt(snapshot.balance)} USDT", style = MaterialTheme.typography.headlineSmall)
                                Text("Equity: ${fmt(snapshot.equity)} USDT")
                                Text("Dienos limitas: 3 % · Rizika sandoriui: 1 %")
                                Text("Atviros pozicijos: ${snapshot.positions.size}/3")
                            }
                        }
                        Text(status, style = MaterialTheme.typography.bodySmall)
                        Text("Rinkos kainos", style = MaterialTheme.typography.titleMedium)
                        LazyColumn(
                            Modifier.weight(1f, fill = true),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(quotes) { q ->
                                Card(Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(q.alias, style = MaterialTheme.typography.titleSmall)
                                            Text(q.contractSymbol, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(fmt(q.last) + " USDT")
                                    }
                                }
                            }
                            item { Text("Atviros pozicijos", style = MaterialTheme.typography.titleMedium) }
                            items(snapshot.positions) { p ->
                                Text("${p.side} ${p.symbol} · įėjimas ${fmt(p.entry)} · SL ${fmt(p.stop)} · TP ${fmt(p.target)}")
                            }
                            item { Text("Sandorių istorija", style = MaterialTheme.typography.titleMedium) }
                            items(snapshot.history) { t ->
                                Text("${t.side} ${t.symbol} · ${t.reason} · ${fmt(t.pnl)} USDT")
                            }
                        }
                    }
                }
            }
        }
    }

    private fun fmt(value: Double) = String.format(Locale.US, "%.4f", value)
}
