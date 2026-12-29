package com.uprfvx.random.randomizers;

import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.SettingsManager;
import com.uprfvx.random.exceptions.RandomizationException;
import com.uprfvx.romio.constants.AbilityIDs;
import com.uprfvx.romio.constants.Gen7Constants;
import com.uprfvx.romio.gamedata.*;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.util.*;
import java.util.stream.Collectors;

public class TrainerPokemonRandomizer extends Randomizer {

    private Map<Type, SpeciesSet> allowedByType;
    private SpeciesSet allowed;
    private final SpeciesSet usedAsUnique = new SpeciesSet();

    private Map<Type, Integer> typeWeightings;
    private int totalTypeWeighting;

    private final Map<Species, Integer> placementHistory = new HashMap<>();

    private final Set<Type> usedUberTypes = EnumSet.noneOf(Type.class);
    private final Map<Trainer, Type> trainerTypes = new HashMap<>();

    public TrainerPokemonRandomizer(RomHandler romHandler, SettingsManager settings, Random random) {
        super(romHandler, settings, random);
    }

    public void applyTrainerLevelModifier() {
        int levelModifier = settings.get(Settings.Name.TRAINERS_LEVEL_MODIFIER_PERCENT);

        List<Trainer> currentTrainers = romHandler.getTrainers();
        for (Trainer t : currentTrainers) {
            if (t.isFirstRivalOrFriend() && levelModifier > 0) continue;
            applyLevelModifierToTrainerPokemon(t, levelModifier);
        }
        changesMade = true;
    }

    public void randomizeTrainerPokes() {
        //TODO: this method (whole class really) direly needs a refactor to despaghettify
        // (...slightly better now (october 2026), but still quite messy)

        // settings used to immediately ban species, or immediately setup lists of conditionally banned species
        boolean noLegendaries = settings.get(Settings.Name.TRAINERS_NO_LEGENDARIES);
        boolean includeFormes = !(boolean) settings.get(Settings.Name.TRAINERS_NO_ALT_FORMES);
        boolean banIrregularAltFormes = settings.get(Settings.Name.LIMIT_NO_TEMPORARY_ALT_FORMES);
        Settings.AbilitiesMod abilitiesMod = settings.get(Settings.Name.RANDOMIZE_SPECIES_ABILITIES);
        boolean abilitiesAreRandomized = abilitiesMod == Settings.AbilitiesMod.RANDOMIZE;
        boolean useLocalPokemon = settings.get(Settings.Name.TRAINERS_USE_LOCAL);
        boolean noEarlyWonderGuard = settings.get(Settings.Name.TRAINERS_NO_EARLY_WONDER_GUARD);

        Settings.TrainersTypeMod typeMod = settings.get(Settings.Name.TRAINERS_TYPE_RESTRICTION);
        boolean randomTypeThemes = typeMod == Settings.TrainersTypeMod.RANDOM_THEMES;
        boolean keepPrimaryTypes = typeMod == Settings.TrainersTypeMod.KEEP_PRIMARY;
        boolean typeRestrictEliteFourGymOnly = settings.get(Settings.Name.TRAINERS_ONLY_TYPE_RESTRICT_GYMS_E4);
        boolean keepTypeThemes = settings.get(Settings.Name.TRAINERS_KEEP_TYPE_THEMES);
        boolean weightByFrequency = settings.get(Settings.Name.TRAINERS_WEIGHT_TYPES);

        boolean bossDiversity = settings.get(Settings.Name.TRAINERS_BOSSES_USE_DIVERSE_TYPES);
        boolean importantDiversity = settings.get(Settings.Name.TRAINERS_IMPORTANT_USE_DIVERSE_TYPES);
        boolean regularDiversity = settings.get(Settings.Name.TRAINERS_REGULAR_USE_DIVERSE_TYPES);

        boolean distributionSetting = settings.get(Settings.Name.TRAINERS_DISTRIBUTE_SPECIES_EVENLY);
        boolean mainPlaythroughSetting = settings.get(Settings.Name.TRAINERS_DISTRIBUTE_EVENLY_MAINGAME_ONLY);
        boolean usePowerLevels = settings.get(Settings.Name.TRAINERS_USE_SIMILAR_STRENGTH);
        boolean avoidDuplicates = settings.get(Settings.Name.TRAINERS_AVOID_DUPLICATES);
        boolean doNotUsePrematureEvos = settings.get(Settings.Name.LIMIT_NO_PREMATURE_EVOLUTIONS);
        boolean swapMegaEvos = settings.get(Settings.Name.TRAINERS_SWAP_MEGA_EVOLVABLES);
        boolean evolveAsFarAsLegal = settings.get(Settings.Name.TRAINERS_EVOLVE_POKEMON);
        int percentageEvoLvlModifier = settings.get(Settings.Name.TRAINERS_EVOLVE_LEVEL_PERCENT_MODIFIER);
        boolean forceChallengeMode = settings.get(Settings.Name.BALANCE_FORCE_CHALLENGE_MODE);

        int eliteFourUniquePokemonNumber = settings.get(Settings.Name.TRAINERS_POKEMON_LEAGUE_UNIQUE_COUNT);
        boolean rivalCarriesStarter = settings.get(Settings.Name.TRAINERS_RIVAL_CARRIES_STARTER);

        boolean skipOriginalTeamMembers = !(boolean) settings.get(Settings.Name.RANDOMIZE_TRAINER_POKEMON);
        // If we get here with RANDOMIZE_TRAINER_POKEMON==false, that means additional Pokemon were
        // added that are supposed to be randomized according to the following settings
        if (skipOriginalTeamMembers) {
            keepTypeThemes = true;
            banIrregularAltFormes = true;
        }

        // Set up Pokemon pool
        allowed = new SpeciesSet(rSpecService.getSpecies(noLegendaries, includeFormes, false));
        allowedByType = allowed.sortByType(false);

        maybeRestrictToOnlyLocal(useLocalPokemon);

        SpeciesSet banned = new SpeciesSet(romHandler.getBannedFormesForTrainerPokemon());
        if (!abilitiesAreRandomized) {
            SpeciesSet abilityDependentFormes = rSpecService.getAbilityDependentFormes();
            banned.addAll(abilityDependentFormes);
        }
        if (banIrregularAltFormes) {
            banned.addAll(romHandler.getIrregularFormes());
        }
        allowed.removeAll(banned);

        SpeciesSet wonderGuardPokemon = getWonderGuardPokemon(noEarlyWonderGuard);
        SpeciesSet altFormes = allowed.filter(pk -> !pk.isBaseForme());

        List<Trainer> currentTrainers = romHandler.getTrainers();

        setupTrainerTypes(currentTrainers, randomTypeThemes, keepTypeThemes, weightByFrequency,
                typeRestrictEliteFourGymOnly, noLegendaries, includeFormes);

        // Randomize the order trainers are randomized in.
        // Leads to less predictable results for various modifiers.
        // Need to keep the original ordering around for saving though.
        List<Trainer> scrambledTrainers = new ArrayList<>(currentTrainers);
        Collections.shuffle(scrambledTrainers, random);

        // Elite Four Unique Pokemon related
        boolean eliteFourUniquePokemon = eliteFourUniquePokemonNumber > 0;
        SpeciesSet bannedFromUnique = new SpeciesSet();
        List<Integer> eliteFourIndices = romHandler.getEliteFourTrainers(forceChallengeMode);
        SpeciesSet eliteFourExceptions = null;
        if (eliteFourUniquePokemon) {
            // Sort Elite Four Trainers to the start of the list
            scrambledTrainers.sort((t1, t2) ->
                    Boolean.compare(eliteFourIndices.contains(currentTrainers.indexOf(t2) + 1), eliteFourIndices.contains(currentTrainers.indexOf(t1) + 1)));
            if (rivalCarriesStarter) {
                // starter list can be larger than 3, but then we expect those are "bonus starters" like
                // the kanto starters in X/Y, not starters that a rival/friend can pick
                int starterCountForRivalPickings = Math.min(romHandler.getStarters().size(), 3);
                List<Species> starterList = romHandler.getStarters().subList(0, starterCountForRivalPickings);
                for (Species starter : starterList) {
                    // If rival/friend carries starter, the starters cannot be set as unique
                    // (Excepting the final evolution, which is done later.)
                    bannedFromUnique.addFamily(starter, false);
                }
            }
            if (useLocalPokemon) {
                //elite four unique Pokemon are excepted from local requirement
                //and in fact, non-local species should be chosen first
                eliteFourExceptions = new SpeciesSet(rSpecService.getSpecies(noLegendaries, includeFormes, false));
                eliteFourExceptions.removeAll(banned);
                eliteFourExceptions.removeAll(allowed); // i.e. retains only non-local pokes
            }
        }
        //TODO: figure out what's causing that bug with Elite 4 Unique in RBY

        List<Integer> mainPlaythroughTrainers = romHandler.getMainPlaythroughTrainers();

        // Randomize Trainer Pokemon
        for (Trainer t : scrambledTrainers) {
            chooseRandomPokemonForTrainer(t, keepPrimaryTypes, typeRestrictEliteFourGymOnly, rivalCarriesStarter,
                    eliteFourUniquePokemon, eliteFourIndices, bossDiversity, importantDiversity, regularDiversity,
                    avoidDuplicates, skipOriginalTeamMembers, eliteFourUniquePokemonNumber, swapMegaEvos,
                    percentageEvoLvlModifier, evolveAsFarAsLegal, bannedFromUnique,
                    eliteFourExceptions, wonderGuardPokemon, altFormes, usePowerLevels, doNotUsePrematureEvos,
                    distributionSetting, mainPlaythroughSetting, mainPlaythroughTrainers);
        }

        // Save it all up
        changesMade = true;
    }

