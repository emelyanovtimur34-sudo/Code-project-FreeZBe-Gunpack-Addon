package com.fzbe.block;

import com.fzbe.menu.SawingMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public class SawingTableBlock extends Block {

    public SawingTableBlock(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        // Проверяем, что мы на сервере и игрок - это ServerPlayer
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            
            // Создаем меню. Передаем level и pos, чтобы stillValid работал
            MenuProvider menuProvider = new SimpleMenuProvider(
                (id, inv, p) -> new SawingMenu(id, inv, level, pos),
                Component.translatable("container.fzbe.sawing_table")
            );

            // Открываем меню. ВАЖНО: третий аргумент pos передается в пакет
            NetworkHooks.openScreen(serverPlayer, menuProvider, pos);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}