package com.shilapi.xcertplay

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 33])
class VoiceActivityTest {
    private fun View.tree(): List<View> = listOf(this) + if (this is ViewGroup)
        (0 until childCount).flatMap { getChildAt(it).tree() } else emptyList()

    @Test fun voiceTextToDiPlay() {
        val controller = Robolectric.buildActivity(VoiceActivity::class.java).setup()
        val screen = controller.get()
        val views = screen.window.decorView.tree()
        val field = views.filterIsInstance<EditText>().single()
        val button = views.filterIsInstance<Button>().first { it.text.toString() == "执行文字指令" }
        field.setText("不要打开投屏")
        button.performClick()
        assertNull(shadowOf(screen).nextStartedActivity)
        field.setText("你好小派打开投屏")
        button.performClick()
        assertTrue(views.filterIsInstance<TextView>().any { it.text.startsWith("未找到") })
        val pkg = "com.shihab.diplay"
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg)
        val resolved = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = pkg
                name = "com.shilapi.xcertplay.DiPlayActivity"
                exported = true
                applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = pkg }
            }
        }
        shadowOf(screen.packageManager).addResolveInfoForIntent(launch, resolved)
        button.performClick()
        assertEquals(pkg, shadowOf(screen).nextStartedActivity?.component?.packageName)
        controller.pause().stop().destroy()
    }
}