    private void maybeRestrictToOnlyLocal(boolean useLocalPokemon) {
        if (useLocalPokemon) {
            boolean useTimeOfDay = !(boolean) settings.get(Settings.Name.WILD_REMOVE_TIME_BASED);
            SpeciesSet localWithRelatives =
                    romHandler.getMainGameWildPokemonSpecies(useTimeOfDay)
                            .buildFullFamilies(false);

            allowed.retainAll(localWithRelatives);
        }
    }

    private SpeciesSet getWonderGuardPokemon(boolean noEarlyWonderGuard) {
        SpeciesSet wonderGuardPokemon = new SpeciesSet();
        if(noEarlyWonderGuard) {
            wonderGuardPokemon = allowed.filter(pk -> pk.getAbility1() == AbilityIDs.wonderGuard
                    || pk.getAbility2() == AbilityIDs.wonderGuard
                    || pk.getAbility3() == AbilityIDs.wonderGuard);
        }
        return wonderGuardPokemon;
    }

    /**
     * Populates {@link #trainerTypes} by picking a type for each Trainer that should have a type theme.
     * Groups like Gym Trainers/Leaders, or E4 members, have special rules for picking this type.
     */
    private void setupTrainerTypes(List<Trainer> trainers,
                                   boolean randomTypeThemes, boolean keepTypeThemes,
                                   boolean weightByFrequency,
                                   boolean isTypeThemedEliteFourGymOnly,
                                   boolean noLegendaries, boolean includeFormes) {
        if (!randomTypeThemes && !keepTypeThemes) {
            return; // no themes to pick
        }

        typeWeightings = new TreeMap<>();
        totalTypeWeighting = 0;
        initTypeWeightings(noLegendaries, includeFormes);

        setupTypesForGroupTrainers(trainers, keepTypeThemes, isTypeThemedEliteFourGymOnly);
        if (!isTypeThemedEliteFourGymOnly) {
            setupTypesForNonGroupTrainers(trainers, randomTypeThemes, keepTypeThemes, weightByFrequency);
        }
    }

    private void setupTypesForGroupTrainers(List<Trainer> trainers,
                                            boolean keepTypeThemes,
                                            boolean isTypeThemedEliteFourGymOnly) {
        Map<String, List<Trainer>> groups = getTrainerGroups(trainers, isTypeThemedEliteFourGymOnly);
        Map<String, Type> themes = pickGroupTypeThemes(keepTypeThemes, groups.keySet());
        assignTypesToGroups(groups, themes);
    }

    /**
     * Given a list of group names, chooses types for all those groups.
     * @param useOriginalThemes Whether to use the types originally present in the game.
     * @param groupNames The list of group names.
     * @return A Map containing Types for the given groups.
     */
    private Map<String, Type> pickGroupTypeThemes(boolean useOriginalThemes, Collection<String> groupNames) {

        if(useOriginalThemes) {
            return romHandler.getGymAndEliteTypeThemes();
        } else {
            // Give a random type to each group
            // Gym & elite/champion types have to be unique; preferably also don't have types that are both, but
            // that's not always possible.
            // Also, the type we choose for the champion cannot be used by any other "uber" trainers.
            Set<Type> usedGymTypes = EnumSet.noneOf(Type.class);

            List<Type> remainingTypes = new ArrayList<>(typeService.getTypes());
            Collections.shuffle(remainingTypes, random);

            List<String> shuffledGroups = new ArrayList<>(groupNames);
            Collections.shuffle(shuffledGroups, random);
            //shuffle groups so it's not always the same few gyms that get duplicates

            List<String> post8Gyms = new ArrayList<>();

            Map<String, Type> typesForGroups = new HashMap<>();

            for (String group : groupNames) {
                if((group.startsWith("GYM1") && !group.equals("GYM1")) || group.equals("GYM9")) {
                    //a gym beyond the 8th. This might put us past the number of types in the game.
                    //So we'll delay all these, so that if there *are* duplicate types, they're in
                    //the post-game gyms. (Since only Johto has enough gyms to require duplicate types.)
                    post8Gyms.add(group);
                    continue;
                }
                if(group.startsWith("THEMED")) {
                    //this is a non-league group, and so doesn't need to have any type restrictions on it
                    typesForGroups.put(group, typeService.randomType(random));
                    continue;
                }
                if(remainingTypes.isEmpty()) {
                    throw new RandomizationException(
                            "Unexpected amount of Elite/Champions; could not assign types to all!");
                }
                Type typeForGroup = remainingTypes.removeFirst();
                typesForGroups.put(group, typeForGroup);

                if (group.startsWith("GYM")) {
                    usedGymTypes.add(typeForGroup);
                }
                if (group.equals("CHAMPION")) {
                    usedUberTypes.add(typeForGroup);
                }
            }

            for (String group : post8Gyms) {
                Type typeForGroup;
                if(!remainingTypes.isEmpty()) {
                    //use the remaining types first
                    typeForGroup = remainingTypes.removeFirst();
                } else {
                    do {
                        typeForGroup = typeService.randomType(random);
                    } while (usedGymTypes.contains(typeForGroup));
                }

                typesForGroups.put(group, typeForGroup);
                usedGymTypes.add(typeForGroup);
            }
            return typesForGroups;
        }
    }

