package dev.faizksen.kursor.benchmark

import androidx.test.uiautomator.UiDevice

internal const val PACKAGE_NAME = "dev.faizksen.kursor"
internal const val TAB_COUNT = 4

private const val TAB_BAR_FROM_BOTTOM = 0.045
private const val FIRST_PAIR_FROM_TOP = 0.3
private const val LIST_TOP = 0.3
private const val LIST_BOTTOM = 0.8
private const val SWIPE_STEPS = 12

internal fun UiDevice.tapTab(index: Int) {
    val slot = displayWidth / TAB_COUNT
    val x = slot * index + slot / 2
    val y = displayHeight - (displayHeight * TAB_BAR_FROM_BOTTOM).toInt()
    click(x, y)
}

internal fun UiDevice.openFirstPair() {
    click(displayWidth / 2, (displayHeight * FIRST_PAIR_FROM_TOP).toInt())
}

internal fun UiDevice.swipeList(upwards: Boolean) {
    val x = displayWidth / 2
    val near = (displayHeight * LIST_BOTTOM).toInt()
    val far = (displayHeight * LIST_TOP).toInt()
    if (upwards) swipe(x, near, x, far, SWIPE_STEPS) else swipe(x, far, x, near, SWIPE_STEPS)
    waitForIdle()
}
