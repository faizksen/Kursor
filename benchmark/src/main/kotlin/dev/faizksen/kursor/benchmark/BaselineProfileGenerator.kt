package dev.faizksen.kursor.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupAndFirstScreens() = rule.collect(packageName = PACKAGE_NAME) {
        pressHome()
        startActivityAndWait()
        device.waitForIdle()

        repeat(TAB_COUNT) { tab ->
            device.tapTab(tab)
            device.waitForIdle()
        }
        device.tapTab(0)
        device.waitForIdle()

        device.swipeList(upwards = true)
        device.swipeList(upwards = false)

        device.openFirstPair()
        device.waitForIdle()
        device.pressBack()
        device.waitForIdle()
    }
}
