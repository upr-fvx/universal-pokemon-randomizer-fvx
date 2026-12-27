package com.uprfvx.random.gui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.lang.reflect.InvocationTargetException;

public enum Theme {
    SYSTEM("System", UIManager.getSystemLookAndFeelClassName()),
    METAL("Metal", "javax.swing.plaf.metal.MetalLookAndFeel"),
    FLATLAF_LIGHT("FlatLaf (Light)", "com.formdev.flatlaf.FlatLightLaf"),
    FLATLAF_DARK("FlatLaf (Dark)", "com.formdev.flatlaf.FlatDarkLaf");

    // Most System themes look better than Metal. GTK is sadly an exception.
    public static final Theme DEFAULT =
            SYSTEM.getClassName().equals("com.sun.java.swing.plaf.gtk.GTKLookAndFeel") ? METAL : SYSTEM;

    private final String uiName;
    private final boolean installed;
    private final String className;

    Theme(String uiName, String className) {
        // this is a little ugly, doing it every time,
        // but I want to keep this installation where it is relevant,
        // and afaik it's not possible to put things in static scope before enum instantiation
        // -- voliol 2026-01-17
        FlatLightLaf.installLafInfo();
        FlatDarkLaf.installLafInfo();

        this.uiName = uiName;
        boolean installed = false;
        for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
            if (info.getClassName().equals(className)) {
                installed = true;
                break;
            }
        }

        this.installed = installed;
        this.className = className;
    }

    public String getUiName() {
        return uiName;
    }

    public String getClassName() {
        return className;
    }

    public boolean isInstalled() {
        return installed;
    }
}
