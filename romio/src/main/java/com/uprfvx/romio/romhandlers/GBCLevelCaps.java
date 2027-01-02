package com.uprfvx.romio.romhandlers;

import com.uprfvx.romio.constants.GBConstants;
import com.uprfvx.romio.exceptions.RomIOException;
import com.uprfvx.romio.gamedata.Trainer;
import com.uprfvx.romio.gamedata.TrainerPokemon;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.zip.CRC32;

/**
 * Level Caps for Gen 1 and 2: relocatable blocks of code, each bound to a bank, and the hooks that call them.
 * See patches/asm/level_caps/generate_gbc.py.
 */
final class GBCLevelCaps {

    private static final int MAX_LEVEL = 100;
    private static final int GROWTH_RATE_COUNT = 6;

    private record Block(int bank, byte[] code) {}

    private record Hook(int offset, byte[] code) {}

    private record Check(int offset, int length, int crc) {
        boolean matches(byte[] rom) {
            if (offset < 0 || length > rom.length - offset) {
                return false;
            }
            CRC32 checksum = new CRC32();
            checksum.update(rom, offset, length);
            return (int) checksum.getValue() == crc;
        }
    }

    /** A pointer to a target block. The source is a block or, above those, a hook. */
    private record Relocation(int source, int position, int target) {}

    private final int growthRatesOffset;
    private final int capCount;
    private final Block[] blocks;
    private final Hook[] hooks;
    private final Check[] checks;
    private final Relocation[] relocations;
    private int tableOffset;

    GBCLevelCaps(DataInputStream in) throws IOException {
        growthRatesOffset = in.readInt();
        capCount = in.readUnsignedByte();
        blocks = new Block[in.readUnsignedByte()];
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = new Block(in.readUnsignedByte(), readCode(in));
        }
        hooks = new Hook[in.readUnsignedByte()];
        for (int i = 0; i < hooks.length; i++) {
            hooks[i] = new Hook(in.readInt(), readCode(in));
        }
        checks = new Check[in.readUnsignedByte()];
        for (int i = 0; i < checks.length; i++) {
            checks[i] = new Check(in.readInt(), in.readUnsignedShort(), in.readInt());
        }
        relocations = new Relocation[in.readUnsignedByte()];
        for (int i = 0; i < relocations.length; i++) {
            relocations[i] = new Relocation(in.readUnsignedByte(), in.readUnsignedShort(), in.readUnsignedByte());
            Relocation r = relocations[i];
            byte[] code = r.source < blocks.length ? blocks[r.source].code : hooks[r.source - blocks.length].code;
            if (r.position + 1 >= code.length || r.target >= blocks.length) {
                throw new IOException("Invalid Level Caps relocation");
            }
        }
    }

    private static byte[] readCode(DataInputStream in) throws IOException {
        byte[] code = new byte[in.readUnsignedShort()];
        in.readFully(code);
        return code;
    }

    /**
     * @param tweakFile  The tweak file in the ROM entry, or null.
     * @param bwExpPatch Whether the ROM has the B/W EXP patch, which keeps the EXP gain at another address.
     */
    static GBCLevelCaps load(String tweakFile, boolean bwExpPatch) {
        if (tweakFile == null) {
            return null;
        }
        String path = "/com/uprfvx/romio/patches/" + tweakFile + (bwExpPatch ? "_bwxp" : "") + ".patch";
        var stream = GBCLevelCaps.class.getResourceAsStream(path);
        if (stream == null) {
            throw new RomIOException("Cannot find " + path);
        }
        try (DataInputStream in = new DataInputStream(stream)) {
            return new GBCLevelCaps(in);
        } catch (IOException e) {
            throw new RomIOException("Cannot read " + path, e);
        }
    }

    boolean matches(byte[] rom) {
        for (Check check : checks) {
            if (!check.matches(rom)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Follow with {@link #writeCaps(byte[], List, List)}. Until then, there are no caps.
     *
     * @param allocate Finds space, given a length and a bank.
     */
    void apply(byte[] rom, IntBinaryOperator allocate) {
        // Check all the code again before allocating or modifying the ROM.
        if (!matches(rom)) {
            throw new RomIOException("Level Caps conflicts with a change to the EXP, Rare Candy or Day Care code.");
        }
        int[] offsets = new int[blocks.length];
        for (int i = 0; i < blocks.length; i++) {
            offsets[i] = allocate.applyAsInt(blocks[i].code.length, blocks[i].bank);
        }
        for (int i = 0; i < blocks.length; i++) {
            System.arraycopy(blocks[i].code, 0, rom, offsets[i], blocks[i].code.length);
        }
        for (Hook hook : hooks) {
            System.arraycopy(hook.code, 0, rom, hook.offset, hook.code.length);
        }
        for (Relocation r : relocations) {
            int offset = r.position
                    + (r.source < blocks.length ? offsets[r.source] : hooks[r.source - blocks.length].offset);
            // The code holds the position within the target block.
            int address = (rom[offset] & 0xFF) + ((rom[offset + 1] & 0xFF) << 8)
                    + GBConstants.bankSize + offsets[r.target] % GBConstants.bankSize;
            rom[offset] = (byte) address;
            rom[offset + 1] = (byte) (address >> 8);
        }
        tableOffset = offsets[0];
    }

    /**
     * @param tags The tags of the trainers that set the caps, in order. A tag without its variant, such as
     *             "RIVAL8" for "RIVAL8-0", covers all the variants.
     */
    void writeCaps(byte[] rom, List<Trainer> trainers, List<String> tags) {
        if (tags.size() != capCount) {
            throw new IllegalArgumentException("Expected " + capCount + " tags, got " + tags.size());
        }
        int offset = tableOffset;
        for (String tag : tags) {
            offset++; // the badge bit
            int cap = highestLevel(trainers, tag);
            rom[offset++] = (byte) cap;
            for (int growthRate = 0; growthRate < GROWTH_RATE_COUNT; growthRate++) {
                int exp = expAtLevel(rom, growthRate, cap);
                rom[offset++] = (byte) (exp >> 16);
                rom[offset++] = (byte) (exp >> 8);
                rom[offset++] = (byte) exp;
            }
        }
    }

    /** The same calculation as in the game, from the same coefficients: a/b*n^3 + c*n^2 + d*n - e. */
    private int expAtLevel(byte[] rom, int growthRate, int n) {
        int offset = growthRatesOffset + growthRate * 4;
        int a = (rom[offset] & 0xF0) >> 4;
        int b = rom[offset] & 0x0F;
        int c = rom[offset + 1] & 0x7F;
        if ((rom[offset + 1] & 0x80) != 0) {
            c = -c;
        }
        int d = rom[offset + 2] & 0xFF;
        int e = rom[offset + 3] & 0xFF;
        return a * n * n * n / b + c * n * n + d * n - e;
    }

    private static int highestLevel(List<Trainer> trainers, String tag) {
        int highest = trainers.stream()
                .filter(tr -> tr.getTag() != null && (tr.getTag().equals(tag) || tr.getTag().startsWith(tag + "-")))
                .flatMap(tr -> tr.getPokemon().stream())
                .mapToInt(TrainerPokemon::getLevel).max().orElse(MAX_LEVEL);
        return highest < 1 || highest > MAX_LEVEL ? MAX_LEVEL : highest;
    }
}
