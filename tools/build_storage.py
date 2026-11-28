#!/usr/bin/env python3
"""The energy storage of 0.36: names, loot and recipes for the cell banks, the vanadium flow battery and the flywheel, and for the
supercapacitor's carbon and electrolyte and the vanadium electrolyte. Textures and models are paint_storage.py's."""
from common import DATA, fluid, mixing, read_lang, result, result_fluid, vat, write, write_lang

RECIPES = DATA / "recipe/storage"
CHEMISTRIES = {"nmc": "NMC Lithium-Ion Cell Bank", "lfp": "LFP Lithium-Ion Cell Bank", "lead_acid": "Lead-Acid Cell Bank",
               "supercapacitor": "Supercapacitor Bank"}
BLOCKS = {**{f"{chem}_cell_bank": name for chem, name in CHEMISTRIES.items()}, "vanadium_flow_stack": "Vanadium Flow Battery Stack",
          "flywheel_store": "Flywheel Energy Store"}
ITEMS = {"lfp_cell": "LFP Cell", "activated_carbon": "Activated Carbon", "tetraethylammonium_tetrafluoroborate": "Tetraethylammonium Tetrafluoroborate",
         "supercapacitor_cell": "Supercapacitor Cell"}
LANG = {
    "goggles.fundamentals.readout.status.store_charging": "charging",
    "goggles.fundamentals.readout.status.store_discharging": "discharging",
    "goggles.fundamentals.readout.status.store_idle": "standing",
    "goggles.fundamentals.readout.status.store_full": "full",
    "goggles.fundamentals.readout.status.store_empty": "empty",
    "goggles.fundamentals.readout.status.store_dry": "no electrolyte",
    "goggles.fundamentals.readout.status.flywheel_spinning_up": "spinning up, the clutch slipping",
    "goggles.fundamentals.readout.status.flywheel_locked": "locked to the shaft",
    "goggles.fundamentals.readout.status.flywheel_driving": "driving the shaft",
    "goggles.fundamentals.readout.status.flywheel_still": "still",
    "goggles.fundamentals.readout.store_charge": "Charge",
    "goggles.fundamentals.readout.store_power": "Power",
    "goggles.fundamentals.readout.flywheel_speed": "Wheel",
    "goggles.fundamentals.readout.needs.store_held": "Held by a redstone signal: it charges but gives nothing back",
    "goggles.fundamentals.readout.needs.electrolyte": "Needs a tank of vanadium electrolyte against each end of the line",
    "goggles.fundamentals.store.charge": "%s%%, %s of %s",
    "goggles.fundamentals.store.in": "%s in, of %s at most",
    "goggles.fundamentals.store.out": "%s out, of %s at most",
    "goggles.fundamentals.store.still": "%s flowing, of %s at most",
    "goggles.fundamentals.store.terminals": "%s V; takes up to %s, gives up to %s; %s%% round trip",
    "goggles.fundamentals.cell_bank.size": "A %s by %s bank %s high, %s Ah",
    "goggles.fundamentals.flow_stack.line": "%s stacks in series; %s mB of electrolyte at the positive end, %s mB at the negative",
    "goggles.fundamentals.flywheel.taking": "Taking %s from the shaft; the clutch passes %s N·m",
    "goggles.fundamentals.flywheel.giving": "Giving %s to the shaft; the clutch passes %s N·m",
}


def item(id, count=1):
    return [{"item": id if ":" in id else f"fundamentals:{id}"}] * count


def tag(name, count=1):
    return [{"tag": name}] * count


