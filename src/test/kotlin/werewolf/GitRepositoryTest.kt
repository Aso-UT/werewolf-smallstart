package werewolf

import org.junit.jupiter.api.io.TempDir
import werewolf.log.CodeVersion
import werewolf.log.GitRepository
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class GitRepositoryTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `version is unknown outside a git repository`() {
        assertEquals(CodeVersion(null, null, false), GitRepository(directory).currentVersion())
    }

    @Test
    fun `version is unknown when git cannot be started`() {
        assertEquals(CodeVersion(null, null, false), GitRepository(File(directory, "missing")).currentVersion())
    }
}
