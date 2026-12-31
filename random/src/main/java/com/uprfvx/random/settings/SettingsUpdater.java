package com.uprfvx.random.settings;

import com.uprfvx.random.Version;
import com.uprfvx.random.settings.definitions.SettingDefinition;
import com.uprfvx.random.settings.settingstring.SettingsStringConverter;
import com.uprfvx.random.settings.settingstring.SettingsStringUpdater;

/**
 * Updates older settings to be compatible with the current version
 * of the Randomizer.
 * <br><br>
 * To update from the "settings string" format used up to FVX v1.6.1,
 * use {@link SettingsStringUpdater} and {@link SettingsStringConverter}.
 */
public class SettingsUpdater {

    /**
     * Takes a {@link SettingsManager} which has loaded settings.
     * If the settings are old and there are any {@link SettingDefinition}s that
     * have since changed*, this method will update the settings accordingly.<br>
     * *E.g. been split, removed, renamed, or had their type changed.
     * @param sm the SettingsManager
     * @param version the version to update from
     */
    public void update(SettingsManager sm, Version version) {
        // No SettingDefinitions have changed yet, so this method is appropriately empty.

        // Example:
        // if (version.compareTo(Version.[SPECIFIC_VERSION]) < 0) {
        //     [do the update here]
        // }

        // Historical settings are appropriately used above, but they shouldn't make it into
        // a fully updated SettingsManager.
        for (SettingDefinition<?> historical : Settings.HISTORICAL_SETTINGS) {
            sm.automaticReset(historical.getName());
        }
    }

}
