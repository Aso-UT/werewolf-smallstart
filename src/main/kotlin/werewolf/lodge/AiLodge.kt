package werewolf.lodge

import werewolf.ai.AiPersonalities
import werewolf.ai.AiPlayer
import werewolf.ai.Instruction
import werewolf.ai.LanguageModel
import werewolf.game.Player
import werewolf.game.Role
import werewolf.game.RoleDeck

abstract class AiLodge(humanConnection: HumanConnection, private val rolePickPrompt: RolePickPrompt) : Lodge(humanConnection) {
    protected abstract fun createLanguageModel(): LanguageModel
    protected abstract fun createUrgeLanguageModel(): LanguageModel

    override fun assignments(): List<Pair<Player, Role>> {
        val deal = DECK.deal(rolePickPrompt.ask(DECK.kinds))
        val personalities = AiPersonalities.list.shuffled()
        val aiPlayers = deal.others.mapIndexed { i, role ->
            AiPlayer(
                role, AI_NAMES[i], createLanguageModel(), createUrgeLanguageModel(),
                Instruction(AI_NAMES[i], personalities[i]),
            ) to role
        }
        return listOf(createPlayer(deal.human, "Ivan") to deal.human) + aiPlayers
    }

    companion object {
        private val DECK = RoleDeck(
            listOf(
                Role.HUNTER, Role.VILLAGER, Role.VILLAGER, Role.VILLAGER, Role.MADMAN,
                Role.WEREWOLF, Role.SEER, Role.MEDIUM, Role.WEREWOLF,
            )
        )
        private val AI_NAMES = listOf("Alice", "Bob", "Charlie", "Dave", "Eve", "Frank", "Grace", "Heidi")
    }
}
