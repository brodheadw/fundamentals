package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/spent_fuel.py.
public final class SpentFuelPonderText {

    public static final String HEADER = "From spent fuel to the repository";
    public static final String[] TEXTS = {
            "A fuel assembly is spent after four and a half game days at full power. The reactor discharges it at once as a spent fuel rod into a chest or other store set on the vessel head, or loose on top of the head.",
            "A bismuth ingot in that store takes neutrons as Hanford's slugs did: one turns to irradiated bismuth for each rod burnt.",
            "Spent fuel cools only under water. Drop it into a pool, where it glows Cherenkov blue and does not despawn; after a day it is cooled spent fuel. Out of the water the count waits.",
            "Cooled fuel can be reprocessed by PUREX: dissolved in nitric acid in a heated mixer, it gives back uranium dioxide and high-level waste, and a quarter of the time plutonium dioxide.",
            "The waste is vitrified, melted with borosilicate glass in a superheated mixer. A canister takes four of vitrified waste, or two of cooled spent fuel as it is.",
            "A waste canister irradiates anyone within eight blocks until it is entombed: below y 0, every face against deepslate, tuff or clay.",
    };

    private SpentFuelPonderText() {}
}
