package com.cadena.pataspacasa

import android.graphics.Rect
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry

internal class InstrumentedUi {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation = instrumentation.uiAutomation

    fun onMain(action: () -> Unit) = instrumentation.runOnMainSync { action() }

    fun waitFor(label: String): AccessibilityNodeInfo = waitForNode(label) { node ->
        node.isVisibleToUser && (node.text?.toString() == label || node.contentDescription?.toString() == label)
    }

    fun pressKey(code: Int) = instrumentation.sendKeyDownUpSync(code)

    fun tap(label: String) = tap(boundsOf(label))

    fun boundsOf(label: String): Rect = Rect().also { waitFor(label).getBoundsInScreen(it) }

    fun tap(bounds: Rect) {
        val time = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action,
                bounds.exactCenterX(), bounds.exactCenterY(), 0)
            try {
                instrumentation.sendPointerSync(event)
            } finally {
                event.recycle()
            }
        }
    }

    fun fillFirstField(value: String) {
        val field = waitForNode("campo editable") { it.isVisibleToUser && it.isEditable }
        val arguments = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
        }
        check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments))
    }

    fun waitUntilMissing(label: String) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            val node = automation.rootInActiveWindow?.findNode {
                it.isVisibleToUser && it.text?.toString() == label
            }
            if (node == null) return
            SystemClock.sleep(50)
        }
        error("Sigue visible: $label")
    }

    private fun waitForNode(label: String, predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (SystemClock.uptimeMillis() < deadline) {
            automation.rootInActiveWindow?.findNode(predicate)?.let { return it }
            SystemClock.sleep(50)
        }
        error("No apareció: $label")
    }

    private fun AccessibilityNodeInfo.findNode(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
        if (predicate(this)) return this
        for (index in 0 until childCount) {
            getChild(index)?.findNode(predicate)?.let { return it }
        }
        return null
    }
}
