package com.uprfvx.random.gui;

/*----------------------------------------------------------------------------*/
/*--  Part of "Universal Pokemon Randomizer ZX" by the UPR-ZX team          --*/
/*--  Originally part of "Universal Pokemon Randomizer" by Dabomstew        --*/
/*--  Pokemon and any associated names and the like are                     --*/
/*--  trademark and (C) Nintendo 1996-2020.                                 --*/
/*--                                                                        --*/
/*--  The custom code written here is licensed under the terms of the GPL:  --*/
/*--                                                                        --*/
/*--  This program is free software: you can redistribute it and/or modify  --*/
/*--  it under the terms of the GNU General Public License as published by  --*/
/*--  the Free Software Foundation, either version 3 of the License, or     --*/
/*--  (at your option) any later version.                                   --*/
/*--                                                                        --*/
/*--  This program is distributed in the hope that it will be useful,       --*/
/*--  but WITHOUT ANY WARRANTY; without even the implied warranty of        --*/
/*--  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the          --*/
/*--  GNU General Public License for more details.                          --*/
/*--                                                                        --*/
/*--  You should have received a copy of the GNU General Public License     --*/
/*--  along with this program. If not, see <http://www.gnu.org/licenses/>.  --*/
/*----------------------------------------------------------------------------*/

import com.uprfvx.random.SysConstants;

import javax.swing.filechooser.FileFilter;
import java.io.File;
import java.util.List;

/**
 * A file filter for all that can be read as a settings file.
 */
public class SettingsFileFilter extends FileFilter {

    @Override
    public boolean accept(File f) {
        if (f.isDirectory()) {
            return true; // needed to allow directory navigation
        }
        String filename = f.getName();
        if (filename.equals(SysConstants.CONSOLE_OUTPUT_FILENAME)) {
            return false;
        }
        return filename.endsWith(".settings") || filename.endsWith(".preset") || filename.endsWith(".log")
                || (filename.startsWith("error_") && filename.endsWith(".txt"));
    }

    @Override
    public String getDescription() {
        return "Pokémon Randomizer Settings, Preset, Log, or Error Log file (*.settings, *.preset, *.log, error_*.txt)";
    }

}
