package werewolf.view

import werewolf.game.ChronicleView

// 振り返りと付随情報の集計を、そのまま読める一つの文章にまとめたもの
class EpilogueText(private val chronicles: List<ChronicleView>, private val metadataTotals: List<String>) {
    fun format(): String =
        "[ゲーム振り返り] ${chronicles.joinToString("\n") { formatChronicle(it) }}\n" +
            "[行動の付随情報の集計] ${metadataTotals.joinToString("\n")}"

    private fun formatChronicle(chronicle: ChronicleView): String = when (chronicle) {
        is ChronicleView.Observation -> "[${chronicle.recipient}] [${chronicle.category}] ${chronicle.content}"
        is ChronicleView.Action -> {
            val line = "[${chronicle.actor}] [${chronicle.category}] ${chronicle.content}"
            if (chronicle.intent.isNotEmpty()) "$line\n  [${chronicle.intent}]" else line
        }
    }
}
