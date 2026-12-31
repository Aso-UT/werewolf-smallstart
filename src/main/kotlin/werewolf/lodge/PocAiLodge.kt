package werewolf.lodge

import werewolf.ai.LanguageModel
import werewolf.ai.poc.PocConsoleLanguageModel

class PocAiLodge(humanConnection: HumanConnection, roleWish: RoleWish) : AiLodge(humanConnection, roleWish) {
    override fun createLanguageModel(): LanguageModel = PocConsoleLanguageModel()
    override fun createUrgeLanguageModel(): LanguageModel = PocConsoleLanguageModel()
}
