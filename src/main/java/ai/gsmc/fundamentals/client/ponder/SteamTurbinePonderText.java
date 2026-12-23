package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/steam_turbine.py.
public final class SteamTurbinePonderText {

    public static final String HEADER = "Turning steam into electricity";
    public static final String[] TEXTS = {
            "The turbine-generator comes as a kit. It stands on the line of its shaft, three blocks up, and runs fourteen blocks away from you over its condenser, seven wide and six high. Break any part and the kit comes back.",
            "Steam from the reactor's drum goes in at the stop valves at the far end, through the high- and low-pressure turbines, and down into the condenser.",
            "The generator at your end gives The Factory's grid what its load draws at 690 V, as much as the steam allows: 24 MW at full steam and a 40 \u00b0C condenser.",
            "The cycle gets three quarters of what Carnot allows between the 280 \u00b0C steam and the condenser. The condenser sits some 22 K above the air's wet-bulb temperature, so the turbine gives more on a cold, dry day than a humid, hot one.",
            "The heat it cannot use goes into cold circulating water, fresh or sea water, piped in low on the left-hand side, seen from the generator, and out 10 K warmer at the port beside it: about 1,200 kg a second at full output.",
            "The condensed steam gathers in the hotwell and leaves on the right-hand side as feedwater. Pump it back to the reactor's steam generator.",
            "Short of circulating water the condenser heats, its pressure rises and the turbine gives less. Past 65 \u00b0C, 25 kPa, it trips on low vacuum and stays off until the condenser is below 50 \u00b0C.",
            "Goggles show the output against what the steam allows, the steam flow, the condenser's pressure and temperature, the cycle's efficiency and the water. A comparator reads the output.",
    };

    private SteamTurbinePonderText() {}
}
