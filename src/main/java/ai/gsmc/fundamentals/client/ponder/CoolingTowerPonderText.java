package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/cooling_tower.py.
public final class CoolingTowerPonderText {

    public static final String HEADER = "Cooling the condenser's water in a natural-draft tower";
    public static final String[] TEXTS = {
            "The cooling tower comes as a kit: thirty-six blocks high and about thirty across its base, standing away from you. Its shell is solid; break any block of it and the tower comes down, giving back its kit.",
            "Pump the condenser's warm water into the inlet beside the controller. It is sprayed over the fill and falls through the air the tower's draft pulls in under the shell, into the pond below.",
            "Draw the cooled water off the pond at the controller and send it back to the condenser. The pond holds 370 m\u00b3.",
            "At the design wet bulb of 20 \u00b0C the tower passes about 1,200 kg of water a second, 50 MW at a 10 K range: about what one turbine rejects at full output. It passes less on a humid summer day and more in a frost.",
            "The heat goes mostly as the latent heat of the water that evaporates, 1.4 % of what passes; with the drift and the blowdown that keeps the salts from building up, 1.9 % is lost. Make it up with fresh water piped into the inlet.",
            "The white plume over the top is that evaporated water condensing in the air, bigger the more the tower is cooling. Goggles show the flow against what the weather allows, the pond and the losses; a comparator reads how full the pond is.",
    };

    private CoolingTowerPonderText() {}
}
