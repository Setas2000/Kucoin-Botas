package lt.adaptive.kucoinbot

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class PaperPosition(
    val symbol: String,
    val side: String,
    val entry: Double,
    val quantity: Double,
    val stop: Double,
    val target: Double,
    val margin: Double,
    val openedAt: Long
)

data class ClosedTrade(
    val symbol: String,
    val side: String,
    val entry: Double,
    val exit: Double,
    val pnl: Double,
    val reason: String
)

data class BotSnapshot(
    val balance: Double,
    val equity: Double,
    val dayStartBalance: Double,
    val pausedForDailyLoss: Boolean,
    val positions: List<PaperPosition>,
    val history: List<ClosedTrade>,
    val message: String
)

class PaperTradingEngine(
    initialBalance: Double = 1000.0,
    private val leverage: Double = 3.0,
    private val riskPerTrade: Double = 0.01,
    private val dailyLossLimit: Double = 0.03,
    private val maxPositions: Int = 3,
    private val stopDistance: Double = 0.012,
    private val targetDistance: Double = 0.024,
    private val takerFee: Double = 0.0006
) {
    private var balance = initialBalance
    private var dayStartBalance = initialBalance
    private val positions = mutableListOf<PaperPosition>()
    private val history = mutableListOf<ClosedTrade>()
    private val prices = mutableMapOf<String, MutableList<Double>>()
    private var message = "Demonstracinis režimas. Realūs pavedimai išjungti."

    @Synchronized
    fun onQuotes(quotes: List<MarketQuote>): BotSnapshot {
        quotes.forEach { q ->
            val series = prices.getOrPut(q.alias) { mutableListOf() }
            series.add(q.last)
            while (series.size > 60) series.removeAt(0)
            managePosition(q)
        }

        val dailyLoss = (dayStartBalance - equity(quotes)) / dayStartBalance
        val paused = dailyLoss >= dailyLossLimit
        if (!paused) {
            quotes.forEach { q ->
                if (positions.size < maxPositions && positions.none { it.symbol == q.alias }) {
                    val signal = signalFor(q.alias)
                    if (signal != null) openPosition(q, signal)
                }
            }
        } else {
            message = "Pasiektas 3 % dienos nuostolio limitas. Nauji sandoriai sustabdyti."
        }
        return snapshot(quotes, paused)
    }

    private fun signalFor(symbol: String): String? {
        val p = prices[symbol] ?: return null
        if (p.size < 30) return null
        val fastNow = p.takeLast(8).average()
        val slowNow = p.takeLast(24).average()
        val fastPrev = p.dropLast(1).takeLast(8).average()
        val slowPrev = p.dropLast(1).takeLast(24).average()
        val last = p.last()
        val momentum = (last / p[p.size - 6] - 1.0)
        // Conservative demo signal: moving-average cross confirmation plus short-term momentum.
        return when {
            fastPrev <= slowPrev && fastNow > slowNow && momentum > 0.001 -> "LONG"
            fastPrev >= slowPrev && fastNow < slowNow && momentum < -0.001 -> "SHORT"
            else -> null
        }
    }

    private fun openPosition(q: MarketQuote, side: String) {
        val riskUsd = balance * riskPerTrade
        val stopGap = q.last * stopDistance
        if (stopGap <= 0.0) return
        val qty = riskUsd / stopGap
        val notional = qty * q.last
        val margin = notional / leverage
        if (margin > balance * 0.95 || qty <= 0.0) return
        val entry = if (side == "LONG") q.ask else q.bid
        val adjustedQty = riskUsd / (entry * stopDistance)
        val actualMargin = adjustedQty * entry / leverage
        if (actualMargin > balance * 0.95) return
        val stop = if (side == "LONG") entry * (1.0 - stopDistance) else entry * (1.0 + stopDistance)
        val target = if (side == "LONG") entry * (1.0 + targetDistance) else entry * (1.0 - targetDistance)
        val fee = adjustedQty * entry * takerFee
        balance -= fee
        positions.add(PaperPosition(q.alias, side, entry, adjustedQty, stop, target, actualMargin, System.currentTimeMillis()))
        message = "$side ${q.alias} demonstracinė pozicija atidaryta."
    }

    private fun managePosition(q: MarketQuote) {
        val pos = positions.firstOrNull { it.symbol == q.alias } ?: return
        val exit = when (pos.side) {
            "LONG" -> when { q.last <= pos.stop -> "STOP LOSS"; q.last >= pos.target -> "TAKE PROFIT"; else -> null }
            else -> when { q.last >= pos.stop -> "STOP LOSS"; q.last <= pos.target -> "TAKE PROFIT"; else -> null }
        } ?: return
        closePosition(pos, q.last, exit)
    }

    private fun closePosition(pos: PaperPosition, price: Double, reason: String) {
        val direction = if (pos.side == "LONG") 1.0 else -1.0
        val gross = (price - pos.entry) * pos.quantity * direction
        val exitFee = price * pos.quantity * takerFee
        val pnl = gross - exitFee
        balance += pnl
        positions.remove(pos)
        history.add(0, ClosedTrade(pos.symbol, pos.side, pos.entry, price, pnl, reason))
        while (history.size > 100) history.removeAt(history.lastIndex)
        message = "${pos.symbol}: $reason (${String.format("%.2f", pnl)} USDT)."
    }

    private fun equity(quotes: List<MarketQuote>): Double {
        val map = quotes.associateBy { it.alias }
        val unrealized = positions.sumOf { p ->
            val q = map[p.symbol]?.last ?: p.entry
            (q - p.entry) * p.quantity * if (p.side == "LONG") 1.0 else -1.0
        }
        return balance + unrealized
    }

    @Synchronized
    fun snapshot(quotes: List<MarketQuote> = emptyList(), paused: Boolean = false): BotSnapshot =
        BotSnapshot(balance, equity(quotes), dayStartBalance, paused, positions.toList(), history.toList(), message)
}
