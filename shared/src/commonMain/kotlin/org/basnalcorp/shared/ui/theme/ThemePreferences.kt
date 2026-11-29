package org.basnalcorp.shared.ui.theme

import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readStringOrDefault

fun IConfigurationSystem.loadThemeId(default: ThemeId = ThemeId.Light): ThemeId {
    val name = readStringOrDefault(ConfigurationKeys.UI_THEME_ID, default.name)
    return runCatching { ThemeId.valueOf(name) }.getOrDefault(default)
}

fun IConfigurationSystem.saveThemeId(id: ThemeId) {
    saveUserConfig(ConfigurationKeys.UI_THEME_ID, id.name)
}