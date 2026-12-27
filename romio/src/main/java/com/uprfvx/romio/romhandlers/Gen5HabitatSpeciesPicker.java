package com.uprfvx.romio.romhandlers;

import com.uprfvx.romio.constants.Gen5Constants;
import com.uprfvx.romio.gamedata.Species;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Object selecting which species should be picked for an habitat given the game's constraints. */
public class Gen5HabitatSpeciesPicker {

    private final int maxSpeciesPerHabitat;
    private final int maxSpeciesPerSubhabitat;
    private final Map<Species, Entry> entryBySpecies = new HashMap<>();

    public Gen5HabitatSpeciesPicker() {
        this(Gen5Constants.maxSpeciesPerHabitat, Gen5Constants.maxSpeciesPerSubhabitat);
    }

    Gen5HabitatSpeciesPicker(int maxSpeciesPerHabitat, int maxSpeciesPerSubhabitat) {
        this.maxSpeciesPerHabitat = maxSpeciesPerHabitat;
        this.maxSpeciesPerSubhabitat = maxSpeciesPerSubhabitat;
    }

    public void add(Species species, int habitatClassification, int season, int weight) {
        entryBySpecies.compute(
                species,
                (_, entry) -> {
                    if (entry == null) {
                        entry = new Entry(species);
                    }
                    entry.slots[habitatClassification + season * Gen5Constants.habitatClassificationCount] = 1;
                    entry.weight += weight;
                    return entry;
                });
    }

    public Map<Species, byte[]> getSlotsBySpecies() {
        SlotBySpeciesBuilder builder = new SlotBySpeciesBuilder();
        List<Entry>[] entriesBySubhabitat = getEntriesBySubhabitat();
        int maxIndex = Arrays.stream(entriesBySubhabitat).mapToInt(Collection::size).max().orElse(0);

        // Iterating across all subhabitats in parallel to minimize bias towards particular subhabitats
        outerLoop:
        for (int i = 0; i < maxIndex; i++) {
            for (List<Entry> entries : entriesBySubhabitat) {
                if (i < entries.size()) {
                    Entry entry = entries.get(i);
                    if (builder.canAdd(entry)) {
                        builder.add(entry);

                        if (builder.isFull()) {
                            break outerLoop;
                        }
                    }
                }
            }
        }

        return builder.build();
    }

    private List<Entry>[] getEntriesBySubhabitat() {
        @SuppressWarnings("unchecked")
        List<Entry>[] entriesBySubhabitat = new List[Gen5Constants.subhabitatsPerHabitat];

        for (int i = 0; i < entriesBySubhabitat.length; i++) {
            entriesBySubhabitat[i] = new ArrayList<>();
        }

        for (Entry entry : entryBySpecies.values()) {
            for (int i = 0; i < entry.slots.length; i++) {
                if (entry.slots[i] != 0) {
                    entriesBySubhabitat[i].add(entry);
                }
            }
        }

        for (List<Entry> entries : entriesBySubhabitat) {
            entries.sort(Entry.COMPARATOR);
        }

        return entriesBySubhabitat;
    }

    private static class Entry {
        public static final Comparator<Entry> COMPARATOR =
                Comparator.<Entry>comparingInt(entry -> entry.weight)
                        .reversed()
                        .thenComparing(entry -> entry.species);

        private final Species species;
        private final byte[] slots = new byte[Gen5Constants.subhabitatsPerHabitat];
        private int weight;

        public Entry(Species species) {
            this.species = species;
        }
    }

    private class SlotBySpeciesBuilder {
        private final Map<Species, byte[]> slotsBySpecies = new TreeMap<>();
        private final int[] countBySubhabitat = new int[Gen5Constants.subhabitatsPerHabitat];

        public boolean isFull() {
            return slotsBySpecies.size() >= maxSpeciesPerHabitat;
        }

        public boolean canAdd(Entry entry) {
            if (isFull() || slotsBySpecies.containsKey(entry.species)) {
                return false;
            }

            for (int i = 0; i < entry.slots.length; i++) {
                if (entry.slots[i] != 0 && countBySubhabitat[i] >= maxSpeciesPerSubhabitat) {
                    return false;
                }
            }

            return true;
        }

        public void add(Entry entry) {
            slotsBySpecies.put(entry.species, entry.slots);

            for (int i = 0; i < entry.slots.length; i++) {
                if (entry.slots[i] != 0) {
                    countBySubhabitat[i]++;
                }
            }
        }

        public Map<Species, byte[]> build() {
            return slotsBySpecies;
        }
    }
}
