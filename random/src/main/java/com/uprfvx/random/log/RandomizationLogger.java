package com.uprfvx.random.log;

import com.uprfvx.random.SysConstants;
import com.uprfvx.random.Version;
import com.uprfvx.random.random.RandomSource;
import com.uprfvx.random.randomizers.*;
import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.SettingsManager;
import com.uprfvx.random.updaters.*;
import com.uprfvx.romio.constants.Gen3Constants;
import com.uprfvx.romio.constants.Gen5Constants;
import com.uprfvx.romio.constants.Gen6Constants;
import com.uprfvx.romio.constants.Gen7Constants;
import com.uprfvx.romio.gamedata.*;
import com.uprfvx.romio.gamedata.basestats.BaseStats;
import com.uprfvx.romio.gamedata.basestats.Gen1BaseStats;
import com.uprfvx.romio.romhandlers.Gen1RomHandler;
import com.uprfvx.romio.romhandlers.RomHandler;

import java.io.PrintStream;
import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class RandomizationLogger {

    private static final int TM_COMP_COLUMN_COUNT = 5;
    private static final int TYPE_NAME_LEN = 8;

    private final RandomSource randomSource;
    private final SettingsManager settings;
    private final RomHandler romHandler;
    private final ResourceBundle bundle;

    private final List<Integer> originalMTMoves;
    private final List<String> originalTrainerNames;
    private final List<StaticEncounter> originalStatics;
    private final List<TotemPokemon> originalTotems;
    private final List<InGameTrade> originalTrades;
    private final List<String> originalMoveNames;

    // this huge list of shared attributes with GameRandomizer could maybe be shared in a better way?
    private final SpeciesBaseStatUpdater speciesBSUpdater;
    private final MoveUpdater moveUpdater;
    private final TypeEffectivenessUpdater typeEffUpdater;

    private final IntroPokemonRandomizer introPokeRandomizer;
    private final SpeciesBaseStatRandomizer speciesBSRandomizer;
    private final SpeciesTypeRandomizer speciesTypeRandomizer;
    private final SpeciesAbilityRandomizer speciesAbilityRandomizer;
    private final EvolutionRandomizer evoRandomizer;
    private final StarterRandomizer starterRandomizer;
    private final StaticPokemonRandomizer staticPokeRandomizer;
    private final TradeRandomizer tradeRandomizer;
    private final MoveDataRandomizer moveDataRandomizer;
    private final MoveNameRandomizer moveNameRandomizer;
    private final SpeciesMovesetRandomizer speciesMovesetRandomizer;
    private final TrainerPokemonRandomizer trainerPokeRandomizer;
    private final TrainerMovesetRandomizer trainerMovesetRandomizer;
    private final TrainerNameRandomizer trainerNameRandomizer;
    private final WildEncounterRandomizer wildEncounterRandomizer;
    private final EncounterHeldItemRandomizer encHeldItemRandomizer;
    private final TMTutorMoveRandomizer tmtMoveRandomizer;
    private final TMHMTutorCompatibilityRandomizer tmhmtCompRandomizer;
    private final ItemRandomizer itemRandomizer;
    private final TypeEffectivenessRandomizer typeEffRandomizer;
    private final PaletteRandomizer paletteRandomizer;

    private PrintStream log;

    public RandomizationLogger(RandomSource randomSource, SettingsManager settings, RomHandler romHandler,
                               SpeciesBaseStatUpdater speciesBSUpdater, MoveUpdater moveUpdater,
                               TypeEffectivenessUpdater typeEffUpdater, IntroPokemonRandomizer introPokeRandomizer,
                               SpeciesBaseStatRandomizer speciesBSRandomizer, SpeciesTypeRandomizer speciesTypeRandomizer,
                               SpeciesAbilityRandomizer speciesAbilityRandomizer, EvolutionRandomizer evoRandomizer,
                               StarterRandomizer starterRandomizer, StaticPokemonRandomizer staticPokeRandomizer,
                               TradeRandomizer tradeRandomizer, MoveDataRandomizer moveDataRandomizer, MoveNameRandomizer moveNameRandomizer,
                               SpeciesMovesetRandomizer speciesMovesetRandomizer, TrainerPokemonRandomizer trainerPokeRandomizer,
                               TrainerMovesetRandomizer trainerMovesetRandomizer, TrainerNameRandomizer trainerNameRandomizer,
                               WildEncounterRandomizer wildEncounterRandomizer, EncounterHeldItemRandomizer encHeldItemRandomizer,
                               TMTutorMoveRandomizer tmtMoveRandomizer, TMHMTutorCompatibilityRandomizer tmhmtCompRandomizer,
                               ItemRandomizer itemRandomizer, TypeEffectivenessRandomizer typeEffRandomizer,
                               PaletteRandomizer paletteRandomizer) {
        this.randomSource = randomSource;
        this.settings = settings;
        this.romHandler = romHandler;
        this.bundle = ResourceBundle.getBundle("com/uprfvx/random/log/LogBundle");

        this.originalMTMoves = romHandler.getMoveTutorMoves();
        this.originalTrainerNames = getTrainerNames(romHandler.getTrainers());
        this.originalStatics = romHandler.canChangeStaticPokemon() ? romHandler.getStaticPokemon() : null;
        this.originalTotems = romHandler.hasTotemPokemon() ? romHandler.getTotemPokemon() : null;
        this.originalTrades = romHandler.getInGameTrades();
        this.originalMoveNames = getOriginalMoveNames(romHandler.getMoves());

        this.speciesBSUpdater = speciesBSUpdater;
        this.moveUpdater = moveUpdater;
        this.typeEffUpdater = typeEffUpdater;
        this.introPokeRandomizer = introPokeRandomizer;
        this.speciesBSRandomizer = speciesBSRandomizer;
        this.speciesTypeRandomizer = speciesTypeRandomizer;
        this.speciesAbilityRandomizer = speciesAbilityRandomizer;
        this.evoRandomizer = evoRandomizer;
        this.starterRandomizer = starterRandomizer;
        this.staticPokeRandomizer = staticPokeRandomizer;
        this.tradeRandomizer = tradeRandomizer;
        this.moveDataRandomizer = moveDataRandomizer;
        this.moveNameRandomizer = moveNameRandomizer;
        this.speciesMovesetRandomizer = speciesMovesetRandomizer;
        this.trainerPokeRandomizer = trainerPokeRandomizer;
        this.trainerMovesetRandomizer = trainerMovesetRandomizer;
        this.trainerNameRandomizer = trainerNameRandomizer;
        this.wildEncounterRandomizer = wildEncounterRandomizer;
        this.encHeldItemRandomizer = encHeldItemRandomizer;
        this.tmtMoveRandomizer = tmtMoveRandomizer;
        this.tmhmtCompRandomizer = tmhmtCompRandomizer;
        this.itemRandomizer = itemRandomizer;
        this.typeEffRandomizer = typeEffRandomizer;
        this.paletteRandomizer = paletteRandomizer;
    }

    /**
     * Just a shorter alias of {@link ResourceBundle#getString(String) bundle.getString(String)},
     * since we're using that a lot.
     */
    private String getBS(String key) {
        return bundle.getString(key);
    }

    public void logResults(PrintStream log, int checkValue, long startTime) {
        this.log = log;

        logHead();
        logTableOfContents();
        logOverview();
        logSettings(checkValue);
        logOptionalSections();
        logStatistics(startTime);
        logDiagnostics();
    }

    private void printSectionTitle(String bundleSectionID) {
        log.printf(getBS("Log.sectionTitle"),
                getBS("Log." + bundleSectionID + ".title"),
                getBS("Log." + bundleSectionID + ".shortcut"));
    }

    private void printSectionSeparator() {
        log.printf(getBS("Log.sectionSeparator"));
    }

    private void logHead() {
        log.printf(getBS("Log.logo"), Version.LATEST.name);
        log.printf(getBS("Log.title"));
        String gameName = romHandler.getROMName();
        if (romHandler.hasGameUpdateLoaded()) {
            gameName = gameName + " (" + romHandler.getGameUpdateVersion() + ")";
        }
        log.printf(getBS("Log.baseGame"), gameName);
        log.printf(getBS("Log.version"), Version.LATEST.branchName, Version.LATEST.name);
        log.printf(getBS("Log.seed"), randomSource.getSeed());
        log.println();
        log.printf(getBS("Log.problems"));
        log.println();
        log.printf(getBS("Log.wikiLink"), SysConstants.WIKI_URL);
        log.printf(getBS("Log.githubIssuesLink"), SysConstants.ISSUES_URL);
        printSectionSeparator();
    }

    private void logTableOfContents() {
        printSectionTitle("toc");
        log.printf(getBS("Log.toc.instruction"));
        printContentsRow("toc");
        printContentsRow("overview");
        printContentsRow("settings");
        printOptionalContentsRows();
        printContentsRow("stat");
        printContentsRow("dg");
        printSectionSeparator();
    }

    private void printContentsRow(String bundleSectionID) {
        String title = getBS("Log." + bundleSectionID + ".title");
        String shortcut = getBS("Log." + bundleSectionID + ".shortcut");
        printContentsRow(title, shortcut);
    }

    private void printContentsRow(String title, String shortcut) {
        log.print(" " + title);
        log.print(new String(new char[49 - title.length()]).replace('\0', '-'));
        log.println("{" + shortcut + "}");
    }

    private void printOptionalContentsRows() {
        log.println();
        if (shouldLogBaseStatUpdates())
            printContentsRow("bsu");
        if (shouldLogSpeciesTraits())
            printContentsRow("psta");
        if (shouldLogEvolutions())
            printContentsRow("pe");
        if (shouldLogEvolutionImprovements())
            printContentsRow("pei");
        if (shouldLogBaseStatUpdates() || shouldLogSpeciesTraits() || shouldLogEvolutions()
                || shouldLogEvolutionImprovements())
            log.println();
        if (shouldLogStarters())
            printContentsRow("sp");
        if (shouldLogStaticPokemon())
            printContentsRow("stp");
        if (shouldLogInGameTrades())
            printContentsRow("igt");
        if (shouldLogStarters() || shouldLogStaticPokemon() || shouldLogInGameTrades())
            log.println();
        if (shouldLogMoveUpdates())
            printContentsRow("mu");
        if (shouldLogMoveData())
            printContentsRow("md");
        if (shouldLogMovesets())
            printContentsRow("pms");
        if (shouldLogMoveUpdates() || shouldLogMoveData() || shouldLogMovesets())
            log.println();
        if (shouldLogTrainers()) {
            printContentsRow("lvlc");
            printContentsRow("tp");
        }
        if (shouldLogTotemPokemon())
            printContentsRow("totp");
        if (shouldLogTrainers() || shouldLogTotemPokemon())
            log.println();
        if (shouldLogWildPokemon()) {
            printContentsRow("wp");
            log.println();
        }
        if (shouldLogTMMoves())
            printContentsRow("tm");
        if (shouldLogTMHMCompatibility())
            printContentsRow("tmc");
        if (shouldLogMoveTutorMoves())
            printContentsRow("mt");
        if (shouldLogMoveTutorCompatibility())
            printContentsRow("mtc");
        if (shouldLogTMMoves() || shouldLogTMHMCompatibility()
                || shouldLogMoveTutorMoves() || shouldLogMoveTutorCompatibility())
            log.println();
        if (shouldLogShopItems())
            printContentsRow("sh");
        if (shouldLogPickupItems())
            printContentsRow("pu");
        if (shouldLogShopItems() || shouldLogPickupItems())
            log.println();
        if (shouldLogTypeEffectivenessUpdates())
            printContentsRow("teu");
        if (shouldLogTypeEffectiveness())
            printContentsRow("te");
        if (shouldLogTypeEffectivenessUpdates() || shouldLogTypeEffectiveness())
            log.println();
    }

    private void logOverview() {
        printSectionTitle("overview");
        // TODO: do we want any info of the "general" options?
        // The overview lines intentionally (mostly) map to panels in the GUI, or vice versa.
        // It is good if their strings match.
        logOverviewLine(getBS("Log.overview.speciesStats"),
                speciesBSRandomizer.isChangesMade() || speciesBSUpdater.isUpdated(), true);
        logOverviewLine(getBS("Log.overview.speciesTypes"), speciesTypeRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.speciesAbilities"), speciesAbilityRandomizer.isChangesMade(),
                romHandler.abilitiesPerSpecies() != 0);
        logOverviewLine(getBS("Log.overview.speciesEvolutions"), evoRandomizer.isChangesMade()
                || shouldLogEvolutionImprovements(), true);
        logOverviewLine(getBS("Log.overview.starters"), starterRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.trades"), tradeRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.moveTraits"),
                moveDataRandomizer.isChangesMade() || moveUpdater.isUpdated() || moveNameRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.movesets"), speciesMovesetRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.trainers"), trainerPokeRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.trainerMovesets"), trainerMovesetRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.trainerNames"), trainerNameRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.totems"), staticPokeRandomizer.isTotemChangesMade(),
                romHandler.hasTotemPokemon());
        logOverviewLine(getBS("Log.overview.randomWild"), wildEncounterRandomizer.isChangesMade(), true);
        logOverviewLine(getBS("Log.overview.statics"), staticPokeRandomizer.isStaticChangesMade(),
                romHandler.canChangeStaticPokemon());
        logOverviewLine(getBS("Log.overview.tmMoves"), tmtMoveRandomizer.isTMChangesMade(), true);
        logOverviewLine(getBS("Log.overview.tmCompatibility"), tmhmtCompRandomizer.isTMHMChangesMade(), true);
        logOverviewLine(getBS("Log.overview.tutorMoves"), tmtMoveRandomizer.isTutorChangesMade(),
                romHandler.hasMoveTutors());
        logOverviewLine(getBS("Log.overview.tutorCompatibility"), tmhmtCompRandomizer.isTutorChangesMade(),
                romHandler.hasMoveTutors());
        // field items aren't logged properly, but still important to show *whether* they were randomized
        logOverviewLine(getBS("Log.overview.fieldItems"), itemRandomizer.isFieldChangesMade(), true);
        logOverviewLine(getBS("Log.overview.shopItems"), itemRandomizer.isShopChangesMade(),
                romHandler.hasShopSupport());
        logOverviewLine(getBS("Log.overview.pickupItems"), itemRandomizer.isPickupChangesMade(),
                romHandler.abilitiesPerSpecies() != 0);
        logOverviewLine(getBS("Log.overview.typeEffectiveness"),
                typeEffRandomizer.isChangesMade() || typeEffUpdater.isUpdated(),
                romHandler.hasTypeEffectivenessSupport());
        logOverviewLine(getBS("Log.overview.speciesPalettes"), paletteRandomizer != null && paletteRandomizer.isChangesMade(),
                romHandler.hasPokemonPaletteSupport());
        log.println();

        if (introPokeRandomizer.isChangesMade()) {
            log.printf(getBS("Log.overview.introPokemon"), introPokeRandomizer.getIntroSpecies().getFullName());
        }
        printSectionSeparator();
    }

    private void logOverviewLine(String line, boolean changed, boolean relevant) {
        if (relevant) {
            log.print(line + ": ");
            log.println(changed ?
                    getBS("Log.overview.changed") :
                    getBS("Log.overview.unchanged"));
        }
    }

    private void logSettings(int checkValue) {
        printSectionTitle("settings");
        // redundant print of seed, to guarantee the log file can be read as a preset file
        // even if the bundle is changed/translated
        log.println(SysConstants.SEED_IDENTIFIER + randomSource.getSeed());
        log.println(SysConstants.CHECK_VALUE_IDENTIFIER + checkValue);
        log.print(settings);
        printSectionSeparator();
    }

    private void logStatistics(long startTime) {
        printSectionTitle("stat");
        log.printf(getBS("Log.stat.time"), System.currentTimeMillis() - startTime);
        log.printf(getBS("Log.stat.callsNonCosmetic"), randomSource.callsSinceSeedNonCosmetic());
        log.printf(getBS("Log.stat.callsCosmetic"), randomSource.callsSinceSeedCosmetic());
        log.printf(getBS("Log.stat.callsTotal"), randomSource.callsSinceSeed());
        printSectionSeparator();
    }

    private void logDiagnostics() {
        printSectionTitle("dg");
        if (!romHandler.isRomValid(null)) {
            log.printf(getBS("Log.dg.invalidRomLoaded"));
        }
        romHandler.printRomDiagnostics(log);
    }

    /**
     * The meat of the logging; logs all sections about the randomization results themselves,
     * other than the overview. They are optional because e.g. the Trainer Pokémon section
     * won't show up if they weren't randomized.
     */
    private void logOptionalSections() {
        if (shouldLogBaseStatUpdates())
            logBaseStatsUpdates();
        if (shouldLogSpeciesTraits())
            logSpeciesTraits();
        if (shouldLogEvolutions())
            logEvolutions();
        if (shouldLogEvolutionImprovements())
            logEvolutionImprovements();

        if (shouldLogStarters())
            logStarters();
        if (shouldLogStaticPokemon())
            logStaticPokemon(originalStatics);
        if (shouldLogInGameTrades())
            logInGameTrades(originalTrades);

        if (shouldLogMoveUpdates())
            logMoveUpdates();
        if (shouldLogMoveData())
            logMoveData(originalMoveNames);
        if (shouldLogMovesets())
            logMovesets();
        if (shouldLogTrainers()) {
            logTrainersLevelCaps();
            logTrainers(originalTrainerNames);
        }
        if (shouldLogTotemPokemon())
            logTotemPokemon(originalTotems);

        if (shouldLogWildPokemon())
            logWildPokemon();

        if (shouldLogTMMoves())
            logTMMoves();
        if (shouldLogTMHMCompatibility())
            logTMHMCompatibility();
        if (shouldLogMoveTutorMoves())
            logMoveTutorMoves(originalMTMoves);
        if (shouldLogMoveTutorCompatibility())
            logMoveTutorCompatibility();

        // TODO: log field items
        if (shouldLogShopItems())
            logShopItems();
        if (shouldLogPickupItems())
            logPickupItems();

        if (shouldLogTypeEffectivenessUpdates())
            logTypeEffectivenessUpdates();
        if (shouldLogTypeEffectiveness())
            logTypeEffectiveness();
    }

    private boolean shouldLogTypeEffectiveness() {
        return typeEffUpdater.isUpdated() || typeEffRandomizer.isChangesMade();
    }

    private void logTypeEffectiveness() {
        printSectionTitle("te");

        String[] effSymbols = getBS("Log.te.effectivenessSymbols").split(",");
        String[] effNames = getBS("Log.te.effectivenessNames").split(",");

        log.print(romHandler.getTypeTable().toBigString(effSymbols));
        log.printf(getBS("Log.te.orientation"));
        log.printf(getBS("Log.te.legend"), effSymbols[2], effNames[2]);
        log.printf(getBS("Log.te.legend"), effSymbols[3], effNames[3]);
        log.printf(getBS("Log.te.legend"), effSymbols[1], effNames[1]);
        log.printf(getBS("Log.te.legend"), effSymbols[0], effNames[0]);

        printSectionSeparator();
    }

    private boolean shouldLogEvolutions() {
        return evoRandomizer.isChangesMade();
    }

    private void logEvolutions() {
        printSectionTitle("pe");
        List<Species> allSpecies = romHandler.getSpeciesInclFormes();
        int nameLen = getMaxSpeciesNameLength(allSpecies);

        // Table head
        log.printf("%-" + nameLen + "s|%-" + nameLen + "s|%s%n",
                getBS("Log.pe.from"), getBS("Log.pe.to"), getBS("Log.pe.method"));

        // Table body
        for (Species pk : allSpecies) {
            if (pk == null || pk.isEssentiallyCosmetic() || pk.getEvolutionsFrom().isEmpty()) {
                continue;
            }

            for (int i = 0; i < pk.getEvolutionsFrom().size(); i++) {
                Evolution evo = pk.getEvolutionsFrom().get(i);
                if (evo.getType() == EvolutionType.NONE) continue;

                String from = i == 0 ? pk.getFullName() : "";
                String to = evo.getTo().getFullName();
                String method = evolutionMethodToString(evo);
                log.printf("%-" + nameLen + "s|%-" + nameLen + "s|%s%n",
                        from, to, method);
            }

        }
        printSectionSeparator();
    }

    private boolean shouldLogEvolutionImprovements() {
        return !romHandler.getPreImprovedEvolutions().isEmpty();
    }

    private void logEvolutionImprovements() {
        printSectionTitle("pei");

        log.printf(getBS("Log.pei.listHead"));
        if (settings.get(Settings.Name.SPECIES_EVOLUTIONS_MAKE_POSSIBLE)) {
            log.printf(getBS("Log.pei.listImpossible"));
        }
        if (settings.get(Settings.Name.SPECIES_EVOLUTIONS_MAKE_EASIER)) {
            log.printf(getBS("Log.pei.listEasier"));
        }
        if (settings.get(Settings.Name.SPECIES_EVOLUTIONS_REMOVE_TIME_BASED)) {
            log.printf(getBS("Log.pei.listTimeBased"));
        }
        log.println();
        if ((boolean) settings.get(Settings.Name.SPECIES_EVOLUTIONS_MAKE_EASIER)
                && romHandler.generationOfPokemon() != 1) {
            log.printf(getBS("Log.pei.happiness"));
        }
        log.println();

        TextTable table = new TextTable(4);
        table.addRow(Arrays.asList(
                getBS("Log.pe.from"), getBS("Log.pe.to"),
                getBS("Log.pei.oldMethod"), getBS("Log.pei.newMethod")
        ));

        // rather hefty code, for filling these table rows
        // Assumes improvements only adds Evolutions and/or Species (forms) to evolve into;
        // i.e. oldFoo.size() < newFoo.size().
        for (Map.Entry<Species, List<Evolution>> entry : romHandler.getPreImprovedEvolutions().entrySet()) {
            table.addCell(0, entry.getKey().getFullName());

            Map<Species, List<Evolution>> oldByTo = new HashMap<>();
            for (Evolution oldEvo : entry.getValue()) {
                oldByTo.putIfAbsent(oldEvo.getTo(), new ArrayList<>());
                oldByTo.get(oldEvo.getTo()).add(oldEvo);
            }
            Map<Species, List<Evolution>> newByTo = new HashMap<>();
            for (Evolution newEvo : entry.getKey().getEvolutionsFrom()) {
                newByTo.putIfAbsent(newEvo.getTo(), new ArrayList<>());
                newByTo.get(newEvo.getTo()).add(newEvo);
            }

            for (Map.Entry<Species, List<Evolution>> toEntry : newByTo.entrySet()) {
                table.addCell(1, toEntry.getKey().getFullName());

                List<Evolution> oldEvos = oldByTo.getOrDefault(toEntry.getKey(), Collections.emptyList());
                if (oldEvos.isEmpty()) {
                    table.addCell(2, "None");
                }
                List<Evolution> newEvos = toEntry.getValue();
                for (int i = 0; i < newEvos.size(); i++) {
                    table.addCell(3, evolutionMethodToString(newEvos.get(i)));
                    if (i < oldEvos.size()) {
                        table.addCell(2, evolutionMethodToString(oldEvos.get(i)));
                    }
                }
                table.evenOut();
            }
            table.evenOut();
        }

        log.print(table);

        printSectionSeparator();
    }

    private String evolutionMethodToString(Evolution evo) {
        StringBuilder sb = new StringBuilder();

        String evoTypeStr = getBS("Log.pe." + evo.getType());

        if (evo.getType().usesItem()) {
            String itemName = romHandler.getItems().get(evo.getExtraInfo()).getName();
            evoTypeStr = String.format(evoTypeStr, itemName);
        } else if (evo.getType().usesMove()) {
            String moveName = romHandler.getMoves().get(evo.getExtraInfo()).name;
            evoTypeStr = String.format(evoTypeStr, moveName);
        } else if (evo.getType().usesSpecies()) {
            String speciesName = romHandler.getSpecies().get(evo.getExtraInfo()).getFullName();
            evoTypeStr = String.format(evoTypeStr, speciesName);
        } else if (evo.getType().usesLocation()) {
            List<String> locationNames = romHandler.getLocationNamesForEvolution(evo.getType());
            if (locationNames.isEmpty()) {
                locationNames = Collections.singletonList(getBS("Log.pe.nowhere"));
            }
            evoTypeStr = String.format(evoTypeStr, String.join(getBS("Log.pe.separator"), locationNames));
        }

        sb.append(evoTypeStr);
        if (evo.getType().usesLevelThreshold()) {
            sb.append(String.format(getBS("Log.pe.usesLevelThreshold"), evo.getExtraInfo()));
        } else {
            // For usesLevelThreshold, extraInfo == estimatedEvoLvl, hence only print this info when it is supplementary
            sb.append(String.format(getBS("Log.pe.useEstimatedEvoLvl"), evo.getEstimatedEvoLvl()));
        }

        return sb.toString();
    }

    private boolean shouldLogSpeciesTraits() {
        return (speciesBSUpdater.isUpdated() || speciesBSRandomizer.isChangesMade()
                || speciesTypeRandomizer.isChangesMade() || speciesAbilityRandomizer.isChangesMade()
                || encHeldItemRandomizer.isChangesMade());
    }

    private void logSpeciesTraits() {
        // Log base stats, types, abilities, and wild held items
        printSectionTitle("psta");

        List<Species> allSpecies = new LinkedList<>();
        List<Species> allBaseFormes = romHandler.getSpecies();
        for (Species baseForme : allBaseFormes) {
            if (baseForme == null) continue;
            allSpecies.add(baseForme);
            baseForme.getAltFormes().stream().sorted().forEach(allSpecies::add);
        }

        int numLen = Integer.toString(allSpecies.size()).length();
        int nameLen = getMaxSpeciesNameLength(allSpecies);
        int typeLen = TYPE_NAME_LEN * 2 + 1; // two types and a '/' between
        int abilityLen = getAbilityNameLength();

        // Table head
        log.printf("%" + numLen + "s", getBS("Log.psta.num"));
        log.printf("|%-" + nameLen + "s", getBS("Log.psta.name"));
        log.printf("|%-" + typeLen + "s", getBS("Log.psta.type"));
        log.printf("|%4s", getBS("Log.psta.bst"));
        if (romHandler.generationOfPokemon() == 1) {
            log.printf("|%4s|%4s|%4s|%4s|%4s",
                    getBS("Log.psta.hp"), getBS("Log.psta.attack"),
                    getBS("Log.psta.defense"), getBS("Log.psta.speed"),
                    getBS("Log.psta.special"));
        } else {
            log.printf("|%4s|%4s|%4s|%4s|%4s|%4s",
                    getBS("Log.psta.hp"), getBS("Log.psta.attack"),
                    getBS("Log.psta.defense"), getBS("Log.psta.spatk"),
                    getBS("Log.psta.spdef"), getBS("Log.psta.speed"));
        }
        for (int i = 0; i < romHandler.abilitiesPerSpecies(); i++) {
            log.printf("|%-" + abilityLen + "s", getBS("Log.psta.ability" + (i + 1)));
        }
        if (romHandler.generationOfPokemon() != 1) {// i.e. wild pokes have held items
            log.print("|" + getBS("Log.psta.item"));
        }
        log.println();

        // Rows for each species
        for (Species pk : allSpecies) {
            if (pk == null || pk.isEssentiallyCosmetic()) {
                continue;
            }

            if (pk.isBaseForme()) {
                log.printf("%" + numLen + "d", pk.getBaseNumber());
            } else {
                log.printf("%" + numLen + "s", "");
            }
            log.printf("|%-" + nameLen + "s", pk.getFullName());
            log.printf("|%-" + typeLen + "s",
                    pk.getPrimaryType(false)
                            + (pk.hasSecondaryType(false) ? "/" + pk.getSecondaryType(false) : ""));
            log.printf("|%4d", pk.getBST(false));
            if (romHandler.generationOfPokemon() == 1) {
                Gen1BaseStats bs = (Gen1BaseStats) pk.getBaseStats();
                log.printf("|%4d|%4d|%4d|%4d|%4d",
                        bs.getHp(), bs.getAttack(),
                        bs.getDefense(), bs.getSpeed(),
                        bs.getSpecial());
            } else {
                BaseStats bs = pk.getBaseStats();
                log.printf("|%4s|%4s|%4s|%4s|%4s|%4s",
                        bs.getHp(), bs.getAttack(),
                        bs.getDefense(), bs.getSpatk(),
                        bs.getSpdef(), bs.getSpeed());
            }
            if (romHandler.abilitiesPerSpecies() >= 1) {
                log.printf("|%-" + abilityLen + "s", romHandler.abilityName(pk.getAbility1()));
            }
            if (romHandler.abilitiesPerSpecies() >= 2) {
                log.printf("|%-" + abilityLen + "s",
                        pk.getAbility2() == pk.getAbility1() ? "--" : romHandler.abilityName(pk.getAbility2()));
            }
            if (romHandler.abilitiesPerSpecies() >= 3) {
                log.printf("|%-" + abilityLen + "s",
                        pk.getAbility3() == pk.getAbility1() ? "--" : romHandler.abilityName(pk.getAbility3()));
            }
            if (romHandler.generationOfPokemon() != 1) {// i.e. wild pokes have held items
                log.print("|");
                List<String> itemStrings = new ArrayList<>();
                if (pk.getGuaranteedHeldItem() != null) {
                    itemStrings.add(pk.getGuaranteedHeldItem().getName() + getBS("Log.psta.itemGuaranteed"));
                } else {
                    if (pk.getCommonHeldItem() != null) {
                        itemStrings.add(pk.getCommonHeldItem().getName() + getBS("Log.psta.itemCommon"));
                    }
                    if (pk.getRareHeldItem() != null) {
                        itemStrings.add(pk.getRareHeldItem().getName() + getBS("Log.psta.itemRare"));
                    }
                    if (pk.getDarkGrassHeldItem() != null) {
                        itemStrings.add(pk.getDarkGrassHeldItem().getName() + getBS("Log.psta.itemDarkGrass"));
                    }
                }
                log.print(String.join(", ", itemStrings));
            }
            log.println();
        }

        printSectionSeparator();
    }

    private int getMaxSpeciesNameLength(Collection<Species> allSpecies) {
        return allSpecies.stream()
                .filter(Objects::nonNull)
                .map(Species::getFullName).map(String::length)
                .max(Integer::compareTo)
                .orElseThrow(RuntimeException::new); // should not happen
    }

    private int getAbilityNameLength() {
        int max = 0;
        for (int i = 0; i < romHandler.highestAbilityIndex(); i++) {
            max = Math.max(max, romHandler.abilityName(i).length());
        }
        return max;
    }

    private boolean shouldLogStarters() {
        return starterRandomizer.isChangesMade();
    }

    private void logStarters() {
        printSectionTitle("sp");
        Settings.StartersMod startersMod = settings.get(Settings.Name.RANDOMIZE_STARTERS);
        String mode = switch (startersMod) {
            case UNCHANGED -> getBS("Log.sp.unchanged"); // should never happen
            case CUSTOM -> getBS("Log.sp.custom");
            case RANDOM -> getBS("Log.sp.random");
        };
        log.printf(getBS("Log.sp.mode"), mode);

        List<Species> starters = romHandler.getStarters();
        List<Item> heldItems = romHandler.getStarterHeldItems();

        for (int i = 0; i < starters.size(); i++) {
            if (heldItems.size() == 1 && heldItems.getFirst() != null) {
                log.printf(getBS("Log.sp.setWithItem"), i + 1, starters.get(i).getFullName(),
                        heldItems.getFirst().getName());
            } else if (heldItems.size() == starters.size() && heldItems.get(i) != null) {
                log.printf(getBS("Log.sp.setWithItem"), i + 1, starters.get(i).getFullName(),
                        heldItems.get(i).getName());
            } else {
                log.printf(getBS("Log.sp.setNoItem"), i + 1, starters.get(i).getFullName());
            }
            if (!heldItems.isEmpty() && heldItems.size() != 1 && heldItems.size() != starters.size()) {
                log.println("Something went weird with the held items. Please report this as a GitHub issue.");
            }
        }
        printSectionSeparator();
    }

    private boolean shouldLogMoveData() {
        return (moveDataRandomizer.isChangesMade() || moveUpdater.isUpdated() || moveNameRandomizer.isChangesMade());
    }

    private void logMoveData(List<String> originalMoveNames) {
        printSectionTitle("md");

        boolean namesChanged = moveNameRandomizer.isChangesMade();

        List<String> head = new ArrayList<>(Arrays.asList(
                getBS("Log.md.num"), getBS("Log.md.name")
        ));
        int columns = 6;
        if (namesChanged) {
            head.add(1, getBS("Log.md.oldName"));
            columns++;
        }
        head.addAll(Arrays.asList(
                getBS("Log.md.type"),
                getBS("Log.md.power"), getBS("Log.md.accuracy"), getBS("Log.md.pp")
        ));
        if (romHandler.hasPhysicalSpecialSplit()) {
            columns++;
            head.add(getBS("Log.md.category"));
        }
        TextTable table = new TextTable(columns);
        table.addRow(head);

        for (int i = 0; i < romHandler.getMoves().size(); i++) {
            Move mv = romHandler.getMoves().get(i);
            if (mv == null) continue;
            List<String> row = new ArrayList<>();
            row.add(mv.internalId + "");
            if (namesChanged) {
                String oldName = originalMoveNames.get(i);
                row.add(oldName != null ? oldName : "???");
            }
            row.add(mv.name);
            row.add((mv.type == null) ? "???" : mv.type.toString());
            row.add(mv.power + "");
            row.add((int) mv.hitratio + "%");
            row.add(mv.pp + "");
            if (romHandler.hasPhysicalSpecialSplit()) {
                row.add(mv.category.toString());
            }
            table.addRow(row);
        }

        log.print(table);
        printSectionSeparator();
    }

    private boolean shouldLogMovesets() {
        Settings.MovesetsMod mod = settings.get(Settings.Name.RANDOMIZE_SPECIES_MOVESETS);
        return speciesMovesetRandomizer.isChangesMade() || mod == Settings.MovesetsMod.METRONOME_ONLY;
    }

    private void logMovesets() {
        printSectionTitle("pms");
        Settings.MovesetsMod mod = settings.get(Settings.Name.RANDOMIZE_SPECIES_MOVESETS);
        if (mod == Settings.MovesetsMod.METRONOME_ONLY) {
            log.println("Metronome only mode - every Pokémon learns only Metronome.");
            printSectionSeparator();
            return;
        }

        Map<Integer, List<MoveLearnt>> moveData = romHandler.getMovesLearnt();
        Map<Integer, List<Integer>> eggMoves = romHandler.getEggMoves();
        List<Move> moves = romHandler.getMoves();
        for (Species pk : romHandler.getSpeciesInclFormes()) {
            if (pk == null || pk.isEssentiallyCosmetic()) {
                continue;
            }

            log.printf(String.format("%03d %s -> ", pk.getBaseNumber(), pk.getFullName()));

            SpeciesSet evos = pk.getEvolvedSpecies(false);
            if (evos.isEmpty()) {
                log.println(" (no evolution)");
            } else {
                log.println(evos.stream().sorted().map(Species::getFullName).collect(Collectors.joining(", ")));
            }

            if (romHandler instanceof Gen1RomHandler) {
                Gen1BaseStats bs = (Gen1BaseStats) pk.getBaseStats();
                log.printf("  HP| ATK| DEF| SPD|SPEC %n%4d|%4d|%4d|%4d|%4d %n",
                        bs.getHp(), bs.getAttack(), bs.getDefense(), bs.getSpeed(), bs.getSpecial());
            } else {
                BaseStats bs = pk.getBaseStats();
                log.printf("  HP| ATK| DEF|SATK|SDEF| SPD %n%4d|%4d|%4d|%4d|%4d|%4d %n",
                        bs.getHp(), bs.getAttack(), bs.getDefense(), bs.getSpatk(), bs.getSpdef(), bs.getSpeed());
            }

            List<MoveLearnt> data = moveData.get(pk.getNumber());
            for (MoveLearnt ml : data) {
                try {
                    if (ml.level == 0) {
                        log.print("Learnt upon evolution: ");
                    } else {
                        log.printf("Level %-2d: ", ml.level);
                    }
                    log.println(formatMovesetMove(moves.get(ml.move), pk));
                } catch (NullPointerException ex) {
                    log.printf("invalid move at level %-2d %n", ml.level);
                }
            }
            List<Integer> eggMove = eggMoves.get(pk.getNumber());
            if (eggMove != null && !eggMove.isEmpty()) {
                log.println("Egg Moves:");
                for (Integer move : eggMove) {
                    log.println(" - " + formatMovesetMove(moves.get(move), pk));
                }
            }
            log.println();
        }
        printSectionSeparator();
    }

    private String formatMovesetMove(Move mv, Species learner) {
        StringBuilder sb = new StringBuilder();
        int maxMoveNameLength = romHandler.getMaxMoveNameLength();
        sb.append(String.format("%-" + maxMoveNameLength + "s| %-8s | %-8s | POW=%3s | PP=%2d | ACC=%3.0f%%",
                mv.name, mv.type, mv.category,
                mv.category == MoveCategory.STATUS ? "--" : String.format("%3d", mv.power),
                mv.pp, mv.hitratio));
        if (mv.category != MoveCategory.STATUS && learner.hasType(mv.type, false)) {
            sb.append(" (STAB)");
        }
        return sb.toString();
    }

    private boolean shouldLogTMMoves() {
        Settings.MovesetsMod movesetsMod = settings.get(Settings.Name.RANDOMIZE_SPECIES_MOVESETS);
        return tmtMoveRandomizer.isTMChangesMade() || movesetsMod == Settings.MovesetsMod.METRONOME_ONLY;
    }

    private void logTMMoves() {
        printSectionTitle("tm");

        Settings.MovesetsMod movesetsMod = settings.get(Settings.Name.RANDOMIZE_SPECIES_MOVESETS);
        if (movesetsMod == Settings.MovesetsMod.METRONOME_ONLY) {
            log.printf(getBS("Log.tm.metronomeMode"));
        } else {
            List<Integer> tmMoves = romHandler.getTMMoves();
            List<Move> moves = romHandler.getMoves();
            for (int i = 0; i < tmMoves.size(); i++) {
                log.printf("TM%02d %s%n", i + 1, moves.get(tmMoves.get(i)).name);
            }
        }
        printSectionSeparator();
    }

    private boolean shouldLogTMHMCompatibility() {
        return tmhmtCompRandomizer.isTMHMChangesMade();
    }

    private void logTMHMCompatibility() {
        printSectionTitle("tmc");
        if (settings.get(Settings.Name.TMS_FULL_HM_COMPATIBILITY)) {
            log.printf(getBS("Log.tmc.fullHM"));
        }
        Settings.TMsHMsCompatibilityMod mod = settings.get(Settings.Name.RANDOMIZE_TM_AND_HM_COMPATIBILITY);
        if (mod == Settings.TMsHMsCompatibilityMod.FULL) {
            log.printf(getBS("Log.tmc.full"));
        } else if (mod != Settings.TMsHMsCompatibilityMod.UNCHANGED) {
            Map<Species, boolean[]> compat = romHandler.getTMHMCompatibility();
            List<Move> tmHMs = getTMHMs();

            logCompatibility(compat, tmHMs, getBS("Log.tmc.byTMHM"), this::getCompTMHMName);
        }

        printSectionSeparator();
    }

    private List<Move> getTMHMs() {
        List<Move> moveData = romHandler.getMoves();
        List<Move> tmHMs = romHandler.getTMMoves()
                .stream().map(moveData::get)
                .collect(Collectors.toList());
        if (!(boolean) settings.get(Settings.Name.TMS_FULL_HM_COMPATIBILITY)) {
            romHandler.getHMMoves()
                    .stream().map(moveData::get)
                    .forEach(tmHMs::add);
        }
        return tmHMs;
    }

    private void logCompatibility(Map<Species, boolean[]> compat, List<Move> moves,
                                  String byMoveString, BiFunction<Integer, List<Move>, String> compMoveNameFun) {
        logCompatibilityBySpecies(compat, moves, compMoveNameFun);
        log.println();
        logCompatibilityByMove(compat, moves, byMoveString, compMoveNameFun);
    }

    private void logCompatibilityBySpecies(Map<Species, boolean[]> compat, List<Move> moves,
                                           BiFunction<Integer, List<Move>, String> compMoveNameFun) {
        log.printf(getBS("Log.tmc.bySpecies"));
        for (Map.Entry<Species, boolean[]> entry : compat.entrySet()) {

            log.println(getCompSpeciesName(entry.getKey()));

            int[] compatibleMoveIDs = IntStream.range(0, moves.size()).filter(i -> entry.getValue()[i + 1]).toArray();
            int columnCount = Math.min(compatibleMoveIDs.length, TM_COMP_COLUMN_COUNT);

            TextTable bySpeciesTable = new TextTable(columnCount, " | ");
            int j = 0;
            for (int compID : compatibleMoveIDs) {
                bySpeciesTable.addCell(j, compMoveNameFun.apply(compID, moves));
                j++;
                if (j == TM_COMP_COLUMN_COUNT) {
                    j = 0;
                }
            }
            bySpeciesTable.evenOut();
            log.println(bySpeciesTable);
        }
    }

    private void logCompatibilityByMove(Map<Species, boolean[]> compat, List<Move> moves,
                                        String byMoveString, BiFunction<Integer, List<Move>, String> compMoveNameFun) {
        log.printf(byMoveString);
        for (int i = 0; i < moves.size(); i++) {

            log.println(compMoveNameFun.apply(i, moves));

            int finalI = i;
            List<Species> compatibleSpecies = compat.entrySet().stream()
                    .filter(entry -> entry.getValue()[finalI + 1]).map(Map.Entry::getKey)
                    .sorted().toList();
            int columnCount = Math.min(compatibleSpecies.size(), TM_COMP_COLUMN_COUNT);

            TextTable byMoveTable = new TextTable(columnCount, " | ");
            int j = 0;
            for (Species comp : compatibleSpecies) {
                String speciesName = getCompSpeciesName(comp);
                byMoveTable.addCell(j, speciesName);
                j++;
                if (j == TM_COMP_COLUMN_COUNT) {
                    j = 0;
                }
            }
            byMoveTable.evenOut();
            log.println(byMoveTable);
        }
    }

    private String getCompSpeciesName(Species pk) {
        return String.format("#%03d %s", pk.getBaseNumber(), pk.getFullName());
    }

    private String getCompTMHMName(int i, List<Move> tmHMs) {
        int tmCount = romHandler.getTMCount();
        if (i < tmCount) {
            return String.format(getBS("Log.tmc.tm"), i + 1, tmHMs.get(i).name);
        } else {
            return String.format(getBS("Log.tmc.hm"), i + 1 - tmCount, tmHMs.get(i).name);
        }
    }

    private String getCompTutorMoveName(int i, List<Move> tutorMoves) {
        return tutorMoves.get(i).name;
    }

    private boolean shouldLogMoveTutorMoves() {
        Settings.MovesetsMod movesetsMod = settings.get(Settings.Name.RANDOMIZE_SPECIES_MOVESETS);
        return romHandler.hasMoveTutors() && (tmtMoveRandomizer.isTutorChangesMade() ||
                movesetsMod == Settings.MovesetsMod.METRONOME_ONLY);
    }

    private void logMoveTutorMoves(List<Integer> oldMtMoves) {
        printSectionTitle("mt");

        Settings.MovesetsMod movesetsMod = settings.get(Settings.Name.RANDOMIZE_SPECIES_MOVESETS);
        if (movesetsMod == Settings.MovesetsMod.METRONOME_ONLY) {
            log.printf(getBS("Log.mt.metronomeMode"));
        } else {
            List<Integer> newMtMoves = romHandler.getMoveTutorMoves();
            List<Move> moves = romHandler.getMoves();
            for (int i = 0; i < newMtMoves.size(); i++) {
                log.printf("%-10s -> %-10s%n", moves.get(oldMtMoves.get(i)).name,
                        moves.get(newMtMoves.get(i)).name);
            }
        }
        printSectionSeparator();
    }

    private boolean shouldLogMoveTutorCompatibility() {
        return romHandler.hasMoveTutors() && tmhmtCompRandomizer.isTutorChangesMade();
    }

    private void logMoveTutorCompatibility() {
        printSectionTitle("mtc");
        Settings.MoveTutorsCompatibilityMod mod = settings.get(Settings.Name.RANDOMIZE_TUTOR_COMPATIBILITY);
        if (mod == Settings.MoveTutorsCompatibilityMod.FULL) {
            log.printf(getBS("Log.mtc.full"));
        } else {
            Map<Species, boolean[]> compat = romHandler.getMoveTutorCompatibility();
            List<Move> moveData = romHandler.getMoves();
            List<Move> tutorMoves = romHandler.getMoveTutorMoves()
                    .stream().map(moveData::get)
                    .collect(Collectors.toList());

            logCompatibility(compat, tutorMoves, getBS("Log.mtc.byTutorMove"), this::getCompTutorMoveName);
        }
        printSectionSeparator();
    }

    private boolean shouldLogTrainers() {
        return trainerPokeRandomizer.isChangesMade() || trainerMovesetRandomizer.isChangesMade()
                || trainerNameRandomizer.isChangesMade();
    }

    private void logTrainersLevelCaps() {
        printSectionTitle("lvlc");
        int generation = romHandler.generationOfPokemon();
        int romType = romHandler.getROMType();

        Map<String, Trainer> bossTrainers = romHandler.getTrainers().stream().filter(getBossTrainerFilter(generation, romType))
                .collect(Collectors.toMap(
                        Trainer::getFullDisplayName,
                        t -> t,
                        (exist, replace) -> {
                            if (getMaxGymLeaderLevel(exist) <= getMaxGymLeaderLevel(replace)) {
                                return exist;
                            } else {
                                return replace;
                            }
                        }
                ));

        // Sort trainers by level so they appear in the log in the game's original order
        List<Trainer> orderedBosses = bossTrainers.values().stream()
                .sorted((l1, l2) -> Integer.compare(getMaxGymLeaderLevel(l1), getMaxGymLeaderLevel(l2)))
                .toList();

        // Print trainers
        TextTable table = new TextTable(2, " | ");
        table.addRow("", getBS("Log.lvlc.levelCap"));
        for (Trainer t : orderedBosses) {
            int capLevel = getMaxGymLeaderLevel(t);
            table.addRow(t.getFullDisplayName(), "" + capLevel);
        }
        log.print(table);

        printSectionSeparator();
    }

    private void logTrainers(List<String> originalTrainerNames) {
        printSectionTitle("tp");
        List<Trainer> trainers = romHandler.getTrainers();
        String[] battleStyleNames = getBS("Log.tp.battleStyleNames").split(",");

        boolean prevHadCustomMoves = false;
        for (Trainer t : trainers) {
            boolean hasCustomMoves = shouldLogCustomMoves(t);
            if (hasCustomMoves && !prevHadCustomMoves) {
                log.println();
            }
            prevHadCustomMoves = hasCustomMoves;
            log.print("#" + t.getIndex() + " ");
            String originalTrainerName = originalTrainerNames.get(t.getIndex());
            String currentTrainerName = t.getFullDisplayName();
            if (!currentTrainerName.isEmpty()) {
                if (trainerNameRandomizer.isChangesMade()) {
                    log.printf("(%s => %s)", originalTrainerName, currentTrainerName);
                } else {
                    log.printf("(%s)", currentTrainerName);
                }
            }
            if (t.getOffset() != 0) {
                log.printf("@%X", t.getOffset());
            }

            if (hasCustomMoves) {
                log.println();
                for (TrainerPokemon tpk : t.getPokemon()) {
                    List<Move> moves = romHandler.getMoves();
                    log.print(tpk.toString());
                    if (romHandler.abilitiesPerSpecies() != 0) {
                        log.print(", " + getBS("Log.tp.ability") + ": "
                                + romHandler.abilityName(romHandler.getAbilityForTrainerPokemon(tpk)));
                    }
                    log.print(" - ");
                    boolean first = true;
                    for (int move : tpk.getMoves()) {
                        if (move != 0) {
                            if (!first) {
                                log.print(", ");
                            }
                            log.print(moves.get(move).name);
                            first = false;
                        }
                    }
                    log.println();
                }
            } else {
                log.print(" - ");
                boolean first = true;
                for (TrainerPokemon tpk : t.getPokemon()) {
                    if (!first) {
                        log.print(", ");
                    }
                    log.print(tpk.toString());
                    first = false;
                }
            }
            Settings.BattleStyleMod battleStyleMod = settings.get(Settings.Name.TRAINERS_RANDOMIZE_BATTLE_STYLE);
            if (battleStyleMod != Settings.BattleStyleMod.UNCHANGED) {
                log.printf(" (Battle Style: %s)", battleStyleNames[t.getBattleStyle().ordinal()]);
            }
            log.println();
        }
        printSectionSeparator();
    }

    private boolean shouldLogCustomMoves(Trainer t) {
        if (!t.pokemonHaveCustomMoves()) {
            return false;
        }
        for (TrainerPokemon tp : t.getPokemon()) {
            if (!tp.isResetMoves()) {
                return true;
            }
        }
        return false;
    }

    private boolean shouldLogStaticPokemon() {
        return romHandler.canChangeStaticPokemon() && staticPokeRandomizer.isStaticChangesMade();
    }

    private void logStaticPokemon(List<StaticEncounter> oldStatics) {
        printSectionTitle("stp");

        List<StaticEncounter> newStatics = romHandler.getStaticPokemon();
        Map<String, Integer> seenPokemon = new TreeMap<>();
        boolean levelsChanged = !settings.isDefault(Settings.Name.STATICS_LEVEL_MODIFIER_PERCENT);
        for (int i = 0; i < oldStatics.size(); i++) {
            StaticEncounter oldP = oldStatics.get(i);
            StaticEncounter newP = newStatics.get(i);
            String oldStaticString = oldP.toString(levelsChanged);
            log.print(oldStaticString);
            if (seenPokemon.containsKey(oldStaticString)) {
                int amount = seenPokemon.get(oldStaticString);
                log.print("(" + (++amount) + ")");
                seenPokemon.put(oldStaticString, amount);
            } else {
                seenPokemon.put(oldStaticString, 1);
            }
            log.println(" => " + newP.toString(levelsChanged));
        }
        printSectionSeparator();
    }

    private boolean shouldLogTotemPokemon() {
        return romHandler.hasTotemPokemon() && staticPokeRandomizer.isTotemChangesMade();
    }

    private void logTotemPokemon(List<TotemPokemon> oldTotems) {
        printSectionTitle("totp");
        List<TotemPokemon> newTotems = romHandler.getTotemPokemon();

        for (int i = 0; i < oldTotems.size(); i++) {
            TotemPokemon oldP = oldTotems.get(i);
            TotemPokemon newP = newTotems.get(i);
            log.println(oldP.getSpecies().getFullName() + " =>");
            log.print(newP.toString());
        }
        printSectionSeparator();
    }

    private boolean shouldLogWildPokemon() {
        return wildEncounterRandomizer.isChangesMade();
    }

    private void logWildPokemon() {
        printSectionTitle("wp");

        boolean randomizeWilds = settings.get(Settings.Name.RANDOMIZE_WILD_ENCOUNTERS);
        boolean changeLevels = !settings.isDefault(Settings.Name.WILD_LEVEL_MODIFIER_PERCENT);
        boolean useTimeBasedEncounters = !(boolean) settings.get(Settings.Name.WILD_REMOVE_TIME_BASED)
                || (!randomizeWilds  && changeLevels);
        List<EncounterArea> encounterAreas = romHandler.getSortedEncounters(useTimeBasedEncounters);

        int i = 0;
        for (EncounterArea area : encounterAreas) {
            if (area.getEncounterType() == EncounterType.UNUSED) {
                continue;
            }

            i++;

            if (area.getDisplayName() == null) {
                log.printf(getBS("Log.wp.areaNoDisplayName"), i, area.getRate());
            } else {
                log.printf(getBS("Log.wp.areaWithDisplayName"), i, area.getDisplayName(), area.getRate());
            }
            for (Encounter e : area) {
                if (e.isSOS()) {
                    log.printf(getBS("Log.wp.sos"), getSOSString(e));
                }
                if (e.getMaxLevel() > 0 && e.getMaxLevel() != e.getLevel()) {
                    log.printf(getBS("Log.wp.encMultiLevel"), e.getSpecies().getFullName(),
                            e.getLevel(), e.getMaxLevel());
                } else {
                    log.printf(getBS("Log.wp.encSingleLevel"), e.getSpecies().getFullName(), e.getLevel());
                }
            }
            log.println();
        }
        printSectionSeparator();
    }

    private String getSOSString(Encounter e) {
        return switch (e.getSosType()) {
            case RAIN -> getBS("Log.wp.rainSOS");
            case HAIL -> getBS("Log.wp.hailSOS");
            case SAND -> getBS("Log.wp.sandSOS");
            case GENERIC -> getBS("Log.wp.genericSOS");
            case null -> "THIS SHOULD NOT BE SEEN, PLEASE REPORT BUG";
        };
    }

    private boolean shouldLogInGameTrades() {
        return tradeRandomizer.isChangesMade();
    }

    private void logInGameTrades(List<InGameTrade> oldTrades) {
        printSectionTitle("igt");
        List<InGameTrade> newTrades = romHandler.getInGameTrades();

        TextTable table = new TextTable(6);
        table.addRow(
                getBS("Log.igt.oldRequested"), getBS("Log.igt.oldGiven"), getBS("Log.igt.oldNickname"),
                getBS("Log.igt.newRequested"), getBS("Log.igt.newGiven"), getBS("Log.igt.newNickname")
        );
        for (int i = 0; i < oldTrades.size(); i++) {
            InGameTrade oldT = oldTrades.get(i);
            InGameTrade newT = newTrades.get(i);
            table.addRow(
                    oldT.getRequestedSpecies() == null ? getBS("Log.igt.any") : oldT.getRequestedSpecies().getFullName(),
                    oldT.getGivenSpecies().getFullName(), oldT.getNickname(),
                    newT.getRequestedSpecies() == null ? getBS("Log.igt.any") : newT.getRequestedSpecies().getFullName(),
                    newT.getGivenSpecies().getFullName(), newT.getNickname()
            );
        }
        log.print(table);

        printSectionSeparator();
    }

    private boolean shouldLogShopItems() {
        return itemRandomizer.isShopChangesMade();
    }

    private void logShopItems() {
        printSectionTitle("sh");
        if (settings.get(Settings.Name.SHOP_ITEMS_ADD_CHEAP_RARE_CANDY)) {
            log.printf(getBS("Log.sh.addedRareCandies"));
        }
        Settings.ShopItemsMod mod = settings.get(Settings.Name.RANDOMIZE_SPECIAL_SHOP_ITEMS);
        if (mod != Settings.ShopItemsMod.UNCHANGED) {
            log.printf(getBS("Log.sh.specialShops"));
            List<Shop> shops = romHandler.getShops();
            for (Shop shop : shops) {
                if (!shop.isSpecialShop()) {
                    continue;
                }
                log.printf("%s", shop.getName());
                log.println();
                List<Item> shopItems = shop.getItems();
                for (Item shopItem : shopItems) {
                    log.printf("- %5s", shopItem.getName());
                    log.println();
                }

                log.println();
            }
        }
        printSectionSeparator();
    }

    private boolean shouldLogPickupItems() {
        return itemRandomizer.isPickupChangesMade();
    }

    private void logPickupItems() {
        printSectionTitle("pu");
        List<PickupItem> pickupItems = romHandler.getPickupItems();
        for (int levelRange = 0; levelRange < 10; levelRange++) {
            int startingLevel = (levelRange * 10) + 1;
            int endingLevel = (levelRange + 1) * 10;
            log.printf(getBS("Log.pu.level"), startingLevel, endingLevel);
            TreeMap<Integer, List<String>> itemListPerProbability = new TreeMap<>();
            for (PickupItem pickupItem : pickupItems) {
                int probability = pickupItem.getProbabilities()[levelRange];
                if (itemListPerProbability.containsKey(probability)) {
                    itemListPerProbability.get(probability).add(pickupItem.getItem().getName());
                } else if (probability > 0) {
                    List<String> itemList = new ArrayList<>();
                    itemList.add(pickupItem.getItem().getName());
                    itemListPerProbability.put(probability, itemList);
                }
            }
            for (Map.Entry<Integer, List<String>> itemListPerProbabilityEntry : itemListPerProbability.descendingMap().entrySet()) {
                int probability = itemListPerProbabilityEntry.getKey();
                List<String> itemList = itemListPerProbabilityEntry.getValue();
                String itemsString = String.join(", ", itemList);
                log.printf("%d%%: %s", probability, itemsString);
                log.println();
            }
            log.println();
        }
        printSectionSeparator();
    }

    private boolean shouldLogMoveUpdates() {
        return moveUpdater.isUpdated();
    }

    private void logMoveUpdates() {
        printSectionTitle("mu");
        log.printf(getBS("Log.mu.description"), (int) settings.get(Settings.Name.UPDATE_MOVES_TO_GENERATION));

        Map<Move, Map<MoveUpdateType, Update<Object>>> updates = moveUpdater.getUpdates();
        for (Map.Entry<Move, Map<MoveUpdateType, Update<Object>>> outer : updates.entrySet()) {
            log.println(outer.getKey().name + ":");
            for (Map.Entry<MoveUpdateType, Update<Object>> inner : outer.getValue().entrySet()) {

                log.printf("\t%-8s: ", inner.getKey());
                switch (inner.getKey()) {
                    case POWER:
                    case PP:
                        log.printf("%4d -> %4d%n",
                                (Integer) inner.getValue().getBefore(),
                                (Integer) inner.getValue().getAfter());
                        break;
                    case ACCURACY:
                        log.printf("%3.0f%% -> %3.0f%%%n",
                                (Double) inner.getValue().getBefore(),
                                (Double) inner.getValue().getAfter());
                        break;
                    case TYPE:
                    case CATEGORY:
                        Object before = inner.getValue().getBefore() == null ? "???" : inner.getValue().getBefore();
                        log.printf(" %s -> %s%n", before, inner.getValue().getAfter());
                        break;
                }
            }
        }
        printSectionSeparator();
    }

    private boolean shouldLogBaseStatUpdates() {
        return speciesBSUpdater.isUpdated();
    }

    private void logBaseStatsUpdates() {
        printSectionTitle("bsu");
        log.printf(getBS("Log.bsu.description"),
                (int) settings.get(Settings.Name.SPECIES_UPDATE_BASE_STATS_TO_GENERATION));

        Map<Species, Map<BSUpdateType, Update<Integer>>> updates = speciesBSUpdater.getUpdates();
        for (Map.Entry<Species, Map<BSUpdateType, Update<Integer>>> outer : updates.entrySet()) {
            log.println(outer.getKey().getFullName() + ":");
            for (Map.Entry<BSUpdateType, Update<Integer>> inner : outer.getValue().entrySet()) {
                log.printf("\t%-7s: %3d -> %3d%n",
                        inner.getKey(),
                        inner.getValue().getBefore(), inner.getValue().getAfter());
            }
        }
        printSectionSeparator();
    }

    private boolean shouldLogTypeEffectivenessUpdates() {
        return typeEffUpdater.isUpdated();
    }

    private void logTypeEffectivenessUpdates() {
        printSectionTitle("teu");
        log.printf(getBS("Log.teu.description"), romHandler.generationOfPokemon() == 1 ? 2 : 6);

        String[] effNames = getBS("Log.te.effectivenessNames").split(",");

        Map<Type, Map<Type, Update<Effectiveness>>> updates = typeEffUpdater.getUpdates();
        for (Map.Entry<Type, Map<Type, Update<Effectiveness>>> outer : updates.entrySet()) {
            log.printf(getBS("Log.teu.against"), outer.getKey());
            for (Map.Entry<Type, Update<Effectiveness>> inner : outer.getValue().entrySet()) {
                log.printf("\t%-8s:   %-18s -> %-18s%n",
                        inner.getKey(),
                        effNames[inner.getValue().getBefore().ordinal()],
                        effNames[inner.getValue().getAfter().ordinal()]);
            }
        }
        printSectionSeparator();
    }

    private List<String> getTrainerNames(List<Trainer> trainers) {
        List<String> trainerNames = new ArrayList<>();
        trainerNames.add(""); // for index 0
        for (Trainer t : trainers) {
            trainerNames.add(t.getFullDisplayName());
        }
        return trainerNames;
    }

    private static List<String> getOriginalMoveNames(List<Move> moves) {
        List<String> names = new ArrayList<>();
        for (Move mv : moves) {
            names.add(mv != null ? mv.name : null);
        }
        return names;
    }

    private int getMaxGymLeaderLevel(Trainer trainer) {
        List<TrainerPokemon> trainersPokemon = trainer.getPokemon();
        int maxLevel = 0;

        for (TrainerPokemon trpkm : trainersPokemon) {
            if (trpkm.getLevel() > maxLevel) {
                maxLevel = trpkm.getLevel();
            }
        }

        return maxLevel;
    }

    private Predicate<Trainer> getBossTrainerFilter(int generation, int romType) {
        String romCode = romHandler.getROMCode();
        return trainer -> {
            String tag = trainer.getTag();

            boolean isDefaultLeader = tag != null && (
                    (tag.startsWith("GYM") && tag.endsWith("-LEADER")) ||
                            tag.startsWith("ELITE") ||
                            tag.startsWith("CHAMPION")
            );

            int trainerClass = trainer.getTrainerclass().getID();
            switch (generation) {
                case 1:
                    // Include Champion fight against the Rival
                    return "RIVAL8-0".equals(tag) || isDefaultLeader;

                case 3:
                    // Include Champion fight against the Rival in FireRed/LeafGreen
                    if (romType == Gen3Constants.RomType_FRLG) {
                        return "RIVAL8-0".equals(tag) || isDefaultLeader;
                    }
                    return isDefaultLeader;

                case 5:
                    if (!isDefaultLeader) return false;

                    // In Black/White 1, filter out the duplicate 8th Gym Leader based on rom versions
                    if (romType == Gen5Constants.Type_BW && romCode != null) {
                        // If romCode starts with "IRB" (Pokémon Black), exclude Iris
                        if (romCode.startsWith("IRB") && trainerClass == Gen5Constants.CLASS_IRIS) {
                            return false;
                        }
                        // If romCode starts with "IRA" (Pokémon White), exclude Drayden
                        if (romCode.startsWith("IRA") && trainerClass == Gen5Constants.CLASS_DRAYDEN) {
                            return false;
                        }
                    }

                    // In BW1 and BW2, exclude the redundant Striaton Gym brothers using their extra tags
                    if ("GYM9-LEADER".equals(tag) || "GYM10-LEADER".equals(tag) || "GYM11-LEADER".equals(tag)) {
                        return false;
                    }
                    return true;

                case 6:
                    if (!isDefaultLeader) return false;

                    // Remove Sootopolitan Wallace and Lvl 35 Steven in ORAS
                    if (romType == Gen6Constants.Type_ORAS && (trainerClass == Gen6Constants.CLASS_WALLACE || trainerClass == Gen6Constants.CLASS_STEVEN)) {
                        return false;
                    }
                    return true;

                case 7:

                    if (tag == null) {
                        return false;
                    }

                    // 1. Include ONLY Ilima from the Captains group
                    if ("THEMED:ILIMA-STRONG".equals(tag)) {
                        return true;
                    }

                    // 2. EXCLUSION: Block all other optional captains/rivals (Lana, Kiawe, Mallow, Sophocles, Mina)
                    // They all use the pattern "THEMED:[NAME]-STRONG" in the game files
                    if (tag.startsWith("THEMED:") && tag.endsWith("-STRONG")) {
                        return false;
                    }

                    // 3. Elite 4 and Kahunas Filter (Kahunas use ELITE[n] tags)
                    if (isDefaultLeader) {
                        return true;
                    }

                    // Include Kukui and Hau as Champions depending on the game variant (SM or USUM)
                    if (romType == Gen7Constants.Type_SM && "RIVAL2-0".equals(tag)) {
                        return true;
                    }
                    if (romType == Gen7Constants.Type_USUM && "FRIEND11-0".equals(tag)) {
                        return true;
                    }
                    return false;

                default:
                    return isDefaultLeader;
            }
        };
    }


}