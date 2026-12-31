package werewolf.log

import werewolf.view.EpilogueText
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class FileGameLog(directory: File, startedAt: LocalDateTime, version: CodeVersion) : GameLog {
    private val file = File(directory, "${startedAt.format(TIMESTAMP)}_${version.toFileNamePart()}.txt")

    // 保存に失敗しても、エピローグは最後まで見せる
    override fun save(epilogue: EpilogueText) {
        try {
            file.parentFile.mkdirs()
            file.writeText(epilogue.format() + "\n")
        } catch (e: IOException) {
            System.err.println("ゲームの記録を保存できませんでした: ${e.message}")
        }
    }

    private companion object {
        val TIMESTAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")
    }
}
