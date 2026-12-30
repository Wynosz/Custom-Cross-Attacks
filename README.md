# Customizer (Cross & Attack)

A client-side Fabric mod for Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.6 and 1.21.11.

## Features
- Custom crosshair and attack cooldown indicator.
- Pixel editor with presets and custom drawing.
- Thickness, length and gap controls.
- Separate adaptive-contrast options for crosshair and attack indicator. Adaptive mode switches to a dark or light high-contrast color based on the block currently targeted.
- Settings are saved to `config/customizer.json`.

## Build
Install JDK 21 and Gradle 9.2.1, then run `build-all.bat` (Windows) or `sh build-all.sh`. The generated JAR without `-sources` goes into the Minecraft `mods` folder.

## In game
With Mod Menu installed, open Mods -> Customizer -> settings. Press Right Shift to open the editor. Left click draws, right click erases, middle click pans, and the mouse wheel zooms.
Set Minecraft's Attack Indicator option to Crosshair or Off to avoid a duplicate indicator near the hotbar.

## Target colors

The Crosshair and Attack Indicator each have an independent **Target HEX** color field. This color is used while the crosshair is pointing at a block or entity; the normal HEX color is used when not targeting anything. When the matching Adaptive Color option is enabled, the target color is brightness-adjusted to improve contrast against the targeted block while preserving its hue as much as possible.
