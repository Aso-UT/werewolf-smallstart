package werewolf.game

// 自分がこれまでの議論で報告した、占い・霊能の結果
class OwnReports(memories: List<Recallable>, self: Player) {
    private val statements = memories.filterIsInstance<GameEvent.StatementMade>()
        .flatMap { it.turn }.filter { it.claimant === self }

    val divinations: Map<Player, DivineResult>
        get() = statements.filterIsInstance<Statement.DivinationReport>().associate { it.target to it.result }

    val mediums: Map<Player, MediumResult>
        get() = statements.filterIsInstance<Statement.MediumReport>().associate { it.target to it.result }
}
