package com.uprfvx.random.gui.SettingElementCoordinators;

import com.uprfvx.random.settings.SettingChangeListener;
import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.SettingsManager;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.io.Serializable;

/**
 * A class which coordinates a single setting with one or multiple GUI elements.
 * @param <V> The type of data held by the setting.
 */
public abstract class SettingCoordinator<V extends Serializable, U extends UIManager<V>>
        implements SettingChangeListener {

    protected final Settings.Name settingName;
    protected final SettingsManager manager;
    protected U element;

    private final JCheckBox latch;
    private V displayedValue;
    private boolean unlatched;

    public SettingCoordinator(Settings.Name settingName, SettingsManager manager, U element) {
        this(settingName, manager, element, null);
    }

    public SettingCoordinator(Settings.Name settingName, SettingsManager manager, U element, JCheckBox latch) {
        this.settingName = settingName;
        this.manager = manager;
        this.element = element;
        this.latch = latch;

        if (latch == null) {
            unlatched = true;
        } else {
            unlatched = latch.isSelected();
            latch.addActionListener(this::latchValueChanged);
        }

        manager.addListener(settingName, this);
        element.addListener(this::elementValueChanged);

        setInitialState();
    }

    protected void setInitialState() {
        V initialValue = manager.get(settingName);
        setValue(initialValue);

        boolean isEnabled = manager.isEnabled(settingName);
        boolean isSupported = manager.isSupported(settingName);

        element.setEnabled(unlatched && isEnabled);
        element.setVisible(isSupported);
        if (latch != null) {
            latch.setEnabled(isEnabled);
            latch.setVisible(isSupported);
        }
    }

    private void latchValueChanged(ActionEvent event) {
        unlatched = latch.isSelected();
        onPossibleEnablementChange(settingName, manager);
    }

    public void setValue(V newValue) {
        displayedValue = newValue;
        element.setDisplayValue(newValue);
    }

    protected void elementValueChanged() {
        V newValue = element.getDisplayValue();
        if (!newValue.equals(displayedValue)) {
            // This extra sanity check below should not matter most of the time.
            // But e.g. at the time of writing settings with RangeLimitDefinition
            // aren't otherwise covered by SettingCoordinator, nor do they have
            // some other class to cover them.
            // (In other words, this check is a hack to make them work,
            //  without having to introduce a BiSettingCoordinator, or the like.
            //  It doesn't hurt in other cases.) -- voliol 2026-12-20
            if (manager.isValueEnabled(settingName, newValue)) {
                manager.set(settingName, newValue);
                displayedValue = newValue;
            } else {
                setValue(displayedValue);
            }
        }
    }

    /**
     * Redirects to {@link #onSettingChange(Settings.Name, SettingsManager)}.
     */
    @Override
    public void onManualSettingChange(Settings.Name setting, SettingsManager manager) {
        onSettingChange(setting, manager);
    }

    /**
     * Redirects to {@link #onSettingChange(Settings.Name, SettingsManager)}.
     */
    @Override
    public void onAutomaticSettingChange(Settings.Name setting, SettingsManager manager) {
        onSettingChange(setting, manager);
    }

    protected void onSettingChange(Settings.Name setting, SettingsManager manager) {
        settingMatchCheck(setting);

        V newValue = manager.get(setting);

        // In case the setting has changed away from its default,
        // then force it to be unlatched. Otherwise, the latch would
        // turn it back to default, which is obviously bad when loading settings.
        if (!manager.isDefault(setting) && !unlatched) {
            latch.setSelected(true);
            unlatched = true;
        }

        if (!newValue.equals(displayedValue)) {
            setValue(newValue);
        }
    }

    @Override
    public void onPossibleEnablementChange(Settings.Name setting, SettingsManager manager) {
        settingMatchCheck(setting);

        boolean isEnabled = manager.isEnabled(setting);
        element.setEnabled(unlatched && isEnabled);

        if (latch != null) {
            latch.setEnabled(isEnabled);
            if (!isEnabled && latch.isSelected()) {
                latch.setSelected(false);
                latchValueChanged(null);
            }
        }

        if (!unlatched) {
            manager.automaticReset(setting);
        }
    }

    @Override
    public void onSupportChange(Settings.Name setting, SettingsManager manager, boolean isSupported) {
        settingMatchCheck(setting);

        element.setVisible(isSupported);
        if (latch != null) {
            latch.setVisible(isSupported);
        }
    }

    protected void settingMatchCheck(Settings.Name nameGiven) {
        if(nameGiven != this.settingName)
            throw new IllegalArgumentException("Received event for non-managed setting!");
    }
}
