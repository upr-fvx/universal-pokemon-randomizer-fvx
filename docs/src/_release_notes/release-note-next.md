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
[Every person who submitted a merged pull request] @lhvy, @A5b84 and @RealHypnoticOcelot
for your code contributions,
[Every person who submitted a solved issue] @AxelElric8, @Zander251, @GHTheroux, and @lhvy for reporting Issues,
[Any person on e.g. Reddit who reported solved bugs or suggested implemented features] for [whatever they did],
[Every person who made a new CPG] for the CPG sprites, and
[Community members who helped with some feature] Anathema for writing helpful documentation on Gen 6 field items [feature]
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

### Static Pokemon
- (Gen 3) [The description of a changed feature here.]

### Wild Pokemon
- (Gen 5) Made the B2W2 Pokédex's Habitat Mode update accordingly, when randomizing Wild Pokémon.

  Due to engine restrictions, only up to 30 Pokémon species can be shown per habitat, and 20 species per subhabitat. Subhabitats being the "pages" in the habitat view - an encounter method + a season. This limit is mostly relevant when using the "Maximum Possible" option, since otherwise most habitats will have less than 30 Pokémon species to begin with. The limit does not affect how many species appear in the wild, only how many are show in the Pokédex's Habitat Mode. (Pull Request #304)

### Field Items
- (Gen 5) Removed Pass Orbs from the list of randomizable field items. This means they won't be shuffled in with the rest of the items, and players who do use Entralink will always find Pass Orbs in their Vanilla spots. 

### Misc. Tweaks
- (Gen 4+5) [The description of a misc. tweak addition or change here.]

<!-- Features that don't fit in any of the GUI tabs go in "Misc.". Not to be confused with "Misc. Tweaks". -->
### Misc.
- (GUI) Added a "System" Theme, matching the OS. On Windows and Mac, this is now the default theme. On Linux, "Metal" remains the default theme. (Issues #159, #298)
- [The description of some miscellaneous feature (new or changed) here.]

## Bugfixes
- (Gen 6) Fixed female Espurr evolving into a glitch Pokémon instead of Meowstic-F. (Issue #285)
- (Gen 6) Fixed the first encounter in ORAS on Route 101 (lvl 3 Wurmple in Vanilla). It now matches the encounters on that route, instead of being counted as a Static Pokémon.
- (Gen 1) Fixed randomization failure in Yellow when "Rival Carries Starter" and "Pokemon League Has Unique Pokemon" are used together. (Issue #287)
- Fixed Mac launcher failing to open, due to incompatible shell script interpreter. (Issue #292) 
- (Gen 7) Fixed some Pokémon like Flabébé always evolving into the base forme. (Issue #291)
- (GUI) Fixed GUI themes not being applied to all parts of the GUI, and the default theme not being used when first opening the program. (Issue #294)
- Fixed starter type triangles not being chosen deterministically. (Pull Request #296)
- (Gen 6) Fixed the list of randomizable field items being flooded with 200+ unused Potions.
- (Gen 5) Fixed logs mentioning "dark grass items" that couldn't actually be found, when randomizing held items of Wild Pokémon. (Issue #302)
- (Gen [N]) Fixed [...]. 
- (GUI) Fixed [...].
