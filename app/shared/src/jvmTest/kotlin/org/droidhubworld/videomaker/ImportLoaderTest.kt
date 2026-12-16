package org.droidhubworld.videomaker

import kotlinx.coroutines.*
import org.droidhubworld.videomaker.ui.components.ImportLoader
import kotlin.test.*
import kotlin.time.measureTime

class ImportLoaderTest {
    private fun timed(ads: Boolean, wait: Int, loadsAfter: Long): Pair<Long, Long> = runBlocking {
        ImportLoader.adsOn = ads; ImportLoader.waitSec = wait
        var startedAt = 0L
        val t0 = System.currentTimeMillis()
        val total = measureTime {
            coroutineScope {
                launch { delay(loadsAfter); ImportLoader.adLoaded() }
                ImportLoader.run { startedAt = System.currentTimeMillis() - t0 }
            }
        }.inWholeMilliseconds
        assertFalse(ImportLoader.visible)
        startedAt to total
    }

    @Test fun paidUserNeverWaits() { assertTrue(timed(false, 5, 0).second < 500) }
    @Test fun freeUserSeesLoaderAtLeastWaitSeconds() { assertTrue(timed(true, 1, 0).second >= 990) }
    @Test fun zeroWaitStartsOnlyAfterAdLoads() {
        val (started, total) = timed(true, 0, 300)
        assertTrue(started >= 290, "$started"); assertTrue(total < 900, "$total")
    }
}
