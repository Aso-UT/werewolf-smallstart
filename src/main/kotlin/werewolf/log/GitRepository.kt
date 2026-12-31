package werewolf.log

import java.io.File
import java.io.IOException

class GitRepository(private val directory: File) {
    fun currentVersion() = CodeVersion(
        branch = git("branch", "--show-current"),
        commitId = git("rev-parse", "--short", "HEAD"),
        hasUncommittedChanges = git("status", "--porcelain") != null,
    )

    // 出力がないとき、Gitがないとき、Gitの管理下でないときは null を返す
    private fun git(vararg arguments: String): String? = try {
        val process = ProcessBuilder("git", *arguments)
            .directory(directory)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
            .start()
        val output = process.inputStream.bufferedReader().readText().trim()
        output.takeIf { process.waitFor() == 0 && it.isNotEmpty() }
    } catch (_: IOException) {
        null
    }
}
