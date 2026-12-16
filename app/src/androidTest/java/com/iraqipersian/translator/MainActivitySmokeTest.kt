package com.iraqipersian.translator

import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @Test
    fun activityLaunchesAndDisclosesExperimentalNllbQuality() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val content = activity.findViewById<ViewGroup>(android.R.id.content)
                assertNotNull(content)
                assertTrue(
                    "The main screen must disclose that Iraqi-dialect quality is not validated",
                    containsText(content, "طبیعی‌بودن لهجهٔ عراقی تأیید نشده")
                )
            }
        }
    }

    @Test
    fun activityCanBeRecreatedWithoutCrashing() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.recreate()
            scenario.onActivity { activity ->
                assertNotNull(activity.findViewById<View>(android.R.id.content))
            }
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun appRequestsMicrophoneButNeverNetworkPermission() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val info = activity.packageManager.getPackageInfo(
                    activity.packageName,
                    PackageManager.GET_PERMISSIONS
                )
                val permissions = info.requestedPermissions.orEmpty().toSet()
                assertFalse("INTERNET permission must remain absent", permissions.contains("android.permission.INTERNET"))
                assertTrue("RECORD_AUDIO is required for explicit user-initiated offline speech capture", permissions.contains("android.permission.RECORD_AUDIO"))
            }
        }
    }

    private fun containsText(view: View, expected: String): Boolean = when (view) {
        is TextView -> view.text?.contains(expected) == true
        is ViewGroup -> (0 until view.childCount).any { index ->
            containsText(view.getChildAt(index), expected)
        }
        else -> false
    }
}
