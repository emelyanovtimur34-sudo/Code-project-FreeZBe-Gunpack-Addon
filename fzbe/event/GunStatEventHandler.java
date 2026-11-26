package com.fzbe.event;

import com.fzbe.util.GunStatHelper;
import com.tacz.guns.api.event.common.AttachmentPropertyEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// ВАЖНО: без value = Dist... — подписка на ОБЕ стороны (сервер + клиент)
@Mod.EventBusSubscriber(modid = "fzbe")
public class GunStatEventHandler {

    @SubscribeEvent
    public static void onAttachmentProperty(AttachmentPropertyEvent event) {
        // Внедряем апгрейды из NBT в кэш TACZ каждый раз, когда он пересобирается
        GunStatHelper.applyUpgradesToCache(event.getGunItem(), event.getCacheProperty());
    }
}