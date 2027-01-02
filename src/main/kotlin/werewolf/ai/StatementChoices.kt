package werewolf.ai

import werewolf.game.DivineResult
import werewolf.game.MediumResult
import werewolf.game.Player
import werewolf.game.ReportEligibility
import werewolf.game.Role
import werewolf.game.StatementType

// 発言の種類ごとの、内容の形式と回答例。例に出すプレイヤー名は、例をまねて行動が引っ張られないよう架空の名前にする
class StatementChoices(private val reportEligibility: ReportEligibility, private val claimableRoles: List<Role>) {
    fun choiceOf(kind: StatementType): AnswerChoice = when (kind) {
        StatementType.Plain -> AnswerChoice(
            contentFormat(kind, "ゲーム上の発言（50文字以内）"),
            example(kind, "昨日の投票について気になる点があります", "怪しい人を絞り込むため"),
        )
        StatementType.DivinationReport -> AnswerChoice(
            contentFormat(kind, divinationReportFormat()),
            example(kind, "Zoe/${exampleDivineResult().displayName}/昨夜占いました", "占い師として信頼を得るため"),
        )
        StatementType.MediumReport -> AnswerChoice(
            contentFormat(kind, mediumReportFormat()),
            example(kind, "Zoe/${exampleMediumResult().displayName}/昨日の処刑先を霊媒しました", "霊能者として信頼を得るため"),
        )
        is StatementType.RoleClaim -> roleClaimChoice(kind)
    }

    // 役職COは一つにまとめて見せるので、例もCOできる役職のうち一つだけ出す
    // 補足コメントを（）や「。」で続けられると解釈できないので、「/」で区切る例を見せる
    private fun roleClaimChoice(kind: StatementType): AnswerChoice {
        val roleName = claimableRoles.first().displayName
        return AnswerChoice(
            contentFormat(kind, "役職名/補足コメント（省略可）。申告できる役職：${claimableRoles.joinToString("、") { it.displayName }}"),
            example(kind, "$roleName/今後の推理の参考にしてください", "${roleName}として信頼を得るため"),
        )
    }

    private fun contentFormat(kind: StatementType, content: String) = "・「${kind.displayName}」の内容：$content"

    private fun example(kind: StatementType, content: String, intent: String) = "${kind.displayName}：$content[$intent]"

    private fun divinationReportFormat(): String = when (reportEligibility) {
        is ReportEligibility.Honest -> {
            val reportable = reportEligibility.divinations.entries.joinToString("、") { "${it.key.name}は${it.value.displayName}" }
            "対象のプレイヤー名/実際の占い結果/補足コメント（省略可）。報告できる対象と結果：$reportable"
        }
        is ReportEligibility.CanLie ->
            lieFormat(reportEligibility.divineResults.map { it.displayName }, reportEligibility.divinationTargets)
    }

    private fun mediumReportFormat(): String = when (reportEligibility) {
        is ReportEligibility.Honest -> {
            val reportable = reportEligibility.mediums.entries.joinToString("、") { "${it.key.name}は${it.value.displayName}" }
            "対象のプレイヤー名/実際の霊媒結果/補足コメント（省略可）。報告できる対象と結果：$reportable"
        }
        is ReportEligibility.CanLie ->
            lieFormat(MediumResult.entries.map { it.displayName }, reportEligibility.mediumTargets)
    }

    private fun lieFormat(resultNames: List<String>, targets: List<Player>): String =
        "対象のプレイヤー名/結果（${resultNames.joinToString("か")}）/補足コメント（省略可）。" +
            "報告できる対象：${targets.joinToString("、") { it.name }}"

    // 報告できる結果が限られるなら、例の結果もそのうちの一つにする
    private fun exampleDivineResult(): DivineResult = when (reportEligibility) {
        is ReportEligibility.Honest -> reportEligibility.divinations.values.first()
        is ReportEligibility.CanLie -> reportEligibility.divineResults.first()
    }

    private fun exampleMediumResult(): MediumResult = when (reportEligibility) {
        is ReportEligibility.Honest -> reportEligibility.mediums.values.first()
        is ReportEligibility.CanLie -> MediumResult.WEREWOLF
    }
}
