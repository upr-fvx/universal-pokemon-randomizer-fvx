---
name: New Setting Checklist
---

This page is for developers of the Randomizer.

If you are implementing a new setting, make sure you have added it (or confirmed that it's unnecessary to add) to all the following locations. If this is your first time implementing a setting, [start by reading this guide]({{ site.baseurl }}/wikipages/adding_setting.html).

Hint: The list can be copied to a Pull Request to keep track of what is done or to argue for what things do not have to be done.

[TODO: the below list is all wrong/outdated, needs to be updated]

```
### Settings.java:
* [ ] setting name (add a value to the Settings.Name enum)
* [ ] setting definition (using the setting name above, )
### RandomizerGUI.form:
* [ ] add GUI element to select setting
### Bundle.properties:
* [ ] strings for setting label & tooltip
### RandomizerGUI.java:
* [ ] `initialState`
* [ ] `romLoaded`
* [ ] `restoreStateFromSettings`
* [ ] `createSettingsFromState`
* [ ] `enableOrDisableSubControls`
* [ ] may also need to add action listeners to the constructor
### SettingsUpdater.java:
* [ ] make update, if needed
### Version.java:
* [ ] increase version number (and log old) if first feature in version
### appropriate Randomizer:
* [ ] implement the actual effect
### GameRandomizer.java:
* [ ] If adding a top-level setting, add method call.
### RandomizationLogger.java
* [ ] Add appropriate logging, if needed.
### Tests:
* [ ] Make at least one new unit test to verify the new setting works consistently.
### If a new property was added to a class:
* [ ] Make sure the property is supported in the RomHandlers, e.g., by the getters and setters.
* [ ] If necessary, make sure the property is properly copied during deep copies in the tests.
### Documentation
* [ ] Write a release note in `docs/src/_release_notes/release-note-next.md` following the template.
* [ ] Add yourself to the "Thanks to" section, at the top of the same file.
* [ ] If necessary, also add others to the "Thanks to" section (who submitted the issue you're solving, drew the CPG sprites, etc.).
* [ ] If necessary, update affected pages in / add new pages to the wiki in `docs/src/_wikipages/`.
```
