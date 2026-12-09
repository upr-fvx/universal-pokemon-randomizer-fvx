package com.uprfvx.random;

import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.SettingsManager;
import com.uprfvx.romio.gamedata.*;
import com.uprfvx.romio.gamedata.basestats.BaseStats;
import com.uprfvx.romio.gamedata.basestats.Gen1BaseStats;
import com.uprfvx.romio.romhandlers.RomHandler;

/**
 * Calculates a check value for a given RomHandler. It does not cover the entirety of the RomHandler,
 * but central parts. The purpose of the check value is identifying errors in randomization reliability,
 * failures to follow the seed.
 */
public class CheckValueCalculator {

    // TODO: refactor away use of settings

    private final RomHandler romHandler;
    private final SettingsManager settings;

    private int checkValue;

    public CheckValueCalculator(RomHandler romHandler, SettingsManager settings) {
        this.romHandler = romHandler;
        this.settings = settings;
    }

    public int calculate() {

        checkValue = 0;

        // TODO: add more things to the check value; species types, items, the type table etc.

        addSpeciesInfo();
        addTrainerInfo();
        addEncounterInfo();
        addTMMoveInfo();
        addMTMoveInfo();
        addStaticEncounterInfo();
        addTotemInfo();

        return checkValue;
    }

    private void addSpeciesInfo() {
        for (Species pkmn : romHandler.getSpecies()) {
            if (pkmn != null) {
                BaseStats bs = pkmn.getBaseStats();
                if (bs instanceof Gen1BaseStats gen1BS) {
                    addToCV(bs.getHp(), bs.getAttack(), bs.getDefense(), bs.getSpeed(), gen1BS.getSpecial());
                } else {
                    addToCV(bs.getHp(), bs.getAttack(), bs.getDefense(), bs.getSpeed(), bs.getSpatk(), bs.getSpdef());
                }
                addToCV(pkmn.getAbility1(), pkmn.getAbility2(), pkmn.getAbility3());
            }
        }
    }

    private void addTrainerInfo() {
        for (Trainer t : romHandler.getTrainers()) {
            for (TrainerPokemon tpk : t.getPokemon()) {
                addToCV(tpk.getLevel(), tpk.getSpecies().getNumber());
            }
        }
    }

    private void addEncounterInfo() {
        boolean randomizeWilds = settings.get(Settings.Name.RANDOMIZE_WILD_ENCOUNTERS);
        boolean changeLevels = !settings.isDefault(Settings.Name.WILD_LEVEL_MODIFIER_PERCENT);
        boolean useTimeBasedEncounters = !(boolean) settings.get(Settings.Name.WILD_REMOVE_TIME_BASED)
                || (!randomizeWilds  && changeLevels);
        for (EncounterArea area : romHandler.getEncounters(useTimeBasedEncounters)) {
            for (Encounter e : area) {
                addToCV(e.getLevel(), e.getSpecies().getNumber());
            }
        }

    }

    private void addTMMoveInfo() {
        for (int tmMove : romHandler.getTMMoves()) {
            addToCV(tmMove);
        }

    }

    private void addMTMoveInfo() {
        for (int mtMove : romHandler.getMoveTutorMoves()) {
            addToCV(mtMove);
        }

    }

    private void addStaticEncounterInfo() {
        for (StaticEncounter se : romHandler.getStaticPokemon()) {
            addToCV(se.getSpecies().getNumber());
        }
    }

    private void addTotemInfo() {
        for (TotemPokemon totem : romHandler.getTotemPokemon()) {
            addToCV(totem.getSpecies().getNumber());
        }
    }

    private void addToCV(int... values) {
        for (int value : values) {
            checkValue = Integer.rotateLeft(checkValue, 3);
            checkValue ^= value;
        }
    }

}
