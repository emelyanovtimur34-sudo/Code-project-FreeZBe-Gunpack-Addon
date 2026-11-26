package com.fzbe.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public class GuiUtils {

    /**
     * Рисует картинку с её реальным разрешением, но вписывает её в заданную рамку.
     * Пиксели остаются четкими (если в настройках игры выключен Mipmap).
     */
    public static void renderAdaptiveImage(GuiGraphics guiGraphics, ResourceLocation texture, 
                                           int x, int y, int frameWidth, int frameHeight, 
                                           int imageWidth, int imageHeight) {
        
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0);
        
        // Вычисляем масштаб, чтобы вписать картинку в рамку
        float scaleX = (float) frameWidth / imageWidth;
        float scaleY = (float) frameHeight / imageHeight;
        
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        
        // Рисуем картинку. Координаты 0,0 и размеры imageWidth/imageHeight, 
        // так как мы уже сжали матрицу через scale.
        guiGraphics.blit(texture, 0, 0, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
        
        guiGraphics.pose().popPose();
    }
}