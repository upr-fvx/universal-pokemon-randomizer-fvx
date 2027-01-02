package com.uprfvx.romio.romhandlers;

import com.uprfvx.romio.exceptions.RomIOException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;

public class Gen3LevelCapsTest {
    @Test
    public void englishRevisionsOnly() {
        for (String game : new String[]{"AXPE", "AXVE", "BPEE", "BPGE", "BPRE"}) {
            int last = game.startsWith("AX") ? 2 : game.equals("BPEE") ? 0 : 1;
            for (int revision = 0; revision <= last; revision++) {
                assertNotNull(Gen3LevelCaps.load(game, revision));
            }
            assertNull(Gen3LevelCaps.load(game, last + 1));
            assertNull(Gen3LevelCaps.load(game.substring(0, 3) + "J", 0));
        }
    }

    // Alternating word and halfword alignment, without any game data.
    private Gen3LevelCaps fixture() throws IOException {
        ByteBuffer patch = ByteBuffer.allocate(5 * 12 + 12);
        CRC32 crc = new CRC32();
        crc.update(new byte[10]);
        for (int i = 0; i < 5; i++) {
            patch.putInt(i * 10).putShort((short) 10).putInt((int) crc.getValue()).putShort((short) (2 * i));
        }
        patch.putInt(0x12345678);
        return new Gen3LevelCaps(new DataInputStream(new ByteArrayInputStream(patch.array())));
    }

    @Test
    public void relocatesThumbPointersAndAlignsLiteralLoads() throws IOException {
        Gen3LevelCaps patch = fixture();
        byte[] rom = new byte[128];
        assertTrue(patch.matches(rom));
        patch.apply(rom, length -> 64);
        ByteBuffer data = ByteBuffer.wrap(rom).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(0x47184B00, data.getInt(0));
        assertEquals(0x08000041, data.getInt(4));
        assertEquals(0x47184B01, data.getInt(10));
        assertEquals(0x08000043, data.getInt(16));
        assertEquals(0x78563412, data.getInt(64));
        assertFalse(patch.matches(rom));
    }

    @Test
    public void conflictingLastHookLeavesRomAndFreeSpaceUntouched() throws IOException {
        Gen3LevelCaps patch = fixture();
        byte[] rom = new byte[128];
        rom[49] = 1;
        byte[] original = rom.clone();
        assertThrows(RomIOException.class, () -> patch.apply(rom, length -> {
            throw new AssertionError("Allocated space before validating all hooks");
        }));
        assertArrayEquals(original, rom);
    }
}