    /**
     * Given a set of grouped trainers, and a set of types for those groups, assigns the corresponding type
     * to each trainer.
     * @param groups The trainers to assign types to.
     * @param groupTypes The types to assign.
     */
    private void assignTypesToGroups(Map<String, List<Trainer>> groups, Map<String, Type> groupTypes) {

        for (String group : groups.keySet()) {
            if (!groupTypes.containsKey(group)) {
                continue;
            }
            Type groupType = groupTypes.get(group);
            List<Trainer> trainersInGroup = groups.get(group);
            for (Trainer t : trainersInGroup) {
                trainerTypes.put(t, groupType);
            }
        }
    }

    /**
     * Given a list of trainers, sorts any that are tagged with a group-related tag into their respective groups.
     * @param currentTrainers The list of trainers to group.
     * @param ignoreNonLeagueGroups Whether to ignore groups that are not Gyms, Elite 4, or Champions.
     * @return A new Map with trainers sorted into groups.
     */
    private static Map<String, List<Trainer>> getTrainerGroups(List<Trainer> currentTrainers,
                                                               boolean ignoreNonLeagueGroups) {
        Map<String, List<Trainer>> groups = new TreeMap<>();

        // Construct groupings for types
        // Anything starting with GYM or ELITE or CHAMPION is a group

        for (Trainer t : currentTrainers) {
            String group = t.getTag() == null ? "" : t.getTag();
            if (group.contains("-")) {
                group = group.substring(0, group.indexOf('-'));
            }
            if (group.startsWith("GYM") || group.startsWith("ELITE") || group.startsWith("CHAMPION")
                    || (group.startsWith("THEMED")) && !ignoreNonLeagueGroups) {
                // Yep this is a group
                if (!groups.containsKey(group)) {
                    groups.put(group, new ArrayList<>());
                }
                groups.get(group).add(t);
            } else if (group.startsWith("GIO")) {
                // Giovanni has same grouping as his gym, gym 8
                if (!groups.containsKey("GYM8")) {
                    groups.put("GYM8", new ArrayList<>());
                }
                groups.get("GYM8").add(t);
            }
        }
        return groups;
    }

    private void setupTypesForNonGroupTrainers(List<Trainer> trainers,
                                               boolean randomTypeThemes, boolean keepTypeThemes,
                                               boolean weightByFrequency) {
        for (Trainer tr : trainers) {
            if (trainerTypes.get(tr) != null) continue; // must be part of a group if it had already been set
            trainerTypes.put(tr, getTypeForTrainer(tr, randomTypeThemes, keepTypeThemes, weightByFrequency));
        }
    }

    private Type getTypeForTrainer(Trainer tr,
                                   boolean randomTypeThemes, boolean keepTypeThemes,
                                   boolean weightByFrequency) {
        Type typeForTrainer = null;

        if (keepTypeThemes) {
            typeForTrainer = tr.getSharedType();
        }

        if (randomTypeThemes && typeForTrainer == null) {
            typeForTrainer = pickType(weightByFrequency);

            // Ubers: can't have the same type as each other
            if (tr.getTag() != null && tr.getTag().equals("UBER")) {
                while (usedUberTypes.contains(typeForTrainer)) {
                    typeForTrainer = pickType(weightByFrequency);
                }
                usedUberTypes.add(typeForTrainer);
            }
        }

        return typeForTrainer;
    }

    /**
     * Randomizes the {@link TrainerPokemon} of a given {@link Trainer}.
     */
    private void chooseRandomPokemonForTrainer(
            Trainer t, boolean keepPrimaryTypes, boolean typeRestrictEliteFourGymOnly,
            boolean rivalCarriesStarter, boolean eliteFourUniquePokemon, List<Integer> eliteFourIndices,
            boolean bossDiversity, boolean importantDiversity, boolean regularDiversity, boolean avoidDuplicates,
            boolean skipOriginalTeamMembers, int eliteFourUniquePokemonNumber, boolean swapMegaEvos,
            int percentageEvoLvlModifier, boolean evolveAsFarAsLegal,
            SpeciesSet bannedFromUnique, SpeciesSet eliteFourExceptions, SpeciesSet wonderGuardPokemon,
            SpeciesSet altFormes, boolean usePowerLevels, boolean doNotUsePrematureEvos,
            boolean distributionSetting, boolean mainPlaythroughSetting, List<Integer> mainPlaythroughTrainers) {
        //Get what type this trainer's theme should be, or null for no theme.
        Type typeForTrainer = trainerTypes.get(t);

        //Copy the list of trainer Pokemon so we can arrange it as we like
        //without changing the order in game
        List<TrainerPokemon> trainerPokemonList = new ArrayList<>(t.getPokemon());

        //If Rival/Friend starters have already been set, we don't want to change them
        boolean skipStarter = rivalCarriesStarter && t.getTag() != null &&
                (t.getTag().contains("RIVAL") || t.getTag().contains("FRIEND"));
        // Preprocessing for the Elite Four (for Unique Pokemon only)
        boolean eliteFourTrackPokemon = eliteFourUniquePokemon && eliteFourIndices.contains(t.getIndex());

        rearrangeTrainerPokemonForStarterAndUniqueE4(
                trainerPokemonList, skipStarter, eliteFourTrackPokemon, t.getForceStarterPosition());

        final boolean forceTypeDiverse = (t.isBoss() && bossDiversity) ||
                (t.isImportant() && importantDiversity) ||
                (!t.isBoss() && !t.isImportant() && regularDiversity);
        Set<Type> usedTypes = EnumSet.noneOf(Type.class);
        SpeciesSet alreadyPlaced = new SpeciesSet(); // Must stay empty throughout if avoidDuplicates == false

        if (skipOriginalTeamMembers) {
            recordTypesAndSpeciesOfOriginalTeamMembers(usedTypes, alreadyPlaced,
                    forceTypeDiverse, avoidDuplicates, trainerPokemonList, typeForTrainer);
        }

        if (typeRestrictEliteFourGymOnly && keepPrimaryTypes) {
            keepPrimaryTypes = t.getTag() != null && (t.getTag().startsWith("GYM") ||
                    t.getTag().startsWith("ELITE") || t.getTag().startsWith("CHAMPION"));
        }

        for (int i = 0; i < trainerPokemonList.size(); i++) {
            chooseRandomTrainerPokemon(t, i, keepPrimaryTypes, avoidDuplicates, skipOriginalTeamMembers,
                    eliteFourUniquePokemonNumber, swapMegaEvos, percentageEvoLvlModifier, evolveAsFarAsLegal,
                    bannedFromUnique, eliteFourExceptions, wonderGuardPokemon, altFormes,
                    usePowerLevels, doNotUsePrematureEvos, distributionSetting, mainPlaythroughSetting,
                    mainPlaythroughTrainers, trainerPokemonList, eliteFourTrackPokemon,
                    skipStarter, alreadyPlaced, typeForTrainer, usedTypes, forceTypeDiverse);
        }
    }

    private void rearrangeTrainerPokemonForStarterAndUniqueE4(List<TrainerPokemon> trainerPokemonList,
                                                              boolean skipStarter, boolean eliteFourTrackPokemon,
                                                              int forceStarterPosition) {
        if (forceStarterPosition != -1 && skipStarter) {
            //Remove the starter
            TrainerPokemon starter = trainerPokemonList.remove(forceStarterPosition);
            if (eliteFourTrackPokemon) {
                //Reverse & sort the other Pokemon
                Collections.reverse(trainerPokemonList);
                trainerPokemonList.sort((tp1, tp2) -> Integer.compare(tp2.getLevel(), tp1.getLevel()));
            }
            //Put starter back, in front
            trainerPokemonList.addFirst(starter);

        } else if (eliteFourTrackPokemon || skipStarter) {
            // Sort Pokemon list back to front, and then put highest level Pokemon first
            // (Only while randomizing, does not affect order in game)
            Collections.reverse(trainerPokemonList);
            trainerPokemonList.sort((tp1, tp2) -> Integer.compare(tp2.getLevel(), tp1.getLevel()));
        }
    }

