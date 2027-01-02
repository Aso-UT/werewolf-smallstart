package werewolf

import werewolf.game.*
import werewolf.phase.*

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiscussionTest {

    private class ScriptedPlayer(
        role: Role,
        name: String,
        private val statements: List<String>,
        private val eagernessOf: (DiscussionContext) -> Eagerness,
        private val receivesExecutionEvent: Boolean = false,
    ) : NothingPlayer(role, name) {
        private val _log = mutableListOf<String>()
        val log: List<String> get() = _log
        private val _rounds = mutableListOf<Int>()
        val rounds: List<Int> get() = _rounds
        private val _lastTurnStatements = mutableListOf<List<String>>()
        val lastTurnStatements: List<List<String>> get() = _lastTurnStatements
        var receivedStartedDay: Int? = null
        var receivedEndedDay: Int? = null
        var heardCountWhenEnded: Int? = null
        var urgeCount = 0
            private set
        private var statementIndex = 0

        override fun feelUrge(context: DiscussionContext, eligibility: UrgeEligibility): SpeakingUrge {
            urgeCount++
            return SpeakingUrge(this, context, eagernessOf(context), "", UnimplementedActionMetadata)
        }

        override fun speak(context: DiscussionContext, reportEligibility: ReportEligibility): Claim {
            val statement = statements[statementIndex++]
            _log.add("$name:said:$statement")
            _rounds.add(context.round)
            _lastTurnStatements.add(context.lastTurn?.map { it.text() }.orEmpty())
            return Claim(this, context, Statement.Plain(this, statement), reportEligibility, "", UnimplementedActionMetadata)
        }

        override fun onReceive(event: GameEvent) {
            when {
                event is GameEvent.DiscussionStarted -> receivedStartedDay = event.day
                event is GameEvent.DiscussionEnded -> {
                    receivedEndedDay = event.day
                    heardCountWhenEnded = _log.count { it.contains(":heard:") }
                }
                event is GameEvent.StatementMade -> event.turn.forEach { _log.add("$name:heard:${it.claimant.name}:${it.text()}") }
                receivesExecutionEvent && event is GameEvent.PlayerExecuted -> {}
                else -> error("unexpected event in discussion test: $event")
            }
        }
    }

    // 特に指定がなければCO・結果報告を希望し、それで発言権を得たら占い師COする。ほかの経緯なら普通の発言をする。
    // COは一度しかできないので、した後は何も言いたくない。選べる発言の種類は、発言のたびに記録する
    private class AnnouncingPlayer(
        role: Role,
        name: String,
        private val eagernessOf: (DiscussionContext) -> Eagerness = { Eagerness.ANNOUNCEMENT },
    ) : ReceivingPlayer(role, name) {
        val receivedTypes = mutableListOf<Set<StatementType>>()
        private var claimed = false

        override fun feelUrge(context: DiscussionContext, eligibility: UrgeEligibility) =
            SpeakingUrge(this, context, if (claimed) Eagerness.NOTHING else eagernessOf(context), "", UnimplementedActionMetadata)

        override fun speak(context: DiscussionContext, reportEligibility: ReportEligibility): Claim {
            val types = context.selectableTypes(reportEligibility)
            receivedTypes.add(types)
            val statement = if (StatementType.Plain in types) Statement.Plain(this, "") else claimSeer()
            return Claim(this, context, statement, reportEligibility, "", UnimplementedActionMetadata)
        }

        private fun claimSeer(): Statement {
            claimed = true
            return Statement.RoleClaim(this, Role.SEER)
        }
    }

    // urgeOf の返す意欲で一度だけ発言を希望し、本当の役職を名乗る（COできなければ普通の発言をする）。
    // 発言した後は何も言いたくない。希望し続けると、後のターンで別の人の希望と同点になって同時発言に加わり、
    // 何番目のターンで誰が発言するかを確かめられなくなるため。
    // 届いた発言は、ターンごとに発言者の名前で記録する
    private class SpeakOncePlayer(
        role: Role,
        name: String,
        private val urgeOf: (SpeakOncePlayer, DiscussionContext, UrgeEligibility) -> SpeakingUrge? = { _, _, _ -> null },
    ) : ReceivingPlayer(role, name) {
        val heard = mutableListOf<List<String>>()
        val lastTurnSpeakersWhenSpoke = mutableListOf<List<String>>()
        private var spoke = false

        override fun feelUrge(context: DiscussionContext, eligibility: UrgeEligibility): SpeakingUrge =
            urgeOf(this, context, eligibility)?.takeUnless { spoke }
                ?: SpeakingUrge(this, context, Eagerness.NOTHING, "", UnimplementedActionMetadata)

        override fun speak(context: DiscussionContext, reportEligibility: ReportEligibility): Claim {
            lastTurnSpeakersWhenSpoke.add(context.lastTurn?.speakers?.map { it.name }.orEmpty())
            val roleClaims = context.selectableTypes(reportEligibility).filterIsInstance<StatementType.RoleClaim>()
            val role = roleClaims.firstOrNull()?.role?.takeUnless { spoke }
            val statement = role?.let { Statement.RoleClaim(this, it) } ?: Statement.Plain(this, "")
            spoke = true
            return Claim(this, context, statement, reportEligibility, "", UnimplementedActionMetadata)
        }

        override fun onReceive(event: GameEvent) {
            if (event is GameEvent.StatementMade) heard.add(event.turn.map { it.claimant.name })
        }
    }

    private fun urge(eagerness: Eagerness): (SpeakOncePlayer, DiscussionContext, UrgeEligibility) -> SpeakingUrge? =
        { player, context, _ -> SpeakingUrge(player, context, eagerness, "", UnimplementedActionMetadata) }

    @Test
    fun `players tied at announcement speak at once as one simultaneous statement`() {
        val seer = SpeakOncePlayer(Role.SEER, "Seer", urge(Eagerness.ANNOUNCEMENT))
        val medium = SpeakOncePlayer(Role.MEDIUM, "Medium", urge(Eagerness.ANNOUNCEMENT))
        val villager = SpeakOncePlayer(Role.VILLAGER, "Villager")
        val playerManager = TestLodge(seer to Role.SEER, medium to Role.MEDIUM, villager to Role.VILLAGER).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf("Seer", "Medium"), villager.heard.first())
    }

    @Test
    fun `players in a simultaneous statement do not speak right after it and the next speaker hears all of it`() {
        val seer = SpeakOncePlayer(Role.SEER, "Seer", urge(Eagerness.ANNOUNCEMENT))
        val medium = SpeakOncePlayer(Role.MEDIUM, "Medium", urge(Eagerness.ANNOUNCEMENT))
        val villager = SpeakOncePlayer(Role.VILLAGER, "Villager")
        val playerManager = TestLodge(seer to Role.SEER, medium to Role.MEDIUM, villager to Role.VILLAGER).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf("Villager"), villager.heard[1])
        assertEquals(listOf("Seer", "Medium"), villager.lastTurnSpeakersWhenSpoke.first())
    }

    @Test
    fun `counter claims and announcements are not mixed into one simultaneous statement`() {
        val seer = SpeakOncePlayer(Role.SEER, "Seer", urge(Eagerness.ANNOUNCEMENT))
        val madman = SpeakOncePlayer(Role.MADMAN, "Madman") { player, context, eligibility ->
            eligibility.counterClaimRoles.firstOrNull()?.let { CounterClaimSpeakingUrge(player, context, it, "", UnimplementedActionMetadata) }
        }
        // 最初の発言の後で、COを希望する
        val medium = SpeakOncePlayer(Role.MEDIUM, "Medium") { player, context, _ ->
            context.lastTurn?.let { SpeakingUrge(player, context, Eagerness.ANNOUNCEMENT, "", UnimplementedActionMetadata) }
        }
        val villager = SpeakOncePlayer(Role.VILLAGER, "Villager")
        val playerManager = TestLodge(
            seer to Role.SEER, madman to Role.MADMAN, medium to Role.MEDIUM, villager to Role.VILLAGER,
        ).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf(listOf("Seer"), listOf("Madman"), listOf("Medium")), villager.heard.take(3))
    }

    @Test
    fun `players tied below announcement speak one at a time`() {
        val alice = SpeakOncePlayer(Role.VILLAGER, "Alice", urge(Eagerness.URGENT))
        val bob = SpeakOncePlayer(Role.VILLAGER, "Bob", urge(Eagerness.URGENT))
        val charlie = SpeakOncePlayer(Role.VILLAGER, "Charlie", urge(Eagerness.URGENT))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.VILLAGER, charlie to Role.VILLAGER).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertTrue(alice.heard.all { it.size == 1 })
    }

    // 発言するほど意欲が下がり、同じ発言回数なら priority が小さい方が意欲が高い。
    // priority を 0, 1, 2... と割り振ると、その順に1回ずつ発言が回る
    private fun takingTurns(priority: Int): (DiscussionContext) -> Eagerness =
        { context -> Eagerness(-(context.round * TURN_STEP + priority)) }

    private fun constant(value: Int): (DiscussionContext) -> Eagerness = { Eagerness(value) }

    @Test
    fun `all players receive discussion started notification`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("a", "b", "c"), takingTurns(0))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("d", "e", "f"), takingTurns(1))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(1, alice.receivedStartedDay)
        assertEquals(1, bob.receivedStartedDay)
    }

    @Test
    fun `all players receive discussion ended notification after all statements`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("a", "b", "c"), takingTurns(0))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("d", "e", "f"), takingTurns(1))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 2).conduct()

        assertEquals(2, alice.receivedEndedDay)
        assertEquals(2, bob.receivedEndedDay)
        assertEquals(6, alice.heardCountWhenEnded)
    }

    @Test
    fun `statements are delivered immediately in order`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf(
            "私はBobが怪しいと思う",
            "やはりBobだと思う",
            "Bobに投票します"
        ), takingTurns(0))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf(
            "私は無実です",
            "Aliceこそ怪しい",
            "Aliceに投票します"
        ), takingTurns(1))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf(
            "Alice:said:私はBobが怪しいと思う",
            "Alice:heard:Alice:私はBobが怪しいと思う",
            "Alice:heard:Bob:私は無実です",
            "Alice:said:やはりBobだと思う",
            "Alice:heard:Alice:やはりBobだと思う",
            "Alice:heard:Bob:Aliceこそ怪しい",
            "Alice:said:Bobに投票します",
            "Alice:heard:Alice:Bobに投票します",
            "Alice:heard:Bob:Aliceに投票します",
        ), alice.log)

        assertEquals(listOf(
            "Bob:heard:Alice:私はBobが怪しいと思う",
            "Bob:said:私は無実です",
            "Bob:heard:Bob:私は無実です",
            "Bob:heard:Alice:やはりBobだと思う",
            "Bob:said:Aliceこそ怪しい",
            "Bob:heard:Bob:Aliceこそ怪しい",
            "Bob:heard:Alice:Bobに投票します",
            "Bob:said:Aliceに投票します",
            "Bob:heard:Bob:Aliceに投票します",
        ), bob.log)
    }

    @Test
    fun `dead players receive all statements without speaking`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("村人として発言します", "続けて発言します", "最終発言です"), takingTurns(0), receivesExecutionEvent = true)
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("人狼として発言します", "続けて発言します", "最終発言です"), takingTurns(1), receivesExecutionEvent = true)
        val charlie = ScriptedPlayer(Role.VILLAGER, "Charlie", listOf("同じく疑っています", "まだ様子見です", "最終判断します"), takingTurns(2), receivesExecutionEvent = true)
        val victim = ScriptedPlayer(Role.VILLAGER, "Victim", emptyList(), constant(Int.MAX_VALUE), receivesExecutionEvent = true)
        val playerManager = TestLodge(
            alice to Role.VILLAGER, bob to Role.WEREWOLF, charlie to Role.VILLAGER, victim to Role.VILLAGER
        ).create().playerManager
        playerManager.execute(victim)

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf(
            "Victim:heard:Alice:村人として発言します",
            "Victim:heard:Bob:人狼として発言します",
            "Victim:heard:Charlie:同じく疑っています",
            "Victim:heard:Alice:続けて発言します",
            "Victim:heard:Bob:続けて発言します",
            "Victim:heard:Charlie:まだ様子見です",
            "Victim:heard:Alice:最終発言です",
            "Victim:heard:Bob:最終発言です",
            "Victim:heard:Charlie:最終判断します",
        ), victim.log)
    }

    @Test
    fun `player with highest eagerness speaks`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3"), constant(0))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3"), constant(1))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals("Bob", speakingOrderHeardBy(alice).first())
    }

    @Test
    fun `players tied below announcement all speak once before anyone speaks again`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3"), constant(3))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3"), constant(3))
        val charlie = ScriptedPlayer(Role.VILLAGER, "Charlie", listOf("1", "2", "3"), constant(3))
        val dave = ScriptedPlayer(Role.VILLAGER, "Dave", listOf("1", "2", "3"), constant(3))
        val playerManager = TestLodge(
            alice to Role.VILLAGER, bob to Role.WEREWOLF, charlie to Role.VILLAGER, dave to Role.VILLAGER,
        ).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        val everyone = setOf("Alice", "Bob", "Charlie", "Dave")
        assertEquals(listOf(everyone, everyone, everyone), speakingOrderHeardBy(alice).chunked(everyone.size).map { it.toSet() })
    }

    @Test
    fun `players tied at announcement speak at once even when one has spoken more`() {
        val bob = ScriptedPlayer(Role.VILLAGER, "Bob", listOf("1", "2", "3", "4"), constant(2))
        // Madman が一人で普通の発言をし、続けて Bob が発言した後で、2人ともCO・結果報告を希望する
        val madman = AnnouncingPlayer(Role.MADMAN, "Madman") { context ->
            if (context.lastTurn == null) Eagerness.URGENT else Eagerness.ANNOUNCEMENT
        }
        val wolf = AnnouncingPlayer(Role.WEREWOLF, "Wolf") { context ->
            if (context.lastTurn?.speakers.orEmpty().any { it === bob }) Eagerness.ANNOUNCEMENT else Eagerness.NOTHING
        }
        val playerManager = TestLodge(madman to Role.MADMAN, wolf to Role.WEREWOLF, bob to Role.VILLAGER).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf(1, 2), bob.lastTurnStatements.take(2).map { it.size })
    }

    @Test
    fun `the same player does not speak twice in a row`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3"), constant(1))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3"), constant(0))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf("Alice", "Bob", "Alice", "Bob", "Alice", "Bob"), speakingOrderHeardBy(alice))
    }

    @Test
    fun `eagerness is not asked when only one player can speak`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3"), constant(1))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3"), constant(0))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        // 2人では、最初の1回以外は直前の発言者でない方しか発言できない
        assertEquals(1, alice.urgeCount)
        assertEquals(1, bob.urgeCount)
    }

    @Test
    fun `player who reached the statement limit no longer speaks`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3", "4"), constant(2))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3", "4"), constant(1))
        val charlie = ScriptedPlayer(Role.VILLAGER, "Charlie", listOf("1"), constant(0))
        val playerManager = TestLodge(
            alice to Role.VILLAGER, bob to Role.WEREWOLF, charlie to Role.VILLAGER
        ).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        // 4回発言した Alice・Bob は意欲が高くても選ばれず、Charlie に回る
        assertEquals(
            listOf("Alice", "Bob", "Alice", "Bob", "Alice", "Bob", "Alice", "Bob", "Charlie"),
            speakingOrderHeardBy(alice),
        )
    }

    @Test
    fun `discussion ends when total statements reach three per speaker`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3", "4"), takingTurns(0))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3", "4"), takingTurns(1))
        val charlie = ScriptedPlayer(Role.VILLAGER, "Charlie", listOf("1", "2", "3", "4"), takingTurns(2))
        val playerManager = TestLodge(
            alice to Role.VILLAGER, bob to Role.WEREWOLF, charlie to Role.VILLAGER
        ).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        // 全員3回ずつ発言した時点では、まだ誰も上限（4回）に達していないが打ち切られる
        assertEquals(9, speakingOrderHeardBy(alice).size)
    }

    @Test
    fun `round is the count of the speaker's own statements`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("1", "2", "3"), constant(1))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("1", "2", "3"), constant(0))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf(1, 2, 3), alice.rounds)
        assertEquals(listOf(1, 2, 3), bob.rounds)
    }

    @Test
    fun `context carries the statement made just before`() {
        val alice = ScriptedPlayer(Role.VILLAGER, "Alice", listOf("a", "b", "c"), takingTurns(0))
        val bob = ScriptedPlayer(Role.WEREWOLF, "Bob", listOf("d", "e", "f"), takingTurns(1))
        val playerManager = TestLodge(alice to Role.VILLAGER, bob to Role.WEREWOLF).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        assertEquals(listOf(emptyList(), listOf("d"), listOf("e")), alice.lastTurnStatements)
        assertEquals(listOf(listOf("a"), listOf("b"), listOf("c")), bob.lastTurnStatements)
    }

    @Test
    fun `statement types are narrowed only when the speaker won with an urge`() {
        val madman = AnnouncingPlayer(Role.MADMAN, "Madman")
        val bob = ScriptedPlayer(Role.VILLAGER, "Bob", listOf("1", "2", "3"), constant(0))
        val playerManager = TestLodge(madman to Role.MADMAN, bob to Role.VILLAGER).create().playerManager

        OpenDiscussion(playerManager, 1).conduct()

        // 2人では、最初の1回だけ意欲で発言者を決め、その後は交互に競争なしで発言する
        // 狂人は最初の発言で占い師COしたので、その後は役職COを選べない
        val reports = setOf(StatementType.DivinationReport, StatementType.MediumReport)
        val roleClaims = setOf(Role.SEER, Role.MEDIUM, Role.HUNTER).map { StatementType.RoleClaim(it) }.toSet()
        assertEquals(listOf(roleClaims + reports, reports + StatementType.Plain, reports + StatementType.Plain), madman.receivedTypes)
    }

    private fun speakingOrderHeardBy(listener: ScriptedPlayer): List<String> =
        listener.log.filter { it.contains(":heard:") }.map { it.split(":")[2] }

    companion object {
        private const val TURN_STEP = 10
    }
}
