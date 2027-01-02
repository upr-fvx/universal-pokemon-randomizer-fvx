package com.uprfvx.romio.romhandlers;

import com.uprfvx.romio.exceptions.RomIOException;
import com.uprfvx.romio.gamedata.Species;
import com.uprfvx.romio.gamedata.Trainer;
import com.uprfvx.romio.gamedata.TrainerPokemon;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;

public class GBCLevelCapsTest {

    private static final int GROWTH_RATES = 0x100;

    @Test
    public void allPatchesLoad() {
        for (String game : new String[]{"rb_en", "yellow_en", "gold_en", "silver_en", "crystal_en"}) {
            assertNotNull(GBCLevelCaps.load("level_caps/" + game, false));
            assertNotNull(GBCLevelCaps.load("level_caps/" + game, true));
        }
        assertNull(GBCLevelCaps.load(null, false));
    }

    // Two blocks in banks 1 and 2, and a hook in bank 3, without any game data.
    private GBCLevelCaps fixture() throws IOException {
        ByteBuffer patch = ByteBuffer.allocate(64);
        patch.putInt(GROWTH_RATES).put((byte) 4);
        patch.put((byte) 2);
        patch.put((byte) 1).putShort((short) 4).put(new byte[]{(byte) 0xC3, 2, 0, 0x11});
        patch.put((byte) 2).putShort((short) 3).put(new byte[]{(byte) 0xCD, 3, 0});
        patch.put((byte) 1);
        patch.putInt(0xC010).putShort((short) 3).put(new byte[]{(byte) 0xCD, 1, 0});
        patch.put((byte) 1);
        CRC32 crc = new CRC32();
        crc.update(new byte[8]);
        patch.putInt(0xC010).putShort((short) 8).putInt((int) crc.getValue());
        patch.put((byte) 3);
        patch.put((byte) 0).putShort((short) 1).put((byte) 0); // block 0 to itself
        patch.put((byte) 1).putShort((short) 1).put((byte) 0); // block 1 to block 0
        patch.put((byte) 2).putShort((short) 1).put((byte) 1); // hook to block 1
        return new GBCLevelCaps(new DataInputStream(new ByteArrayInputStream(patch.array())));
    }

    @Test
    public void relocatesPointersToBankedAddresses() throws IOException {
        GBCLevelCaps patch = fixture();
        byte[] rom = new byte[0x10000];
        assertTrue(patch.matches(rom));
        // the addresses 0x52FF and 0x7000
        patch.apply(rom, (length, bank) -> bank == 1 ? 0x52FF : 0xB000);
        assertArrayEquals(new byte[]{(byte) 0xC3, 0x01, 0x53, 0x11}, slice(rom, 0x52FF, 4));
        assertArrayEquals(new byte[]{(byte) 0xCD, 0x02, 0x53}, slice(rom, 0xB000, 3));
        assertArrayEquals(new byte[]{(byte) 0xCD, 0x01, 0x70, 0}, slice(rom, 0xC010, 4));
        assertFalse(patch.matches(rom));
    }

    @Test
    public void conflictLeavesRomAndFreeSpaceUntouched() throws IOException {
        GBCLevelCaps patch = fixture();
        byte[] rom = new byte[0x10000];
        rom[0xC017] = 1;
        byte[] original = rom.clone();
        assertThrows(RomIOException.class, () -> patch.apply(rom, (length, bank) -> {
            throw new AssertionError("Allocated space before validating all code");
        }));
        assertArrayEquals(original, rom);
    }

    @Test
    public void capsAreTheHighestLevelOfEachTeam() throws IOException {
        List<Trainer> trainers = List.of(trainer("GYM1-LEADER", 20, 30, 10), trainer("GYM1", 99), trainer(null, 99),
                trainer("RIVAL8-0", 62), trainer("RIVAL8-1", 65, 1), trainer("RIVAL8-2", 64), trainer("RIVAL80-0", 99),
                trainer("ELITE4", 62));
        List<String> tags = List.of("GYM1-LEADER", "CHAMPION", "ELITE4", "RIVAL8");
        int[] caps = {30, 100, 62, 65}; // without a team there is no cap
        byte[] rom = new byte[0x10000];
        // n^3 and 6/5*n^3 - 15*n^2 + 100*n - 140
        System.arraycopy(new byte[]{0x11, 0, 0, 0}, 0, rom, GROWTH_RATES, 4);
        System.arraycopy(new byte[]{0x65, (byte) 0x8F, 100, (byte) 140}, 0, rom, GROWTH_RATES + 3 * 4, 4);
        for (int i : new int[]{1, 2, 4, 5}) {
            rom[GROWTH_RATES + i * 4] = 0x11;
        }

        GBCLevelCaps patch = fixture();
        patch.apply(rom, (length, bank) -> bank == 1 ? 0x5000 : 0xB000);
        patch.writeCaps(rom, trainers, tags);
        for (int i = 0; i < caps.length; i++) {
            int row = 0x5000 + 20 * i;
            int cap = caps[i];
            assertEquals(cap, rom[row + 1]);
            assertEquals(cap * cap * cap, readExp(rom, row + 2));
            assertEquals(cap * cap * cap * 6 / 5 - 15 * cap * cap + 100 * cap - 140, readExp(rom, row + 2 + 3 * 3));
        }
        assertThrows(IllegalArgumentException.class, () -> patch.writeCaps(rom, trainers, tags.subList(0, 3)));
    }

    private static int readExp(byte[] rom, int offset) {
        return (rom[offset] & 0xFF) << 16 | (rom[offset + 1] & 0xFF) << 8 | rom[offset + 2] & 0xFF;
    }

    private static Trainer trainer(String tag, int... levels) {
        Trainer trainer = new Trainer();
        trainer.setTag(tag);
        for (int level : levels) {
            trainer.getPokemon().add(new TrainerPokemon(new Species(1), level));
        }
        return trainer;
    }

    private static byte[] slice(byte[] data, int start, int length) {
        byte[] slice = new byte[length];
        System.arraycopy(data, start, slice, 0, length);
        return slice;
    }
}
