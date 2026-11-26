package com.fzbe.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ResetStaminaCommand {
    private static final String TAG_STAMINA = "KordStamina";
    private static final String TAG_EXHAUSTED = "KordExhausted";
    private static final String TAG_COOLDOWN = "KordCooldownEnd";

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("kord")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("reset")
                .executes(ctx -> reset(ctx.getSource().getPlayerOrException()))
            )
            .then(Commands.literal("set")
                .then(Commands.argument("amount", FloatArgumentType.floatArg(0, 100))
                    .executes(ctx -> set(ctx.getSource().getPlayerOrException(), FloatArgumentType.getFloat(ctx, "amount")))
                )
            )
        );
    }

    private static int reset(ServerPlayer player) {
        player.getPersistentData().putFloat(TAG_STAMINA, 100f);
        player.getPersistentData().putBoolean(TAG_EXHAUSTED, false);
        player.getPersistentData().putLong(TAG_COOLDOWN, 0L);
        player.displayClientMessage(Component.literal("§aВыносливость сброшена!"), false);
        return 1;
    }

    private static int set(ServerPlayer player, float amount) {
        player.getPersistentData().putFloat(TAG_STAMINA, amount);
        player.getPersistentData().putBoolean(TAG_EXHAUSTED, amount <= 0);
        player.getPersistentData().putLong(TAG_COOLDOWN, amount <= 0 ? System.currentTimeMillis() + 10000L : 0L);
        player.displayClientMessage(Component.literal("§eВыносливость: " + amount + "%"), false);
        return 1;
    }
}