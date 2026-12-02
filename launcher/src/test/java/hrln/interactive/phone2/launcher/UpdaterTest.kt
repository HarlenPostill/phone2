package hrln.interactive.phone2.launcher

import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test fun comparesVersionsNumerically() {
        assertTrue(Updater.compareVersions("0.10", "0.9") > 0)
        assertTrue(Updater.compareVersions("0.2", "0.1") > 0)
        assertTrue(Updater.compareVersions("1.0", "1") == 0)
        assertTrue(Updater.compareVersions("1.0.1", "1.0") > 0)
        assertTrue(Updater.compareVersions("0.1", "0.1.0") == 0)
    }
}
