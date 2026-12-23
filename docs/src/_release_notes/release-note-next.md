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

### Pokemon Base Stats
- [The description of a new feature here.] (Issue #[issue num])

### In-Game Trades
- All trade randomization options can now be used independently of each other.

### Trainer Pokemon
- "Add Held Items to Trainers" options can now be used without randomizing Trainer Pokémon. (Issue #250) 
- Revamped Battle Style options.
  - New Options: **Exclude Single/Double/Triple/Rotation Battles**. These replace "Single Battle Style", and giving more control over what battle styles are possible when randomizing. If you want to have only Single/Double battles in a Gen 5/6 game, that is now possible. Or only Double/Triple battles, etc...
  - New Option: **Extend teams**. Previously, trainers were always given extra Pokémon if they had too few Pokémon for their randomized battle style. Now, that is an option. If this is **not** selected, a trainer will never be assigned a battle style which they do not have enough Pokémon for.
  

### Misc. Tweaks
- (Gen 5) made "No Free Lucky Egg" replace the free Lucky Egg with a random mulch instead of always Gooey Mulch.
- (Gen 4+5) [The description of a misc. tweak addition or change here.]

<!-- Features that don't fit in any of the GUI tabs go in "Misc.". Not to be confused with "Misc. Tweaks". -->
### Misc.
- (Log) improved look of logged Level Caps. 
- (Log) improved look of logged TM/HM/Move Tutor compatibility.
- [The description of some miscellaneous feature (new or changed) here.]

## Bugfixes
- (Gen [N]) Fixed [...]. 
- (GUI) Fixed [...].
