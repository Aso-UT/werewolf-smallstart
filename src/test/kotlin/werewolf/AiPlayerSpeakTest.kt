package werewolf

import werewolf.ai.AiPlayer
import werewolf.ai.InvalidAiInput
import werewolf.ai.RefusedAiInput
import werewolf.game.AllPlayers
import werewolf.game.ChronicleView
import werewolf.game.Claim
import werewolf.game.CounterClaimSpeakingUrge
import werewolf.game.DiscussionContext
import werewolf.game.DivineResult
import werewolf.game.Eagerness
import werewolf.game.GameEvent
import werewolf.game.MediumResult
import werewolf.game.Role
import werewolf.game.SpeakingRight
import werewolf.game.SpeakingUrge
import werewolf.game.Statement
import werewolf.game.Turn
import werewolf.game.UnimplementedActionMetadata

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AiPlayerSpeakTest {

    @Test
    fun `discuss extracts statement before bracket from input`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val result = villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertIs<Statement.Plain>(result)
        assertEquals("hello", result.text())
    }

    @Test
    fun `discuss retries when bracket is missing and says nothing after two failures`() {
        val lm = FakeLanguageModel("no bracket", "no bracket")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val result = villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `discuss retries a plain statement after winning with an announcement`() {
        val lm = FakeLanguageModel("発言する：hello[真意]", "役職を開示する：占い師[真意]")
        val madman = AiPlayer(Role.MADMAN, "Madman", lm, lm, testInstruction())
        val context = openContext(listOf(madman))
        val urge = SpeakingUrge(madman, context, Eagerness.ANNOUNCEMENT, "", UnimplementedActionMetadata)

        val result = madman.discuss(context, SpeakingRight.Won(urge))

        assertEquals(Statement.RoleClaim(madman, Role.SEER), result)
    }

    @Test
    fun `discuss falls back to saying nothing even after winning with an announcement`() {
        val lm = FakeLanguageModel("発言する：hello[真意]", "発言する：hello[真意]")
        val madman = AiPlayer(Role.MADMAN, "Madman", lm, lm, testInstruction())
        val context = openContext(listOf(madman))
        val urge = SpeakingUrge(madman, context, Eagerness.ANNOUNCEMENT, "", UnimplementedActionMetadata)

        val result = madman.discuss(context, SpeakingRight.Won(urge))

        assertEquals(Statement.Plain(madman, "（発言なし）"), result)
    }

    @Test
    fun `discuss retries and succeeds on second input`() {
        val lm = FakeLanguageModel("no bracket", "発言する：hello[真意]")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val result = villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertIs<Statement.Plain>(result)
        assertEquals("hello", result.text())
    }

    @Test
    fun `discuss prompt includes format instruction for every available type`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        GameEvent.Divined.send(wolf, DivineResult.WEREWOLF, seer)
        seer.discuss(openContext(listOf(seer, wolf)), SpeakingRight.Uncontested(seer))
        assertContains(lm.prompts.first(), "・「発言する」の内容：ゲーム上の発言（50文字以内）")
        assertContains(
            lm.prompts.first(),
            "・「占い結果を報告する」の内容：対象のプレイヤー名/実際の占い結果/補足コメント（省略可）。報告できる対象と結果：Wolfは人狼",
        )
        assertFalse(lm.prompts.first().contains("霊媒結果を報告する"))
        assertContains(
            lm.prompts.first(),
            "・「役職を開示する」の内容：申告する役職名（占い師）/補足コメント（省略可）",
        )
    }

    @Test
    fun `discuss prompt defines the answer format in a single line`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertContains(lm.prompts.first(), "回答は次の形式で書いてください。\n【発言の種類】：【内容】[【発言の真意（50文字以内）】]\n")
    }

    @Test
    fun `discuss prompt shows examples only for types the speaker who won with a counter claim can choose`() {
        val lm = FakeLanguageModel("役職を開示する：占い師[真意]")
        val madman = AiPlayer(Role.MADMAN, "Madman", lm, lm, testInstruction("Madman"))
        val context = openContext(listOf(madman))
        val urge = CounterClaimSpeakingUrge(madman, context, Role.SEER, "", UnimplementedActionMetadata)

        madman.discuss(context, SpeakingRight.Won(urge))

        assertFalse(lm.prompts.first().contains("発言する："))
        assertFalse(lm.prompts.first().contains("霊媒結果を報告する："))
        assertContains(lm.prompts.first(), "役職を開示する：占い師[")
        assertContains(lm.prompts.first(), "占い結果を報告する：Zoe/")
    }

    @Test
    fun `divination report example shows a result the seer can honestly report`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val villager = NothingPlayer(Role.VILLAGER, "Villager")
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        GameEvent.Divined.send(villager, DivineResult.NOT_WEREWOLF, seer)
        seer.discuss(openContext(listOf(seer, villager)), SpeakingRight.Uncontested(seer))
        assertContains(lm.prompts.first(), "占い結果を報告する：Zoe/人狼以外/")
        assertFalse(lm.prompts.first().contains("Zoe/人狼/"))
    }

    @Test
    fun `role claim example claims a role the speaker can claim`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val medium = AiPlayer(Role.MEDIUM, "Medium", lm, lm, testInstruction("Medium"))
        medium.discuss(openContext(listOf(medium)), SpeakingRight.Uncontested(medium))
        assertContains(lm.prompts.first(), "役職を開示する：霊能者[")
        assertFalse(lm.prompts.first().contains("役職を開示する：占い師"))
    }

    @Test
    fun `discuss prompt omits RoleClaim format when no role is claimable`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertFalse(lm.prompts.first().contains("役職を開示する"))
    }

    @Test
    fun `discuss uses the typed format even when only Plain is available`() {
        val lm = FakeLanguageModel("発言する：hello[真意]")
        val wolf = AiPlayer(Role.WEREWOLF, "Wolf", lm, lm, testInstruction("Wolf"))
        val context = DiscussionContext.Conclave(1, 1, listOf(wolf), listOf(wolf))
        val result = wolf.discuss(context, SpeakingRight.Uncontested(wolf))
        assertIs<Statement.Plain>(result)
        assertEquals("hello", result.text())
        assertContains(lm.prompts.first(), "・「発言する」の内容：ゲーム上の発言（50文字以内）")
    }

    @Test
    fun `speak metadata is included in chronicle intent but not in recall`() {
        val lm = FakeLanguageModel(
            "発言する：hello[真意内容]", "発言する：dummy[dummy]",
            metadata = FakeActionMetadata("model=test"),
        )
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        val memories = villager.reveal(fakeCitizenWinSignal())
        val claimChronicle = memories.filterIsInstance<Claim>().first().toChronicleView()
        assertIs<ChronicleView.Action>(claimChronicle)
        assertTrue(claimChronicle.intent.contains("model=test"))
        assertFalse(lm.prompts[1].contains("model=test"))
    }

    @Test
    fun `discuss records FallbackClaim in recall memory for subsequent prompts`() {
        val lm = FakeLanguageModel("no bracket", "no bracket", "発言する：hello[真意]")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertTrue(lm.histories[2].any { it.contains("回答取得に失敗したため発言なしとした") })
    }

    @Test
    fun `discuss selects DivinationReport and builds a report with target result and comment`() {
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val lm = FakeLanguageModel("占い結果を報告する：Wolf/人狼/怪しい発言が多かったので[占い師として信頼を得るため]")
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        GameEvent.Divined.send(wolf, DivineResult.WEREWOLF, seer)
        val result = seer.discuss(openContext(listOf(seer, wolf)), SpeakingRight.Uncontested(seer))
        val report = assertIs<Statement.DivinationReport>(result)
        assertEquals(wolf, report.target)
        assertEquals(DivineResult.WEREWOLF, report.result)
        assertEquals("怪しい発言が多かったので", report.comment)
    }

    @Test
    fun `discuss selects MediumReport and omits comment when not provided`() {
        val villager = NothingPlayer(Role.VILLAGER, "Villager")
        val lm = FakeLanguageModel("霊媒結果を報告する：Villager/人狼以外[霊能者として信頼を得るため]")
        val medium = AiPlayer(Role.MEDIUM, "Medium", lm, lm, testInstruction("Medium"))
        GameEvent.MediumRevealed.send(villager, MediumResult.NOT_WEREWOLF, medium)
        val result = medium.discuss(openContext(listOf(medium, villager)), SpeakingRight.Uncontested(medium))
        val report = assertIs<Statement.MediumReport>(result)
        assertEquals(villager, report.target)
        assertEquals(MediumResult.NOT_WEREWOLF, report.result)
        assertEquals("", report.comment)
    }

    @Test
    fun `discuss selects RoleClaim and builds a role claim with comment`() {
        val lm = FakeLanguageModel("役職を開示する：占い師/信じてください[占い師として信頼を得るため]")
        val madman = AiPlayer(Role.MADMAN, "Madman", lm, lm, testInstruction("Madman"))
        val result = madman.discuss(openContext(listOf(madman)), SpeakingRight.Uncontested(madman))
        val claim = assertIs<Statement.RoleClaim>(result)
        assertEquals(Role.SEER, claim.role)
        assertEquals("信じてください", claim.comment)
    }

    @Test
    fun `discuss selects RoleClaim and omits comment when not provided`() {
        val lm = FakeLanguageModel("役職を開示する：占い師[占い師として信頼を得るため]")
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        val result = seer.discuss(openContext(listOf(seer)), SpeakingRight.Uncontested(seer))
        val claim = assertIs<Statement.RoleClaim>(result)
        assertEquals(Role.SEER, claim.role)
        assertEquals("", claim.comment)
    }

    @Test
    fun `discuss falls back when claimed role name is unknown`() {
        val lm = FakeLanguageModel(
            "役職を開示する：宇宙人[意図]",
            "役職を開示する：宇宙人[意図]",
        )
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        val result = seer.discuss(openContext(listOf(seer)), SpeakingRight.Uncontested(seer))
        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `discuss falls back when claimed role is not claimable by this player`() {
        val lm = FakeLanguageModel(
            "役職を開示する：霊能者[意図]",
            "役職を開示する：霊能者[意図]",
        )
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        val result = seer.discuss(openContext(listOf(seer)), SpeakingRight.Uncontested(seer))
        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `discuss falls back when villager attempts RoleClaim`() {
        val lm = FakeLanguageModel(
            "役職を開示する：占い師[意図]",
            "役職を開示する：占い師[意図]",
        )
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val result = villager.discuss(openContext(listOf(villager)), SpeakingRight.Uncontested(villager))
        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `discuss falls back when reported divination result does not match the actual result`() {
        val wolf = NothingPlayer(Role.WEREWOLF, "Wolf")
        val lm = FakeLanguageModel(
            "占い結果を報告する：Wolf/人狼以外/コメント[意図]",
            "占い結果を報告する：Wolf/人狼以外/コメント[意図]",
        )
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        GameEvent.Divined.send(wolf, DivineResult.WEREWOLF, seer)
        val result = seer.discuss(openContext(listOf(seer, wolf)), SpeakingRight.Uncontested(seer))
        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `discuss falls back when reporting a divination target already reported`() {
        val wolf = ReceivingPlayer(Role.WEREWOLF, "Wolf")
        val lm = FakeLanguageModel(
            "占い結果を報告する：Wolf/人狼/コメント[意図]",
            "占い結果を報告する：Wolf/人狼/コメント[意図]",
        )
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        val allPlayers = AllPlayers(TestLodge(seer to Role.SEER, wolf to Role.WEREWOLF).create().playerManager)
        GameEvent.Divined.send(wolf, DivineResult.WEREWOLF, seer)
        GameEvent.StatementMade.send(Turn(Statement.DivinationReport(seer, wolf, DivineResult.WEREWOLF)), allPlayers)

        val result = seer.discuss(openContext(listOf(seer, wolf)), SpeakingRight.Uncontested(seer))

        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `discuss falls back when reported target is not a known player`() {
        val alice = NothingPlayer(Role.VILLAGER, "Alice")
        val lm = FakeLanguageModel(
            "占い結果を報告する：Unknown/人狼/コメント[意図]",
            "占い結果を報告する：Unknown/人狼/コメント[意図]",
        )
        val seer = AiPlayer(Role.SEER, "Seer", lm, lm, testInstruction("Seer"))
        val result = seer.discuss(openContext(listOf(seer, alice)), SpeakingRight.Uncontested(seer))
        assertIs<Statement.Plain>(result)
        assertEquals("（発言なし）", result.text())
    }

    @Test
    fun `speak records InvalidAiInput with raw response when format is invalid`() {
        val lm = FakeLanguageModel("bad response", "[valid]", metadata = FakeActionMetadata("model=test"))
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        val memories = villager.reveal(fakeCitizenWinSignal())
        val invalidInputChronicle = memories.filterIsInstance<InvalidAiInput>().first().toChronicleView()
        assertIs<ChronicleView.Action>(invalidInputChronicle)
        assertTrue(invalidInputChronicle.content.contains("bad response"))
        assertEquals("model=test", invalidInputChronicle.intent)
    }

    @Test
    fun `discuss falls back without asking again when the model refuses`() {
        // 途中までの出力が形式どおりでも、発言としては使わない
        val lm = RefusingLanguageModel("発言する：hello[真意]")
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        val result = villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        assertEquals(Statement.Plain(villager, "（発言なし）"), result)
        assertEquals(1, lm.askCount)
    }

    @Test
    fun `speak records RefusedAiInput with partial response when the model refuses`() {
        val lm = RefusingLanguageModel("発言する：hel", metadata = FakeActionMetadata("stop=refusal"))
        val villager = AiPlayer(Role.VILLAGER, "Villager", lm, lm, testInstruction())
        villager.discuss(openContext(), SpeakingRight.Uncontested(villager))
        val memories = villager.reveal(fakeCitizenWinSignal())
        assertTrue(memories.none { it is InvalidAiInput })
        val refusedChronicle = memories.filterIsInstance<RefusedAiInput>().single().toChronicleView()
        assertEquals(ChronicleView.Action("Villager", "応答拒否", "発言する：hel", "stop=refusal"), refusedChronicle)
    }
}
