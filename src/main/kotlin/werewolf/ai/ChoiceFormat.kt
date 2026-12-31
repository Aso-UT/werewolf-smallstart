package werewolf.ai

import werewolf.game.Player
import werewolf.game.SelectionContext

data class ParsedChoice(val target: Player, val intent: String)

class ChoiceFormat {
    fun buildInstruction(context: SelectionContext): String =
        listOf("【${context.title}】${context.description}。", "")
            .plus(answerInstruction(context).lines())
            .joinToString("\n")

    private fun answerInstruction(context: SelectionContext) = AnswerInstruction(
        format = listOf("選んだ理由（200文字以内）：候補名"),
        choicesTitle = "選べる候補",
        choices = listOf(context.candidates().joinToString("、") { it.name }),
        examples = listOf("${exampleReason(context)}：Zoe"),
    )

    // 決まり文句だと見出しのように書き写されるので、具体的な理由にする。
    // 選び方を誘導しないよう、例に出す名前は架空のものにし、理由では役職に触れない
    private fun exampleReason(context: SelectionContext): String = when (context) {
        is SelectionContext.Vote -> "人を疑う理由を聞かれても答えず、前の発言とも食い違っているため"
        is SelectionContext.Attack -> "議論をまとめていて、残しておくと人狼に疑いが向きそうなため"
        is SelectionContext.Divine -> "発言が少なく、議論だけでは人狼かどうか判断できないため"
        is SelectionContext.Guard -> "村の議論を引っ張っていて、今夜襲撃されそうなため"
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
