package werewolf.ai

// 選択肢一つ分の、内容の形式と回答例。同じ場所で組にしておくと、選べる選択肢の例だけを指示に出せる
class AnswerChoice(val format: String, val example: String)

// AIに回答の書き方を伝える指示。回答全体の形式の定義・選べる選択肢と内容の形式・回答例の順に並べる
class AnswerInstruction(
    private val format: List<String>,
    private val choicesTitle: String,
    private val choices: List<AnswerChoice>,
) {
    fun lines(): List<String> =
        listOf("回答は次の形式で書いてください。") + format +
            "" + "$choicesTitle：" + choices.map { it.format } +
            "" + "回答例：" + choices.map { it.example }
}
