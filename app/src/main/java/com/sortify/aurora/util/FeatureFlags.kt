package com.sortify.aurora.util

import android.os.Build

object MotionCompat {
    val supportsSharedBounds: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

}
