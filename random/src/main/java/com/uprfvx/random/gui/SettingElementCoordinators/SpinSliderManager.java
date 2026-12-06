package com.uprfvx.random.gui.SettingElementCoordinators;

import com.uprfvx.random.gui.SpinSlider;

import javax.swing.event.ChangeListener;

public class SpinSliderManager extends SingleElementManager<Integer, SpinSlider> implements NumericUIManager<Integer> {

    public SpinSliderManager(SpinSlider element) {
        super(element);
    }

    @Override
    public void addListener(Runnable listener) {
        element.addChangeListener(_ -> listener.run());
    }

    @Override
    public void setDisplayValue(Integer newValue) {
        element.setValue(newValue);
    }

    @Override
    public Integer getDisplayValue() {
        return element.getValue();
    }

    @Override
    public void setMinimum(Integer min) {
        element.setMinimum(min);
    }

    @Override
    public void setMaximum(Integer max) {
        element.setMaximum(max);
    }
}
