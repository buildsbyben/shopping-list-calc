package io.github.buildsbyben.shoppinglistcalc

import android.content.Context
import android.provider.Settings

internal fun Context.motionEnabled(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
