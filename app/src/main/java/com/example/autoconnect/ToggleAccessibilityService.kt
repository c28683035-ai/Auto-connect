package com.example.autoconnect

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ToggleAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var instance: ToggleAccessibilityService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) instance = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun trySetFirstToggle(wantOn: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findToggle(root)
        if (node == null) {
            root.recycle()
            return false
        }
        val isOn = node.isChecked
        if (isOn != wantOn) {
            tapNode(node)
        }
        node.recycle()
        root.recycle()
        return true
    }

    private fun findToggle(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val cls = node.className?.toString() ?: ""
        if (cls.contains("Switch") || cls.contains("ToggleButton")) {
            return AccessibilityNodeInfo.obtain(node)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findToggle(child)
            child.recycle()
            if (found != null) return found
        }
        return null
    }

    private fun tapNode(node: AccessibilityNodeInfo) {
        if (node.isClickable) {
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            return
        }
        val rect = Rect()
        node.getBoundsInScreen(rect)
        val path = android.graphics.Path()
        path.moveTo(rect.centerX().toFloat(), rect.centerY().toFloat())
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 50))
            .build()
        dispatchGesture(gesture, null, null)
    }
}
