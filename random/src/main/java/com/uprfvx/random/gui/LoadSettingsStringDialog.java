package com.uprfvx.random.gui;

import com.uprfvx.random.Version;
import filefunctions.FileFunctions;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileFilter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ResourceBundle;

public class LoadSettingsStringDialog extends JDialog {
    private JPanel contentPane;
    private JButton okButton;
    private JButton cancelButton;
    private JLabel explanationLabel;
    private JTextField textField;
    private JButton openFileButton;

    private final JFileChooser fileChooser;

    private boolean ok;
    private String settingsString = "";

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
        openFileButton.addActionListener(_ -> onOpenFile());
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

        fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new FileFilter() {
            @Override
            public boolean accept(File f) {
                if (f.isDirectory()) {
                    return true; // needed to allow directory navigation
                }
                return f.getName().endsWith(".rnqs");
            }

            @Override
            public String getDescription() {
                return "Old Pokémon Randomizer Settings file (*.rnqs)";
            }
        });

        pack();
        setVisible(true);
    }

    private void checkTextFieldHasText() {
        boolean hasText = !textField.getText().trim().isEmpty();
        okButton.setEnabled(hasText);
        settingsString = textField.getText().trim();
    }

    private void onOpenFile() {
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try (InputStream in = Files.newInputStream(fileChooser.getSelectedFile().toPath())) {
                textField.setText(readSettingsStringFromFileFormat(in));
            } catch (IOException | UnsupportedOperationException e) {
                System.err.println("Could not read settings string file.");
                e.printStackTrace(System.err);
            }
        }
    }

    // This is not an ideal place to have this method, not if the functionality should be divorced from the GUI.
    // However, SettingsManager is also awkward for it, and as far as this being the only class that currently
    // needs to read settings strings from QS files ... it is good coupling and cohesion in a sense.
    // -- voliol 2026-12-29
    private static String readSettingsStringFromFileFormat(InputStream in)
            throws IOException, UnsupportedOperationException {
        byte[] versionBytes = new byte[4];
        byte[] lengthBytes = new byte[4];
        int nread = in.read(versionBytes);
        if (nread < 4) {
            throw new UnsupportedOperationException("Error reading version number from settings string.");
        }
        int version = ByteBuffer.wrap(versionBytes).getInt();
        if (((version >> 24) & 0xFF) > 0 && ((version >> 24) & 0xFF) <= Version.v1_7_2.id) {
            throw new UnsupportedOperationException("The settings file is too old to update and cannot be loaded.");
        }
        if (version >= Version.FVX_1_7_0.id) {
            throw new UnsupportedOperationException("The settings file has an invalid version, and cannot be loaded.\n" +
                    "It is likely made for an incompatible branch of the Randomizer.");
        }
        nread = in.read(lengthBytes);
        if (nread < 4) {
            throw new UnsupportedOperationException("Error reading settings length from settings string.");
        }
        int length = ByteBuffer.wrap(lengthBytes).getInt();
        byte[] buffer = FileFunctions.readFullyIntoBuffer(in, length);
        String settings = new String(buffer, StandardCharsets.UTF_8);

        return String.format("%3d%s", version, settings);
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
