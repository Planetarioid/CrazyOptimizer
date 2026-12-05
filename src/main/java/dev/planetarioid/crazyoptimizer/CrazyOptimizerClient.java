package dev.planetarioid.crazyoptimizer;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public final class CrazyOptimizerClient implements ClientModInitializer {
    private static final ScheduledExecutorService TIMER =
            Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "CrazyOptimizer-Timer");
                thread.setDaemon(true);
                return thread;
            });

    private static final KeyMapping ACTIVATE_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.crazyoptimizer.activate",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_V,
                    KeyMapping.Category.MISC
            )
    );

    private static boolean running;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (ACTIVATE_KEY.consumeClick()) {
                if (!running) {
                    startSequence(client);
                }
            }
        });
    }

    private static void startSequence(Minecraft client) {
        if (client.player == null || client.level == null || client.screen != null || running) {
            return;
        }

        int axeSlot = findAxe(client);
        if (axeSlot == -1) {
            notify(client, "No axe found. Sequence cancelled.");
            return;
        }

        running = true;
        client.player.getInventory().setSelectedSlot(axeSlot);

        schedule(client, randomDelay(20, 60), () -> {
            if (!canContinue(client)) {
                finish();
                return;
            }

            // First attack (with the axe).
            attack(client);

            schedule(client, randomDelay(30, 110), () -> {
                if (!canContinue(client)) {
                    finish();
                    return;
                }

                int maceSlot = findPreferredMace(client);
                if (maceSlot == -1) {
                    notify(client, "No mace found. Sequence cancelled.");
                    finish();
                    return;
                }

                client.player.getInventory().setSelectedSlot(maceSlot);

                schedule(client, randomDelay(30, 50), () -> {
                    if (!canContinue(client)) {
                        finish();
                        return;
                    }

                    // Second attack (with the mace).
                    attack(client);
                    finish();
                });
            });
        });
    }

    // startAttack() is private in Minecraft, so attack the targeted entity directly.
    private static void attack(Minecraft client) {
        if (client.player == null || client.gameMode == null) {
            return;
        }
        if (client.hitResult instanceof EntityHitResult hit) {
            client.gameMode.attack(client.player, hit.getEntity());
        }
        client.player.swing(InteractionHand.MAIN_HAND);
    }

    private static int findAxe(Minecraft client) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) {
                return slot;
            }
        }
        return -1;
    }

    private static int findPreferredMace(Minecraft client) {
        int leftmostMace = -1;
        int densityFiveMace = -1;

        // Enchantments are data-driven now, so look them up through the world's registry access.
        Optional<? extends Holder<Enchantment>> density = client.level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.DENSITY);

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            if (stack.isEmpty() || !stack.is(Items.MACE)) {
                continue;
            }

            if (leftmostMace == -1) {
                leftmostMace = slot;
            }

            if (density.isPresent()
                    && EnchantmentHelper.getItemEnchantmentLevel(density.get(), stack) >= 5) {
                densityFiveMace = slot;
                break;
            }
        }

        // Density V wins; otherwise choose the leftmost mace (including Breach).
        return densityFiveMace != -1 ? densityFiveMace : leftmostMace;
    }

    private static void schedule(Minecraft client, long delayMs, Runnable task) {
        TIMER.schedule(() -> client.execute(() -> {
            if (running) {
                task.run();
            }
        }), delayMs, TimeUnit.MILLISECONDS);
    }

    private static boolean canContinue(Minecraft client) {
        return running && client.player != null && client.level != null && client.screen == null;
    }

    private static long randomDelay(int minInclusive, int maxInclusive) {
        return ThreadLocalRandom.current().nextLong(minInclusive, maxInclusive + 1L);
    }

    private static void notify(Minecraft client, String message) {
        if (client.player != null) {
            client.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("CrazyOptimizer: " + message),
                    true
            );
        }
    }

    private static void finish() {
        running = false;
    }
}
