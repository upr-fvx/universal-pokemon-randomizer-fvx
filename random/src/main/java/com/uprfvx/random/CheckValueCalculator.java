package com.uprfvx.random;

import com.uprfvx.romio.gamedata.*;
import com.uprfvx.romio.gamedata.basestats.BaseStats;
import com.uprfvx.romio.gamedata.basestats.Gen1BaseStats;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.util.List;
import java.util.Map;

/**
 * Calculates a check value for a given RomHandler. It does not cover the entirety of the RomHandler,
 * but central parts. If two RomHandlers are randomized differently (due to a bug), it should be able
 * to detect that difference, though not its cause.
 */
public class CheckValueCalculator {

    private final RomHandler romHandler;

    private int checkValue;

    public CheckValueCalculator(RomHandler romHandler) {
        this.romHandler = romHandler;
    }

    public int calculate() {

        checkValue = 0;

        addSpeciesInfo();
        addStarterInfo();
        addInGameTradeInfo();
        addMoveInfo();
        addMovesetInfo();
        addTrainerInfo();
        addTotemInfo();
        addEncounterInfo();
        addStaticEncounterInfo();
        addTMMoveInfo();
        addTMCompInfo();
        addMTMoveInfo();
        addMTCompInfo();
        addFieldItemInfo();
        addShopItemInfo();
        addPickupItemInfo();
        addTypeEffectivenessInfo();

        // if more things that can be randomized are added, then add them to the list above

        return checkValue;
    }

    private void addSpeciesInfo() {
        for (Species pk : romHandler.getSpecies()) {
            if (pk == null) continue;

            BaseStats bs = pk.getBaseStats();
            if (bs instanceof Gen1BaseStats gen1BS) {
                addToCV(bs.getHp(), bs.getAttack(), bs.getDefense(), bs.getSpeed(), gen1BS.getSpecial());
            } else {
                addToCV(bs.getHp(), bs.getAttack(), bs.getDefense(), bs.getSpeed(), bs.getSpatk(), bs.getSpdef());
            }

            addToCV(pk.getAbility1(), pk.getAbility2(), pk.getAbility3());

            addToCV(pk.getPrimaryType(false).ordinal());
            if (pk.getSecondaryType(false) != null) {
                addToCV(pk.getSecondaryType(false).ordinal());
            }

            for (Evolution evo : pk.getEvolutionsFrom()) {
                addToCV(evo.getTo().getNumber(), evo.getType().ordinal(), evo.getExtraInfo());
            }
        }
    }

    private void addStarterInfo() {
        for (Species starter : romHandler.getStarters()) {
            addToCV(starter.getNumber());
        }
    }

    private void addInGameTradeInfo() {
        for (InGameTrade igt : romHandler.getInGameTrades()) {
            if (igt.getRequestedSpecies() != null) {
                addToCV(igt.getRequestedSpecies().getNumber());
            }
            addToCV(igt.getGivenSpecies().getNumber());
            if (igt.getHeldItem() != null) {
                addToCV(igt.getHeldItem().getId());
            }
        }
    }

    private void addMoveInfo() {
        for (Move mv : romHandler.getMoves()) {
            if (mv == null) continue;
            addToCV(mv.number, mv.power, mv.pp,
                    mv.type == null ? -1 : mv.type.ordinal(),
                    mv.category == null ? -1 : mv.category.ordinal());
        }
    }

    private void addMovesetInfo() {
        Map<Integer, List<MoveLearnt>> allMovesets = romHandler.getMovesLearnt();
        for (List<MoveLearnt> moveset : allMovesets.values()) {
            for (MoveLearnt ml : moveset) {
                addToCV(ml.move, ml.level);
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
        // when using time of day, all encounters are accounted for
        for (EncounterArea area : romHandler.getEncounters(true)) {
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

    private void addTMCompInfo() {
        Map<Species, boolean[]> allComp = romHandler.getTMHMCompatibility();
        for (Species key : allComp.keySet()) {
            addToCV(key.getNumber(), allComp.get(key).length);
        }
    }

    private void addMTMoveInfo() {
        for (int mtMove : romHandler.getMoveTutorMoves()) {
            addToCV(mtMove);
        }

    }

    private void addMTCompInfo() {
        Map<Species, boolean[]> allComp = romHandler.getMoveTutorCompatibility();
        for (Species key : allComp.keySet()) {
            addToCV(key.getNumber(), allComp.get(key).length);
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

    private void addFieldItemInfo() {
        addToCV(romHandler.getFieldItems().stream().mapToInt(Item::getId).toArray());
    }

    private void addShopItemInfo() {
        for (Shop sh : romHandler.getShops()) {
            addToCV(sh.getItems().stream().mapToInt(Item::getId).toArray());
        }
    }

    private void addPickupItemInfo() {
        addToCV(romHandler.getPickupItems().stream().map(PickupItem::getItem).mapToInt(Item::getId).toArray());
    }

    private void addTypeEffectivenessInfo() {
        TypeTable typeTable = romHandler.getTypeTable();
        List<Type> types = typeTable.getTypes();
        for (Type attacker : types) {
            for (Type defender : types) {
                addToCV(typeTable.getEffectiveness(attacker, defender).ordinal());
            }
        }
    }

    private void addToCV(int... values) {
        for (int value : values) {
            checkValue = Integer.rotateLeft(checkValue, 3);
            checkValue ^= value;
        }
    }

}
