package werewolf

import werewolf.log.CodeVersion
import kotlin.test.Test
import kotlin.test.assertEquals

class CodeVersionTest {
    @Test
    fun `slash in branch name is replaced`() {
        assertEquals("feature-save-log_5b80995", CodeVersion("feature/save-log", "5b80995", false).toFileNamePart())
    }

    @Test
    fun `uncommitted changes are marked as dirty`() {
        assertEquals("develop_5b80995-dirty", CodeVersion("develop", "5b80995", true).toFileNamePart())
    }

    @Test
    fun `missing branch and commit are shown as unknown`() {
        assertEquals("unknown_unknown", CodeVersion(null, null, false).toFileNamePart())
    }
}
