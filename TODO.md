# TODO

What's agreed but not built, in the order it's likely to go. The working plan behind all of it is `docs/PLAN.md`.

## Rare earth plant

- **Scrub section.** Real batteries have extraction, scrubbing and stripping sections, with a dilute-acid scrub feed in the
  middle; we fold the scrub into the stage count. Modelling it means a third feed port per battery and a scrub acid.
  Deferred by Will on 2026-10-08.
- **Cracking loose ends.** Bastnäsite's liquor is the shared mixed liquor, so it parts in monazite's proportions though its
  cerium has gone to the cerium concentrate; the leach gives half the liquor instead. The carbonate precipitation's sodium
  sulfate and the carbon dioxide the carbonate gives off in acid are not modelled, nor ammonium sulfate as the clay's
  lixiviant.
- **Thorium handling.** Carrying thorium residue should slowly hurt (a radiation effect), and a lead-lined cask should
  carry it safely. Deferred the same day.
- **Oxidation loose ends.** Vanilla's iron block and the Factory's steel block don't rust (Create's weathered iron block
  is the obvious last stage); NdFeB, which really corrodes unless nickel-plated, doesn't age; an aged stack shows its stage
  only in the tooltip, not its texture; items carried by hoppers or sitting in Create's vaults and toolboxes age only
  when a player opens a container they land in; there is no desiccant; and calcium and lithium tarnish but never crust
  through, since nothing here holds the crust.
- **Magnet loose ends.** The magnetomigration cell takes any magnet but ignores its grade, and the heat that weakens a real NdFeB block (it reads the heat only for the ions' susceptibility); and a motor, generator or electric pump rebuilt in the grid takes one magnet where it was built with two or three. Alnico is one cast-and-treated step with no field anneal of its own, sintered NdFeB has no pressing or
  sintering step, and grain-boundary diffusion (terbium on a finished magnet) is folded into the melt.
- **Temperature consumers.** `Heat.at` exists (the `heat` package). Still to hang on it: the tiers Create's recipes use
  as thresholds on the number, and tarnish rate. The Wildspell Magic
  side is wildspell-magic#7 (Freezing Grasp and Noon push on it, and spells read it back).
- **Liquid loose ends.** Only water-based fluids freeze: heavy oil past its pour point, bromine, osmium tetroxide and the
  melts below their freezing points still flow. A fluid's temperature is its process's or the heat round it, never carried
  or cooled along a line, so Bayer liquor is 145 °C in any pipe. A tank past its boiling point only warns; the extractants
  ignite only from a burst pipe, never an open pipe end; and the mixer-settler and magnetomigration cell show no properties.
  The FluidType density and viscosity of our reagents are still the old two values, not the table's.
- **Thermometer loose ends.** A type K past 1,260 °C pegs where a real one drifts as its chromel oxidises, and a mercury gauge below
  −39 °C pegs where its column would freeze. The cinnabar retort gives off no SO2 (there is no fluid for it), mercury has no use
  beyond the gauge, and the gauges have no Ponder scene.
- **Hard-rock monazite washes like the sand.** Monazite from a carbonatite top or a quartz vein drops the same raw monazite
  as the beach placer and washes without grinding, as placer and vein cassiterite do. Real vein ore is crushed and milled first.
- **Gadolinium**'s real uses are neutron absorption and MRI contrast and the pack has neither; it only stands in for some
  neodymium in NdFeB. Thulium, ytterbium and lutetium oxide have no sink at all.

- **Scandium by-product routes.** Most real scandium comes off nickel laterite acid leach (HPAL) liquor and bauxite residue,
  pulled by P204 and stripped with caustic soda. Thortveitite is modelled, and red mud leaches straight to scandium liquor in
  hydrochloric acid with no solvent-extraction step and no iron or rare earths dissolving with it; laterite smelts whole.
  Thortveitite's yttrium is not recovered.
- **Magnetic separation loose ends.** The magnetomigration line hands over the battery's exact products, so the few per cent
  of diamagnetic lutetium and weak ytterbium in the late heavies go with them to the magnet, where a real cell would leave
  them behind. Its 50 mB batch is fixed and does not grow with the line, the liquor in the cells is not drawn, and it has no
  Ponder scene and no line in the showcase.

## Fission plant

- **Fission plant loose ends.** Not seen in the game client yet: the three meshes, their lighting, the plume and the turning coupling
  were checked only in an offline render. No soluble boron, so the rods hold the whole excess and one redstone step is worth up to
  1,600 pcm mid-core; the rod stops keep that safe but coarse. The turbine takes its steam as saturated at 280 °C whatever the steam
  generator made it at, and the condenser's cooling water as the local wet bulb plus the tower's design approach rather than the
  pond's own temperature. No moisture separator reheaters, feedwater heaters (folded into the cycle's efficiency), containment
  building, auxiliary feedwater or residual heat removal; the charging pumps make up coolant only while the coolant pump has power.
  No Ponder scene or book page.

