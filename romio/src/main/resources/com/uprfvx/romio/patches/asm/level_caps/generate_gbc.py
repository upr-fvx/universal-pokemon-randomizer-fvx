"""Rebuild the Gen 1 and 2 patches from this directory with python3 generate_gbc.py (RGBDS 1.0)."""
from pathlib import Path
import re
import struct
import subprocess
import tempfile

# Addresses are (bank, address), and come from the symbol files of the pret disassemblies.
# Each check is the CRC32 of code that the patch replaces, calls or returns to.
# Gen 1 hooks: battle EXP, Rare Candy, Day Care step, Day Care withdrawal.
# Gen 2 hooks: battle EXP, Rare Candy, Day Care step (man, lady), Day Care growth (man, lady).
GAMES = {
    "rb_en": dict(
        gen=1, exp_bank=0x16, bw_gain=0xcfed,
        symbols=dict(
            CalcExperience=0x4f6a, CalcLevel=0x4f43, GetBaseData=0x1537, Bankswitch=0x35d6, AddNTimes=0x3a87,
            wBadges=0xd356, wNumHoFTeams=0xd5a2, wEventFlags=0xd747, wCurSpecies=0xd0b5, wWhichPokemon=0xcf92, wPartyMon1Exp=0xd179,
            wGain=0xcf4b, wDayCareMonSpecies=0xda5f, wDayCareStartLevel=0xda62, wDayCareMonExp=0xda6d,
            hExperience=0xff96, wGrowthRate=0xd0cb),
        growth_rates=(0x16, 0x501d),
        hooks=[(0x15, 0x530b), (0x03, 0x5e88), (0x03, 0x48e3), (0x15, 0x62f0)],
        checks=[(0x15, 0x52d6, 88, 0x724e138c), (0x03, 0x5e83, 40, 0xb7972c58), (0x03, 0x48de, 24, 0x70859ee5),
                (0x15, 0x62e1, 64, 0x2446666a), (0x16, 0x4f43, 218, 0xd665a9ea), (0x00, 0x35d6, 20, 0x749ac88f)]),
    "yellow_en": dict(
        gen=1, exp_bank=0x16, bw_gain=0xcfec,
        symbols=dict(
            CalcExperience=0x4dc0, CalcLevel=0x4d99, GetBaseData=0x132f, Bankswitch=0x3e84, AddNTimes=0x3a74,
            wBadges=0xd355, wNumHoFTeams=0xd5a1, wEventFlags=0xd746, wCurSpecies=0xd0b4, wWhichPokemon=0xcf91, wPartyMon1Exp=0xd178,
            wGain=0xcf4a, wDayCareMonSpecies=0xda5e, wDayCareStartLevel=0xda61, wDayCareMonExp=0xda6c,
            hExperience=0xff96, wGrowthRate=0xd0ca),
        growth_rates=(0x16, 0x4e73),
        hooks=[(0x15, 0x531a), (0x03, 0x5c88), (0x03, 0x4689), (0x15, 0x62f8)],
        checks=[(0x15, 0x52e5, 88, 0x98f90183), (0x03, 0x5c83, 40, 0xe695ba1c), (0x03, 0x4684, 24, 0xb7090a82),
                (0x15, 0x62e9, 64, 0x191b012b), (0x16, 0x4d99, 218, 0xe3d204a3), (0x00, 0x3e84, 20, 0x2e44cad5)]),
    "gold_en": dict(
        gen=2, exp_bank=0x14, bw_gain=0xd0f1,
        symbols=dict(
            CalcExperience=0x5550, CalcLevel=0x5524, GetBaseData=0x3a79, GetPartyParamLocation=0x3b3a,
            GetNickname=0x3ac5, wBadges=0xd57c, wStatusFlags=0xd571, wEventFlags=0xd7b7, wCurSpecies=0xce60, wCurPartyMon=0xd005,
            wPartySpecies=0xda23, wPartyMonNicknames=0xdb8c, wGain=0xcf7e, wBreedMon1Species=0xdc57,
            wBreedMon2Species=0xdc90, wDayCareStartLevel=0xd02a, hExperience=0xffb6,
            wGrowthRate=0xd136),
        growth_rates=(0x14, 0x5603),
        hooks=[(0x0f, 0x6d35), (0x03, 0x6f78), (0x01, 0x7365), (0x01, 0x7387), (0x03, 0x667f), (0x03, 0x669a)],
        checks=[(0x0f, 0x6d15, 47, 0x813e1972), (0x03, 0x6f68, 53, 0x78b97169), (0x01, 0x735e, 54, 0xf3558be4),
                (0x03, 0x6673, 54, 0xa3d8e563), (0x14, 0x5524, 223, 0x3fcd7f5e)]),
    "silver_en": dict(
        gen=2, exp_bank=0x14, bw_gain=0xd0f1,
        symbols=dict(
            CalcExperience=0x5550, CalcLevel=0x5524, GetBaseData=0x3a79, GetPartyParamLocation=0x3b3a,
            GetNickname=0x3ac5, wBadges=0xd57c, wStatusFlags=0xd571, wEventFlags=0xd7b7, wCurSpecies=0xce60, wCurPartyMon=0xd005,
            wPartySpecies=0xda23, wPartyMonNicknames=0xdb8c, wGain=0xcf7e, wBreedMon1Species=0xdc57,
            wBreedMon2Species=0xdc90, wDayCareStartLevel=0xd02a, hExperience=0xffb6,
            wGrowthRate=0xd136),
        growth_rates=(0x14, 0x5603),
        hooks=[(0x0f, 0x6d35), (0x03, 0x6f76), (0x01, 0x732b), (0x01, 0x734d), (0x03, 0x667d), (0x03, 0x6698)],
        checks=[(0x0f, 0x6d15, 47, 0x813e1972), (0x03, 0x6f66, 53, 0x627d27fb), (0x01, 0x7324, 54, 0xf3558be4),
                (0x03, 0x6671, 54, 0xa3d8e563), (0x14, 0x5524, 223, 0x3fcd7f5e)]),
    # Both English revisions.
    "crystal_en": dict(
        gen=2, exp_bank=0x14, bw_gain=0xd208,
        symbols=dict(
            CalcExperience=0x4e47, CalcLevel=0x4e1b, GetBaseData=0x3856, GetPartyParamLocation=0x3917,
            GetNickname=0x38a2, wBadges=0xd857, wStatusFlags=0xd84c, wEventFlags=0xda72, wCurSpecies=0xcf60, wCurPartyMon=0xd109,
            wPartySpecies=0xdcd8, wPartyMonNicknames=0xde41, wGain=0xd086, wBreedMon1Species=0xdf0c,
            wBreedMon2Species=0xdf45, wDayCareStartLevel=0xd12d, hExperience=0xffb4,
            wGrowthRate=0xd24c),
        growth_rates=(0x14, 0x4efa),
        hooks=[(0x0f, 0x6f02), (0x03, 0x6f24), (0x01, 0x7289), (0x01, 0x72ab), (0x03, 0x66a4), (0x03, 0x66bf)],
        checks=[(0x0f, 0x6ee2, 47, 0xeb654644), (0x03, 0x6f14, 53, 0xc10e3f2d), (0x01, 0x7282, 54, 0x79d20238),
                (0x03, 0x6698, 54, 0x85c93b42), (0x14, 0x4e1b, 223, 0x944eef83)]),
}

