package werewolf.log

// どのコードで遊んだか。取得できなかったものは null にする
data class CodeVersion(val branch: String?, val commitId: String?, val hasUncommittedChanges: Boolean) {
    // ブランチ名には「/」など、ファイル名に使えない文字が入ることがある
    fun toFileNamePart(): String {
        val branchPart = branch?.replace(UNUSABLE_IN_FILE_NAME, "-") ?: UNKNOWN
        val dirtyPart = if (hasUncommittedChanges) "-dirty" else ""
        return "${branchPart}_${commitId ?: UNKNOWN}$dirtyPart"
    }

    private companion object {
        const val UNKNOWN = "unknown"
        val UNUSABLE_IN_FILE_NAME = Regex("""[\\/:*?"<>|]""")
    }
}
