package org.droidhubworld.timeline.model

/**
 * Motion blur: jo hil raha hai wahi apni chaal ki taraf lahraata hai, ruki cheez saaf rehti hai.
 * `amount` 0..1, `blend` 0..1 = asli saaf tasveer kitni milao, `side` 0 dono taraf / 1 aage / -1 peechhe, `times` = kitni baar (1, 2, 4, 6).
 */
data class MotionBlur(val amount: Float, val blend: Float = 0f, val side: Int = 0, val times: Int = 1) {
    companion object {
        const val AMOUNT = "motionBlur"; const val BLEND = "blurBlend"; const val SIDE = "blurSide"; const val TIMES = "blurTimes"
        val KEYS = listOf(AMOUNT, BLEND, SIDE, TIMES)
        val REPEATS = listOf(1, 2, 4, 6)
        val SIDES = listOf(0, 1, -1)
        /** Poora blur 30 fps ke itne frame jitni chaal par phailta hai. */
        const val REACH = 1.6f

        fun of(adjust: Map<String, Double>): MotionBlur? {
            val a = adjust[AMOUNT]?.toFloat()?.takeIf { it > 0f } ?: return null
            return MotionBlur(a.coerceAtMost(1f), (adjust[BLEND] ?: 0.0).toFloat().coerceIn(0f, 1f), (adjust[SIDE] ?: 0.0).toInt().coerceIn(-1, 1), (adjust[TIMES] ?: 1.0).toInt().coerceIn(1, 6))
        }
    }
}
