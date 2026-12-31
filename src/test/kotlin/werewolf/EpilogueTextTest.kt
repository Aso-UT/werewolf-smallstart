package werewolf

import werewolf.game.ChronicleView
import werewolf.view.EpilogueText
import kotlin.test.Test
import kotlin.test.assertEquals

class EpilogueTextTest {
    @Test
    fun `chronicles are followed by metadata totals`() {
        val chronicles = listOf(
            ChronicleView.Observation("Villager", "役職通知", "村人です"),
            ChronicleView.Action("Villager", "投票", "Wolf", "怪しいため"),
        )

        val text = EpilogueText(chronicles, listOf("合計", "1件")).format()

        assertEquals(
            """
            [ゲーム振り返り] [Villager] [役職通知] 村人です
            [Villager] [投票] Wolf
              [怪しいため]
            [行動の付随情報の集計] 合計
            1件
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `action without intent has no intent line`() {
        val text = EpilogueText(listOf(ChronicleView.Action("Villager", "投票", "Wolf", "")), emptyList()).format()

        assertEquals("[ゲーム振り返り] [Villager] [投票] Wolf\n[行動の付随情報の集計] ", text)
    }
}
