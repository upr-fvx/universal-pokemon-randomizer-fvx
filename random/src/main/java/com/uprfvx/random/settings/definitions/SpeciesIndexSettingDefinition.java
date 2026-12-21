package com.uprfvx.random.settings.definitions;

import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.restrictions.SettingRestriction;
import com.uprfvx.romio.constants.SpeciesIDs;
import com.uprfvx.romio.gamedata.Species;
import com.uprfvx.romio.romhandlers.RomHandler;
import miscutils.Pair;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A SettingDefinition for Species, through their species IDs.<br>
 * The purpose of this class is to allow the custom starter selection
 * that the Randomizer currently has, so it is designed with that in mind.
 * ID=0 is taken to mean "Random".
 */
public class SpeciesIndexSettingDefinition extends NumericSettingDefinition<Integer> {

    public static final int RANDOM_SPECIES = 0;
    // The value below is somewhat arbitrary, it just happens that rockruff's forme is the highest index one,
    // with the games supported. If a later game is added, or a forme refactor rolls around, it will have to change.
    private static final int HIGHEST_SPECIES_INDEX = SpeciesIDs.USUMFormes.rockruffCosmetic1;

    public static class Builder<B extends Builder<B>> extends NumericSettingDefinition.Builder<B, Integer> {

        public Builder(Settings.Name name, Settings.Category category) {
            super(name, category, RANDOM_SPECIES, RANDOM_SPECIES, HIGHEST_SPECIES_INDEX);
        }

        @Override
        public SpeciesIndexSettingDefinition build() {
            return new SpeciesIndexSettingDefinition(
                    name, category,
                    defaultValue,
                    prerequisite, supported,
                    variableDefaultValue,
                    minimum, maximum,
                    restrictedMinimums, restrictedMaximums,
                    supportedMinimums, supportedMaximums,
                    previousVersionName
            );
        }
    }

    protected SpeciesIndexSettingDefinition(Settings.Name name, Settings.Category category,
                                            Integer defaultValue,
                                            SettingRestriction prerequisite, Predicate<RomHandler> supported,
                                            Function<RomHandler, Integer> variableDefaultValue,
                                            Integer minimum, Integer maximum,
                                            List<Pair<Integer, SettingRestriction>> restrictedMinimums,
                                            List<Pair<Integer, SettingRestriction>> restrictedMaximums,
                                            Function<RomHandler, Integer> supportedMinimums,
                                            Function<RomHandler, Integer> supportedMaximums,
                                            PreviousVersionName previousVersionName) {
        super(name, category, defaultValue, prerequisite, supported, variableDefaultValue, minimum, maximum,
                restrictedMinimums, restrictedMaximums, supportedMinimums, supportedMaximums, previousVersionName);
    }

    /*
     * Unless we can check for cosmetic formes here, this does nothing not handled by the super method
    @Override
    public boolean isValueValid(Integer value) {
        if (value == null)
            return false;

        //If possible, checking here for cosmetic forms would be nice. Unnecessary though.

        return super.isValueValid(value);
    }
    //*/

    @Override
    public boolean isValueSupported(Integer value, RomHandler game) {
        if (!isValueValid(value)) {
            return false;
        }
        if (value == RANDOM_SPECIES) {
            return true;
        }
        if (game == null) {
            return true;
            //Standard is for all (valid) values to be supported when no game is loaded.
            //(Does mean we'll need special handling for the unloaded case in the GUI.)
        }
        List<Species> allSpecies = game.getSpecies();
        if (value >= allSpecies.size()) {
            return false;
        }
        Species spec = allSpecies.get(value);
        if (spec == null) {
            return false;
        }
        return !spec.isEssentiallyCosmetic();
    }
}
