package com.uprfvx.romio.romhandlers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.uprfvx.romio.gamedata.Species;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

public class Gen5HabitatSpeciesPickerTest {

    private static final Species[] SPECIES = {
        new Species(0),
        new Species(1),
        new Species(2),
        new Species(3),
        new Species(4),
        new Species(5),
    };

    @Test
    public void respectsMaxSpeciesPerHabitat() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(2, 20);
        picker.add(SPECIES[0], 0, 0, 2);
        picker.add(SPECIES[1], 0, 0, 1);
        picker.add(SPECIES[2], 0, 0, 2);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(Set.of(SPECIES[0], SPECIES[2]), slotsBySpecies.keySet());
    }

    @Test
    public void respectsMaxSpeciesPerSubhabitat() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(30, 2);
        picker.add(SPECIES[0], 0, 0, 3);
        picker.add(SPECIES[1], 0, 0, 2);
        picker.add(SPECIES[2], 0, 0, 3);
        picker.add(SPECIES[3], 1, 0, 1);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(Set.of(SPECIES[0], SPECIES[2], SPECIES[3]), slotsBySpecies.keySet());
    }

    @Test
    public void respectsMaxSpeciesPeHabitatClassificationWithMultiHabitatClassificationSpecies() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(30, 2);

        picker.add(SPECIES[0], 0, 0, 1);
        picker.add(SPECIES[0], 1, 0, 1);
        picker.add(SPECIES[0], 2, 0, 1);

        picker.add(SPECIES[1], 0, 0, 2);
        picker.add(SPECIES[1], 1, 0, 2);

        picker.add(SPECIES[2], 0, 0, 2);
        picker.add(SPECIES[2], 2, 0, 2);

        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(Set.of(SPECIES[1], SPECIES[2]), slotsBySpecies.keySet());
    }

    @Test
    public void picksAtLeastOneSpeciesPerHabitatClassification() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(3, 20);
        picker.add(SPECIES[0], 0, 0, 2);
        picker.add(SPECIES[1], 0, 0, 3);
        picker.add(SPECIES[2], 0, 0, 2);
        picker.add(SPECIES[3], 1, 0, 1);
        picker.add(SPECIES[4], 2, 0, 1);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(Set.of(SPECIES[1], SPECIES[3], SPECIES[4]), slotsBySpecies.keySet());
    }

    @Test
    public void picksAtLeastOneSpeciesPerSeason() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(4, 20);
        picker.add(SPECIES[0], 0, 0, 2);
        picker.add(SPECIES[1], 0, 0, 3);
        picker.add(SPECIES[2], 0, 1, 1);
        picker.add(SPECIES[3], 0, 2, 1);
        picker.add(SPECIES[4], 0, 3, 1);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(
                Set.of(SPECIES[1], SPECIES[2], SPECIES[3], SPECIES[4]), slotsBySpecies.keySet());
    }

    @Test
    public void prefersSpeciesWithGreaterWeight() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(1, 20);
        picker.add(SPECIES[0], 0, 0, 1);
        picker.add(SPECIES[1], 0, 0, 2);
        picker.add(SPECIES[2], 0, 0, 1);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(Set.of(SPECIES[1]), slotsBySpecies.keySet());
    }

    @Test
    public void returnsNothingWhenEmpty() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(30, 20);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(Set.of(), slotsBySpecies.keySet());
    }
}