def shaped(name, pattern, key):
    write(RECIPES / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": result(name)})


def recipes():
    # Steam at a red heat eats the charcoal into a sponge of pores, about a thousand square metres a gram; half the carbon leaves as water gas.
    mixing(RECIPES / "activated_carbon.json", item("minecraft:charcoal", 2) + [fluid("minecraft:water", 250)],
           [result("activated_carbon"), result_fluid("water_gas", 250)], "heated")
    # Tetraethylammonium from ethylene and ammonia, its tetrafluoroborate from boric acid in hydrofluoric acid, in one vat.
    vat(RECIPES / "tetraethylammonium_tetrafluoroborate.json",
        item("boric_acid") + [fluid("hydrofluoric_acid", 500), fluid("ammonia", 250), fluid("tfmg:ethylene", 500)],
        [result("tetraethylammonium_tetrafluoroborate", 2)])
    # The salt dissolved in acetonitrile, which propylene, ammonia and air give over the catalyst beside acrylonitrile (Sohio).
    vat(RECIPES / "supercapacitor_electrolyte.json",
        item("tetraethylammonium_tetrafluoroborate") + [fluid("tfmg:propylene", 250), fluid("ammonia", 250), fluid("tfmg:air", 500)],
        [result_fluid("supercapacitor_electrolyte", 500)])
    # Two carbon electrodes on aluminium foil, a paper separator between, wound and soaked: a 2.7 V, 3,000 F cell.
    mixing(RECIPES / "supercapacitor_cell.json", item("activated_carbon", 2) + tag("c:plates/aluminum") + item("minecraft:paper")
           + [fluid("supercapacitor_electrolyte", 250)], [result("supercapacitor_cell", 2)])
    # Vanadium pentoxide dissolved in sulfuric acid and reduced by oxalic acid to vanadyl sulfate, the carbon going off as its dioxide.
    mixing(RECIPES / "vanadium_electrolyte.json", item("vanadium_pentoxide", 2) + item("oxalic_acid")
           + [fluid("tfmg:sulfuric_acid", 500), fluid("minecraft:water", 500)],
           [result_fluid("vanadium_electrolyte", 1000), result_fluid("tfmg:carbon_dioxide", 250)], "heated")

    steel, board, wire = {"tag": "c:plates/steel"}, {"item": "tfmg:circuit_board"}, {"tag": "c:wires/copper"}
    # a rack: its cells, a steel frame, the copper bus and, for the lithium cells and the capacitors, the management board that balances them
    shaped("nmc_cell_bank", ["SBS", "CCC", "CWC"], {"S": steel, "B": board, "C": {"item": "tfmg:lithium_charge"}, "W": wire})
    shaped("lfp_cell_bank", ["SBS", "CCC", "CWC"], {"S": steel, "B": board, "C": {"item": "fundamentals:lfp_cell"}, "W": wire})
    shaped("lead_acid_cell_bank", ["SWS", "CCC", "CCC"], {"S": steel, "C": {"item": "fundamentals:lead_acid_cell"}, "W": wire})
    shaped("supercapacitor_cell_bank", ["SBS", "CCC", "CWC"], {"S": steel, "B": board, "C": {"item": "fundamentals:supercapacitor_cell"}, "W": wire})
    # steel end plates, copper current collectors, graphite felt and bipolar plates, the ion-exchange membrane on its ePTFE, PVC frames
    shaped("vanadium_flow_stack", ["TCT", "GMG", "PMP"], {"T": steel, "C": {"tag": "c:plates/copper"}, "G": {"tag": "c:dusts/graphite"},
                                                         "M": {"item": "fundamentals:eptfe_laminate"}, "P": {"tag": "c:plates/pvc"}})
    # the rim's tonne and a half of steel, its shaft through pedestal bearings, and the clutch it is driven through
    shaped("flywheel_store", ["PBP", "SKS", "PBP"], {"P": steel, "B": {"tag": "c:storage_blocks/steel"}, "S": {"item": "create:shaft"},
                                                     "K": {"item": "create:clutch"}})


def loot():
    for name in BLOCKS:
        entry = {"type": "minecraft:item", "name": f"fundamentals:{name}"}
        if name.endswith("_cell_bank"):
            # a block of cells keeps its charge when it is taken down
            entry["functions"] = [{"function": "minecraft:copy_components", "source": "block_entity", "include": ["minecraft:custom_data"]}]
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "bonus_rolls": 0, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def main():
    recipes()
    loot()
    lang = read_lang()
    lang.update({f"block.fundamentals.{name}": display for name, display in BLOCKS.items()})
    lang.update({f"item.fundamentals.{name}": display for name, display in ITEMS.items()})
    lang.update(LANG)
    write_lang(lang)
    print(f"wrote {len(BLOCKS)} storage blocks' names, loot and recipes")


if __name__ == "__main__":
    main()
