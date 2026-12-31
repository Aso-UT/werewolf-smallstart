package werewolf.ai

import werewolf.game.Player
import werewolf.game.SelectionContext

data class ParsedChoice(val target: Player, val intent: String)

class ChoiceFormat {
    fun buildInstruction(context: SelectionContext): String {
        val candidates = context.candidates()
        return """
            ${context.title}：${context.description}

            候補：${candidates.joinToString("、") { it.name }}

            「選んだ理由（200文字以内）：候補名」の形式で答えてください。
            例：最も怪しいと思うため：${candidates.first().name}
        """.trimIndent()
    }

    fun parse(input: String, context: SelectionContext): ParsedChoice {
        val separatorIdx = maxOf(input.lastIndexOf("："), input.lastIndexOf(":"))
            .takeIf { it >= 0 }
            ?: throw InvalidAiInputException("「理由：候補名」の形式ではありません: $input")
        val intent = input.substring(0, separatorIdx).trim()
        val targetName = input.substring(separatorIdx + 1).trim()
        val target = context.candidates().matchAnswer("候補に存在しないターゲットです: $targetName") { it.name == targetName }
        return ParsedChoice(target, intent)
    }
}