    private void recordTypesAndSpeciesOfOriginalTeamMembers(Set<Type> usedTypes, SpeciesSet alreadyPlaced,
                                                            boolean forceTypeDiverse, boolean avoidDuplicates,
                                                            List<TrainerPokemon> trainerPokemonList,
                                                            Type typeForTrainer) {

        // If only additional TP are randomized, remember the original team members or their types as already used
        if ((avoidDuplicates || forceTypeDiverse)) {
            for (TrainerPokemon tp : trainerPokemonList) {
                if (!tp.isAddedTeamMember()) {
                    Species sp = tp.getSpecies();
                    if (avoidDuplicates) {
                        alreadyPlaced.add(sp);
                    }
                    updateUsedTypes(forceTypeDiverse, typeForTrainer, usedTypes, sp);
                }
            }
        }
    }

    private void chooseRandomTrainerPokemon(
            Trainer t, int i, boolean keepPrimaryTypes, boolean avoidDuplicates, boolean skipOriginalTeamMembers,
            int eliteFourUniquePokemonNumber, boolean swapMegaEvos, int percentageEvoLvlModifier,
            boolean evolveAsFarAsLegal, SpeciesSet bannedFromUnique,
            SpeciesSet eliteFourExceptions, SpeciesSet wonderGuardPokemon, SpeciesSet altFormes,
            boolean usePowerLevels, boolean doNotUsePrematureEvos,
            boolean distributionSetting, boolean mainPlaythroughSetting, List<Integer> mainPlaythroughTrainers,
            List<TrainerPokemon> trainerPokemonList,
            boolean eliteFourTrackPokemon, boolean skipStarter,
            SpeciesSet alreadyPlaced,
            Type typeForTrainer, Set<Type> usedTypes, boolean forceTypeDiverse) {
        TrainerPokemon tp = trainerPokemonList.get(i);

        boolean eliteFourSetUniquePokemon = eliteFourTrackPokemon && eliteFourUniquePokemonNumber > i;
        boolean swapThisMegaEvo = swapMegaEvos && tp.canMegaEvolve();

        Species oldSp = tp.getSpecies();

        Species newSp;
        int tpLevel = tp.getLevel();
        double evoLvlModifier = 1 + percentageEvoLvlModifier / 100.0;
        if (skipStarter && i == 0) { // starter has been set to be at index 0
            newSp = oldSp;

        } else if (skipOriginalTeamMembers && !tp.isAddedTeamMember()) {
            // We do not want to randomize Pkmn that were not added to the team
            if (evolveAsFarAsLegal) {
                newSp = evolveAsFarAsLegal(oldSp, tpLevel, evoLvlModifier);
                tp.getSpeciesHolder().setSpecies(newSp);
                randomizeCosmeticForme(tp);
                tp.setAbilitySlot(getValidAbilitySlotFromOriginal(newSp, tp.getAbilitySlot()));
            } else {
                newSp = oldSp;
            }

        } else {
            SpeciesSet allowedReplacement = null;

            SpeciesSet bannedReplacement = new SpeciesSet(usedAsUnique);
            if (eliteFourSetUniquePokemon) {
                bannedReplacement.addAll(bannedFromUnique);
                allowedReplacement = eliteFourExceptions;
            }
            if (tpLevel < 20) { // wonderGuardPokemon should be empty if "no early wonder guard" is off
                bannedReplacement.addAll(wonderGuardPokemon);
            }
            if (!tp.getSpeciesHolder().isAltFormeAllowed()) {
                bannedReplacement.addAll(altFormes);
            }

            newSp = pickTrainerPokeReplacement(
                    oldSp,
                    tpLevel,
                    usePowerLevels,
                    alreadyPlaced,
                    doNotUsePrematureEvos,
                    (keepPrimaryTypes && typeForTrainer == null ? oldSp.getPrimaryType(true) : typeForTrainer),
                    distributionSetting || (mainPlaythroughSetting && mainPlaythroughTrainers.contains(t.getIndex())),
                    swapThisMegaEvo,
                    allowedReplacement,
                    evolveAsFarAsLegal,
                    usedTypes,
                    bannedReplacement);

            //We've chosen! Now to set it.
            tp.getSpeciesHolder().setSpecies(newSp);
            randomizeCosmeticForme(tp);
            tp.setAbilitySlot(getRandomAbilitySlot(newSp));
            tp.setResetMoves(true);
        }

        // Now, do all the bookkeeping we need for later choices

        if (distributionSetting || (mainPlaythroughSetting && mainPlaythroughTrainers.contains(t.getIndex()))) {
            setPlacementHistory(newSp);
        }

        if (avoidDuplicates) {
            alreadyPlaced.add(newSp);
        }

        if (eliteFourSetUniquePokemon) {
            usedAsUnique.add(newSp);
        }
        if (eliteFourTrackPokemon) {
            bannedFromUnique.add(newSp);
        }

        updateUsedTypes(forceTypeDiverse, typeForTrainer, usedTypes, newSp);

        if (swapThisMegaEvo) {
            tp.setHeldItem(newSp
                    .getAltFormes()
                    .filter(Species::isMegaEvolution)
                    .getRandomSpecies(random)
                    .getMegaEvolutionItem());
        }
    }

    private void updateUsedTypes(boolean forceTypeDiverse, Type typeForTrainer, Set<Type> usedTypes, Species sp) {
        // TODO: update type diverse logic so it works with type themed trainers
        //  (or only optionally? might need to be an extra option sometime later. since forcing diverse secondary types would get very samey especially in early gens)
        if(forceTypeDiverse && typeForTrainer == null) {
            usedTypes.add(sp.getPrimaryType(false));
            if(sp.hasSecondaryType(false)) {
                usedTypes.add(sp.getSecondaryType(false));
            }
        }
    }


