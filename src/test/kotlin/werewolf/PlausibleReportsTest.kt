package werewolf

import werewolf.game.*

import kotlin.test.Test
import kotlin.test.assertEquals

class PlausibleReportsTest {

    private val self = ReceivingPlayer(Role.MADMAN, "Self")
    private val v1 = ReceivingPlayer(Role.VILLAGER, "V1")
    private val v2 = ReceivingPlayer(Role.VILLAGER, "V2")
    private val v3 = ReceivingPlayer(Role.VILLAGER, "V3")
    private val everyone = listOf(self, v1, v2, v3)
    private val allPlayers = AllPlayers(
        TestLodge(self to Role.MADMAN, v1 to Role.VILLAGER, v2 to Role.VILLAGER, v3 to Role.VILLAGER).create().playerManager
    )

    private fun plausible(): PlausibleReports = PlausibleReports(self.reveal(fakeCitizenWinSignal()), self)

    private fun startGame(nights: Int) {
        GameEvent.PlayersAnnounced.send(everyone, allPlayers)
        passNights(nights, allPlayers)
    }

    private fun state(statement: Statement) = GameEvent.StatementMade.send(Turn(statement), allPlayers)

    private fun reportDivination(target: Player, result: DivineResult) = state(Statement.DivinationReport(self, target, result))

    @Test
    fun `any other player can be reported as divined after the first night`() {
        startGame(nights = 1)
        assertEquals(listOf<Player>(v1, v2, v3), plausible().divinationTargets)
    }

    @Test
    fun `no more divinations can be reported than the nights that have passed`() {
        startGame(nights = 1)
        reportDivination(v1, DivineResult.NOT_WEREWOLF)
        assertEquals(emptyList(), plausible().divinationTargets)
    }

    @Test
    fun `divinations of past nights can be reported on the same day except for targets already reported`() {
        startGame(nights = 2)
        reportDivination(v1, DivineResult.NOT_WEREWOLF)
        assertEquals(listOf<Player>(v2, v3), plausible().divinationTargets)
    }

    @Test
    fun `divination reports made by other players do not count`() {
        startGame(nights = 1)
        state(Statement.DivinationReport(v1, v2, DivineResult.NOT_WEREWOLF))
        assertEquals(listOf<Player>(v1, v2, v3), plausible().divinationTargets)
    }

    @Test
    fun `werewolf cannot be reported as the divination result of the first night`() {
        startGame(nights = 1)
        assertEquals(listOf(DivineResult.NOT_WEREWOLF), plausible().divineResults)
    }

    @Test
    fun `one of the divination results must be not werewolf because of the first night`() {
        startGame(nights = 2)
        assertEquals(DivineResult.entries, plausible().divineResults)

        reportDivination(v1, DivineResult.WEREWOLF)
        assertEquals(listOf(DivineResult.NOT_WEREWOLF), plausible().divineResults)
    }

    @Test
    fun `only executed players not yet reported can be reported as medium results`() {
        startGame(nights = 3)
        assertEquals(emptyList(), plausible().mediumTargets)

        GameEvent.PlayerExecuted.send(v1, allPlayers)
        GameEvent.PlayerExecuted.send(v2, allPlayers)
        GameEvent.PlayerAttacked.send(v3, allPlayers)
        assertEquals(listOf<Player>(v1, v2), plausible().mediumTargets)

        state(Statement.MediumReport(self, v1, MediumResult.WEREWOLF))
        assertEquals(listOf<Player>(v2), plausible().mediumTargets)
    }

    @Test
    fun `only the results of the claimed role can be reported`() {
        startGame(nights = 2)
        GameEvent.PlayerExecuted.send(v1, allPlayers)

        state(Statement.RoleClaim(self, Role.SEER))

        assertEquals(listOf<Player>(v1, v2, v3), plausible().divinationTargets)
        assertEquals(emptyList(), plausible().mediumTargets)
    }

    @Test
    fun `reporting a medium result rules out divination reports`() {
        startGame(nights = 2)
        GameEvent.PlayerExecuted.send(v1, allPlayers)
        GameEvent.PlayerExecuted.send(v2, allPlayers)

        state(Statement.MediumReport(self, v1, MediumResult.NOT_WEREWOLF))

        assertEquals(emptyList(), plausible().divinationTargets)
        assertEquals(listOf<Player>(v2), plausible().mediumTargets)
    }

    @Test
    fun `no results can be reported after claiming hunter`() {
        startGame(nights = 2)
        GameEvent.PlayerExecuted.send(v1, allPlayers)

        state(Statement.RoleClaim(self, Role.HUNTER))

        assertEquals(emptyList(), plausible().divinationTargets)
        assertEquals(emptyList(), plausible().mediumTargets)
    }
}
