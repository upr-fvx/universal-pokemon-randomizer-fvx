package com.uprfvx.random.cli;

import com.uprfvx.romio.RootPath;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class RandomizerCLITest {

    static final String SOURCE_PATH = System.getProperty("romsPath") + "/Gold (U).gbc";
    static final String OUT_PATH = "build/test-results/cli_test_out.gbc";
    static final String RESOURCE_DIR_PATH = "src/test/resources/cli";
    static final String SETTINGS_PATH = RESOURCE_DIR_PATH + "/valid.settings";
    static final String SETTINGS_PATH_INVALID = RESOURCE_DIR_PATH + "/invalid.settings";
    static final String PRESET_PATH = RESOURCE_DIR_PATH + "/valid.preset";
    static final String PRESET_PATH_INVALID_SETTINGS = RESOURCE_DIR_PATH + "/invalid.preset";
    static final String PRESET_PATH_NO_SEED = RESOURCE_DIR_PATH + "/no_seed.preset";
    static final String PRESET_PATH_OLD_VERSION = RESOURCE_DIR_PATH + "/old_version.preset";
    static final String PRESET_PATH_NEWER_VERSION = RESOURCE_DIR_PATH + "/newer_version.preset";

    // TODO: all of the below needs to be covered
    // - better settings string
    // - a settings file
    // - a preset file

    // - error reading settings file
    // - error reading settings file with invalid settings
    // - using same settings generates different files

    // - error reading missing preset file
    // - error reading preset file with invalid settings
    // - error reading preset file with no seed
    // - error using too old preset file
    // - error using too new preset file (just set the version to something real high; 9999)
    // - valid preset file randomizes successfully

    // - race mode generates a preset
    // - using preset generates identical file

    // - batch mode generates that number of roms
    // - batch mode start offsets the names of the roms

    // - error using race mode with preset file
    // - error using batch mode with preset file
    // - error using race mode with batch mode

    @Test
    public void invoke_noSourcePathGiven_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH
        }));
    }

    @Test
    public void invoke_noOutputPathGiven_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-s", SETTINGS_PATH
        }));
    }

    @Test
    public void invoke_cannotReadSourcePath_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", RootPath.path + "NON_EXISTENT.gb",
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH
        }));
    }

    @Test
    public void invoke_cannotWriteOutputPathParentFolder_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", RootPath.path + "/NON_EXISTENT/cli_test_out.gb",
                "-s", SETTINGS_PATH
        }));
    }

    @Test
    public void invoke_noSettingsGiven_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
        }));
    }

    @Test
    public void invoke_cannotOpenSettingsPath_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", RootPath.path + "/NON_EXISTENT/cli_clean.rnqs"
        }));
    }

    @Test
    public void invoke_invalidSettingsFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH_INVALID
        }));
    }

    @Test
    public void invoke_seedIsNotLong_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
        }));
    }

    @Test
    public void invoke_invalidCPGType_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-c", "Kris", "NOT-A-CPG-TYPE"
        }));
    }

    @Test
    public void invoke_withSettingsPath_succeeds() {
        assertEquals(0, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
        }));
    }

    @Test
    public void invoke_twiceWithSettingsFile_givesDifferentFiles() throws IOException {
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
        });
        byte[] a = Files.readAllBytes(Paths.get(OUT_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
        });
        byte[] b = Files.readAllBytes(Paths.get(OUT_PATH));
        assertFalse(Arrays.equals(a, b));
    }

    @Test
    public void invoke_twiceWithPresetFile_givesIdenticalFiles() throws IOException {
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH,
        });
        byte[] a = Files.readAllBytes(Paths.get(OUT_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH,
        });
        byte[] b = Files.readAllBytes(Paths.get(OUT_PATH));
        assertArrayEquals(a, b);
    }

    @Test
    public void invoke_withCPG_succeeds() {
        assertEquals(0, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-c", "Kris", "PC1"
        }));
    }

}
