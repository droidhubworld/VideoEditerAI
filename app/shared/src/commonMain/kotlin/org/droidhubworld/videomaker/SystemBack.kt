package org.droidhubworld.videomaker

import androidx.compose.runtime.Composable

/** Phone ka system "Back" (button / gesture). enabled = true ho to `onBack` chalta hai, warna system apna kaam kare (ऐप band). Desktop/web par kuchh nahi. */
@Composable
expect fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit)

/**
 * ANDROID NIYAM: koi bhi jaankari wala (informational) sandesh isi ek tareeke se dikhao — Android ka Toast.
 * (Galti/chetavani jo user ko theek karni hai, wo screen par hi rahe; "ho gaya / sahej liya / dobara dabao" jaise sandesh yahan.)
 * Naya sandesh likhte waqt seedha `showToast(...)` bulao; apna alag banner/dabba mat banao. Baaki platform par abhi kuchh nahi.
 * `long = true` lambe sandesh ke liye.
 */
expect fun showToast(message: String, long: Boolean = false)
