# Create: Love and War — Fixed NeoForge 1.21.1 Fork

A bug-fixed, drop-in compatible fork of the standalone **NeoForge 1.21.1** port of **Create: Love & War** for **Create 6.0.10+**.

Maintains **100% world and item save compatibility** (`createloveandwar` namespace, blockstates, BlockEntity NBT, and `DataComponents`) so existing worlds can swap JARs without losing placed machines, blocks, or crafted firearms.

## Requirements
- **Minecraft:** `1.21.1`
- **Modloader:** `NeoForge 21.1.x` (tested against `21.1.268`)
- **Dependencies:** `Create 6.0.10+` *(standalone — does not require Flan's Mod)*
- **Optional:** `JEI` (full recipe & catalyst support included)

## Key Fixes Over `1.3.10-1.21.1`
- **JEI & Recipes:**
  - Implemented missing `registerRecipeCatalysts` in `LAWCompatJEI` so pressing Uses (`U`) on the Drawing Press, Stamping Press, Fluid Tank, Thermostat, and all 6 Gunsmithing Workbenches displays their recipes.
  - Added a dedicated **Gunsmithing Fabrication** JEI category (`GunFabricationCategory`) covering all 46 workbench gun recipes, per-tier workbench catalysts, and a clickable recipe arrow in the Workbench UI.
  - Fixed JEI category namespaces (`createloveandwar:*`), slot clipping (`177x70` backgrounds), Sequenced Assembly press animations, and added a JEI info page for `Thermostat` -> Fractionating Column conversion.
  - Added missing crafting & stonecutting recipes for all **9 Tungsten building blocks** (`stairs`, `slab`, `wall`, `button`, `pressure_plate`, `door`, `trapdoor`, `fence`, `gate`) and `smooth_asphalt_slab`, plus the missing `createloveandwar:plastic` item tag for `splashing/white_plastic`.
- **Blocks, Textures & Machines:**
  - Fixed missing Flywheel partial models (`LAWPartialModels`) and connected textures (`DistillationColumnCTBehavior`) by registering them during early client model loading, and pointed `DrawingPressInstance` / `StampingPressInstance` to their own press head models.
  - Added `cutout_mipped` / `cutout` render types, missing `particle` textures, `.noOcclusion()`, table collision shapes, and inventory-dropping on break to the Presses, Fractionating Column gauges, and all 6 Gunsmithing Workbenches.
  - Fixed **Stamping Press** ignoring installed templates on belts/depots and deleting stacked templates when inserting.
  - Fixed **Fractionating / Distillation Column** never rendering boiler gauges (`occludedDirections`), stalling after chunk reload, and `Thermostat` conversion losing tank fluids or skipping client block updates.
- **Weapon Sights, Scope Overlays & 3D Attachments:**
  - Corrected first-person ADS sight alignment (`0.50F` -> `0.52F` arm-transform compensation) and stabilized walk bobbing / camera turn sway while aiming down sights.
  - Implemented 3D rendering of installed attachments (`Red Dot Sight`, `Telescopic Sight`, `SUIT Sight`, `Laser Scope`, barrels, grips, stocks) and workbench paintjobs on guns, automatically hiding default iron sights when `hideDefaultMesh` is enabled.
  - Fixed sight attachment `eye_line` composition, `fov_factor` zoom calculation, attached scope reticle overlays (`suit_scope` / `krag_scope`), red-dot override of integral scopes, and dual-sight toggle switching (`Krag`, `Scoped Lebel`).
  - Added shift-click attachment installation and green/dimmed slot compatibility highlights & tooltips in `WorkbenchScreen`.
- **Ammo Pouches & Misc Fixes:**
  - Implemented full `AmmoPouchItem` loading/unloading (both hold & right-click auto-fill / sneak-right-click unload in hand, and Vanilla Bundle-style right-clicking in inventory) and wired `GunReload` + HUD reserve counters to draw rounds directly from pouches.
  - Removed duplicate `YELLOW_PLASTIC` creative tab entry, added missing `MAGAZINE_UPGRADE` to the creative tab, restored built-in optional datapacks/resourcepacks (`no_oil`, `simple_brass`, `vender_compat_data`, `vender_compat_art`), and fixed a `NoClassDefFoundError` on Catnip `VecHelper` in `RobotdogEntity`.

## Building & Releases
Requires **JDK 21**:
```bash
./gradlew clean build
```
The compiled mod JAR (`createloveandwar-1.3.11-1.21.1.jar`) is output to `build/libs/`.

### Automated GitHub Releases
Pushing any `v*` tag (e.g., `v1.3.11-1.21.1`) or running the **Build & Release** workflow in GitHub Actions automatically compiles the JAR with JDK 21 and attaches it to **GitHub Releases**.

## Credits & Attribution
- **Original Mod (*Create: Love & War*, 1.20.1):** **PrototypeTheta (Proto)** & **Alcoholism** — licensed under the MIT License ([Modrinth](https://modrinth.com/mod/create-love-and-war)).
- **Standalone NeoForge 1.21.1 Port Base:** **PrettyBlackRat** & 1.21.1 port contributors ([Modrinth](https://modrinth.com/mod/create-love-war-neoforge), `LICENSE_createloveandwar`).
- **Vendored Sound, Animation & Muzzle Flash Assets (`assets/flansmod/`):** From **Flan's Mod: Reloaded** (`0.4.316`), MIT-licensed — see `src/main/resources/assets/flansmod/ATTRIBUTION.txt`.
