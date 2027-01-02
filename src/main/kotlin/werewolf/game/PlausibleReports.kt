package werewolf.game

// 本物の占い師・霊能者ならありえる結果報告の範囲。人狼・狂人の嘘の報告は、この範囲に限る
class PlausibleReports(private val memories: List<Recallable>, private val self: Player) {
    private val ownReports = OwnReports(memories, self)
    private val claimedRole = ClaimedRole(memories).of(self)

    val divinationTargets: List<Player>
        get() = if (canPoseAs(Role.SEER) && hasUnreportedNight()) otherPlayers() - ownReports.divinations.keys else emptyList()

    val divineResults: List<DivineResult>
        get() = if (canReportAnotherWerewolf()) DivineResult.entries else listOf(DivineResult.NOT_WEREWOLF)

    // 霊能結果は処刑された人の分だけ得られるので、対象を処刑された人に限れば、数も得られるはずの数を超えない
    val mediumTargets: List<Player>
        get() = if (canPoseAs(Role.MEDIUM)) executedPlayers() - ownReports.mediums.keys else emptyList()

    private fun canPoseAs(role: Role): Boolean = claimedRole == null || claimedRole == role

    // 占い結果は一晩に一人分だけ得られる
    private fun hasUnreportedNight(): Boolean = ownReports.divinations.size < nightCount()

    // 初日の占い結果は必ず「人狼以外」なので、「人狼」の結果は初日の夜を除いた夜の数までしか得られない
    private fun canReportAnotherWerewolf(): Boolean =
        ownReports.divinations.values.count { it == DivineResult.WEREWOLF } < nightCount() - 1

    private fun nightCount(): Int =
        memories.filterIsInstance<GameEvent.TimeChanged>().count { it.timeOfDay is TimeOfDay.Night }

    private fun otherPlayers(): List<Player> =
        memories.filterIsInstance<GameEvent.PlayersAnnounced>().firstOrNull()?.players.orEmpty().filter { it !== self }

    private fun executedPlayers(): List<Player> = memories.filterIsInstance<GameEvent.PlayerExecuted>().map { it.executed }
}
