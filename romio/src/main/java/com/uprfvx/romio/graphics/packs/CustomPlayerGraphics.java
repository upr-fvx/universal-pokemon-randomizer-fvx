package com.uprfvx.romio.graphics.packs;

import com.uprfvx.romio.gamedata.PlayerCharacterType;

/**
 * Represents a Custom Player Graphics, to be inserted into a game.
 * Contains the {@link GraphicsPack} itself, as well as a {@link PlayerCharacterType}
 * holding the notion of which player character to replace.
 */
public record CustomPlayerGraphics(GraphicsPack graphicsPack, PlayerCharacterType typeToReplace) {}
