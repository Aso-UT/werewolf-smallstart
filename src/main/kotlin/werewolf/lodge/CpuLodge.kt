package werewolf.lodge

import werewolf.game.Player
import werewolf.game.Role
import werewolf.game.RoleDeck

abstract class CpuLodge(humanConnection: HumanConnection, private val rolePickPrompt: RolePickPrompt) : Lodge(humanConnection) {
    protected abstract fun createCpuPlayer(role: Role, name: String): Player

    override fun assignments(): List<Pair<Player, Role>> {
        val deal = DECK.deal(rolePickPrompt.ask(DECK.kinds))
        val cpuPlayers = deal.others.mapIndexed { i, role -> createCpuPlayer(role, "${i + 2}") to role }
        return listOf(createPlayer(deal.human, "1") to deal.human) + cpuPlayers
    }

    companion object {
        private val DECK = RoleDeck(
            listOf(
                Role.HUNTER, Role.VILLAGER, Role.MADMAN,
                Role.WEREWOLF, Role.SEER, Role.MEDIUM, Role.WEREWOLF,
            )
        )
    }
}
