package com.modforge.pearl_catch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PearlCatchClientMod implements ClientModInitializer {
    public static final String MOD_ID = "pearl_catch";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static PearlCatchConfig config;
    private static KeyBinding triggerComboKey;
    private static KeyBinding openMenuKey;
    private static KeyBinding quickToggleKey;

    // Combo execution state machine
    private boolean windChargePending = false;
    private int pendingTicksRemaining = 0;
    private int savedPreviousSlot = -1;
    private int windChargeSlot = -1;
    private int internalGuardTicks = 0;

    // Manual Ender Pearl throw detection (works on all Minecraft 1.21.x versions)
    private boolean wasHoldingPearl = false;
    private int previousPearlCount = 0;

    @Override
    public void onInitializeClient() {
        config = PearlCatchConfig.load();

        triggerComboKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pearl_catch.trigger",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "category.pearl_catch.main"
        ));

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pearl_catch.menu",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "category.pearl_catch.main"
        ));

        quickToggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.pearl_catch.toggle",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            "category.pearl_catch.main"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (!config.showHud || client.player == null || client.options.hudHidden) {
                return;
            }
            String badge = config.enabled
                ? "حركة بيرل كاتش: شغال"
                : "حركة بيرل كاتش: متوقف";
            int color = config.enabled ? 0x1BD96A : 0xFF6B6B;
            drawContext.drawTextWithShadow(client.textRenderer, Text.literal(badge), 10, 10, color);
        });

        LOGGER.info("Initialized {} Pearl Catch Client Mod v{}", MOD_ID, "1.0.0");
    }

    private void onClientTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) {
            resetComboState();
            return;
        }

        // Open "حركة بيرل كاتش" screen
        while (openMenuKey.wasPressed()) {
            client.setScreen(new PearlCatchScreen(client.currentScreen, config));
        }

        // Quick ON/OFF toggle keybind
        while (quickToggleKey.wasPressed()) {
            config.enabled = !config.enabled;
            config.save();
            player.sendMessage(
                Text.literal(config.enabled ? "§a[حركة بيرل كاتش] شغال ✓" : "§c[حركة بيرل كاتش] متوقف ✗"),
                true
            );
        }

        if (internalGuardTicks > 0) {
            internalGuardTicks--;
        }

        // 1. Handle scheduled Wind Charge throw
        if (windChargePending) {
            if (pendingTicksRemaining <= 0) {
                fireWindChargeNow(client, player);
            } else {
                pendingTicksRemaining--;
            }
        }

        // 2. One-Key Instant Pearl Catch (Ender Pearl + Wind Charge)
        while (triggerComboKey.wasPressed()) {
            if (!config.enabled) {
                player.sendMessage(Text.literal("§eفعّل زر حركة بيرل كاتش أولاً (اضغط K)"), true);
                continue;
            }
            if (client.currentScreen == null) {
                executeFullPearlCatchCombo(client, player);
            }
        }

        // 3. Auto-Combo: if enabled and player manually throws an Ender Pearl, auto-throw Wind Charge!
        detectManualPearlThrow(client, player);
    }

    private void executeFullPearlCatchCombo(MinecraftClient client, ClientPlayerEntity player) {
        boolean gliding = player.isGliding();
        if (gliding && !config.elytraMidAirMode) {
            return;
        }

        int pearlSlot = findHotbarItem(player, Items.ENDER_PEARL);
        int chargeSlot = findHotbarItem(player, Items.WIND_CHARGE);

        if (pearlSlot == -1 || chargeSlot == -1) {
            player.sendMessage(
                Text.literal("§cضع إندر بيرل + ويند تشارج في شريط الأدوات (Hotbar)"),
                true
            );
            return;
        }

        savedPreviousSlot = player.getInventory().selectedSlot;
        windChargeSlot = chargeSlot;
        internalGuardTicks = 4;

        // Step A: Throw Ender Pearl
        player.getInventory().selectedSlot = pearlSlot;
        client.interactionManager.interactItem(player, Hand.MAIN_HAND);
        player.swingHand(Hand.MAIN_HAND);

        // Step B: Throw Wind Charge immediately (0 ticks) or after exact configured tick delay
        if (config.delayTicks <= 0) {
            fireWindChargeNow(client, player);
        } else {
            windChargePending = true;
            pendingTicksRemaining = config.delayTicks;
        }
    }

    private void detectManualPearlThrow(MinecraftClient client, ClientPlayerEntity player) {
        ItemStack mainHand = player.getMainHandStack();
        boolean holdingPearlNow = mainHand.isOf(Items.ENDER_PEARL);
        int countNow = holdingPearlNow ? mainHand.getCount() : 0;

        boolean threwPearlManually = config.enabled
            && config.autoComboOnPearlThrow
            && internalGuardTicks == 0
            && !windChargePending
            && client.currentScreen == null
            && wasHoldingPearl
            && (countNow < previousPearlCount || (!holdingPearlNow && previousPearlCount == 1));

        if (threwPearlManually) {
            boolean gliding = player.isGliding();
            if (!gliding || config.elytraMidAirMode) {
                int chargeSlot = findHotbarItem(player, Items.WIND_CHARGE);
                if (chargeSlot != -1) {
                    savedPreviousSlot = player.getInventory().selectedSlot;
                    windChargeSlot = chargeSlot;
                    if (config.delayTicks <= 0) {
                        fireWindChargeNow(client, player);
                    } else {
                        windChargePending = true;
                        pendingTicksRemaining = config.delayTicks;
                    }
                }
            }
        }

        wasHoldingPearl = holdingPearlNow;
        previousPearlCount = countNow;
    }

    private void fireWindChargeNow(MinecraftClient client, ClientPlayerEntity player) {
        windChargePending = false;
        if (windChargeSlot >= 0 && windChargeSlot <= 8 && client.interactionManager != null) {
            player.getInventory().selectedSlot = windChargeSlot;
            client.interactionManager.interactItem(player, Hand.MAIN_HAND);
            player.swingHand(Hand.MAIN_HAND);
        }
        if (config.autoReturnSlot && savedPreviousSlot >= 0 && savedPreviousSlot <= 8) {
            player.getInventory().selectedSlot = savedPreviousSlot;
        }
        savedPreviousSlot = -1;
        windChargeSlot = -1;
    }

    private int findHotbarItem(ClientPlayerEntity player, Item target) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getStack(slot).isOf(target)) {
                return slot;
            }
        }
        return -1;
    }

    private void resetComboState() {
        windChargePending = false;
        pendingTicksRemaining = 0;
        savedPreviousSlot = -1;
        windChargeSlot = -1;
        wasHoldingPearl = false;
        previousPearlCount = 0;
    }
}