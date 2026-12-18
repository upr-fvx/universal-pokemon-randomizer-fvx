package com.uprfvx.random.gui;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ResourceBundle;

public class LoadSettingsStringDialog extends JDialog {
    private JPanel contentPane;
    private JButton okButton;
    private JButton cancelButton;
    private JLabel explanationLabel;
    private JTextField textField;
    private JButton openFileButton;

    private boolean ok;
    private String settingsString = "";

    // TODO: open file, and dump its settings string directly into the text field

    public LoadSettingsStringDialog(JFrame frame) {
        super(frame, true);

        ResourceBundle bundle = java.util.ResourceBundle.getBundle("com/uprfvx/random/gui/Bundle");

        setTitle(bundle.getString("GUI.header.settingsMenu.loadSettingsStringMenuItem.text"));
        setContentPane(contentPane);
        setLocationRelativeTo(frame);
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

        pack();
        setVisible(true);
    }

    private void checkTextFieldHasText() {
        boolean hasText = !textField.getText().trim().isEmpty();
        okButton.setEnabled(hasText);
        settingsString = textField.getText().trim();
    }

    private void onOK() {
        ok = true;
        dispose();
    }

    private void onCancel() {
        dispose();
    }

    public boolean isOk() {
        return ok;
    }

    public String getSettingsString() {
        return settingsString;
    }
}