## Other metals

- **Battery loose ends.** Grids are sawn from antimonial lead plate, not cast. Nickel-cadmium waits on cadmium
  (`c:ingots/cadmium`). The hydride cell's electrolyte is caustic soda where real cells use potassium hydroxide (potash is in now;
  it wants a potassium chlor-alkali cell), the lithium-ion electrolyte has no linear carbonate (dimethyl carbonate wants
  methanol), and the precursor's sodium sulfate is not kept. The accumulator holds the same charge whatever its cells.
- **Slag is one item.** The Factory Must Grow's slag stands for every smelt's, so the alumina slag of a thermite or the
  magnesium fluoride of the beryllium reduction re-smelts in the bloomery for iron as a bloomery's fayalite does, though neither
  holds any.
- **Create's zinc ore.** Zinc now reaches Create's zinc ingot (and so its brass), but Create's own zinc ore still generates
  and smelts in a furnace.
- **Tin loose ends.** The niobium, tantalum and tungsten a hard-rock tin concentrate carries are not recovered (wolframite is mined
  on its own), the hardhead liquation leaves goes to slag rather than back to the smelter, and electrolytic tin refining is not
  modelled. Placer cassiterite still wants a pickaxe like the vein ore.
- **Tungsten, molybdenum and rhenium loose ends.** The wolframite digest leaves no iron-manganese hydroxide residue and the APT step no
  spent sodium liquor; scheelite has only the acid route, not the soda-ash autoclave most of it now goes through. Tungsten carbide is not
  cobalt-cemented. Only a tantalum nugget's worth of the superalloy's tantalum (6.5 per cent of CMSX-4) is its own; the rest is folded into its tungsten.
  Molybdenum steel carries no chromium and takes the trioxide where many melt shops add ferromolybdenum. Rhenium comes a few times
  richer than the best real molybdenite, and none is recycled from superalloy scrap or spent catalyst as a quarter of it really is.
  Tungsten plate was dropped for want of an honest sink: heavy-alloy weights, X-ray targets and furnace heat shields have no machine here.
- **Lithium loose ends.** The salt-flat brines (about a third of supply: pond evaporation, then soda ash) are not modelled, as the pack
  has no such brine and seawater's 0.2 ppm is no ore. The acid roast's leached aluminosilicate and the sodium sulfate the carbonate step
  leaves are not given, and lithium carbonate's own uses (cathodes, glass and ceramics) have no sink.
- **Graphite, antimony, niobium, tantalum, potash and gold loose ends.** Graphite's flotation is one cell, not the rougher and the
  regrinds that keep the flakes large, and graphite has no anode, crucible or refractory use yet. Stibnite is reduced from its oxide only;
  the iron-precipitation smelt and the trioxide's flame-retardant use are not modelled. The columbite digest folds the MIBK extraction,
  scrub and strip into one step, and niobium never becomes metal (no superconducting wire or Nb-Ti sink). Potash is hot-leached, where most
  Saskatchewan potash is floated, and the fertiliser it is for is another chain's. Gold has no cyanidation: hydrogen cyanide wants methane.
  Vanilla gold ore still generates in its blobs beside the new deposits.
- **Platinum group loose ends.** The reef's minerals join the matte at the leach rather than being floated and smelted with
  it, and the converter matte leach and nickel electrowinning each fold two refinery steps into one. The gold, silver,
  selenium and tellurium a real concentrate carries, sperrylite's arsenic, and copper's own anode slimes (the other
  by-product source) are not modelled. Osmium tetroxide is a pipe-only fluid: it neither fumes nor blinds.
