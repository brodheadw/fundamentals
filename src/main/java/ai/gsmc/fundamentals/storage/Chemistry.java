package ai.gsmc.fundamentals.storage;

/**
 * What a cell bank is built of. Each block is a cubic metre of rack: the cells, their bus bars, the battery management and the
 * cooling, so the energy is what a grid installation holds per cubic metre of racking, not what one bare cell does. A layer is one
 * series string of modules; layers stacked are in series, so height adds volts, and blocks side by side are in parallel, adding
 * amp-hours. Real: Tesla Megapack 2 XL (LFP) 3.9 MWh in about 40 m³ of container; NMC racks 200-250 kWh/m³; stationary flooded
 * OPzS lead-acid racks about 40 kWh/m³; Maxwell's 125 V supercapacitor modules about 2 Wh/l.
 */
public enum Chemistry {
    // 30 NMC cells of 3.7 V; 0.5C in, 1C out; 92% round trip; 2% a month self-discharge.
    NMC("nmc", 200, 30, 3.7, 0.5, 1.0, 0.92, 0.02, false),
    // 34 LFP cells of 3.2 V: less dense than NMC but safer and longer-lived; 140 kWh, 0.5C both ways, 95% round trip, 3% a month.
    LFP("lfp", 140, 34, 3.2, 0.5, 0.5, 0.95, 0.03, false),
    // 54 flooded cells of 2.0 V; C/10 in, C/5 out, 80% round trip, 5% a month.
    LEAD_ACID("lead_acid", 40, 54, 2.0, 0.1, 0.2, 0.80, 0.05, false),
    // Electric double-layer: a 125 V string of 2.7 V cells (46 in series); 100C either way, 98% round trip, but it leaks 10% a day.
    EDLC("supercapacitor", 1.5, 46, 2.72, 100, 100, 0.98, 1 - Math.pow(0.9, 30), true);

    public final String id;
    /** Energy one block holds full, in joules. */
    public final double joules;
    public final int cellsPerLayer;
    public final double cellVolts;
    /** The most it takes and gives, as multiples of its capacity an hour. */
    public final double chargeC, dischargeC;
    /** The share of what it takes that it gives back, either way the square root of the round trip. */
    public final double roundTrip;
    /** The fraction of its charge it loses a month standing, as an exponential decay. */
    public final double selfDischargeMonthly;
    /** A capacitor's voltage follows its charge, V = Vrated·√(E/Emax); a battery holds near its nominal. */
    public final boolean capacitive;

    Chemistry(String id, double kWh, int cellsPerLayer, double cellVolts, double chargeC, double dischargeC, double roundTrip,
              double selfDischargeMonthly, boolean capacitive) {
        this.id = id;
        this.joules = kWh * 3.6e6;
        this.cellsPerLayer = cellsPerLayer;
        this.cellVolts = cellVolts;
        this.chargeC = chargeC;
        this.dischargeC = dischargeC;
        this.roundTrip = roundTrip;
        this.selfDischargeMonthly = selfDischargeMonthly;
        this.capacitive = capacitive;
    }

    /** One layer's volts, full: 111 V NMC, 109 V LFP, 108 V lead-acid, 125 V supercapacitor. */
    public double layerVolts() {
        return cellsPerLayer * cellVolts;
    }

    /** One layer's volts at this state of charge. */
    public double layerVolts(double soc) {
        return capacitive ? layerVolts() * Math.sqrt(Math.clamp(soc, 0, 1)) : layerVolts();
    }

    public double efficiency() {
        return Math.sqrt(roundTrip);
    }

    /** The share of the charge kept from one tick to the next. */
    public double keptPerTick() {
        return Math.pow(1 - selfDischargeMonthly, 1.0 / (30 * 24 * 3600 * 20));
    }
}
