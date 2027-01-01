package com.uprfvx.random.settings;

import com.uprfvx.random.Version;
import com.uprfvx.random.settings.settingstring.SettingsStringConverter;
import com.uprfvx.random.settings.settingstring.SettingsStringUpdater;

import java.io.Serializable;
import java.util.Map;

public class SettingsIO {

    /**
     * The results of {@link #populateFromIni(SettingsManager, String)} or {@link #populateFromSettingsString(SettingsManager, String)}.
     * @param success Whether populating succeeded or not. If false, most of the other attributes are irrelevant.
     * @param exception The exception causing failure.
     * @param versionID The {@link Version} ID of the loaded ini.
     * @param romName The name of the ROM the loaded ini was created for;
     *                null if not created for any particular game.
     */
    public record PopulateResults(boolean success, Exception exception, int versionID, String romName) {
        private static PopulateResults failure(Exception e) {
            return new PopulateResults(false, e,0, null);
        }
        private static PopulateResults success(int versionID, String romName) {
            return new PopulateResults(true, null, versionID,
                    romName.equals("NONE") ? null : romName);
        }
    }

    /**
     * Resets all settings to default, then reads a String ini format output by {@link #toString()},
     * and repopulates the setting states accordingly.<br>
     * @return a {@link PopulateResults}.
     * @throws IllegalArgumentException in case the format is incorrect.
     */
    public static PopulateResults populateFromIni(SettingsManager manager, String ini) {
        try {
            SettingsIniEntry entry = SettingsIniEntry.readFromString(ini);

            manager.resetAll();

            Version iniVersion = Version.fromID(entry.getVersionID());

            if (iniVersion.isOlderThan(Version.LATEST))
            {
                manager.enableHistoricalSettings();
            }

            Map<Settings.Name, Serializable> nonDefaultSettings = entry.getSettingValues();
            for (Settings.Name name : nonDefaultSettings.keySet()) {
                manager.batchSet(name, nonDefaultSettings.get(name), iniVersion);
            }

            if (iniVersion.isOlderThan(Version.LATEST)) {
                new SettingsUpdater().update(manager, iniVersion);
                manager.disableHistoricalSettings();
            }
            manager.batchFinalize();

            return PopulateResults.success(entry.getVersionID(), entry.getROMName());
        } catch (IllegalArgumentException e) {
            return PopulateResults.failure(e);
        }
    }

    /**
     * Resets all settings to default, then reads a "settings string",
     * and repopulates the setting states accordingly.<br>
     * The "settings string" is a legacy format for settings,
     * replaced since FVX v1.7.0. This allows for still loading
     * old settings strings - made in earlier versions.
     * @param settingsString A settings string, with the first 3 characters being the version id.
     * @return a {@link PopulateResults}.
     */
    public static PopulateResults populateFromSettingsString(SettingsManager manager, String settingsString) {
        try {
            manager.enableHistoricalSettings();

            int version = Integer.parseInt(settingsString.substring(0, 3));
            String withoutVersion = settingsString.substring(3);

            String finalSettingsString = new SettingsStringUpdater().update(version, withoutVersion);

            SettingsStringConverter converter = new SettingsStringConverter();
            converter.convertAndPopulate(manager, finalSettingsString);
            String romName = converter.getROMName(finalSettingsString);

            new SettingsUpdater().update(manager, Version.FVX_1_7_0);
            manager.disableHistoricalSettings();
            manager.batchFinalize();


            return PopulateResults.success(version, romName);
        } catch (Exception e) {
            return PopulateResults.failure(e);
        }
    }

}
