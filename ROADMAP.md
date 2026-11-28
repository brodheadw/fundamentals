# Roadmap

## Multi-version strategy

Target **1.21.1 first**, then extend forward to every later Minecraft version. Thanks to
Stonecutter, adding a version is additive — the shared source tree stays single-copy and
version differences are handled with `//? if >=1.21.3 {` style comments.

### Adding a Minecraft version

1. In `settings.gradle.kts`, add the version to the `mc(...)` calls:
   ```kotlin
   mc("1.21.1", listOf("neoforge"))
   mc("1.21.3", listOf("neoforge"))   // new
   ```
2. Create `versions/1.21.3-neoforge/gradle.properties` with that version's
   `mod.mc_version`, `mod.mc_dep`, `deps.neoforge_version`, `deps.create_version` and
   `deps.parchment_version`. A version can only be added once Create supports it.
3. `./gradlew "Reset active project"` then build/test the new node.

Planned ladder (confirm exact dependency versions per target as they are added):
`1.21.1` → `1.21.3` → `1.21.4` → `1.21.5` → `1.21.6` → … and onward.

## Loaders

**Forge and NeoForge, not Fabric** (Will, 2026-10-08). Fundamentals is a Create add-on: Create and TFMG
ship NeoForge only on 1.21.1 and Forge only up to 1.20.1, so a Forge build means a 1.20.1 target.

## Feature direction (content)

1. **Materials as data** — element/material registry with properties (strength, heat resistance, …).
2. **Processing framework** — multi-stage chains (ore → concentrate → element → product), tag-driven.
3. **Tag interop** — expose `c:ingots/tungsten`, `c:rare_earths/*`, etc. so other mods consume outputs
   without knowing the source.
4. **Create integration** (required) — chains are built from Create processing (crushing, mixing,
   pressing, mechanical crafting) plus our own machines where Create has none.
5. **Material-property machines** — e.g. magnet strength read from material stats; leave an API seam
   for a future field simulation.

## Planned machines (Will, 2026-11-28)

Real plant first, each modelled on how it actually works, with real numbers; the sci-fi ones grounded in published research.

1. **A real fission plant** (built in 0.38): a pressurised-water reactor whose heat makes steam that turns a turbine, condensed and
   rejected through a cooling tower; Create: Nuclear's one-box reactor turns heat straight into rotation and has no steam loop,
   vents, turbines or tower. Wanted as working parts, not decoration: the turbine hall where the shaft meets the drive line, a
   cooling tower (one rising through the volcano rock would look the part), vent stacks (TFMG smokestacks). Zircaloy cladding and
   hafnium control rods are the reactor sinks the zirconium and hafnium chains lack (see TODO).
2. **Particle accelerator**: a cyclotron, then a linac; isotopes fission cannot make, a calibration source for the muon telescope.
3. **Refrigeration and air separation**: a vapour-compression cycle for cold rooms and ice plants; a cryogenic column splitting air
   into liquid nitrogen, oxygen and argon (feeds the cryostat and the chemistry).
4. **Desalination and water treatment**: reverse osmosis and multi-stage flash at their real energy costs; brine to the halite and
   lithium chains.
5. **Machine tools and additive manufacturing**: lathe and CNC mill for precision parts, then metal powder-bed fusion.
6. **Telecom**: telegraph, radio links, fibre optics, carrying redstone and display data between bases.
7. **Coilgun then railgun**: electromagnetic launchers on the battery banks, beside Big Cannons' chemical guns.
8. **Powered exoskeleton**: lifting and carrying assistance on battery packs.
9. **Fusion reactor** (grounded sci-fi): a tokamak with superconducting magnets, D-T fuel bred from lithium blankets, plasma
   stability to keep.
10. **Plasma window / force field**: plasma windows are real (they hold vacuum against air in accelerators); scaled up, barriers
    that stop mobs and gas but pass the player.
11. **Cloud seeding / weather control**: silver iodide rockets or a ground generator; reads with the barometer.
12. **Survey drones**: autonomous scouts that fly a pattern and return survey records for the holotable.

## Housekeeping

- [x] Add a mod icon (`src/main/resources/assets/fundamentals/icon.png`) and the `logoFile` reference.
- [ ] Decide on and wire up a publishing pipeline (Modrinth/CurseForge) if releasing.
- [x] Mirror this multi-version + multi-loader setup in the **wildspell** repos —
      tracking issues filed (see `NOTE-wildspell.md`).
