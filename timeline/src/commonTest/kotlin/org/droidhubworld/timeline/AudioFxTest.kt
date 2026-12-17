package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.AudioFx
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioFxTest {
    @Test fun cleanAndVoiceStayIndependent() {
        val both = AudioFx.join(true, "deep")
        assertEquals("clean,deep", both)
        assertTrue(AudioFx.clean("a.mp4", both))
        assertEquals("deep", AudioFx.voice("a.mp4", both))
        assertEquals("", AudioFx.join(false, ""))
        assertTrue(AudioFx.clean("a.mp4", ""))   // purana data
    }
}