- **Silver loose ends.** Every galena bullion carries the same silver; the Parkes crust is cupelled directly, its zinc burnt
  to oxide, where the works retorted the zinc off first; cupellation is a heated basin, not a reverberatory hearth; and
  Moebius electrorefining, cyanidation and the copper anode slimes are not modelled. Litharge in lead glass waits.
- **Cobalt blue** uses roasted cobaltite directly; a cobalt oxide form would be cleaner.
- **Nickel and cobalt loose ends.** The Congo's copper-cobalt ores (heterogenite, carrollite), three quarters of real cobalt, are not
  modelled; cobalt comes off the nickel refinery's sulfate liquor or cobaltite. Laterite has no high-pressure acid leach (HPAL) to
  mixed hydroxide, so no cobalt or scandium off it, and no nickel pig iron grade below ferronickel. The cobalt extraction folds
  extraction, scrub and strip into one vat step on P507 rather than a mixer-settler battery on Cyanex 272, which the mod does not make.
  The Mond volatiliser folds the 400 °C reducer and the 50 °C volatiliser into one heated vat, and copper is not leached out of
  the roasted matte first. The carbonyl's delayed oedema is kept in memory and lost on a restart; nickel carbonyl has no item
  form. Sulfur dioxide comes only off nickel and cobalt sulfides roasting on campfires and in furnaces: chalcopyrite, sphalerite,
  galena and molybdenite roasts, the bloomery's matte smelt and the converter give off none, and it is not a fluid to make acid of.
- **Arsenic.** Roasting cobaltite really gives off arsenic trioxide. It is not an item yet, and a campfire roast has only
  one output. (Chlorine, the other missing by-product, now comes off the molten-chloride electrolyses.)
- **Chromium loose ends.** Ferrochrome smelts in a superheated basin; The Factory Must Grow's arc furnace (a firebrick vat on
  three graphite electrodes) is the truer submerged-arc furnace but its vat needs yttria here, so it waits. The chromate
  leach folds into the roast, the dichromate step makes no sodium sulfate, and electrolytic chromium is not modelled.
  UG2 chromite carries the platinum metals, which should come off the wash into the platinum group concentrate.

- **Titanium loose ends.** Ilmenite smelts in a superheated basin rather than the Factory's arc furnace (the same yttria wait as
  ferrochrome), and the cast iron it gives is not the high-purity pig iron Sorel sells. Chlorination makes no CO, CO2 or ferric
  chloride and the tetrachloride's distillation folds into it; the chloride process burns it in air, not oxygen. The sulfate
  pigment route, the Becher and synthetic-rutile upgrades, and leucoxene are not modelled. Magnesium has no Pidgeon route
  (dolomite and ferrosilicon are not in the mod) and no sink of its own beyond the Kroll loop.
- **Aluminium loose ends.** The Bayer liquor precipitates unseeded (real precipitators are seeded with recycled gibbsite), there
  is no desilication step, and red mud's iron, titania and rare earths are not recovered. The chlor-alkali cell folds brine purification (calcium and
  magnesium have to come down to parts per billion for the membrane) into dissolving salt; seawater reaches it only as salt. The pot
  burns coke rather than a prebaked anode, its bath takes no aluminium fluoride make-up, and the fluoride fume is any vat holding
  cryolite. Cobalt blue and the reforming catalyst still take bauxite powder where real ones take alumina.
- **Titanium pipework loose ends.** There is no glass, encased or smart titanium pipe, and the pump's cog and the valve's pointer
  are Create's copper ones. All chlorine counts as dry, so it eats titanium even where a real line's would be wet. Plastic has one
  softening point, polyethylene's, where PVC really goes soft nearer 80 °C, and a plastic pipe softens only while it carries
  something; the plastic magnetomigration cell and mixer-settler casing never soften, and a cell's liquor can be read hotter than
  the 105 °C or so it would boil at.
