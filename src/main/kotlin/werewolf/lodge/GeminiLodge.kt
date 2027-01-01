package werewolf.lodge

import werewolf.ai.LanguageModel
import werewolf.ai.gemini.GeminiLanguageModel

class GeminiLodge(humanConnection: HumanConnection, rolePickPrompt: RolePickPrompt) : AiLodge(humanConnection, rolePickPrompt) {
    override fun createLanguageModel(): LanguageModel = GeminiLanguageModel()
    override fun createUrgeLanguageModel(): LanguageModel = GeminiLanguageModel()
}
