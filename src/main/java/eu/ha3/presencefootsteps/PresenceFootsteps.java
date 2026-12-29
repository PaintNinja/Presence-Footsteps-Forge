package eu.ha3.presencefootsteps;

import java.nio.file.Path;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import eu.ha3.presencefootsteps.sound.SoundEngine;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.Lazy;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(PresenceFootsteps.MODID)
public final class PresenceFootsteps {
    public static final Logger logger = LogManager.getLogger("PFSolver");

    static final String MODID = "presencefootsteps";
    private static final String KEY_BINDING_CATEGORY = "key.category." + MODID;

    public static final Component MOD_NAME = Component.translatable("mod.presencefootsteps.name");

    private static PresenceFootsteps instance;

    public static PresenceFootsteps getInstance() {
        return instance;
    }

    private final SoundEngine engine;

    private final PFConfig config;

    private final PFDebugHud debugHud;

    private static final Lazy<KeyMapping> optionsKeyBinding = Lazy.of(() -> new KeyMapping("key.presencefootsteps.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F10, KEY_BINDING_CATEGORY));
    private static final Lazy<KeyMapping> toggleKeyBinding = Lazy.of(() -> new KeyMapping("key.presencefootsteps.toggle", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), KEY_BINDING_CATEGORY));
    private boolean toggleTriggered;

    public PresenceFootsteps(FMLJavaModLoadingContext ctx) {
        instance = this;

        var modEventBus = ctx.getModEventBus();
        Path pfFolder = FMLPaths.CONFIGDIR.get().resolve("presencefootsteps");

        config = new PFConfig(pfFolder.resolve("userconfig.json"), this);
        config.load();

        modEventBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(optionsKeyBinding.get());
            event.register(toggleKeyBinding.get());
        });

        engine = new SoundEngine(config);
        debugHud = new PFDebugHud(engine, ctx.getContainer().getModInfo().getVersion().toString());

        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                onTick(Minecraft.getInstance());
            }
        });
        modEventBus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(engine));
    }

    public PFDebugHud getDebugHud() {
        return debugHud;
    }

    public SoundEngine getEngine() {
        return engine;
    }

    public PFConfig getConfig() {
        return config;
    }

    public KeyMapping getOptionsKeyBinding() {
        return optionsKeyBinding.get();
    }

    private void onTick(Minecraft client) {
        var cameraEntity = client.player;
        if (cameraEntity == null || cameraEntity.isRemoved())
            return;

        if (client.screen == null) {
            if (optionsKeyBinding.get().isDown()) {
                client.setScreen(new PFOptionsScreen(client.screen));
            }
            if (toggleKeyBinding.get().isDown()) {
                if (!toggleTriggered) {
                    toggleTriggered = true;
                    config.toggleDisabled();
                }
            } else {
                toggleTriggered = false;
            }
        }

        engine.onFrame(client, cameraEntity);
    }

    void onEnabledStateChange(boolean enabled) {
        engine.reload();
        showSystemToast(
                MOD_NAME,
                Component.translatable("key.presencefootsteps.toggle." + (enabled ? "enabled" : "disabled")).withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY)
        );
    }

    public static void showSystemToast(Component title, Component body) {
        Minecraft client = Minecraft.getInstance();
        client.getToasts().addToast(SystemToast.multiline(client, SystemToast.SystemToastIds.PACK_LOAD_FAILURE, title, body));
    }
}
