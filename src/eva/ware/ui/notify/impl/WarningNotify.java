package eva.ware.ui.notify.impl;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.ui.notify.Notify;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.math.Vector4i;

import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.text.font.ClientFonts;
import eva.ware.utils.text.font.styled.StyledFont;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.util.math.vector.Vector4f;

public class WarningNotify extends Notify {

    public WarningNotify(String content, long delay) {
        super(content, delay);
        animationY.setValue(window.getScaledHeight());
        alphaAnimation.setValue(0);
        SoundUtil.playSound("warning.wav");
    }

    @Override
    public void render(MatrixStack matrixStack, int multiplierY) {
        this.end = ((this.getInit() + this.getDelay()) - System.currentTimeMillis()) <= (this.getDelay() - 500) - this.getDelay();
        if (mc.currentScreen instanceof ChatScreen) {
            chatOffset.run(ClientFonts.msSemiBold[12].getFontHeight() + 4 + 26);
        } else {
            chatOffset.run(ClientFonts.msSemiBold[12].getFontHeight() + 2);
        }

        float contentWidth = ClientFonts.msMedium[15].getWidth(getContent());

        float x, y, width, height;
        float iconSize = ClientFonts.icons_wex[26].getWidth("L");

        width = margin + contentWidth + margin;
        height = (margin / 2F) + ClientFonts.msMedium[15].getFontHeight() + (margin / 2F);

        x = (float) (window.getScaledWidth() - width - margin) + 2;
        y = (float) ((window.getScaledHeight() - height) - 1 - (height * multiplierY) - (multiplierY * 4) - chatOffset.getValue());
        alphaAnimation.run(this.end ? 0 : 1);
        animationY.run(this.end ? window.getScaledHeight() : y);

        float posX = x;
        float posY = (float) ((y + animationY.getValue()) - y);

//        DisplayUtils.drawStyledRect(matrixStack, posX, posY, width, height);
        int i = ColorUtils.rgba(236, 250, 35, 60);
        int o = ColorUtils.rgba(245, 255, 94, 20);

        DisplayUtils.drawShadow(posX - iconSize, posY, width + iconSize, height, 6, i, o);
        DisplayUtils.drawRoundedRect(posX - iconSize, posY, width + iconSize, height, new Vector4f(3, 3, 3, 3), new Vector4i(i, i, o, o));
        ClientFonts.icons_wex[26].drawString(matrixStack, "L", posX - (iconSize - 2.5), posY + margin / 2F + 2, ColorUtils.reAlphaInt(-1, (int) (255 * alphaAnimation.getValue())));
        ClientFonts.msMedium[15].drawString(matrixStack, getContent(), posX + margin, posY + margin / 2F + 2.5f, ColorUtils.reAlphaInt(-1, (int) (255 * alphaAnimation.getValue())));

    }

    @Override
    public boolean hasExpired() {
        return this.animationY.isFinished() && this.end;
    }
}
