---
name: Randomizer CLI
---
The Randomizer's CLI (Command Line Interface) can be used by starting the Randomizer from the command line with the program argument `cli`.

```
Usage: java [-Xmx4096M] -jar UPR-FVX.jar cli -i <path to source ROM> -o <path for output ROM>
       {-s <path to settings file> | -p <path to preset file>} [options]
Optional flags: 
-Xmx4096M          : Increase the amount of RAM available to Java. Required for 3DS games.
-r                 : Race Mode. Generate a preset file to send to other players for racing.
                     Cannot be used if loading a preset file, or alongside Batch Mode.
-b <count> <start> : Batch Mode. Generate multiple randomized ROMs at once.
                     "count" denotes how many ROMs should be generated.
                     "start" denotes the number to start counting from, when naming files.
                     Cannot be used if loading a preset file, or alongside Race Mode.
-c <name> <type>   : Use a Custom Player Graphics. "name" must match a CPG defined in the
                     data folder. "type" denotes which player character will be replaced,
                     and must be either PC1 or PC2.
-d                 : Save 3DS game as directory (LayeredFS).
-u <path to update>: Apply the given 3DS game update before randomization.
-l                 : Generate a detailed log file.
-h --help          : Print usage/help info.
Note: if using a settings file instead of a preset file, a random seed will be used.
```