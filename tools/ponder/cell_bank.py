from build_ponder import compound, integer, int_array

SCENE = "cell_bank"
SIZE = (9, 4, 7)

HEADER = "Storing power in cell banks"
TEXTS = [
    "Each cell bank block is a cubic metre of racked cells with their bus bars, management and cooling. NMC lithium-ion holds 200 kWh, LFP lithium-ion 140 kWh, lead-acid 40 kWh and a supercapacitor bank 1.5 kWh.",
    "Blocks of one kind join as Create's tanks do, up to three by three and eight high. Each layer is one series string, about 110 V, so height adds volts; blocks side by side add capacity. A supercapacitor layer is 125 V full, and its voltage falls as it empties.",
    "A bank charges while its network carries a source at more volts than the bank holds, taking only what the other loads leave over. When it is the highest source on its network and something draws, it gives power back at its own voltage.",
    "Each kind takes and gives at its own rate: NMC half its capacity an hour in and all of it out, LFP half either way, lead-acid a tenth in and a fifth out, a supercapacitor its whole charge in under a minute. NMC returns 92% of what it took, LFP 95%, lead-acid 80%, a supercapacitor 98%, though it leaks a tenth of its charge a day.",
    "A redstone signal on any block holds the bank: it still charges, but gives nothing back. A comparator reads its charge.",
    "Taken down, a block keeps its charge as an item. Set into a bank, it shares the bank's charge: the management holds every block level.",
    "The panel at the foot of each outside face shows the charge; a lead-acid rack has a voltmeter. Goggles give the charge, the power flowing, the terminal volts and the bank's size in amp-hours.",
]

KWH = 3.6e6


def blocks():
    blocks = [(x, 0, z, "minecraft:white_concrete", {}, None) for x in range(9) for z in range(7)]
    for x, kind, kwh, soc in ((1, "nmc", 200, 0.8), (3, "lfp", 140, 0.6), (5, "lead_acid", 40, 0.3), (7, "supercapacitor", 1.5, 0.9)):
        blocks.append((x, 1, 1, f"fundamentals:{kind}_cell_bank", {}, compound({"Stored": integer(int(kwh * KWH * soc))})))
    controller = (3, 1, 3)
    for x in (3, 4):
        for y in (1, 2):
            for z in (3, 4):
                nbt = {"Stored": integer(int(140 * KWH * 0.6))}
                if (x, y, z) == controller:
                    nbt.update(Width=integer(2), Height=integer(2))
                else:
                    nbt["Controller"] = int_array(controller)
                blocks.append((x, y, z, "fundamentals:lfp_cell_bank", {}, compound(nbt)))
    blocks += [(5, 1, 4, "tfmg:creative_generator", {}, None),
               (2, 1, 3, "minecraft:lever", {"face": "wall", "facing": "west", "powered": "false"}, None),
               (3, 1, 5, "minecraft:comparator", {"facing": "north", "mode": "compare", "powered": "true"}, None)]
    return blocks