    private Species pickTrainerPokeReplacement(Species current, int level,
                                               boolean usePowerLevels, SpeciesSet alreadyPlaced,
                                               boolean doNotUsePrematureEvos,
                                               Type type, boolean usePlacementHistory, boolean swapMegaEvos,
                                               SpeciesSet allowedReplacement, boolean evolveAsFarAsLegal,
                                               Set<Type> bannedTypes, SpeciesSet bannedPokemon) {
        SpeciesSet pickFrom;
        if (swapMegaEvos) {
            pickFrom = rSpecService.getMegaEvolutions()
                    .stream()
                    .filter(Species::needsMegaEvolutionItem)
                    .map(Species::getBaseForme)
                    .collect(Collectors.toCollection(SpeciesSet::new));
        } else {
            pickFrom = allowedReplacement == null ? allowed : allowedReplacement;
        }

        if (type != null && allowedByType != null) {
            // "Type Themed" settings
            SpeciesSet pokemonOfType;

            if(allowedReplacement == null) {
                if (!allowedByType.containsKey(type)) {
                    throw new RandomizationException("No Pokemon of type " + type + " available for trainers!");
                } else {
                    pokemonOfType = allowedByType.get(type);
                }
            } else {
                // since we're not using the usual allowed, we can't use allowedByType which is derived from it
                pokemonOfType = allowedReplacement.filterByType(type, false);
            }

            if (swapMegaEvos) {
                pickFrom = pokemonOfType.filter(pickFrom::contains);
                if (pickFrom.isEmpty()) {
                    pickFrom = pokemonOfType;
                }
            } else {
                pickFrom = pokemonOfType;
            }
        }

        if(!bannedTypes.isEmpty()) {
            pickFrom = pickFrom.filter(sp -> !bannedTypes.contains(sp.getPrimaryType(false)) &&
                    (!sp.hasSecondaryType(false) ||
                            !bannedTypes.contains(sp.getSecondaryType(false))));
        }

        int rawModifier = settings.get(Settings.Name.TRAINERS_EVOLVE_LEVEL_PERCENT_MODIFIER);
        double evoLvlModifier = 1 + rawModifier / 100.0;
        if (doNotUsePrematureEvos) {
            pickFrom = pickFrom.filter(p -> p.isLegalEvolutionAtLevel(level, evoLvlModifier));
        }
        if (evolveAsFarAsLegal) {
            pickFrom = pickFrom.filter(p -> !p.hasLegalEvolutionAtLevel(level, evoLvlModifier));
        }

        if (usePlacementHistory) {
            // "Distributed" settings
            double placementAverage = getPlacementAverage();
            SpeciesSet belowAverage = pickFrom.filter(pk -> getPlacementHistory(pk) < placementAverage * 2);
            if (!belowAverage.isEmpty()) {
                pickFrom = belowAverage;
            }
        }

        if(pickFrom.isEmpty() && allowedReplacement != null) {
            //the allowedReplacement has no valid Pokemon
            //recurse using the standard allowed
            return pickTrainerPokeReplacement(current, level, usePowerLevels, alreadyPlaced, doNotUsePrematureEvos, type, usePlacementHistory,
                    swapMegaEvos, null, evolveAsFarAsLegal, bannedTypes, bannedPokemon);
        }

        SpeciesSet withoutBannedPokemon = pickFrom.filter(pk -> !bannedPokemon.contains(pk));
        if (!withoutBannedPokemon.isEmpty()) {
            pickFrom = withoutBannedPokemon;
        } else if(allowedReplacement != null) {
            //rather than using banned pokemon from allowedReplacement,
            //see if we can get a non-banned pokemon from the standard allowed
            Species standardPick = pickTrainerPokeReplacement(current, level, usePowerLevels, alreadyPlaced, doNotUsePrematureEvos, type, usePlacementHistory,
                    swapMegaEvos, null, evolveAsFarAsLegal ,bannedTypes, bannedPokemon);
            if(withoutBannedPokemon.contains(standardPick)) {
                return standardPick;
            }
            //if we didn't... well, if it's banned anyway, it might as well be from the replacement set
        }

        // To avoid duplicates (if the option is selected) as often as possible, the following has to be the last filter
        // applied in this method
        if (!alreadyPlaced.isEmpty()) {
            // The SpeciesSet alreadyPlaced can only be non-empty if settings.isTrainersAvoidDuplicate is selected.
            // Determine pool of Species that have not been placed for the current trainer yet.
            SpeciesSet notPlaced = pickFrom.filter(pk -> !alreadyPlaced.contains(pk));
            if (!notPlaced.isEmpty()) { // Only update pool pickFrom if there are unplaced Species left, ...
                pickFrom = notPlaced;
            } else { // ... otherwise accept duplicates.
                // With alreadyPlaced as is, it is guaranteed that notPlaced would be empty for all remaining Pokemon
                // of the current trainer. Therefore, reset alreadyPlaced to try to minimize number of duplicates.
                alreadyPlaced.clear();
            }
        }

        return usePowerLevels ?
                pickFrom.getRandomSimilarStrengthSpecies(current, random) :
                pickFrom.getRandomSpecies(random);
    }

    /**
     * Picks a type, sometimes based on frequency of non-banned Pokémon of that type. Compare with randomType().
     * Never picks a type with no non-banned Pokémon, even when weightByFrequency == false.
     */
    private Type pickType(boolean weightByFrequency) {
        if (totalTypeWeighting == 0) {
            throw new IllegalStateException("type weightings have not been set");
        }

        if (weightByFrequency) {
            int typePick = random.nextInt(totalTypeWeighting);
            int typePos = 0;
            for (Type t : typeWeightings.keySet()) {
                int weight = typeWeightings.get(t);
                if (typePos + weight > typePick) {
                    return t;
                }
                typePos += weight;
            }
            return null;
        } else {
            // assumes some type has non-banned Pokémon
            Type picked;
            do {
                picked = typeService.randomType(random);
            } while (typeWeightings.get(picked) == 0);
            return picked;
        }
    }

    /**
     * Determines the ratio of types of all usable Pokemon.
     * @param noLegendaries Whether to include legendaries.
     * @param allowAltFormes Whether to allow alt formes.
     */
    private void initTypeWeightings(boolean noLegendaries, boolean allowAltFormes) {
        // Determine weightings
        Map<Type, SpeciesSet> pokemonByType = rSpecService
                .getSpecies(noLegendaries, allowAltFormes, true).sortByType(false);
        for (Type t : typeService.getTypes()) {
            SpeciesSet pokemonOfType = pokemonByType.get(t);
            int pkWithTyping = pokemonOfType.size();
            typeWeightings.put(t, pkWithTyping);
            totalTypeWeighting += pkWithTyping;
        }
    }

    private int getRandomAbilitySlot(Species species) {
        if (romHandler.abilitiesPerSpecies() == 0) {
            return 0;
        }
        List<Integer> abilitiesList = Arrays.asList(species.getAbility1(), species.getAbility2(), species.getAbility3());
        int slot = random.nextInt(romHandler.abilitiesPerSpecies());
        while (abilitiesList.get(slot) == 0) {
            slot = random.nextInt(romHandler.abilitiesPerSpecies());
        }
        return slot + 1;
    }

    private int getValidAbilitySlotFromOriginal(Species species, int originalAbilitySlot) {
        // This is used in cases where one Trainer Pokemon evolves into another. If the unevolved Pokemon
        // is using slot 2, but the evolved Pokemon doesn't actually have a second ability, then we
        // want the evolved Pokemon to use slot 1 for safety's sake.
        if (originalAbilitySlot == 2 && species.getAbility2() == 0) {
            return 1;
        }
        return originalAbilitySlot;
    }

    private int getLevelOfStarter(List<Trainer> currentTrainers, String tag) {
        for (Trainer t : currentTrainers) {
            if (t.getTag() != null && t.getTag().equals(tag)) {
                // Bingo, get highest level
                // last pokemon is given priority +2 but equal priority
                // = first pokemon wins, so its effectively +1
                // If it's tagged the same we can assume it's the same team
                // just the opposite gender or something like that...
                // So no need to check other trainers with same tag.
                int highestLevel = t.getPokemon().getFirst().getLevel();
                int trainerPkmnCount = t.getPokemon().size();
                for (int i = 1; i < trainerPkmnCount; i++) {
                    int levelBonus = (i == trainerPkmnCount - 1) ? 2 : 0;
                    if (t.getPokemon().get(i).getLevel() + levelBonus > highestLevel) {
                        highestLevel = t.getPokemon().get(i).getLevel();
                    }
                }
                return highestLevel;
            }
        }
        return 0;
    }
    /**
     * Searches through the list of trainers given until it finds one with the given tag,
     * then assigns that trainer's strongest Pokemon the starter indicated.
     * @param currentTrainers The List of Trainers to search through.
     * @param tag The tag to find.
     * @param startersByLevel A map of levels to evolutions of the starter (including the base).
     * @param abilitySlot Which ability slot should be used for the starter.
     */
    private void changeStarterWithTag(List<Trainer> currentTrainers, String tag,
                                      NavigableMap<Integer, Species> startersByLevel, int abilitySlot) {
        for (Trainer t : currentTrainers) {
            if (t.getTag() != null && t.getTag().equals(tag)) {

                TrainerPokemon bestPoke = t.getPokemon().getFirst();

                if (t.getForceStarterPosition() >= 0) {
                    bestPoke = t.getPokemon().get(t.getForceStarterPosition());
                } else {
                    // Change the highest level pokemon, not the last.
                    // BUT: last gets +2 lvl priority (effectively +1)
                    // same as above, equal priority = earlier wins
                    int trainerPkmnCount = t.getPokemon().size();
                    for (int i = 1; i < trainerPkmnCount; i++) {
                        int levelBonus = (i == trainerPkmnCount - 1) ? 2 : 0;
                        if (t.getPokemon().get(i).getLevel() + levelBonus > bestPoke.getLevel()) {
                            bestPoke = t.getPokemon().get(i);
                        }
                    }
                }
                Species starter = startersByLevel.floorEntry(bestPoke.getLevel()).getValue();

                bestPoke.getSpeciesHolder().setSpecies(starter);
                randomizeCosmeticForme(bestPoke);
                bestPoke.setResetMoves(true);
                bestPoke.setAbilitySlot(abilitySlot);
            }
        }

    }

