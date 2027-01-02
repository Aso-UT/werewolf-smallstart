package werewolf

import werewolf.ai.AiPlayer
import werewolf.game.AllPlayers
import werewolf.game.CounterClaimSpeakingUrge
import werewolf.game.DivineResult
import werewolf.game.GameEvent
import werewolf.game.Role
import werewolf.game.SpeakingRight
import werewolf.game.Statement
import werewolf.game.UnimplementedActionMetadata

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// 嘘の結果報告ができるAIに、選べる報告をどう伝え、答えをどう受け付けるか
class AiPlayerFakeReportTest {

    private val v1 = ReceivingPlayer(Role.VILLAGER, "V1")
    private val v2 = ReceivingPlayer(Role.VILLAGER, "V2")

    // 占い結果を一人分だけ報告できる、1日目の昼の狂人
    private fun madmanOnFirstDay(lm: FakeLanguageModel): AiPlayer {
        val madman = AiPlayer(Role.MADMAN, "Madman", lm, lm, testInstruction("Madman"))
        val allPlayers = AllPlayers(
            TestLodge(madman to Role.MADMAN, v1 to Role.VILLAGER, v2 to Role.VILLAGER).create().playerManager
        )
        GameEvent.PlayersAnnounced.send(listOf(madman, v1, v2), allPlayers)
        passNights(1, allPlayers)
        return madman
    }

    @Test
    fun `discuss prompt shows only the targets and results that can be plausibly reported`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val madman = madmanOnFirstDay(lm)

        madman.discuss(openContext(listOf(madman, v1, v2)), SpeakingRight.Uncontested(madman))

        assertContains(
            lm.prompts.first(),
            "・「占い結果を報告する」の内容：対象のプレイヤー名/結果（人狼以外）/補足コメント（省略可）。報告できる対象：V1、V2",
        )
        assertContains(lm.prompts.first(), "占い結果を報告する：Zoe/人狼以外/")
        assertFalse(lm.prompts.first().contains("霊媒結果を報告する"))
    }

    @Test
    fun `discuss retries when reporting a result that no real seer could have`() {
        val lm = FakeLanguageModel("占い結果を報告する：V1/人狼[真意]", "占い結果を報告する：V1/人狼以外[真意]")
        val madman = madmanOnFirstDay(lm)

        val result = madman.discuss(openContext(listOf(madman, v1, v2)), SpeakingRight.Uncontested(madman))

        assertEquals(Statement.DivinationReport(madman, v1, DivineResult.NOT_WEREWOLF), result)
    }

    @Test
    fun `discuss prompt shows examples only for types the speaker who won with a counter claim can choose`() {
        val lm = FakeLanguageModel("役職を開示する：占い師[真意]")
        val madman = madmanOnFirstDay(lm)
        val context = openContext(listOf(madman, v1, v2))
        val urge = CounterClaimSpeakingUrge(madman, context, Role.SEER, "", UnimplementedActionMetadata)

        madman.discuss(context, SpeakingRight.Won(urge))

        assertFalse(lm.prompts.first().contains("発言する："))
        assertFalse(lm.prompts.first().contains("霊媒結果を報告する："))
        assertContains(lm.prompts.first(), "役職を開示する：占い師/")
        assertContains(lm.prompts.first(), "占い結果を報告する：Zoe/")
    }
}
