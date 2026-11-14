package net.phoenix.conflux;

import dev.toma.configuration.Configuration;
import dev.toma.configuration.config.Config;
import dev.toma.configuration.config.ConfigHolder;
import dev.toma.configuration.config.Configurable;
import dev.toma.configuration.config.format.ConfigFormats;

@Config(id = PhoenixConflux.MOD_ID)
public class ConfluxConfigs {

    public static ConfluxConfigs INSTANCE;
    public static ConfigHolder<ConfluxConfigs> CONFIG_HOLDER;

    public static void init() {
        CONFIG_HOLDER = Configuration.registerConfig(ConfluxConfigs.class, ConfigFormats.yaml());
        INSTANCE = CONFIG_HOLDER.getConfigInstance();
    }

    @Configurable
    @Configurable.Comment({ "Show the recipes that your discipline cannot use in the recipe viewer, marked with a",
            "diamond, instead of hiding them. Useful to see what the other paths get. Default: false" })
    public boolean showOtherDisciplineRecipes = false;

    @Configurable
    @Configurable.Comment({
            "Mobs in the Conflux dimensions. What spawns where is data: data/<namespace>/conflux/spawns/*.json."
    })
    public SpawnConfigs spawns = new SpawnConfigs();

    @Configurable
    @Configurable.Comment({
            "Link between Conflux and the Solaris map (only used when Solaris is installed)."
    })
    public SolarisConfigs solaris = new SolarisConfigs();

    public static class SolarisConfigs {

        @Configurable
        @Configurable.Comment({ "Whether the Solaris link is used at all. Default: true" })
        public boolean enabled = true;

        @Configurable
        @Configurable.Comment({
                "Gate Solaris map features inside the Conflux dimensions behind research: the basic map needs a",
                "chosen discipline, and the underground map, globe view and mob display need that discipline's",
                "commitment node. Default: false",
                "Off by default so it never changes an existing world. Either way the gate ids",
                "conflux:discipline, conflux:discipline/<id>, conflux:core/<id> and conflux:node/<node id> can be",
                "used from Solaris's own progressionGates server config."
        })
        public boolean gateMapFeatures = false;

        @Configurable
        @Configurable.Comment({
                "Pin the Conflux landforms (volcanoes, geysers, cenotes, floating islands...) a research team has",
                "found onto the Solaris map. Default: true"
        })
        public boolean landformMarkers = true;

        @Configurable
        @Configurable.Comment({
                "Draw where the physics of the landforms your team has found act on the Solaris map (updrafts, low",
                "gravity, conveyors, bounce pads, slick rock), and a live countdown above each geyser vent. Client side.",
                "Default: true"
        })
        public boolean landformZones = true;

        @Configurable
        @Configurable.Comment({
                "Paint the chasms of the Conflux Void (the places with no ground) as a deep abyss with twinkling stars on",
                "the Solaris map, instead of leaving them empty. Client side. Default: true"
        })
        public boolean voidChasms = true;

        @Configurable
        @Configurable.Comment({
                "Sculk Conflux: the world grows over the ground where players have spent time, and the Solaris map",
                "tints the chunks it knows. Server side for the growth. Default: true"
        })
        public boolean familiarityGrowth = true;

        @Configurable
        @Configurable.Comment({
                "Tint the chunks the Sculk knows on the Solaris map and minimap. Client side. Default: true"
        })
        public boolean familiarityOverlay = true;

        @Configurable
        @Configurable.Comment({
                "Show your team's Research Terminals and the Ethereal Spawn on the Solaris map. Default: true"
        })
        public boolean researchSiteMarkers = true;

        @Configurable
        @Configurable.Comment({
                "Show your team's Tesla towers and range extenders (green when online) and Continuum Launch",
                "Complexes on the Solaris map. Default: true"
        })
        public boolean networkSiteMarkers = true;

