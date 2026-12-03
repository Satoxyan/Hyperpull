package io.github.satoxyan.hyperpull

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandWhitelistHookTest {

    @Suppress("unused")
    private class FakeManager {
        fun mediaIslandSupportMiniWindow(packageName: String): Boolean = false
        fun mediaIslandSupportMiniWindow(packageName: String, extra: Int): Boolean = false
        fun otherGate(packageName: String): Boolean = false
    }

    private fun method(name: String, parameterCount: Int) =
        FakeManager::class.java.declaredMethods.first {
            it.name == name && it.parameterCount == parameterCount
        }

    @Test
    fun matchesOnlyTheOs4GateSignature() {
        assertTrue(IslandWhitelistHook.isGateMethod(method("mediaIslandSupportMiniWindow", 1)))
        assertFalse(IslandWhitelistHook.isGateMethod(method("mediaIslandSupportMiniWindow", 2)))
        assertFalse(IslandWhitelistHook.isGateMethod(method("otherGate", 1)))
    }

    @Test
    fun watchesBothKnownPluginPackages() {
        assertTrue("miui.systemui.notification.NotificationSettingsManager" in IslandWhitelistHook.TARGET_CLASSES)
        assertTrue("com.miui.systemui.notification.NotificationSettingsManager" in IslandWhitelistHook.TARGET_CLASSES)
    }
}
