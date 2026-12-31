package com.jugnuclip.app.engine

import kotlin.test.*

class FfmpegDoneTest {
    /** Encoder band hote waqt gira (signal 6 = 134): kaam poora ho chuka tha to file rakho; beech me gira, ya galti se ruka to nahi. */
    @Test fun crashAfterTheEndKeepsTheFile() { assertTrue(ffmpegDone(134, true)); assertFalse(ffmpegDone(134, false)); assertFalse(ffmpegDone(1, true)); assertTrue(ffmpegDone(0, false)) }
}
