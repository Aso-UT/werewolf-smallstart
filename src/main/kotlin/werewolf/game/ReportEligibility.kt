package werewolf.game

sealed class ReportEligibility {
    abstract fun disallowedTypes(): Set<StatementType>
    abstract fun disqualifies(statement: Statement): Boolean
    abstract fun divinationCandidates(): List<Player>
    abstract fun mediumCandidates(): List<Player>
    abstract fun divinationResults(target: Player): List<DivineResult>
    abstract fun mediumResults(target: Player): List<MediumResult>

    data class Honest(
        val divinations: Map<Player, DivineResult> = emptyMap(),
        val mediums: Map<Player, MediumResult> = emptyMap(),
    ) : ReportEligibility() {
        override fun disallowedTypes(): Set<StatementType> = buildSet {
            if (divinations.isEmpty()) add(StatementType.DivinationReport)
            if (mediums.isEmpty()) add(StatementType.MediumReport)
        }

        override fun disqualifies(statement: Statement): Boolean = when (statement) {
            is Statement.DivinationReport -> divinations[statement.target] != statement.result
            is Statement.MediumReport -> mediums[statement.target] != statement.result
            else -> false
        }

        override fun divinationCandidates(): List<Player> = divinations.keys.toList()
        override fun mediumCandidates(): List<Player> = mediums.keys.toList()
        override fun divinationResults(target: Player): List<DivineResult> = listOf(divinations.getValue(target))
        override fun mediumResults(target: Player): List<MediumResult> = listOf(mediums.getValue(target))
    }

    // 嘘の結果でもよいが、本物ならありえる範囲に限る
    data class CanLie(
        val divinationTargets: List<Player>,
        val divineResults: List<DivineResult>,
        val mediumTargets: List<Player>,
    ) : ReportEligibility() {
        override fun disallowedTypes(): Set<StatementType> = buildSet {
            if (divinationTargets.isEmpty()) add(StatementType.DivinationReport)
            if (mediumTargets.isEmpty()) add(StatementType.MediumReport)
        }

        override fun disqualifies(statement: Statement): Boolean = when (statement) {
            is Statement.DivinationReport -> statement.target !in divinationTargets || statement.result !in divineResults
            is Statement.MediumReport -> statement.target !in mediumTargets
            else -> false
        }

        override fun divinationCandidates(): List<Player> = divinationTargets
        override fun mediumCandidates(): List<Player> = mediumTargets
        override fun divinationResults(target: Player): List<DivineResult> = divineResults
        override fun mediumResults(target: Player): List<MediumResult> = MediumResult.entries
    }

    companion object {
        fun forRole(role: Role, memories: List<Recallable>, self: Player): ReportEligibility {
            val unreported = UnreportedResults(memories, self)
            return when (role) {
                Role.SEER -> Honest(divinations = unreported.divinations)
                Role.MEDIUM -> Honest(mediums = unreported.mediums)
                Role.WEREWOLF, Role.MADMAN -> canLie(PlausibleReports(memories, self))
                Role.VILLAGER, Role.HUNTER -> Honest()
            }
        }

        private fun canLie(plausible: PlausibleReports) =
            CanLie(plausible.divinationTargets, plausible.divineResults, plausible.mediumTargets)
    }
}
