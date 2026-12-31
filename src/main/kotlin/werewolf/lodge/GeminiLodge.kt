package werewolf.lodge

import werewolf.ai.LanguageModel
import werewolf.ai.gemini.GeminiLanguageModel

class GeminiLodge(humanConnection: HumanConnection, roleWish: RoleWish) : AiLodge(humanConnection, roleWish) {
    override fun createLanguageModel(): LanguageModel = GeminiLanguageModel()
    override fun createUrgeLanguageModel(): LanguageModel = GeminiLanguageModel()
}
