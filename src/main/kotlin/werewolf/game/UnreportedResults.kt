package werewolf.game

class UnreportedResults(memories: List<Recallable>, self: Player) {
    private val divined = memories.filterIsInstance<GameEvent.Divined>().associate { it.target to it.result }
    private val mediumRevealed = memories.filterIsInstance<GameEvent.MediumRevealed>().associate { it.target to it.result }
    private val ownReports = OwnReports(memories, self)

    val divinations: Map<Player, DivineResult>
        get() = divined - ownReports.divinations.keys

    val mediums: Map<Player, MediumResult>
        get() = mediumRevealed - ownReports.mediums.keys
}
