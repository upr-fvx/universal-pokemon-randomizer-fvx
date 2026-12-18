package com.uprfvx.random.gui;

import com.uprfvx.random.Version;
import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.SettingsManager;
import filefunctions.FileFunctions;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.event.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class LoadSettingsStringDialog extends JDialog {
    private JPanel contentPane;
    private JButton okButton;
    private JButton cancelButton;
    private JLabel explanationLabel;
    private JTextField textField;
    private JButton openFileButton;

    private String settingsString = "";

    public LoadSettingsStringDialog() {
        setContentPane(contentPane);
        setModal(true);
        getRootPane().setDefaultButton(cancelButton);

        okButton.setEnabled(false);
        okButton.addActionListener(_ -> onOK());
        cancelButton.addActionListener(_ -> onCancel());
        textField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                checkTextFieldHasText();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                checkTextFieldHasText();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                checkTextFieldHasText();
            }
        });

        // call onCancel() when cross is clicked
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                onCancel();
            }
        });

        // call onCancel() on ESCAPE
        contentPane.registerKeyboardAction(_ -> onCancel(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
    }

    private void checkTextFieldHasText() {
        boolean hasText = !textField.getText().trim().isEmpty();
        okButton.setEnabled(hasText);
        settingsString = textField.getText().trim();
    }

    private void onOK() {
        dispose();
    }

    private void onCancel() {
        dispose();
    }

    public String getSettingsString() {
        return settingsString;
    }

    public static void main(String[] args) {
        LoadSettingsStringDialog dialog = new LoadSettingsStringDialog();
        dialog.pack();
        dialog.setVisible(true);
        System.exit(0);
    }
}
