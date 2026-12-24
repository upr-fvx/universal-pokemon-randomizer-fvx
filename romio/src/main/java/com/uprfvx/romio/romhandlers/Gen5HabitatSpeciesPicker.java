package com.uprfvx.romio.romhandlers;

import com.uprfvx.romio.constants.Gen5Constants;
import com.uprfvx.romio.gamedata.Species;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Object selecting which species should be picked for an habitat given the game's constraints. */
public class Gen5HabitatSpeciesPicker {

    private final int maxSpeciesPerHabitat;
    private final int maxSpeciesPerLocation;
    private final Map<Species, Entry> entryBySpecies = new TreeMap<>();

    public Gen5HabitatSpeciesPicker() {
        this(Gen5Constants.maxSpeciesPerHabitat, Gen5Constants.maxSpeciesPerHabitatLocation);
    }

    Gen5HabitatSpeciesPicker(int maxSpeciesPerHabitat, int maxSpeciesPerLocation) {
        this.maxSpeciesPerHabitat = maxSpeciesPerHabitat;
        this.maxSpeciesPerLocation = maxSpeciesPerLocation;
    }

    public void add(Species species, int habitatType, int season) {
        entryBySpecies.compute(
                species,
                (_, entry) -> {
                    if (entry == null) {
                        entry = new Entry(species, new byte[Gen5Constants.locationsPerHabitat]);
                    }
                    entry.slots[habitatType + season * Gen5Constants.habitatTypeCount] = 1;
                    return entry;
                });
    }

    public Map<Species, byte[]> getSlotsBySpecies() {
        SlotBySpeciesBuilder builder = new SlotBySpeciesBuilder();
        List<Entry>[] entriesByLocation = getEntriesByLocation();
        int maxIndex = Arrays.stream(entriesByLocation).mapToInt(Collection::size).max().orElse(0);

        // Iterating across all locations in parallel to minimize bias towards particular locations
        outerLoop:
        for (int i = 0; i < maxIndex; i++) {
            for (List<Entry> entries : entriesByLocation) {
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

    private List<Entry>[] getEntriesByLocation() {
        @SuppressWarnings("unchecked")
        List<Entry>[] entriesByLocation = new List[Gen5Constants.locationsPerHabitat];

        for (int i = 0; i < entriesByLocation.length; i++) {
            entriesByLocation[i] = new ArrayList<>();
        }

        for (Entry entry : entryBySpecies.values()) {
            for (int i = 0; i < entry.slots.length; i++) {
                if (entry.slots[i] != 0) {
                    entriesByLocation[i].add(entry);
                }
            }
        }

        return entriesByLocation;
    }

    private record Entry(Species species, byte[] slots) {}

    private class SlotBySpeciesBuilder {
        private final Map<Species, byte[]> slotsBySpecies = new TreeMap<>();
        private final int[] countByLocation = new int[Gen5Constants.locationsPerHabitat];

        public boolean isFull() {
            return slotsBySpecies.size() >= maxSpeciesPerHabitat;
        }

        public boolean canAdd(Entry entry) {
            if (isFull() || slotsBySpecies.containsKey(entry.species)) {
                return false;
            }

            for (int i = 0; i < entry.slots.length; i++) {
                if (entry.slots[i] != 0 && countByLocation[i] >= maxSpeciesPerLocation) {
                    return false;
                }
            }

            return true;
        }

        public void add(Entry entry) {
            slotsBySpecies.put(entry.species, entry.slots);

            for (int i = 0; i < entry.slots.length; i++) {
                if (entry.slots[i] != 0) {
                    countByLocation[i]++;
                }
            }
        }

        public Map<Species, byte[]> build() {
            return slotsBySpecies;
        }
    }
}