    private Species fullyEvolve(Species species) {
        Set<Species> seenMons = new HashSet<>();
        seenMons.add(species);

        while (true) {
            if (species.getEvolutionsFrom().isEmpty()) {
                // fully evolved
                break;
            }

            // check for cyclic evolutions from what we've already seen
            boolean cyclic = false;
            for (Evolution ev : species.getEvolutionsFrom()) {
                if (seenMons.contains(ev.getTo())) {
                    // cyclic evolution detected - bail now
                    cyclic = true;
                    break;
                }
            }

            if (cyclic) {
                break;
            }

            // No longer needs trainerIndex to be deterministic,
            // as this method is no longer run multiple times on the same TrainerPokemon!
            int evolutionIndex = random.nextInt(species.getEvolutionsFrom().size());
            species = species.getEvolutionsFrom().get(evolutionIndex).getTo();
            seenMons.add(species);
        }

        return species;
    }

    /**
     * If possible, sets the Species of the given TrainerPokemon to a random cosmetic forme.<br>
     * Does nothing if TrainerPokemon doesn't allow alt formes, or if the Species doesn't have any cosmetic alt formes.
     */
    private void randomizeCosmeticForme(TrainerPokemon tp) {
        SpeciesHolder sh = tp.getSpeciesHolder();
        if (sh.isAltFormeAllowed() && sh.getSpecies().isBaseForme()) {
            Species base = sh.getSpecies().getBaseForme();
            sh.setFormeNumber(base.getRandomCosmeticFormeNumber(random));
        }
    }

    private void applyLevelModifierToTrainerPokemon(Trainer trainer, int levelModifier) {
        if (levelModifier != 0) {
            for (TrainerPokemon tp : trainer.getPokemon()) {
                tp.setLevel(applyPercentageLevelModifier(tp.getLevel(), levelModifier));
            }
        }
    }

    private void setPlacementHistory(Species newPK) {
        int history = getPlacementHistory(newPK);
        placementHistory.put(newPK, history + 1);
    }

    private int getPlacementHistory(Species newPK) {
        return placementHistory.getOrDefault(newPK, 0);
    }

    private double getPlacementAverage() {
        return placementHistory.values().stream().mapToInt(e -> e).average().orElse(0);
    }

    public void makeRivalCarryStarter() {
        List<Trainer> currentTrainers = romHandler.getTrainers();
        rivalCarriesStarterUpdate(currentTrainers, "RIVAL", 1);
        rivalCarriesStarterUpdate(currentTrainers, "FRIEND", 2);
        changesMade = true;
    }

    private void rivalCarriesStarterUpdate(List<Trainer> currentTrainers, String prefix, int pokemonOffset) {
        // Find the highest rival battle #
        int highestRivalNum = 0;
        for (Trainer t : currentTrainers) {
            if (t.getTag() != null && t.getTag().startsWith(prefix)) {
                highestRivalNum = Math.max(highestRivalNum,
                        Integer.parseInt(t.getTag().substring(prefix.length(), t.getTag().indexOf('-'))));
            }
        }

        if (highestRivalNum == 0) {
            // This rival type not used in this game
            return;
        }

        // Get the starters
        // us 0 1 2 => them 0+n 1+n 2+n
        List<Species> starters = romHandler.getStarters();

        // Yellow needs its own case, unfortunately.
        if (romHandler.isYellow()) {
            // The rival's starter is index 1
            Species rivalStarter = starters.get(1);

            int highestPreBranchLevel = getLevelOfStarter(currentTrainers, prefix + "3-0");

            NavigableMap<Integer, Species> startersByLevel =
                    getEvolutionsByLevel(rivalStarter, 1, highestPreBranchLevel);
            // Yellow does not have abilities
            int abilitySlot = 0;

            for (int encounter = 1; encounter <= 4; encounter++) {
                changeStarterWithTag(currentTrainers, prefix + encounter + "-0", startersByLevel, abilitySlot);
            }
            Map.Entry<Integer, Species> lastPreBranchEvolution = startersByLevel.floorEntry(highestPreBranchLevel);
            int lastEvoLevel = lastPreBranchEvolution.getKey();
            Species lastEvoSpecies = lastPreBranchEvolution.getValue();

            for (int variant = 0; variant < 3; variant++) {
                //determine further evolutions per-variant
                //so that if he's using Eevee, it has a chance to branch
                startersByLevel = getEvolutionsByLevel(lastEvoSpecies, lastEvoLevel, 100);

                for (int encounter = 5; encounter <= 8; encounter++) {
                    changeStarterWithTag(currentTrainers, prefix + encounter + "-" + variant,
                            startersByLevel, abilitySlot);
                }
            }

        } else {
            // Replace each starter as appropriate
            for (int variant = 0; variant < 3; variant++) {
                // Rival's starters are pokemonOffset over from each of ours
                int starterToUse = (variant + pokemonOffset) % 3;
                Species thisStarter = starters.get(starterToUse);

                NavigableMap<Integer, Species> startersByLevel =
                        getEvolutionsByLevel(thisStarter, 1, 100);
                //This could (rarely) result in a starter evolving before the first battle,
                //but that's better than the alternative option of crashing if the level is lowered.

                int abilitySlot = getRandomAbilitySlot(thisStarter);
                while (abilitySlot == 3) {
                    // Since starters never have hidden abilities, the rival's starter shouldn't either
                    abilitySlot = getRandomAbilitySlot(thisStarter);
                }

                for (int encounter = 0; encounter <= highestRivalNum; encounter++) {
                    changeStarterWithTag(currentTrainers, prefix + encounter + "-" + variant,
                            startersByLevel, abilitySlot);
                }
            }
        }

    }

