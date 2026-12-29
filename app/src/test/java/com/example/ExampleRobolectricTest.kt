package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Deleted Message Viewer`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Deleted Message Viewer", context.getString(R.string.app_name))
    }

    @Test
    fun `privacy check ensures no internet permission requested`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = packageInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(
            "App must remain strictly offline with no INTERNET permission",
            Manifest.permission.INTERNET in requested
        )
    }
}
