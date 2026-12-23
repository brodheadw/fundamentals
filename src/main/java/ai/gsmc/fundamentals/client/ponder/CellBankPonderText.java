package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/cell_bank.py.
public final class CellBankPonderText {

    public static final String HEADER = "Storing power in cell banks";
    public static final String[] TEXTS = {
            "Each cell bank block is a cubic metre of racked cells with their bus bars, management and cooling. NMC lithium-ion holds 200 kWh, LFP lithium-ion 140 kWh, lead-acid 40 kWh and a supercapacitor bank 1.5 kWh.",
            "Blocks of one kind join as Create's tanks do, up to three by three and eight high. Each layer is one series string, about 110 V, so height adds volts; blocks side by side add capacity. A supercapacitor layer is 125 V full, and its voltage falls as it empties.",
            "A bank charges while its network carries a source at more volts than the bank holds, taking only what the other loads leave over. When it is the highest source on its network and something draws, it gives power back at its own voltage.",
            "Each kind takes and gives at its own rate: NMC half its capacity an hour in and all of it out, LFP half either way, lead-acid a tenth in and a fifth out, a supercapacitor its whole charge in under a minute. NMC returns 92% of what it took, LFP 95%, lead-acid 80%, a supercapacitor 98%, though it leaks a tenth of its charge a day.",
            "A redstone signal on any block holds the bank: it still charges, but gives nothing back. A comparator reads its charge.",
            "Taken down, a block keeps its charge as an item. Set into a bank, it shares the bank's charge: the management holds every block level.",
            "The panel at the foot of each outside face shows the charge; a lead-acid rack has a voltmeter. Goggles give the charge, the power flowing, the terminal volts and the bank's size in amp-hours.",
    };

    private CellBankPonderText() {}
}