    /**
     * Given a base Species, returns a NavigableMap containing it and its evolutions,
     * with each evolution's key being the lowest level it should appear at.
     * Used for rematches with the same trainer.
     * When reading, floorEntry(level) should be used.
     *
     * @param base         The base Species to start from.
     * @param initialLevel The level of the Pokemon in the first battle with this trainer.
     * @param maxLevel     The highest level interested in (typically the level of the Pokemon in the last
     *                     battle with the trainer, or 100 if not known).
     * @return A NavigableMap containing the Pokemon's evolutions by level.
     */
    private NavigableMap<Integer, Species> getEvolutionsByLevel(Species base, int initialLevel, int maxLevel) {
        boolean forceFullyEvolved = settings.get(Settings.Name.TRAINERS_EVOLVE_POKEMON);

        int rawModifier = settings.get(Settings.Name.TRAINERS_EVOLVE_LEVEL_PERCENT_MODIFIER);
        double evoLvlModifier = 1 + rawModifier / 100.0;
        int fullyEvolvedLevel = (int) Math.ceil(evoLvlModifier * romHandler.getHighestEvoLvl());

        NavigableMap<Integer, Species> evolutions = new TreeMap<>();
        evolutions.put(initialLevel, base);
        int currentLevel = initialLevel;
        Species currentSpecies = base;

        if(forceFullyEvolved && maxLevel < fullyEvolvedLevel) {
            maxLevel = fullyEvolvedLevel;
        }

        while(currentLevel < maxLevel && !currentSpecies.getEvolutionsFrom().isEmpty()) {
            List<Evolution> possibleEvolutions = currentSpecies.getEvolutionsFrom();
            int chosenEvoIndex = random.nextInt(possibleEvolutions.size());
            Evolution chosenEvo = possibleEvolutions.get(chosenEvoIndex);

            int level = chosenEvo.getEstimatedEvoLvl();

            if(level >= maxLevel) {
                break;
            }
            currentLevel = level;
            currentSpecies = chosenEvo.getTo();
            evolutions.put(currentLevel, currentSpecies);
        }

        if(forceFullyEvolved) {
            evolutions.put(fullyEvolvedLevel, fullyEvolve(currentSpecies));
        }

        return evolutions;
    }

    public void evolveTrainerPokemonAsFarAsLegal() {
        int rawModifier = settings.get(Settings.Name.TRAINERS_EVOLVE_LEVEL_PERCENT_MODIFIER);
        double evoLvlModifier = 1 + rawModifier / 100.0;
        List<Trainer> currentTrainers = romHandler.getTrainers();
        for (Trainer t : currentTrainers) {
            for (TrainerPokemon tp : t.getPokemon()) {
                Species newSpecies = evolveAsFarAsLegal(tp.getSpecies(), tp.getLevel(), evoLvlModifier);
                if (newSpecies != tp.getSpecies()) {
                    tp.getSpeciesHolder().setSpecies(newSpecies);
                    randomizeCosmeticForme(tp);
                    tp.setAbilitySlot(getValidAbilitySlotFromOriginal(newSpecies, tp.getAbilitySlot()));
                }
            }
        }
        changesMade = true;
    }

    private Species evolveAsFarAsLegal(Species species, int level, double evoLvlModifier) {
        List<Evolution> possibleEvolutions = new ArrayList<>();
        for (Evolution evo : species.getEvolutionsFrom()) {
            if (level >= evoLvlModifier * evo.getEstimatedEvoLvl()) {
                possibleEvolutions.add(evo);
            }
        }
        Evolution chosenEvo;
        if (possibleEvolutions.isEmpty()) { // No evolutions possible
            return species;
        } else {
            chosenEvo = possibleEvolutions.get(random.nextInt(possibleEvolutions.size()));
        }
        Species evolvedSpecies = chosenEvo.getTo();
        return evolveAsFarAsLegal(evolvedSpecies, level, evoLvlModifier);
    }

    public void addTrainerPokemon() {
        int additionalNormal = settings.get(Settings.Name.TRAINERS_REGULAR_ADDITIONAL_POKEMON_COUNT);
        int additionalImportant = settings.get(Settings.Name.TRAINERS_IMPORTANT_ADDITIONAL_POKEMON_COUNT);
        int additionalBoss = settings.get(Settings.Name.TRAINERS_BOSSES_ADDITIONAL_POKEMON_COUNT);

        List<Trainer> currentTrainers = romHandler.getTrainers();
        for (Trainer t : currentTrainers) {
            int additional;
            if (t.isBoss()) {
                additional = additionalBoss;
            } else if (t.isImportant()) {
                if (t.shouldNotGetBuffs()) continue;
                additional = additionalImportant;
            } else {
                additional = additionalNormal;
            }

            if (additional == 0) {
                continue;
            }

            List<TrainerPokemon> originalPokes = new ArrayList<>();
            int lowest = 100;
            int highest = 0;
            boolean duplicateHighest = false;

            // First pass: find lowest and highest level while copying the original Pokemon
            // and checking if more than one Pokemon has the highest level in the team
            for (TrainerPokemon tpk : t.getPokemon()) {
                int curLevel= tpk.getLevel();
                if (curLevel == highest) {
                    duplicateHighest = true; // Seen this highest level more than once
                }
                if (curLevel < lowest) {
                    lowest = curLevel;
                }
                if (curLevel > highest) {
                    highest = curLevel;
                    duplicateHighest = false; // Seen this highest level for the first time
                }
                originalPokes.add(tpk);
            }

            // If a trainer can appear in a Multi Battle (i.e., a Double Battle where the enemy consists
            // of two independent trainers), we want to be aware of that so we don't give them a team of
            // six Pokemon and have a 6v12 battle
            int maxPokemon = t.getMultiBattleStatus() != Trainer.MultiBattleStatus.NEVER ? 3 : 6;
            int originalSize = originalPokes.size();
            // Determine max level of additional Pokemon, either
            // 1. the highest level in the original team if there is more than one Pokemon with that level
            // 2. the highest level in the original team - 1 if there is only one Pokemon of that level (keep the Ace of the trainer)
            int upperLevelBound = duplicateHighest ? highest : highest - 1;
            for (int i = 0; i < additional; i++) {
                if (t.getPokemon().size() >= maxPokemon) break;

                // We want to preserve the original last Pokemon because the order is sometimes used to
                // determine the rival's starter
                int secondToLastIndex = t.getPokemon().size() - 1;
                // Insert a random original Pokemon as placeholder and give it a random level
                // between the lowest and upperLevelBound
                TrainerPokemon newPokemon = new TrainerPokemon(originalPokes.get(random.nextInt(originalSize)));
                newPokemon.setLevel(random.nextInt(Math.max(upperLevelBound, lowest) - lowest + 1) + lowest);

                // Clear out the held item because we only want one Pokemon with a mega stone if we're
                // swapping mega evolvables
                newPokemon.setHeldItem(null);
                newPokemon.setIsAddedTeamMember(true);
                t.getPokemon().add(secondToLastIndex, newPokemon);
            }
            // If the forced starter position was the last Pokemon, it's position has to be updated since additional Pokemon
            // were inserted
            if (t.getForceStarterPosition() != -1 && t.getForceStarterPosition() == originalSize - 1) {
                t.setForceStarterPosition(Math.min(t.getForceStarterPosition() + additional, maxPokemon - 1));
            }
        }
        changesMade = true;
    }

    public void randomizeBattleStyle() {
        List<BattleStyle> allowed = setupAllowedBattleStyles();
        boolean extendTeams = settings.get(Settings.Name.BATTLE_STYLE_EXTEND_TEAMS);

        List<Trainer> trainers = romHandler.getTrainers();
        for (Trainer tr : trainers) {
            if (tr.getMultiBattleStatus() == Trainer.MultiBattleStatus.ALWAYS) continue;
            if (tr.shouldNotGetBuffs()) continue;

            pickAndSetBattleMode(allowed, extendTeams, tr);

            if (extendTeams) {
                while (tr.getPokemon().size() < tr.getBattleStyle().getRequiredPokemonCount()) {
                    tr.getPokemon().add(new TrainerPokemon(tr.getPokemon().getFirst()));
                }
            }
        }

        romHandler.makeDoubleBattleModePossible();
        changesMade = true;
    }