# Badge bits in gym order. Chuck's Storm Badge is bit 5, and Jasmine's Mineral Badge is bit 4.
BADGE_BITS = {1: [0, 1, 2, 3, 4, 5, 6, 7], 2: [0, 1, 2, 3, 5, 4, 6, 7]}

# The last flag is unused in Gold, Silver and Crystal, but is saved with the others.
EVENTS = {1: dict(EVENT_BEAT_ELITE_4=0x8fe),
          2: dict(EVENT_BEAT_ELITE_4=0x5bb, EVENT_RED_IN_MT_SILVER=0x762, EVENT_RED_BEATEN=0x7ff)}
# Gyms, Elite Four, Champion. Gen 2 adds the Kanto gyms and Red.
CAP_COUNTS = {1: 10, 2: 19}


def block_banks(game):
    """Each block, and the bank that holds the hooks or code it must be near."""
    if game["gen"] == 1:
        return [("CAPS", 3), ("EXP", game["exp_bank"])]
    return [("CAPS", 1), ("EXP", game["exp_bank"]), ("CANDY", 3)]


def rom_offset(bank, address):
    return address if address < 0x4000 else bank * 0x4000 + address - 0x4000


def assemble(game, bases, gain, gain_size):
    """Return the code of each block and hook, with the blocks at the given addresses."""
    blocks = block_banks(game)
    defines = dict(game["symbols"], **EVENTS[game["gen"]], GEN=game["gen"], wGain=gain, GAIN_SIZE=gain_size, FarCall=8)
    for (name, bank), base in zip(blocks, bases):
        defines[name], defines[name + "_BANK"] = base, bank
    for i, (bank, address) in enumerate(game["hooks"]):
        defines[f"HOOK{i}"], defines[f"HOOK{i}_BANK"] = address, bank
    for i, bit in enumerate(BADGE_BITS[game["gen"]]):
        defines[f"BADGE_BIT_{i + 1}"] = bit
    asm = "".join(f"DEF {name} EQU {value}\n" for name, value in defines.items())
    # Export the end of each section, for its length.
    asm += re.sub(r"^(\w+End):$", r"\1::", Path("gbc_caps.asm").read_text(), flags=re.M)
    with tempfile.TemporaryDirectory() as tmp:
        obj, out, sym = (Path(tmp) / name for name in ("caps.o", "caps.gb", "caps.sym"))
        subprocess.run(["rgbasm", "-o", obj, "-"], input=asm.encode(), check=True)
        subprocess.run(["rgblink", "-o", out, "-n", sym, obj], check=True)
        rom = out.read_bytes()
        ends = {name: int(address, 16) for address, name in
                re.findall(r"^[0-9a-f]+:([0-9a-f]+) (\w+End)$", sym.read_text(), re.M)}
    places = [(bank, base, name.capitalize() + "End") for (name, bank), base in zip(blocks, bases)]
    places += [(bank, address, f"Hook{i}End") for i, (bank, address) in enumerate(game["hooks"])]
    return [rom[rom_offset(bank, start):rom_offset(bank, ends[end])] for bank, start, end in places]


