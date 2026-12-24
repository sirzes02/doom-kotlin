package doom.app

import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("app")
class VersionTest {
    @Test
    fun `version text splits the version like the original banner`() {
        assertEquals("1.10", versionText())
    }
}