    private List<BattleStyle> setupAllowedBattleStyles() {
        List<BattleStyle> allowed = new ArrayList<>();
        if (!(boolean) settings.get(Settings.Name.BATTLE_STYLE_BAN_SINGLE)) {
            allowed.add(BattleStyle.SINGLE_BATTLE);
        }
        if (!(boolean) settings.get(Settings.Name.BATTLE_STYLE_BAN_DOUBLE)) {
            allowed.add(BattleStyle.DOUBLE_BATTLE);
        }
        if (romHandler.generationOfPokemon() == 5 || romHandler.generationOfPokemon() == 6) {
            if (!(boolean) settings.get(Settings.Name.BATTLE_STYLE_BAN_TRIPLE)) {
                allowed.add(BattleStyle.TRIPLE_BATTLE);
            }
            if (!(boolean) settings.get(Settings.Name.BATTLE_STYLE_BAN_ROTATION)) {
                allowed.add(BattleStyle.ROTATION_BATTLE);
            }
        }
        if (allowed.isEmpty()) {
            throw new IllegalStateException("No style is allowed");
        }
        return allowed;
    }

    private void pickAndSetBattleMode(List<BattleStyle> allowed, boolean extendTeams, Trainer tr) {
        BattleStyle chosen;
        if (extendTeams) {
            chosen = allowed.get(random.nextInt(allowed.size()));
        } else {
            chosen = getBattleStyleForNonExtendable(allowed, tr);
        }
        tr.setBattleStyle(chosen);
        tr.setBattleStyleForciblyChanged(true);
    }

    private BattleStyle getBattleStyleForNonExtendable(List<BattleStyle> allowed, Trainer tr) {
        int pokeCount = tr.getPokemon().size();

        BattleStyle chosen;
        List<BattleStyle> allowedForThis = allowed.stream()
                .filter((bs) -> bs.getRequiredPokemonCount() <= pokeCount)
                .toList();
        if (allowedForThis.isEmpty()) {
            if (pokeCount == 1) {
                chosen = BattleStyle.SINGLE_BATTLE;
            } else if (pokeCount == 2) {
                chosen = BattleStyle.DOUBLE_BATTLE;
            } else {
                throw new RuntimeException("Should never get here.");
            }
        } else {
            chosen = allowedForThis.get(random.nextInt(allowedForThis.size()));
        }
        return chosen;
    }

    public void randomizeTrainerHeldItems() {
        boolean giveToBossPokemon = settings.get(Settings.Name.TRAINERS_ADD_HELD_ITEMS_TO_BOSSES);
        boolean giveToImportantPokemon = settings.get(Settings.Name.TRAINERS_ADD_HELD_ITEMS_TO_IMPORTANT);
        boolean giveToRegularPokemon = settings.get(Settings.Name.TRAINERS_ADD_HELD_ITEMS_TO_REGULAR);
        boolean highestLevelOnly = settings.get(Settings.Name.TRAINERS_HELD_ITEMS_ACES_ONLY);

        List<Move> moves = romHandler.getMoves();
        Map<Integer, List<MoveLearnt>> movesets = romHandler.getMovesLearnt();
        List<Trainer> currentTrainers = romHandler.getTrainers();
        for (Trainer t : currentTrainers) {
            if (t.shouldNotGetBuffs()) {
                continue;
            }
            if (!giveToRegularPokemon && (!t.isImportant() && !t.isBoss())) {
                continue;
            }
            if (!giveToImportantPokemon && t.isImportant()) {
                continue;
            }
            if (!giveToBossPokemon && t.isBoss()) {
                continue;
            }
            if (highestLevelOnly) {
                int maxLevel = -1;
                TrainerPokemon highestLevelPoke = null;
                for (TrainerPokemon tp : t.getPokemon()) {
                    if (tp.getLevel() > maxLevel) {
                        highestLevelPoke = tp;
                        maxLevel = tp.getLevel();
                    }
                }
                if (highestLevelPoke == null) {
                    continue; // should never happen - trainer had zero pokes
                }
                int[] moveset = highestLevelPoke.isResetMoves() ?
                        romHandler.getMovesAtLevel(
                                highestLevelPoke.getSpecies(),
                                movesets,
                                highestLevelPoke.getLevel()) :
                        highestLevelPoke.getMoves();
                randomizeHeldItem(highestLevelPoke, settings, moves, moveset);
            } else {
                for (TrainerPokemon tp : t.getPokemon()) {
                    int[] moveset = tp.isResetMoves() ?
                            romHandler.getMovesAtLevel(
                                    tp.getSpecies(),
                                    movesets,
                                    tp.getLevel()) :
                            tp.getMoves();
                    randomizeHeldItem(tp, settings, moves, moveset);
                    if (t.isRequiresUniqueHeldItems()) {
                        while (!t.pokemonHaveUniqueHeldItems()) {
                            randomizeHeldItem(tp, settings, moves, moveset);
                        }
                    }
                }
            }
        }
        changesMade = true;
    }

    private void randomizeHeldItem(TrainerPokemon tp, SettingsManager settings, List<Move> moves, int[] moveset) {
        boolean sensibleItemsOnly = settings.get(Settings.Name.TRAINER_HELD_ITEMS_SENSIBLE_ONLY);
        boolean consumableItemsOnly = settings.get(Settings.Name.TRAINERS_HELD_ITEMS_CONSUMABLE_ONLY);
        boolean swapMegaEvolutions = settings.get(Settings.Name.TRAINERS_SWAP_MEGA_EVOLVABLES);
        if (tp.hasZCrystal()) {
            return; // Don't overwrite existing Z Crystals.
        }
        if (tp.hasMegaStone() && swapMegaEvolutions) {
            return; // Don't overwrite mega stones if another setting handled that.
        }

        List<Item> toChooseFrom;
        if (sensibleItemsOnly) {
            toChooseFrom = romHandler.getSensibleHeldItemsFor(tp, consumableItemsOnly, moves, moveset);
        } else if (consumableItemsOnly) {
            toChooseFrom = new ArrayList<>(romHandler.getAllConsumableHeldItems());
        } else {
            toChooseFrom = new ArrayList<>(romHandler.getAllHeldItems());
        }
        tp.setHeldItem(toChooseFrom.get(random.nextInt(toChooseFrom.size())));
    }

    /**
     * Gives each Trainer Pokemon with a held (non-species-specific) Z-crystal a new random one,
     * based on the types of its moves.
     */
    public void randomUsableZCrystals() {
        List<Item> items = romHandler.getItems();
        List<Trainer> trainers = romHandler.getTrainers();
        for (Trainer tr : trainers) {
            for (TrainerPokemon tp : tr.getPokemon()) {
                if (tp.getHeldItem() != null) {
                    if (Gen7Constants.heldZCrystalsByType.containsValue(tp.getHeldItem().getId())) { // TODO: better check for z crystals
                        int[] pokeMoves = tp.isResetMoves() ?
                                romHandler.getMovesAtLevel(
                                        tp.getSpecies(), romHandler.getMovesLearnt(), tp.getLevel()) :
                                tp.getMoves();
                        pokeMoves = Arrays.stream(pokeMoves).filter(mv -> mv != 0).toArray();
                        int chosenMove = pokeMoves[random.nextInt(pokeMoves.length)];
                        Type chosenMoveType = romHandler.getMoves().get(chosenMove).type;
                        tp.setHeldItem(items.get(Gen7Constants.heldZCrystalsByType.get(chosenMoveType)));
                    }
                }
            }
        }
        // TODO: should this could as "changes made"?
    }

    public void randomShinyTrainerPokemon() {
        for (Trainer tr : romHandler.getTrainers()) {
            for (TrainerPokemon tp : tr.getPokemon()) {
                if (random.nextInt(256) == 0) {
                    tp.setIVs(tp.getIVs() | (1 << 30));
                }
            }
        }
    }

}
