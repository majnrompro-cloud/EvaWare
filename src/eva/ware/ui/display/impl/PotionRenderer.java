package eva.ware.ui.display.impl;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.mojang.blaze3d.matrix.MatrixStack;

import eva.ware.events.EventDisplay;
import eva.ware.ui.display.ElementRenderer;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.animations.easing.CompactAnimation;
import eva.ware.utils.animations.easing.Easing;
import eva.ware.utils.drag.Dragging;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.text.font.ClientFonts;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.minecraft.client.resources.I18n;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.EffectUtils;
import net.minecraft.client.renderer.texture.PotionSpriteUploader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.potion.Effect;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class PotionRenderer implements ElementRenderer {

    final Dragging dragging;
    private final CompactAnimation widthAnimation = new CompactAnimation(Easing.EASE_OUT_QUART, 100);
    private final CompactAnimation heightAnimation = new CompactAnimation(Easing.EASE_OUT_QUART, 100);
    float width;
    float height;
    private Map<String, CompactAnimation> animations = new HashMap<>();

    @Override
    public void render(EventDisplay eventDisplay) {
        MatrixStack ms = eventDisplay.getMatrixStack();

        float posX = dragging.getX();
        float posY = dragging.getY();
        float fontSize = 6.5f;
        float padding = 5;
        float iconSize = 10;

        String name = "Potions";

        DisplayUtils.drawStyledRect(posX, posY, width, height);
        ClientFonts.icons_nur[20].drawString(ms, "B", posX + 5, posY + 7f, Theme.textColor);
        Fonts.montserrat.drawText(ms, name, posX + iconSize + 8, posY + padding + 0.5f, Theme.textColor, fontSize, 0.07f);
        DisplayUtils.drawRectHorizontalW(posX, posY + 17, width, 2.5f, ColorUtils.rgba(0,0,0,0), ColorUtils.rgba(0,0,0, (int) (255 * 0.25f)));
        posY += fontSize + padding + 2;
        posY += 5f;

        float maxWidth = Fonts.montserrat.getWidth(name, fontSize) + padding * 2;
        float localHeight = fontSize + padding * 2;

        for(Iterator ef = mc.player.getActivePotionEffects().iterator(); ef.hasNext();) {

            EffectInstance effectInstance = (EffectInstance)ef.next();
            int amp = effectInstance.getAmplifier() + 1;
            String ampStr = "";

            if (amp >= 1 && amp <= 9) {
                ampStr = " " + I18n.format("enchantment.level." + (amp));
            }

            String nameText = I18n.format(effectInstance.getEffectName()) + ampStr;
            float nameWidth = Fonts.montserrat.getWidth(nameText, fontSize);
            String durText = EffectUtils.getPotionDurationString(effectInstance, 1.0F);
            float durWidth = Fonts.montserrat.getWidth(durText, fontSize);
            float localWidth = nameWidth + durWidth + padding * 3 + 10;
            PotionSpriteUploader potionspriteuploader = mc.getPotionSpriteUploader();
            Effect effect = effectInstance.getPotion();
            TextureAtlasSprite textureatlassprite = potionspriteuploader.getSprite(effect);
            mc.getTextureManager().bindTexture(textureatlassprite.getAtlasTexture().getTextureLocation());

            CompactAnimation efAnimation = animations.getOrDefault(effectInstance.getEffectName(), null);
            if (efAnimation == null) {
                efAnimation = new CompactAnimation(Easing.EASE_IN_OUT_CUBIC, 550);
                animations.put(effectInstance.getEffectName(), efAnimation);
            }

            boolean potionActive = effectInstance.getDuration() > 5;
            efAnimation.run(potionActive ? 1 : 0);

            int color = ColorUtils.reAlphaInt(Theme.textColor, (int) (255 * efAnimation.getValue()));

//            DisplayEffectsScreen.blit(ms, (int) posX + 2, (int) posY, 10, 10, 10, textureatlassprite);

            Scissor.push();
            Scissor.setFromComponentCoordinates(posX, posY, width, height);
            Fonts.montserrat.drawText(ms, nameText, posX + padding - 0.5f, posY + 2f, color, fontSize, 0.05f);
            Fonts.montserrat.drawText(ms, durText, posX + width - padding - durWidth, posY + 2f, color, fontSize, 0.05f);
            Scissor.unset();
            Scissor.pop();

            if (localWidth > maxWidth) {
                maxWidth = localWidth;
            }

            posY += (fontSize + padding - 2);
            localHeight += (fontSize + padding - 2);
        }
        widthAnimation.run(Math.max(maxWidth, 70));
        width = (float) widthAnimation.getValue();
        heightAnimation.run((localHeight + 5.5f));
        height = (float) heightAnimation.getValue();
        dragging.setWidth(width);
        dragging.setHeight(height);
    }
}
