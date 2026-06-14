package eva.ware.ui.display.impl;

import com.mojang.blaze3d.matrix.MatrixStack;

import eva.ware.Evaware;
import eva.ware.events.EventDisplay;
import eva.ware.modules.api.Module;
import eva.ware.ui.display.ElementRenderer;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.animations.easing.CompactAnimation;
import eva.ware.utils.animations.easing.Easing;
import eva.ware.utils.client.KeyStorage;
import eva.ware.utils.drag.Dragging;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.text.font.ClientFonts;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class KeyBindRenderer implements ElementRenderer {

    final Dragging dragging;
    private final CompactAnimation widthAnimation = new CompactAnimation(Easing.EASE_OUT_QUART, 100);
    private final CompactAnimation heightAnimation = new CompactAnimation(Easing.EASE_OUT_QUART, 100);
    double width;
    float height;

    @Override
    public void render(EventDisplay eventDisplay) {
        MatrixStack ms = eventDisplay.getMatrixStack();

        float posX = dragging.getX();
        float posY = dragging.getY();
        float fontSize = 6.5f;
        float padding = 5;
        float iconSize = 10;
        float margin = 2f;
        DisplayUtils.drawStyledRect(posX, posY, (float) width, height + 2);
        int textColor = ColorUtils.rgb(235, 235, 235);
        String name = "Keybinds";
        Fonts.montserrat.drawText(ms, name, posX + iconSize + 8, posY + padding + 0.5f, Theme.textColor, fontSize, 0.07f);
        ClientFonts.icons_nur[20].drawString(ms, "F", posX + 5, posY + 6.5f, Theme.textColor);
        DisplayUtils.drawRectHorizontalW(posX, posY + 17, width, 2.5f, ColorUtils.rgba(0,0,0,0), ColorUtils.rgba(0,0,0, (int) (255 * 0.25f)));

        float maxWidth = Fonts.montserrat.getWidth(name, fontSize) + padding * 2;
        float localHeight = fontSize + padding * 2;
        Scissor.push();
        Scissor.setFromComponentCoordinates(posX, posY, width, height);
        posY += fontSize + padding + 2;
        posY += 4.5f;
        for (Module f : Evaware.getInstance().getModuleManager().getModules()) {
            f.getAnimation().update();
            if (!(f.getAnimation().getValue() > 0) || f.getBind() == 0) continue;
            String nameText = f.getName();
            float nameWidth = Fonts.montserrat.getWidth(nameText, fontSize);

            String bindText = "[" + KeyStorage.getKey(f.getBind()).replace("_", "").replace("LEFT", "L").replace("RIGHT", "R").replace("CONTROL", "CTRL") + "]";
            float bindWidth = Fonts.montserrat.getWidth(bindText, fontSize);

            float localWidth = nameWidth + bindWidth + padding * 3;
            Fonts.montserrat.drawText(ms, nameText, posX + padding - 0.5f, posY + margin + 0.5f, ColorUtils.setAlpha(Theme.textColor, (int) (255 * f.getAnimation().getValue())), fontSize, 0.05f);
            Fonts.montserrat.drawText(ms, bindText, (float) (posX + width - padding - bindWidth + 1), posY + margin + 0.5f, ColorUtils.setAlpha(Theme.textColor, (int) (255 * f.getAnimation().getValue())), fontSize, 0.05f);

            if (localWidth > maxWidth) {
                maxWidth = localWidth;
            }

            posY += (float) ((fontSize + padding - 2) * f.getAnimation().getValue());
            localHeight += (float) (fontSize + padding - 2);
        }
        Scissor.unset();
        Scissor.pop();
        widthAnimation.run(Math.max(maxWidth, 70));
        width = widthAnimation.getValue();
        heightAnimation.run((localHeight + 3.5));
        height = (float) heightAnimation.getValue();
        dragging.setWidth((float) width);
        dragging.setHeight(height);
    }
}