def generate(name, gain, gain_size, path):
    game = GAMES[name]
    banks = [bank for _, bank in block_banks(game)]
    block_count = len(banks)
    # Moving one block at a time shows which words point to it. The step changes both bytes.
    origin, step = 0x6001, 0x0101
    parts = [bytearray(part) for part in assemble(game, [origin] * block_count, gain, gain_size)]
    relocations = []
    for block in range(block_count):
        bases = [origin + step * (i == block) for i in range(block_count)]
        for index, (part, moved) in enumerate(zip(parts, assemble(game, bases, gain, gain_size))):
            position = 0
            while position < len(moved):
                if part[position] == moved[position]:
                    position += 1
                    continue
                old, new = (struct.unpack_from("<H", data, position)[0] for data in (part, moved))
                assert new - old == step, (name, index, position)
                relocations.append((index, position, block, old - origin))
                position += 2
    for index, position, block, target in relocations:
        struct.pack_into("<H", parts[index], position, target)

    # Big-endian, apart from the code: growth rates, cap count, blocks, hooks, checks, relocations.
    out = bytearray(struct.pack(">IBB", rom_offset(*game["growth_rates"]), CAP_COUNTS[game["gen"]], block_count))
    for bank, part in zip(banks, parts):
        out += struct.pack(">BH", bank, len(part)) + part
    out += bytes([len(game["hooks"])])
    for hook, part in zip(game["hooks"], parts[block_count:]):
        out += struct.pack(">IH", rom_offset(*hook), len(part)) + part
    out += bytes([len(game["checks"])])
    for bank, address, length, crc in game["checks"]:
        out += struct.pack(">IHI", rom_offset(bank, address), length, crc)
    out += bytes([len(relocations)])
    for index, position, block, _ in relocations:
        out += struct.pack(">BHB", index, position, block)
    path.write_bytes(out)


if __name__ == "__main__":
    for game_name, data in GAMES.items():
        folder = Path("../../level_caps")
        generate(game_name, data["symbols"]["wGain"], 2, folder / f"{game_name}.patch")
        # The B/W EXP tweak keeps a three-byte gain at another address.
        generate(game_name, data["bw_gain"], 3, folder / f"{game_name}_bwxp.patch")
