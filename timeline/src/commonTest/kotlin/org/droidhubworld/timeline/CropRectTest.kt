package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.CropRect
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class CropRectTest {
    private fun inside(r: CropRect) = assertTrue(r.x >= -1e-9 && r.y >= -1e-9 && r.x + r.w <= 1 + 1e-9 && r.y + r.h <= 1 + 1e-9, "$r")

    @Test fun centredKeepsRatio() {
        val r = CropRect.centred(1.0, 16.0 / 9)
        inside(r); assertTrue(abs(r.w * 16 / 9 - r.h) < 1e-9 && r.h == 1.0)
    }

    @Test fun zoomAndMoveStayInside() {
        val start = CropRect(0.2, 0.3, 0.5, 0.4)
        for (z in listOf(0.01, 0.5, 1.0, 2.0, 100.0)) for (d in listOf(-3.0, 0.0, 3.0)) {
            val r = start.zoomed(z, 0.4, 0.5, d, d)
            inside(r); assertTrue(abs(r.w / r.h - start.w / start.h) < 1e-9, "$z $r")
        }
        // ungli daayen = video daayen = dabba media me baayen
        assertTrue(start.zoomed(1.0, 0.0, 0.0, 0.1, 0.0).x < start.x)
    }

    @Test fun dragStaysInsideAndKeepsLock() {
        val start = CropRect(0.2, 0.2, 0.5, 0.5)
        for (hx in -1..1) for (hy in -1..1) for (d in listOf(-2.0, -0.1, 0.1, 2.0)) {
            inside(start.drag(hx, hy, d, d, null))
            val locked = start.drag(hx, hy, d, d, 1.0)
            inside(locked)
            if (hx != 0 || hy != 0) assertTrue(abs(locked.w - locked.h) < 1e-9, "$hx $hy $d $locked")
        }
    }
}
