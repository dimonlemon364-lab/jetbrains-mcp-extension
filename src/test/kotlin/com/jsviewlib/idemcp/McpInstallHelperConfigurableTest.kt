package com.jsviewlib.idemcp

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.jsviewlib.idemcp.settings.McpInstallHelperConfigurable

class McpInstallHelperConfigurableTest : BasePlatformTestCase() {

    fun testCreateComponentBuildsWithoutThrowing() {
        val configurable = McpInstallHelperConfigurable(project)
        try {
            val component = configurable.createComponent()
            assertNotNull("settings page component should be built", component)
            // Exercises refresh(): status label + connect-command text + MCP service access.
            assertFalse("page should not report itself modified", configurable.isModified)
        } finally {
            configurable.disposeUIResources()
        }
    }
}
