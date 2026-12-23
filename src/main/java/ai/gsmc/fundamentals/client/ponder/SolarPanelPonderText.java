package ai.gsmc.fundamentals.client.ponder;

// Written by tools/build_ponder.py; edit the words in tools/ponder/solar_panel.py.
public final class SolarPanelPonderText {

    public static final String HEADER = "Making power from sunlight";
    public static final String[] TEXTS = {
            "A panel rack is the frame. Right-click it with a photovoltaic panel to mount the panel; the panel faces the way the rack does.",
            "Each panel is a source on The Factory's grid at 120 V. It makes up to 200 W in full sun, following the sky light on the block above it: less at dawn and dusk and under rain, nothing at night.",
            "It needs open sky straight above it. Shade it with any block and it makes nothing.",
            "Electric blocks that touch share a network. Panels against a cell bank charge it by day, and the bank carries the load after dark. A source only charges a store holding fewer volts than it pushes, so 120 V panels can never charge a bank two layers high.",
            "Goggles on a panel show the sunlight it gets out of fifteen and the watts it is making.",
    };

    private SolarPanelPonderText() {}
}
