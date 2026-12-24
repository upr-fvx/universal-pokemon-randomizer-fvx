package com.uprfvx.romio.romhandlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uprfvx.romio.gamedata.Species;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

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
        int maxSpeciesPerHabitat = 2;
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(maxSpeciesPerHabitat, 20);
        picker.add(SPECIES[0], 0, 0);
        picker.add(SPECIES[1], 0, 0);
        picker.add(SPECIES[2], 0, 0);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(
                maxSpeciesPerHabitat,
                slotsBySpecies.size(),
                () -> slotsBySpecies + " should contain " + maxSpeciesPerHabitat + " entries");
    }

    @Test
    public void respectsMaxSpeciesPerLocation() {
        int maxSpeciesPerLocation = 2;
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(30, maxSpeciesPerLocation);

        List<Species> inputGrassSpecies = List.of(SPECIES[0], SPECIES[1], SPECIES[2]);
        for (Species species : inputGrassSpecies) {
            picker.add(species, 0, 0);
        }

        picker.add(SPECIES[3], 1, 0);

        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        long pickedGrassSpeciesCount =
                inputGrassSpecies.stream().filter(slotsBySpecies::containsKey).count();
        assertEquals(
                maxSpeciesPerLocation,
                pickedGrassSpeciesCount,
                () ->
                        slotsBySpecies
                                + " should contain "
                                + maxSpeciesPerLocation
                                + " tall grass species");
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[3]),
                () -> slotsBySpecies + " should contain the non-tall-grass species");
    }

    @Test
    public void respectsMaxSpeciesPeHabitatTypeWithMultiHabitatTypeSpecies() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(30, 2);

        picker.add(SPECIES[0], 0, 0);
        picker.add(SPECIES[0], 1, 0);
        picker.add(SPECIES[0], 2, 0);

        picker.add(SPECIES[1], 0, 0);
        picker.add(SPECIES[1], 1, 0);

        picker.add(SPECIES[2], 0, 0);
        picker.add(SPECIES[2], 2, 0);

        picker.add(SPECIES[3], 1, 0);
        picker.add(SPECIES[3], 2, 0);

        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(
                2,
                slotsBySpecies.size(),
                () -> slotsBySpecies + " should contain only two species");
    }

    @Test
    public void picksAtLeastOneSpeciesPerHabitatType() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(3, 20);
        picker.add(SPECIES[0], 0, 0);
        picker.add(SPECIES[1], 0, 0);
        picker.add(SPECIES[2], 0, 0);
        picker.add(SPECIES[3], 1, 0);
        picker.add(SPECIES[4], 2, 0);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[0])
                        || slotsBySpecies.containsKey(SPECIES[1])
                        || slotsBySpecies.containsKey(SPECIES[2]),
                () -> slotsBySpecies + " should contain a tall gass species");
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[3]),
                () -> slotsBySpecies + " should contain the surfing species");
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[4]),
                () -> slotsBySpecies + " should contain the fishing species");
    }

    @Test
    public void picksAtLeastOneSpeciesPerSeason() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(4, 20);
        picker.add(SPECIES[0], 0, 0);
        picker.add(SPECIES[1], 0, 0);
        picker.add(SPECIES[2], 0, 1);
        picker.add(SPECIES[3], 0, 2);
        picker.add(SPECIES[4], 0, 3);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[0]) || slotsBySpecies.containsKey(SPECIES[1]),
                () -> slotsBySpecies + " should contain a species for season 0");
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[2]),
                () -> slotsBySpecies + " should contain a species for season 1");
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[3]),
                () -> slotsBySpecies + " should contain a species for season 2");
        assertTrue(
                slotsBySpecies.containsKey(SPECIES[4]),
                () -> slotsBySpecies + " should contain a species for season 3");
    }

    @Test
    public void returnsNothingWhenEmpty() {
        Gen5HabitatSpeciesPicker picker = new Gen5HabitatSpeciesPicker(30, 20);
        Map<Species, byte[]> slotsBySpecies = picker.getSlotsBySpecies();
        assertEquals(0, slotsBySpecies.size(), () -> slotsBySpecies + " should be empty");
    }
}
