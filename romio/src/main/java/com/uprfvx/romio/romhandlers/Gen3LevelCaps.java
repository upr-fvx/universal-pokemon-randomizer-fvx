package com.uprfvx.romio.romhandlers;

import com.uprfvx.romio.exceptions.RomIOException;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.IntUnaryOperator;
import java.util.zip.CRC32;

/** Five Thumb hooks and a relocatable payload. See patches/asm/level_caps/generate.py. */
final class Gen3LevelCaps {
    private record Hook(int offset, int length, int crc, int entry) {
        boolean matches(byte[] rom) {
            if (offset < 0 || length > rom.length - offset) {
                return false;
            }
            CRC32 checksum = new CRC32();
            checksum.update(rom, offset, length);
            return (int) checksum.getValue() == crc;
        }
    }

    private final Hook[] hooks;
    private final byte[] code;

    Gen3LevelCaps(DataInputStream in) throws IOException {
        hooks = new Hook[5];
        for (int i = 0; i < hooks.length; i++) {
            hooks[i] = new Hook(in.readInt(), in.readUnsignedShort(), in.readInt(), in.readUnsignedShort());
        }
        code = in.readAllBytes();
        for (Hook hook : hooks) {
            if (hook.offset < 0 || (hook.offset & 1) != 0 || hook.length < 8 + (hook.offset & 2)
                    || (hook.entry & 1) != 0 || hook.entry >= code.length) {
                throw new IOException("Invalid Level Caps hook");
            }
        }
    }

    static Gen3LevelCaps load(String game, int revision) {
        if (revision == 2 && (game.equals("AXVE") || game.equals("AXPE"))) {
            revision = 1;
        }
        String path = "/com/uprfvx/romio/patches/level_caps/" + game + revision + ".patch";
        var stream = Gen3LevelCaps.class.getResourceAsStream(path);
        if (stream == null) {
            return null;
        }
        try (DataInputStream in = new DataInputStream(stream)) {
            return new Gen3LevelCaps(in);
        } catch (IOException e) {
            throw new RomIOException("Cannot read " + path, e);
        }
    }

    boolean matches(byte[] rom) {
        for (Hook hook : hooks) {
            if (!hook.matches(rom)) {
                return false;
            }
        }
        return true;
    }

    void apply(byte[] rom, IntUnaryOperator allocate) {
        // Check every displaced instruction again before allocating or modifying the ROM.
        if (!matches(rom)) {
            throw new RomIOException("Level Caps conflicts with a change to the EXP, Rare Candy or Day Care code.");
        }
        int base = allocate.applyAsInt(code.length);
        System.arraycopy(code, 0, rom, base, code.length);
        ByteBuffer buffer = ByteBuffer.wrap(rom).order(ByteOrder.LITTLE_ENDIAN);
        for (Hook hook : hooks) {
            // ldr r3, [pc, #0 or #4]; bx r3; optional nop; word-aligned Thumb pointer.
            int padding = hook.offset & 2;
            buffer.position(hook.offset);
            buffer.putShort((short) (padding == 0 ? 0x4B00 : 0x4B01));
            buffer.putShort((short) 0x4718);
            if (padding != 0) {
                buffer.putShort((short) 0x46C0);
            }
            buffer.putInt(0x08000001 + base + hook.entry);
        }
    }
}
