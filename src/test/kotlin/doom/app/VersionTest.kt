package doom.app

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag

@Tag("app")
class VersionTest {
    @Test
    fun `version text splits the version like the original banner`() {
        assertEquals("1.10", versionText())
    }
}
