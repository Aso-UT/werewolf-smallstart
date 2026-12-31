package werewolf.ai

import werewolf.game.DiscussionContext
import werewolf.game.DivineResult
import werewolf.game.MediumResult
import werewolf.game.Player
import werewolf.game.ReportEligibility
import werewolf.game.Role
import werewolf.game.Statement
import werewolf.game.StatementType
import werewolf.game.selectableTypes

data class ParsedStatement(val statement: Statement, val intent: String)

class StatementFormat {
    fun buildInstruction(context: DiscussionContext, reportEligibility: ReportEligibility): String {
        val types = selectableTypes(context, reportEligibility)
        // trimIndent()はテンプレート内の複数行にまたがる補間値には対応できないため、行単位で組み立てる
        return listOf("【${context.title}】${context.description}", "")
            .plus(answerInstruction(types, reportEligibility).lines())
            .plus(listOf("", "回答には、上記の説明文自体は含めないでください。"))
            .joinToString("\n")
    }

    private fun answerInstruction(types: List<StatementType>, reportEligibility: ReportEligibility): AnswerInstruction {
        val statementChoices = StatementChoices(reportEligibility, claimableRolesIn(types))
        val choices = kindsOf(types).map { statementChoices.choiceOf(it) }
        return AnswerInstruction(
            format = listOf("発言の種類：内容[発言の真意（50文字以内）]"),
            choicesTitle = "選べる発言の種類と、その内容",
            choices = choices.map { it.format },
            examples = choices.map { it.example },
        )
    }

    private fun selectableTypes(context: DiscussionContext, reportEligibility: ReportEligibility): List<StatementType> =
        StatementType.all.filter { it in context.selectableTypes(reportEligibility) }

    // 役職COは名乗る役職ごとに種類が分かれるが、AIにはまず「役職を開示する」として一つにまとめて見せ、役職は内容で答えさせる
    private fun kindsOf(types: List<StatementType>): List<StatementType> = types.distinctBy { it.displayName }

    private fun claimableRolesIn(types: List<StatementType>): List<Role> = types.filterIsInstance<StatementType.RoleClaim>().map { it.role }

    fun parse(
        input: String,
        speaker: Player,
        context: DiscussionContext,
        reportEligibility: ReportEligibility,
    ): ParsedStatement {
        val (body, intent) = parseBodyAndIntent(input)
        val (typeLabel, content) = parseTypeLabelAndContent(body)
        val types = selectableTypes(context, reportEligibility)
        val kind = kindsOf(types).matchAnswer("選択できない発言の種類です: $typeLabel") { it.displayName == typeLabel }
        val statement = buildStatement(speaker, context, kind, content, claimableRolesIn(types))
        if (reportEligibility.disqualifies(statement)) {
            throw InvalidAiInputException("報告可能な対象・結果ではありません: ${statement.text()}")
        }
        return ParsedStatement(statement, intent)
    }

    private fun buildStatement(
        speaker: Player,
        context: DiscussionContext,
        kind: StatementType,
        content: String,
        claimableRoles: List<Role>,
    ): Statement = when (kind) {
        StatementType.Plain -> Statement.Plain(speaker, content)
        StatementType.DivinationReport -> {
            val (targetName, resultLabel, comment) = extractReportParts(content)
            val result = DivineResult.entries.matchAnswer("占い結果報告の結果が不正です: $resultLabel") { it.displayName == resultLabel }
            Statement.DivinationReport(speaker, resolveTarget(context, targetName), result, comment)
        }
        StatementType.MediumReport -> {
            val (targetName, resultLabel, comment) = extractReportParts(content)
            val result = MediumResult.entries.matchAnswer("霊媒結果報告の結果が不正です: $resultLabel") { it.displayName == resultLabel }
            Statement.MediumReport(speaker, resolveTarget(context, targetName), result, comment)
        }
        is StatementType.RoleClaim -> {
            val (roleName, comment) = extractRoleClaimParts(content)
            val role = claimableRoles.matchAnswer("役職申告の役職が不正です: $roleName") { it.displayName == roleName }
            Statement.RoleClaim(speaker, role, comment)
        }
    }

    private fun resolveTarget(context: DiscussionContext, targetName: String): Player =
        context.allPlayers.matchAnswer("報告の対象が不正です: $targetName") { it.name == targetName }

    private fun parseBodyAndIntent(input: String): Pair<String, String> {
        val separatorIdx = input.indexOf("[").takeIf { it >= 0 }
            ?: throw InvalidAiInputException("「発言[真意]」の形式ではありません: $input")
        val body = input.substring(0, separatorIdx).trim()
        val intent = input.substring(separatorIdx + 1).removeSuffix("]").trim()
        return body to intent
    }

    private fun parseTypeLabelAndContent(body: String): Pair<String, String> {
        val labelSeparatorIdx = body.indexOf("：").takeIf { it >= 0 }
            ?: throw InvalidAiInputException("「発言の種類：内容」の形式ではありません: $body")
        val typeLabel = body.substring(0, labelSeparatorIdx).trim()
        val content = body.substring(labelSeparatorIdx + 1).trim()
        return typeLabel to content
    }

    private fun extractReportParts(content: String): Triple<String, String, String> {
        val parts = content.split("/")
        val targetName = parts.getOrNull(0)?.trim()
        if (targetName.isNullOrEmpty()) throw InvalidAiInputException("報告の形式が不正です: $content")
        val resultLabel = parts.getOrNull(1)?.trim()
            ?: throw InvalidAiInputException("報告の形式が不正です: $content")
        return Triple(targetName, resultLabel, parts.getOrNull(2)?.trim().orEmpty())
    }

    private fun extractRoleClaimParts(content: String): Pair<String, String> {
        val parts = content.split("/")
        val roleName = parts.getOrNull(0)?.trim()
        if (roleName.isNullOrEmpty()) throw InvalidAiInputException("役職申告の形式が不正です: $content")
        return roleName to parts.getOrNull(1)?.trim().orEmpty()
    }
}
