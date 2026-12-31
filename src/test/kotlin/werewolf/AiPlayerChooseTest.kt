package werewolf

import werewolf.ai.AiPlayer
import werewolf.ai.ChoiceFormat
import werewolf.ai.InvalidAiInput
import werewolf.ai.RefusedAiInput
import werewolf.game.ChronicleView
import werewolf.game.Choice
import werewolf.game.Role
import werewolf.game.SelectionContext
import werewolf.game.SpeakingRight

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AiPlayerChooseTest {

    @Test
    fun `selectTarget returns matching player from reason-colon-name format`() {
        val lm = FakeLanguageModel("怪しいから：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        val result = villager.selectTarget(context)
        assertEquals(wolf, result)
    }

    @Test
    fun `selectTarget uses last separator when reason contains colon`() {
        val lm = FakeLanguageModel("理由A：理由B：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        val result = villager.selectTarget(context)
        assertEquals(wolf, result)
    }

    @Test
    fun `selectTarget retries when player name is not a candidate`() {
        val lm = FakeLanguageModel("理由：Unknown", "怪しいから：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        val result = villager.selectTarget(context)
        assertEquals(wolf, result)
    }

    @Test
    fun `selectTarget falls back to random candidate after two invalid responses`() {
        val lm = FakeLanguageModel("理由：Unknown", "理由：AlsoUnknown")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        val result = villager.selectTarget(context)
        assertTrue(result in context.candidates())
    }

    @Test
    fun `selectTarget prompt shows the answer format, candidates and an example in order`() {
        val lm = FakeLanguageModel("怪しいから：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val seer = NothingPlayer(Role.SEER, "Seer")
        villager.selectTarget(SelectionContext.Vote(villager, listOf(villager, wolf, seer)))
        assertContains(
            lm.prompts.first(),
            "【投票】処刑する人を選んでください。\n\n" +
                "回答は次の形式で書いてください。\n選んだ理由（200文字以内）：候補名\n\n" +
                "選べる候補：\nWolf、Seer\n\n" +
                "回答例：\n",
        )
    }

    @Test
    fun `example does not name an actual candidate for any kind of selection`() {
        val self = NothingPlayer(Role.VILLAGER, "Self")
        val players = listOf(self, NothingPlayer(Role.WEREWOLF, "Wolf"))
        val contexts = listOf(
            SelectionContext.Vote(self, players),
            SelectionContext.Attack(self, players, emptyList()),
            SelectionContext.Divine(self, players, emptyList()),
            SelectionContext.Guard(self, players),
        )
        contexts.forEach { context ->
            val example = ChoiceFormat().buildInstruction(context).substringAfter("回答例：\n")
            assertContains(example, "：Zoe")
            assertFalse(example.contains("Wolf"))
        }
    }

    @Test
    fun `selectTarget retries when response has no separator`() {
        val lm = FakeLanguageModel("no separator", "怪しいから：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        val result = villager.selectTarget(context)
        assertEquals(wolf, result)
    }

    @Test
    fun `choose metadata is included in chronicle intent but not in recall`() {
        val lm = FakeLanguageModel("怪しいから：Wolf", "発言する：[dummy]", metadata = FakeActionMetadata("model=test"))
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        villager.selectTarget(context)
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        val memories = villager.reveal(fakeCitizenWinSignal())
        val choiceChronicle = memories.filterIsInstance<Choice>().first().toChronicleView()
        assertIs<ChronicleView.Action>(choiceChronicle)
        assertTrue(choiceChronicle.intent.contains("model=test"))
        assertFalse(lm.prompts[1].contains("model=test"))
    }

    @Test
    fun `selectTarget records FallbackChoice in recall memory for subsequent prompts`() {
        val lm = FakeLanguageModel("理由：Unknown", "理由：AlsoUnknown", "怪しいから：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        villager.selectTarget(context)
        villager.selectTarget(context)
        assertTrue(lm.histories[2].any { it.contains("回答取得に失敗したためランダム選択") })
    }

    @Test
    fun `choose records InvalidAiInput with raw response when format is invalid`() {
        val lm = FakeLanguageModel("bad response", "怪しいから：Wolf", metadata = FakeActionMetadata("model=test"))
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        villager.selectTarget(context)
        val memories = villager.reveal(fakeCitizenWinSignal())
        val invalidInputChronicle = memories.filterIsInstance<InvalidAiInput>().first().toChronicleView()
        assertIs<ChronicleView.Action>(invalidInputChronicle)
        assertTrue(invalidInputChronicle.content.contains("bad response"))
        assertEquals("model=test", invalidInputChronicle.intent)
    }

    @Test
    fun `selectTarget falls back to random candidate without asking again when the model refuses`() {
        val lm = RefusingLanguageModel("怪しいから：Wolf")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val context = SelectionContext.Vote(villager, listOf(villager, wolf))
        villager.selectTarget(context)
        assertEquals(1, lm.askCount)
        val memories = villager.reveal(fakeCitizenWinSignal())
        assertTrue(memories.any { it is RefusedAiInput })
    }
}
