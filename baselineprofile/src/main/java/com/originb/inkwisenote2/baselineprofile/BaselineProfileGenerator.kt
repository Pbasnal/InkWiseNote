package com.originb.inkwisenote2.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(
        packageName = PACKAGE_NAME,
        includeInStartupProfile = true,
    ) {
        pressHome()
        // Shell launch avoids Samsung FrameStats lastFrameNs=null failures in startActivityAndWait.
        device.executeShellCommand("am start -W -n $PACKAGE_NAME/.ComposeHostActivity")
        device.waitForIdle(5_000)
        device.wait(Until.hasObject(By.res("$PACKAGE_NAME:id/home_root")), 5_000)
    }

    companion object {
        const val PACKAGE_NAME = "com.originb.inkwisenote2"
    }
}
