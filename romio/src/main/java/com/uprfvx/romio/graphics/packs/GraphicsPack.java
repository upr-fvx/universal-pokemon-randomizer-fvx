package com.uprfvx.romio.graphics.packs;

import com.uprfvx.romio.GFXFunctions;
import com.uprfvx.romio.constants.Gen3Constants;
import com.uprfvx.romio.graphics.palettes.Color;
import com.uprfvx.romio.graphics.palettes.Palette;
import com.uprfvx.romio.romhandlers.RomHandler;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;

public abstract class GraphicsPack {

    private static final int PALETTE_PIXEL_SIZE = 2;

    /**
     * Reads and returns a list of all {@link GraphicsPack}s in a given directory, which are both
     * A. meant to be used for {@link CustomPlayerGraphics}, B. compatible with the given {@link RomHandler}.
     * Other GraphicsPacks in the directory are ignored.<br>
     * The list is sorted; first according to {@link GraphicsPackEntry.Category Category} (POKEMON -> GAMES -> OTHER),
     * then alphabetically by source ("from"), then alphabetically by name.
     */
    public static List<GraphicsPack> readAllCPGPacksInDirectory(RomHandler romHandler, String dirPath) {
        List<GraphicsPack> allPacks = new ArrayList<>();

        File players = new File(dirPath);
        File[] playerDirectories = players.listFiles(File::isDirectory);
        if (playerDirectories != null) {
            for (File playerDir : playerDirectories) {
                try {
                    String path = playerDir.getCanonicalPath();
                    List<GraphicsPackEntry> inFile = GraphicsPackEntry.readAllFromFolder(path);
                    inFile.forEach(entry -> {
                        if (romHandler.generationOfPokemon() == 1 &&
                                entry.getStringValue("RomType").equalsIgnoreCase("Gen1")) {
                            allPacks.add(new Gen1PlayerCharacterGraphics(entry));
                        } else if (romHandler.generationOfPokemon() == 2 &&
                                entry.getStringValue("RomType").equalsIgnoreCase("Gen2")) {
                            allPacks.add(new Gen2PlayerCharacterGraphics(entry));
                        } else if (romHandler.generationOfPokemon() == 3) {
                            if ((romHandler.getROMType() == Gen3Constants.RomType_Ruby ||
                                    romHandler.getROMType() == Gen3Constants.RomType_Sapp ||
                                    romHandler.getROMType() == Gen3Constants.RomType_Em) &&
                                    entry.getStringValue("RomType").equalsIgnoreCase("RSE")) {
                                allPacks.add(new RSEPlayerCharacterGraphics(entry));
                            } else if (romHandler.getROMType() == Gen3Constants.RomType_FRLG &&
                                    entry.getStringValue("RomType").equalsIgnoreCase("FRLG")) {
                                allPacks.add(new FRLGPlayerCharacterGraphics(entry));
                            }
                        }
                    });
                } catch (Exception e) {
                    System.err.println("Could not read CPG pack in: " + playerDir);
                    System.err.println("Reason:");
                    e.printStackTrace(System.err);
                }
            }
        }

        allPacks.sort((o1, o2) -> {
            int cat = o1.getCategory().compareTo(o2.getCategory());
            if (cat != 0) return cat;
            int from = o1.getFrom().compareTo(o2.getFrom());
            if (from != 0) return from;
            return o1.getName().compareTo(o2.getName());
        });

        return Collections.unmodifiableList(allPacks);
    }

    protected record SheetImageDescription(String key, int xOffset, int yOffset,
                                           int frameWidth, int frameHeight,
                                           int margin, int[][] frames) {
            public SheetImageDescription(String key, int xOffset, int yOffset, int width, int height) {
                this(key, xOffset, yOffset, width, height, 0, new int[][]{{0, 0}});
            }
    }

    protected static class SheetPaletteDescription {
        public final String key;
        public final int xOffset;
        public final int yOffset;
        public int width;
        public int height;

        public SheetPaletteDescription(String key, int xOffset, int yOffset) {
            // assuming 16 colors in a nice row, 2x2 color squares
            this(key, xOffset, yOffset, 32, 2);
        }

        public SheetPaletteDescription(String key, int xOffset, int yOffset, int width, int height) {
            this.key = key;
            this.xOffset = xOffset;
            this.yOffset = yOffset;
            this.width = width;
            this.height = height;
        }
    }

