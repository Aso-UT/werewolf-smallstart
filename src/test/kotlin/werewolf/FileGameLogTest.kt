package werewolf

import org.junit.jupiter.api.io.TempDir
import werewolf.log.CodeVersion
import werewolf.log.FileGameLog
import werewolf.view.EpilogueText
import java.io.File
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FileGameLogTest {
    @TempDir
    lateinit var directory: File

    private val epilogue = EpilogueText(emptyList(), listOf("合計"))

    private fun logIn(logs: File) =
        FileGameLog(logs, LocalDateTime.of(2026, 1, 2, 3, 4, 5), CodeVersion("develop", "5b80995", false))

    @Test
    fun `epilogue is saved in a file named after start time and code version`() {
        val logs = File(directory, "logs")

        logIn(logs).save(epilogue)

        assertEquals(epilogue.format() + "\n", File(logs, "20260102-030405_develop_5b80995.txt").readText())
    }

    @Test
    fun `failure to save does not stop the epilogue`() {
        val notDirectory = File(directory, "logs").apply { writeText("") }

        logIn(notDirectory).save(epilogue)

        assertTrue(notDirectory.isFile)
    }
}