        @Configurable
        @Configurable.Comment({
                "Add a Continuum page to the Solaris map: a top-down map of each planet and moon you have found, with",
                "mapped deposits, your outpost and your personal dimension on it. Client side. Default: true"
        })
        public boolean continuumPage = true;

        @Configurable
        @Configurable.Comment({
                "List every Continuum body on the Solaris Continuum page and its search, including ones your team has",
                "not detected yet (shown dimmed, without markers). Off: only bodies you have detected. Default: true"
        })
        public boolean continuumPageShowUndiscovered = true;

        @Configurable
        @Configurable.Comment({
                "Ore sense: inside a Conflux dimension, mark the ore around you on the Solaris map. How much you see",
                "grows with your discipline's research: some ore is there, then which ore, then exactly where, how",
                "much and how deep. Default: true"
        })
        public boolean oreSense = true;

        @Configurable
        @Configurable.Comment({
                "Whether ore sense remembers what a team has sensed. PERSISTENT: it stays on their map and is",
                "refreshed when they return. LIVE: only the ore around the player right now is shown.",
                "Default: PERSISTENT. Scripts can change it per discipline through OreSenseApi."
        })
        public net.phoenix.conflux.api.OreSenseApi.Persistence oreSenseMemory = net.phoenix.conflux.api.OreSenseApi.Persistence.PERSISTENT;

        @Configurable
        @Configurable.Comment({
                "Comma-separated disciplines (phoenix, sculk, void, sealed_a, sealed_b) whose ore sense is always LIVE,",
                "whatever oreSenseMemory says. Default: empty"
        })
        public String oreSenseLiveDisciplines = "";

        @Configurable
        @Configurable.Comment({ "How many chunks around you ore sense looks. Default: 6" })
        @Configurable.Range(min = 1, max = 12)
        public int oreSenseRadiusChunks = 6;

        @Configurable
        @Configurable.Comment({ "Fewest ore blocks of one kind in a chunk before it is marked. Default: 6" })
        @Configurable.Range(min = 1, max = 256)
        public int oreSenseMinBlocks = 6;

        @Configurable
        @Configurable.Comment({
                "Percent of your discipline's research nodes you need for ore sense to say which ore it is (tier 2).",
                "Any research at all gives tier 1. Default: 40"
        })
        @Configurable.Range(min = 1, max = 100)
        public int oreTier2Percent = 40;

        @Configurable
        @Configurable.Comment({
                "Percent of your discipline's research nodes you need for ore sense to give the exact spot, amount",
                "and depth (tier 3). Default: 80"
        })
        @Configurable.Range(min = 1, max = 100)
        public int oreTier3Percent = 80;

        @Configurable
        @Configurable.Comment({
                "How far past a landform's edge, in blocks, you have to be to discover it. Default: 48"
        })
        @Configurable.Range(min = 0, max = 512)
        public int discoverMargin = 48;

        @Configurable
        @Configurable.Comment({
                "Tint the Solaris map with the accent colour of your Conflux discipline, and give each Conflux",
                "dimension its own fog of war. Client side. Default: true"
        })
        public boolean disciplineSkin = true;
    }

    public static class SpawnConfigs {

        @Configurable
        @Configurable.Comment({ "Whether the Conflux spawn lists are used at all. Default: true" })
        public boolean enabled = true;

        @Configurable
        @Configurable.Comment({ "Ticks between spawn attempts near each player. Default: 400 (20 seconds)" })
        @Configurable.Range(min = 20, max = 24000)
        public int intervalTicks = 400;

        @Configurable
        @Configurable.Comment({ "Chance each attempt actually spawns something. Default: 0.5" })
        @Configurable.DecimalRange(min = 0.0, max = 1.0)
        public double chance = 0.5;

        @Configurable
        @Configurable.Comment({
                "Distance around a player, in blocks, within which a kind of mob counts toward its cap.",
                "Default: 96"
        })
        @Configurable.Range(min = 16, max = 256)
        public int countRadius = 96;
    }
}
