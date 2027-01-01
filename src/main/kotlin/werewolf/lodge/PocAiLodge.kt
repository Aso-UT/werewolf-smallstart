package werewolf.lodge

import werewolf.ai.LanguageModel
import werewolf.ai.poc.PocConsoleLanguageModel

class PocAiLodge(humanConnection: HumanConnection, rolePickPrompt: RolePickPrompt) : AiLodge(humanConnection, rolePickPrompt) {
    override fun createLanguageModel(): LanguageModel = PocConsoleLanguageModel()
    override fun createUrgeLanguageModel(): LanguageModel = PocConsoleLanguageModel()
}
