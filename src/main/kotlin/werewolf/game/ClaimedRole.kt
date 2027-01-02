package werewolf.game

class ClaimedRole(memories: List<Recallable>) {
    private val statements = memories.filterIsInstance<GameEvent.StatementMade>().flatMap { it.turn }

    // 結果報告も、その役職のCOとみなす
    @Suppress("FunctionMinLength")
    fun of(player: Player): Role? = statements.filter { it.claimant === player }.firstNotNullOfOrNull { it.claimedRole }
}
