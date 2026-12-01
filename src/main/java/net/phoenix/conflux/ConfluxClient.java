package net.phoenix.conflux;

import com.gregtechceu.gtceu.api.registry.registrate.provider.GTBlockstateProvider;
import com.gregtechceu.gtceu.data.pack.event.RegisterDynamicResourcesEvent;

import net.minecraft.client.particle.SuspendedTownParticle;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.phoenix.conflux.client.ConfluxEditorCommand;
import net.phoenix.conflux.client.ConfluxTheme;
import net.phoenix.conflux.client.TerrainPreviewCommand;
import net.phoenix.conflux.common.dimension.particles.DimensionParticleTypes;
import net.phoenix.conflux.common.pipe.ConfluxPipeBlockEntity;
import net.phoenix.conflux.tools.capture.ExportSpritesCommand;
import net.phoenix.conflux.tools.capture.SpriteCaptureRegistry;
import net.phoenix.conflux.tools.capture.bakers.ConfluxPhoenixBaker;
import net.phoenix.conflux.tools.capture.bakers.ConfluxSculkBaker;
import net.phoenix.conflux.tools.capture.bakers.ConfluxSealedBaker;
import net.phoenix.conflux.tools.capture.bakers.ConfluxVoidBaker;

@EventBusSubscriber(modid = PhoenixConflux.MOD_ID, value = Dist.CLIENT)
public final class ConfluxClient {

    private ConfluxClient() {}

    public static void init(IEventBus modBus) {
        net.phoenix.conflux.client.ConfluxViewerRules.register();
        // GT's dynamic resource pack only serves namespaces it knows about (GT, its addons, a few built-ins). Without
        // this, the pipe models generated below are written but never served to phoenixconflux.
        com.gregtechceu.gtceu.data.pack.GTDynamicResourcePack.addNamespace(PhoenixConflux.MOD_ID);
        modBus.addListener(ConfluxClient::registerDynamicPipeModels);
        modBus.addListener(net.phoenix.conflux.client.ConfluxShaders::onRegisterShaders);
    }

    public static void registerDynamicPipeModels(RegisterDynamicResourcesEvent event) {
        GTBlockstateProvider provider = com.gregtechceu.gtceu.utils.data.RuntimeBlockstateProvider.INSTANCE;
        for (ConfluxDataType dt : ConfluxDataType.values()) {
            ConfluxRegistry.PIPES.get(dt).get().createPipeModel(provider).dynamicModel();
        }
    }

    @SubscribeEvent
    public static void registerPipeBlockColors(RegisterColorHandlersEvent.Block event) {
        for (ConfluxDataType dt : ConfluxDataType.values()) {
            event.register((state, level, pos, tint) -> {
                if (level != null && pos != null && level.getBlockEntity(pos) instanceof ConfluxPipeBlockEntity pipe) {
                    return 0xFF000000 | (pipe.isPainted() ? pipe.getPaintingColor() :
                            ConfluxTheme.typeColor(dt) & 0xFFFFFF);
                }
                return ConfluxTheme.typeColor(dt);
            }, ConfluxRegistry.PIPES.get(dt).get());
        }
    }

    @SubscribeEvent
    public static void registerPipeItemColors(RegisterColorHandlersEvent.Item event) {
        for (ConfluxDataType dt : ConfluxDataType.values()) {
            event.register((stack, tint) -> ConfluxTheme.typeColor(dt), ConfluxRegistry.PIPES.get(dt).get());
        }
    }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(DimensionParticleTypes.VOLCANIC_ASH.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.HEAT_SHIMMER.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.LAVA_SPARK.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.SCULK_SPORE.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.BIOLUM_GLOW.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.SCULK_TENDRIL.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.COSMIC_DUST.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.VOID_SHIMMER.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.STAR_SPARKLE.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.NEON_SPARK.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.INDUSTRIAL_SMOKE.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.ENERGY_BOLT.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.GLITCH_EFFECT.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.REALITY_TEAR.get(), SuspendedTownParticle.Provider::new);
        event.registerSpriteSet(DimensionParticleTypes.INVERTED_GLOW.get(), SuspendedTownParticle.Provider::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        SpriteCaptureRegistry.register(new ConfluxVoidBaker());
        SpriteCaptureRegistry.register(new ConfluxPhoenixBaker());
        SpriteCaptureRegistry.register(new ConfluxSculkBaker());
        SpriteCaptureRegistry.register(new ConfluxSealedBaker());
        event.enqueueWork(net.phoenix.conflux.client.SuiteButtons::register);
    }

    @EventBusSubscriber(modid = PhoenixConflux.MOD_ID, value = Dist.CLIENT)
    public static class ForgeClientEvents {

        @SubscribeEvent
        public static void registerClientCommands(RegisterClientCommandsEvent event) {
            ConfluxEditorCommand.register(event);
            ExportSpritesCommand.register(event);
            TerrainPreviewCommand.register(event);
            net.phoenix.conflux.client.PanopticStyleCommand.register(event);
        }
    }
}