- **Zirconium and hafnium loose ends.** Most zirconium metal and nearly all hafnium go into reactors (Zircaloy, zirconium with a
  per cent and a half of tin, clads the fuel; hafnium makes control rods): the fission plant's fuel assemblies and hafnium rod
  clusters are those sinks now, though a core takes only 25 assemblies and nine clusters. The extractive distillation is one basin with salt for
  the potassium chloroaluminate melt; the MIBK-thiocyanate and TBP solvent extractions are not modelled, nor is alkali fusion of zircon or
  baddeleyite. Zircon carries no uranium or thorium here, the chlorination makes no silicon tetrachloride, and hard-rock zircon washes
  without grinding as the sand does. Yttria still lines the fireproof vat where zirconia belongs.
- **Beryllium loose ends.** The alum the aluminium of beryl crystallises out as, and the ammonium sulfate and ammonium fluoride the route
  gives off, are not modelled; nor is solvent extraction of the sulfate with D2EHPA. Beryllium's light, stiff aerospace parts and X-ray
  windows have no sink, nor non-sparking tools. The dust hazard is acute (a cough and nausea while it is breathed) where berylliosis is
  chronic, and dust in a chest, on a belt or in a vat is harmless.
- **Manganese loose ends.** Ferromanganese goes only into Hadfield steel; the little manganese every ordinary steel takes as
  deoxidiser and desulphuriser, silicomanganese, and electrolytic manganese metal are not modelled. Pyrolusite is near pure
  MnO2, so the furnace's iron comes in as a nugget rather than with the ore.
- **Primary molybdenum.** Molybdenite rides only in the porphyry stock, about one part to thirty of the copper; the Climax and
  Henderson kind of deposit, mined for molybdenum alone and half the world's supply, is not generated.
- **Alloy shorthand.** Alumel's manganese and silicon are folded into its aluminium; bell metal is the same bronze as the
  bearings, not a richer tin bronze.

## Reagents

- **Phosphoric acid has no sink** now that the extractants are made from phosphorus trichloride. Its real ones are
  fertiliser and phosphating steel; the old route to phosphorus, phosphoric acid distilled with charcoal, is another.
- **White phosphorus** ignites in air at about 30 °C and is kept under water. It is an inert item for now.
- **Chlorine, phosphorus trichloride and titanium tetrachloride** are pipe-only fluids, so they neither fume nor poison. If they ever stand in
  the world they belong with the fuming acids in the fume handling.
- **Acid strength.** Every acid is one strength, so hydrochloric acid always fumes as the concentrated acid does and nitric
  acid always leaves aluminium alone as the concentrated acid does; dilute nitric really does attack aluminium.

- **Salt loose ends.** Seawater is told from fresh water by biome (ocean and beach), so a pool dug on a beach is sea and a
  lagoon in a river biome is not; it is no block of its own and pours out as water, so poured seawater still waters crops
  (seawater refuses to hydrate farmland, but never stands in the world to try). Desalination is the salt pan's condensate,
  not a membrane or a flash plant of its own. Salt domes (halite plugs under a gypsum-anhydrite cap) are not generated: halite is
  only in the evaporite beds. Bittern's potash is not drawn off, and bromine comes off it by steaming-out only (the air-blown
  process for seawater is not modelled).
- **Bromine's real sinks.** Flame retardants (half the world's bromine), calcium bromide drilling brines, ethylene dibromide for
  leaded petrol and silver bromide for film are not modelled; the halogen lamp is its one use. Titanium holds it unharmed,
  though dry bromine attacks titanium as dry chlorine does.

## Plastics

- **Plastics loose ends.** Polyethylene and polypropylene are one molten plastic, as TFMG has it. A dyed tank or pipe breaks
  back to a plain one, a dyed pipe wrenched to glass or encased loses its dye, and tanks of different colours still join (the
  next dye colours the whole tank). The Factory's plastic block takes only the milky colour: it is a full block that hides its
  neighbours' faces, so translucent it would show holes, and making it not do so means a mixin on another mod's block. PVC's stabiliser and plasticiser are not modelled.

## Pack and tooling

- **Fundamentals in the Wildspell pack.** Not in it yet; adding it brings TFMG in. Will's call.
- **Full-pack dev client.** Loading all of the pack's jars into the magic dev client crashed in the Aether's renderer
  registration on a mixin error (2026-10-08). The clean route is the real Modrinth profile with Fundamentals and TFMG
  added, not a dev client pretending to be the pack.
- **Modrinth gallery.** Still shows the old three-battery picture; the thirteen-battery tree deserves a shot.
