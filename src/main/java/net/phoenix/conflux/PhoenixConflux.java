package net.phoenix.conflux;

import com.gregtechceu.gtceu.api.recipe.condition.RecipeConditionType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.phoenix.conflux.common.dimension.*;
import net.phoenix.conflux.common.ending.EpilogueTrees;
import net.phoenix.conflux.common.ending.GlowShrooms;
import net.phoenix.conflux.common.panoptic.PanopticLeaves;
import net.phoenix.conflux.common.puzzle.LogicBlocks;
import net.phoenix.conflux.dimension.*;
import net.phoenix.conflux.common.dimension.particles.DimensionParticleTypes;
import net.phoenix.conflux.common.dimension.worldgen.ConfluxWorldGenLayers;
import net.phoenix.conflux.common.hatch.ConfluxHatches;
import net.phoenix.conflux.common.multiblock.ConfluxMultiblockRegistry;
import net.phoenix.conflux.network.ConfluxNetwork;
import net.phoenix.conflux.common.research.ConfluxResearchCondition;
import net.phoenix.conflux.common.research.GatedRecipeRegistry;
import net.phoenix.conflux.common.research.ResearchTreeRegistry;
import net.phoenix.conflux.common.structure.ConfluxStructures;
import net.phoenix.conflux.common.terminal.ConfluxTerminalRegistry;

import com.tterrag.registrate.util.entry.RegistryEntry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PhoenixConflux.MOD_ID)
public class PhoenixConflux {

    public static final String MOD_ID = "phoenixconflux";
    public static final Logger LOGGER = LoggerFactory.getLogger("PhoenixConflux");

    public static final GTRegistrate REGISTRATE = GTRegistrate.create(MOD_ID);

    public static final RegistryEntry<CreativeModeTab, CreativeModeTab> PHOENIX_CREATIVE_TAB = REGISTRATE
            .defaultCreativeTab(MOD_ID,
                    builder -> builder
                            .title(REGISTRATE.addLang("itemGroup", id("creative_tab"), "Phoenix Conflux"))
                            .icon(() -> ConfluxTerminalRegistry.TERMINAL_ITEM.get().getDefaultInstance())
                            .build())
            .register();

    public PhoenixConflux(IEventBus modEventBus) {
        ConfluxConfigs.init();
        REGISTRATE.registerEventListeners(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerPayloads);
        modEventBus.addListener(this::addCreative);

        ConfluxStructures.init(modEventBus);
        ConfluxRegistry.register(modEventBus);
        modEventBus.addListener(ConfluxRegistry::registerCapabilities);
        ConfluxDimensionRegistry.register(modEventBus);
        DimensionParticleTypes.register(modEventBus);
        ConfluxGenerators.register(modEventBus);
        ConfluxAttachments.register(modEventBus);

        registerConditions();
        net.phoenix.conflux.api.ConfluxSounds.init();
        LogicBlocks.init();
        PanopticLeaves.init();
        EpilogueTrees.init();
        GlowShrooms.touch();
        net.phoenix.conflux.cinema.CinemaBlocks.init();
        ConfluxWorldGenLayers.init();
        ConfluxHatches.init();
        ConfluxMultiblockRegistry.init();

        NeoForge.EVENT_BUS.register(ConfluxProgressionEvents.class);
        NeoForge.EVENT_BUS.register(EtherealSpawnManager.class);
        NeoForge.EVENT_BUS.register(PlayerSpawnHandler.class);
        NeoForge.EVENT_BUS.addListener(ResearchTreeRegistry::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(GatedRecipeRegistry::onAddReloadListeners);

        if (FMLEnvironment.dist.isClient()) {
            ConfluxClient.init(modEventBus);
        }
    }

    private void registerConditions() {
        ConfluxResearchCondition.TYPE = REGISTRATE.simple("conflux_research",
                GTRegistries.Keys.RECIPE_CONDITION,
                () -> new RecipeConditionType<>(ConfluxResearchCondition::new, ConfluxResearchCondition.CODEC));
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        ConfluxNetwork.register(registrar);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ConfluxGates::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(PHOENIX_CREATIVE_TAB.getKey())) {
            event.accept(ConfluxTerminalRegistry.TERMINAL_ITEM.get());
            for (ConfluxDataType type : ConfluxDataType.values()) {
                event.accept(ConfluxRegistry.PIPES.get(type).get());
            }
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
