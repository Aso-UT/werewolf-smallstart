package werewolf

import werewolf.ai.Instruction
import werewolf.game.*

fun fakeCitizenWinSignal(): GameOverSignal = try {
    GameOverSignal.throwIfGameOver(AliveCounts(mapOf(Side.CITIZEN to 2, Side.WEREWOLF to 0)))
    error("unreachable")
} catch (s: GameOverSignal) { s }

fun fakeAbortedSignal(): GameOverSignal = try {
    GameOverSignal.throwAborted(Exception("test"))
} catch (s: GameOverSignal) { s }

fun testInstruction(name: String = "Villager") = Instruction(name, "テスト用指示")

fun openContext(
    players: List<Player> = emptyList(),
    round: Int = 1,
    day: Int = 1,
    lastTurn: Turn? = null,
) = DiscussionContext.Open(round, day, players, players, lastTurn)

fun passNights(count: Int, allPlayers: AllPlayers) =
    (1..count).forEach { GameEvent.TimeChanged.send(TimeOfDay.Night(it), allPlayers) }
