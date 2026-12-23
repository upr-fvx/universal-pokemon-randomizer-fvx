<!-- This is a template for release notes. --> 
<!-- If you are a contributor editing this file as part of a PR, most of the below should be left untouched. -->
<!-- If you are finalizing a release, everything in square brackets should be replaced. -->

[Greeting, short description of the release. Mention if it's a minor or major release, highlight major features.]

<!-- When editing as part of a PR, credit yourself and people in the other categories as appropriate.-->
<!-- When finalizing, any category below can be skipped/removed if there are no people in it. -->
<!-- People on GitHub should be referred to using their ID with the @. E.g. @namehere. 
     For redditors, /u/namehere works for brevity. 
     For people from all other forums, their forum username should be used alongside the forum's name. E.g. "Jane Doe from Spriter's Resource". -->
Thanks to 
[Every person who submitted a merged pull request] for your code contributions,
[Every person who submitted a solved issue] @Zander251 for reporting Issues,
[Any person on e.g. Reddit who reported solved bugs or suggested implemented features] for [whatever they did],
[Every person who made a new CPG] for the CPG sprites, and
[Community members who helped with some feature] for help with [feature]
[Etc.]!

# How to use

<!-- This [VERSION] and [OS] are the exception, to not replace while finalizing. [VERSION] is automatically replaced by a build script, and [OS] should remain for the end users. -->
Download the Randomizer below by clicking on `UPR_FVX-[VERSION]-[OS].zip`. If you are on Linux or Mac, and don't know if your computer uses x86 or ARM, there are guides on the internet. After downloading, extract the contents of the zip file to a folder on your computer. You can then run the Randomizer by double-clicking the launcher script:

- Windows: Use `launcher.bat`
- Linux: Use `launcher.sh`
- Mac: Use `launcher.command`

# Changelog
## New and Changed Features
<!-- When editing as part of a PR, add your feature/bugfix below. Use (Issue #[issue num]) to denote the associated issue. -->
<!-- Group features by where they appear in the GUI tabs. Namely, use the names of the boxed categories (not necessarily the same as the tab names). This means e.g. a "Pokemon Evolutions" feature would go between "Pokemon Base Stats" and "Static Pokemon". -->
<!-- Below are some example features. They are not expansive, because it is annoying to remove a dozen categories that don't have any new/changed features this release. -->
<!-- (Gen [N]) can be used to denote a feature or bugfix only is relevant when randomizing certain Generations, and (GUI) for GUI stuff. -->

### In-Game Trades
- All trade randomization options can now be used independently of each other.

### Trainer Pokemon
- "Add Held Items to Trainers" options can now be used without randomizing Trainer Pokémon. (Issue #250) 
- Revamped Battle Style options.
  - New Options: **Exclude Single/Double/Triple/Rotation Battles**. These replace "Single Battle Style", and giving more control over what battle styles are possible when randomizing. If you want to have only Single/Double battles in a Gen 5/6 game, that is now possible. Or only Double/Triple battles, etc...
  - New Option: **Extend teams**. Previously, trainers were always given extra Pokémon if they had too few Pokémon for their randomized battle style. Now, that is an option. If this is **not** selected, a trainer will never be assigned a battle style which they do not have enough Pokémon for.
- Split the main Trainer Pokémon combobox into multiple discrete options. This should allow for more control over randomized Trainer Pokémon. **E.g.**, "Keep Type Themed" can be applied to Gym/E4 trainers only. This way Brock will only use Rock types, while Lass Haley is free to use any type of Pokémon.

### General Items
- (Gen 5) made "No Free Lucky Egg" replace the free Lucky Egg with a random mulch instead of always Gooey Mulch.

<!-- Features that don't fit in any of the GUI tabs go in "Misc.". -->
### Misc.
- Entirely reworked how settings work.
  - For end users, this has the following effects:
    - Settings strings are gone, in favor of using files for storing settings and presets. Though old settings strings can still be loaded.
    - There are new file formats for storing Randomizer settings and presets.
    - Settings stored in settings/preset/log files are now transparent and human-readable.
    - Preset and log files can be opened as settings files.
    - Log files can be opened as preset files.
    - Checksums are stored in the preset files, and automatically checked, instead of having to do it manually.
  - For developers, this has the following effects:
    - How to implement a new setting, and the checklist involved, has changed. See [this guide](https://upr-fvx.github.io/universal-pokemon-randomizer-fvx/wikipages/adding_setting.html) and [this updated checklist](https://upr-fvx.github.io/universal-pokemon-randomizer-fvx/wikipages/new_setting_checklist.html) to catch up to speed.
    - You won't have to worry about binary formats for settings, nor the code for loading/saving settings at all. 
    - Controlling setting dependencies is more straightforward, and not tangled in GUI logic.
    - The aforementioned human-readable settings are also included in error logs, to make it easier to debug user reports. 
    - The GUI has been more separated from core Randomizer logic, though not 100%. This is not the release that seamlessly allows for a non-Swing GUI, but it is a step closer.
- (GUI) Restructured parts of the GUI.
  - Added a new "General Options" tab, and moved most settings in the former "General Options" panel there (except Race Mode).
  - Removed the "Misc. Tweak" tab. The former Misc. Tweaks were sorted into either relevant old tabs, or the new General Options tab.
  - Added a "General" panel to the Items tab.
- (CLI) Updated the CLI interface. See [its updated wiki page](https://upr-fvx.github.io/universal-pokemon-randomizer-fvx/wikipages/cli_randomizer.html). 
  - Added Race Mode support to CLI.
  - Added Batch Mode support to CLI.
  - Removed the ability to load settings strings using the CLI.
- (Log) improved look of logged Level Caps. 
- (Log) improved look of logged TM/HM/Move Tutor compatibility.
- [The description of some miscellaneous feature (new or changed) here.]

## Bugfixes
- (Gen [N]) Fixed [...]. 
- (GUI) Fixed [...].
