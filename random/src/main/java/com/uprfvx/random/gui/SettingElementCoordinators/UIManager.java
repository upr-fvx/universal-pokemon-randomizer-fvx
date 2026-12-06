package com.uprfvx.random.gui.SettingElementCoordinators;

import java.io.Serializable;

public interface UIManager<V extends Serializable> {

    /**
     * Sets the value to be displayed by the underlying UI element(s).<br>
     * <b>Note:</b> when using UI element(s) connected to listeners
     * (see {@link #addListener(Runnable)}), they may cause {@link #getDisplayValue()}
     * to run indirectly inside this method, before it is finished. As a consequence,
     * all values reported by {@link #getDisplayValue()} must already be
     * set by the time of the first listener call.
     * @param value The value to be displayed.
     */
    void setDisplayValue(V value);

    /**
     * Gets the value currently displayed by the underlying UI element(s).<br>
     * Due to interaction with listeners, this method has nonobvious design requirements.
     * See {@link #setDisplayValue(V)}.
     */
    V getDisplayValue();

    /**
     * Sets the underlying UI element(s) to be enabled/disabled.
     * @param enabled true to enable, false to disable
     */
    void setEnabled(boolean enabled);

    /**
     * Sets the underlying UI element(s) to be visible/invisible.
     * @param visible true to make visible, false to make invisible
     */
    void setVisible(boolean visible);

    /**
     * Adds a "listener" that will be run when the value is changed.
     * The UIManager may filter out calls that involve no value change,
     * but the only important part is that the listener IS called any time the value DOES change.
     * (With exceptions for non-final changes, such as those occurring while dragging a slider around.)
     *
     * @param listener What to run when the value is changed.
     */
    void addListener(Runnable listener);
}