    private final GraphicsPackEntry entry;
    private final Map<String, BufferedImage> sheetImages = new HashMap<>();
    private final Map<String, Palette> sheetPalettes = new HashMap<>();

    public GraphicsPack(GraphicsPackEntry entry) {
        // System.out.println("Initializing " + entry.getName() + "...");
        this.entry = entry;
        if (!entry.getStringValue("Sheet").isEmpty()) {
            prepareSheet();
        }
    }

    private void prepareSheet() {
        BufferedImage sheet = readImage("Sheet");
        if (sheet == null) {
            return;
        }
        for (SheetImageDescription desc : getSheetImageDescriptions()) {
            sheetImages.put(desc.key, getImageFromSheet(sheet, desc));
        }
        for (SheetPaletteDescription desc : getSheetPaletteDescriptions()) {
            sheetPalettes.put(desc.key, getPaletteFromSheet(sheet, desc));
        }
    }

    private BufferedImage getImageFromSheet(BufferedImage sheet, SheetImageDescription desc) {
        BufferedImage[] bims = new BufferedImage[desc.frames.length];
        for (int i = 0; i < desc.frames.length; i++) {
            int fx = desc.xOffset + (desc.frames[i][0] * (desc.frameWidth + desc.margin));
            int fy = desc.yOffset + (desc.frames[i][1] * (desc.frameHeight + desc.margin));
            bims[i] = sheet.getSubimage(fx, fy, desc.frameWidth, desc.frameHeight);
        }
        return GFXFunctions.stitchToGrid(new BufferedImage[][] {bims});
    }

    private Palette getPaletteFromSheet(BufferedImage sheet, SheetPaletteDescription desc) {
        BufferedImage subImage = sheet.getSubimage(desc.xOffset, desc.yOffset, desc.width, desc.height);
        int palW = desc.width / PALETTE_PIXEL_SIZE;
        int palH = desc.height / PALETTE_PIXEL_SIZE;
        Palette palette = new Palette(palW * palH);
        for (int x = 0; x < palW; x++) {
            for (int y = 0; y < palH; y++) {
                int i = x + y * palW;
                Color c = new Color(subImage.getRGB(x * PALETTE_PIXEL_SIZE, y * PALETTE_PIXEL_SIZE));
                palette.set(i, c);
            }
        }
        return palette;
    }

    protected List<SheetImageDescription> getSheetImageDescriptions() {
        return Collections.emptyList();
    }

    protected List<SheetPaletteDescription> getSheetPaletteDescriptions() {
        return Collections.emptyList();
    }

    public String getName() {
        return entry.getName();
    }

    public String getDescription() {
        return entry.getDescription();
    }

    public String getFrom() {
        return entry.getFrom();
    }

    public String getOriginalCreator() {
        return entry.getOriginalCreator();
    }

    public String getAdapter() {
        return entry.getAdapter();
    }

    public GraphicsPackEntry.Category getCategory() {
        return entry.getCategory();
    }

    public abstract List<BufferedImage> getSampleImages();

    protected GraphicsPackEntry getEntry() {
        return entry;
    }

    protected BufferedImage readImage(String key) {
        if (sheetImages.containsKey(key)) {
            return sheetImages.get(key);
        }
        File imageFile = new File(entry.getPath() + "/" + entry.getStringValue(key));
        if (imageFile.canRead()) {
            try {
                return ImageIO.read(imageFile);
            } catch (IOException e) {
                // System.out.println("Could not read " + imageFile + " as a BufferedImage for " + key);
                return null;
            }
        }
        return null;
    }

    protected Palette readPalette(String key) {
        if (sheetPalettes.containsKey(key)) {
            return sheetPalettes.get(key);
        }
        File paletteFile = new File(entry.getPath() + "/" + entry.getStringValue(key));
        if (paletteFile.canRead()) {
            try {
                return Palette.readFromFile(paletteFile);
            } catch (IOException e) {
                // System.out.println("Could not read " + paletteFile + " as a Palette.");
                return null;
            }
        }
        return null;
    }

    protected boolean usesSheet() {
        return !(sheetImages.isEmpty() && sheetPalettes.isEmpty());
    }

    @Override
    public String toString() {
        return getName();
    }

}
