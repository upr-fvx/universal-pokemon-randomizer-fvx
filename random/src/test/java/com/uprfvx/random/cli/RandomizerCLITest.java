package com.uprfvx.random.cli;

import com.uprfvx.romio.RootPath;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class RandomizerCLITest {

    // Note: All the non-failing tests using preset files will give a check value warning.
    //       This is unavoidable the way the Randomizer changes all the time,
    //       and the check value very unpredictably with it.

    static final String SOURCE_PATH = System.getProperty("romsPath") + "/Gold (U).gbc";

    static final String OUT_DIR_PATH = "build/test-results/cli";
    static final String OUT_PATH = OUT_DIR_PATH + "/out.gbc";
    static final String OUT_PRESET_PATH = OUT_DIR_PATH + "/out.gbc.preset";
    static final String OUT_BATCH0_PATH = OUT_DIR_PATH + "/out0.gbc";
    static final String OUT_BATCH1_PATH = OUT_DIR_PATH + "/out1.gbc";
    static final String OUT_BATCH2_PATH = OUT_DIR_PATH + "/out2.gbc";
    static final String OUT_BATCH3_PATH = OUT_DIR_PATH + "/out3.gbc";

    static final String RESOURCE_DIR_PATH = "build/resources/test/cli";
    static final String SETTINGS_PATH = RESOURCE_DIR_PATH + "/valid.settings";
    static final String SETTINGS_PATH_INVALID = RESOURCE_DIR_PATH + "/invalid.settings";
    static final String PRESET_PATH = RESOURCE_DIR_PATH + "/valid.preset";
    static final String PRESET_PATH_INVALID_SETTINGS = RESOURCE_DIR_PATH + "/invalid.preset";
    static final String PRESET_PATH_NO_SEED = RESOURCE_DIR_PATH + "/no_seed.preset";
    static final String PRESET_PATH_OLD_VERSION = RESOURCE_DIR_PATH + "/old_version.preset";
    static final String PRESET_PATH_NEWER_VERSION = RESOURCE_DIR_PATH + "/newer_version.preset";

    @BeforeAll
    public static void setupOutPath() throws IOException {
        if (!Files.exists(Path.of(OUT_DIR_PATH))) {
            Files.createDirectory(Path.of(OUT_DIR_PATH));
            System.out.println("foobar");
        }
    }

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
    public void invoke_noSettingsOrPresetFileGiven_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
        }));
    }

    @Test
    public void invoke_nonExistentSettingsFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", RootPath.path + "/NON_EXISTENT.settings"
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
    public void invoke_withSettingsFile_succeeds() {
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
    public void invoke_nonExistentPresetFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", RootPath.path + "/NON_EXISTENT.preset"
        }));
    }

    @Test
    public void invoke_invalidSettingsPresetFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH_INVALID_SETTINGS
        }));
    }

    @Test
    public void invoke_noSeedPresetFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH_NO_SEED
        }));
    }

    @Test
    public void invoke_oldVersionPresetFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH_OLD_VERSION
        }));
    }

    @Test
    public void invoke_newerVersionPresetFile_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH_NEWER_VERSION
        }));
    }

    @Test
    public void invoke_withPresetFile_succeeds() {
        assertEquals(0, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH
        }));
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
    public void invoke_withRaceMode_succeeds() {
        assertEquals(0, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-r"
        }));
    }

    @Test
    public void invoke_withRaceMode_createsPresetFile() throws IOException {
        Files.deleteIfExists(Path.of(OUT_PRESET_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-r"
        });
        assertTrue(Files.exists(Path.of(OUT_PRESET_PATH)));
    }

    @Test
    public void invoke_withRaceModeThenLoadPreset_givesIdenticalFiles() throws IOException {
        Files.deleteIfExists(Path.of(OUT_PRESET_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-r"
        });
        byte[] a = Files.readAllBytes(Paths.get(OUT_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", OUT_PRESET_PATH,
        });
        byte[] b = Files.readAllBytes(Paths.get(OUT_PATH));
        assertArrayEquals(a, b);
    }

    @Test
    public void invoke_withBatchMode_givesAsManyOutFiles() throws IOException {
        Files.deleteIfExists(Path.of(OUT_BATCH0_PATH));
        Files.deleteIfExists(Path.of(OUT_BATCH1_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-b", "2", "0"
        });
        assertTrue(Files.exists(Path.of(OUT_BATCH0_PATH)));
        assertTrue(Files.exists(Path.of(OUT_BATCH1_PATH)));
    }

    @Test
    public void invoke_withBatchModeAndNonZeroStart_givesOutFilesWithOffsetNames() throws IOException {
        Files.deleteIfExists(Path.of(OUT_BATCH2_PATH));
        Files.deleteIfExists(Path.of(OUT_BATCH3_PATH));
        new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-b", "2", "2"
        });
        assertTrue(Files.exists(Path.of(OUT_BATCH2_PATH)));
        assertTrue(Files.exists(Path.of(OUT_BATCH3_PATH)));
    }

    @Test
    public void invoke_withPresetFileAndRaceMode_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH,
                "-r"
        }));
    }

    @Test
    public void invoke_withPresetFileAndBatchMode_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-p", PRESET_PATH,
                "-b", "1", "0"
        }));
    }

    @Test
    public void invoke_withRaceModeAndBatchMode_fails() {
        assertEquals(1, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-r",
                "-b", "1", "0"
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
    public void invoke_withCPG_succeeds() {
        assertEquals(0, new RandomizerCLI().invoke(new String[]{
                "-i", SOURCE_PATH,
                "-o", OUT_PATH,
                "-s", SETTINGS_PATH,
                "-c", "Kris", "PC1"
        }));
    }

}
