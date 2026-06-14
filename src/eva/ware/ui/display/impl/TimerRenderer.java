package eva.ware.ui.display.impl;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.Evaware;
import eva.ware.events.EventDisplay;
import eva.ware.events.EventUpdate;
import eva.ware.modules.impl.movement.Timer;
import eva.ware.ui.display.ElementRenderer;
import eva.ware.ui.display.ElementUpdater;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.drag.Dragging;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.Vector4i;
import eva.ware.utils.player.MoveUtils;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.text.font.ClientFonts;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector4f;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class TimerRenderer implements ElementRenderer, ElementUpdater {

    final Dragging dragging;
    float perc;

    @Override
    public void render(EventDisplay eventDisplay) {
        MatrixStack ms = eventDisplay.getMatrixStack();

        float posX = dragging.getX();
        float posY = dragging.getY();

        Timer timer = Evaware.getInstance().getModuleManager().getTimer();

        float quotient = timer.maxViolation / timer.speed.get();
        float minimumValue = Math.min(timer.violation, quotient);
        perc = MathUtil.lerp(perc, ((quotient - minimumValue) / quotient), 10);

        String text = (int) (perc * 100) + "%";
        float width = 60;
        float height = 15;

        dragging.setWidth(width);
        dragging.setHeight(height);

        DisplayUtils.drawShadow(posX, posY, width, height, 8, ColorUtils.rgba(20, 20, 20, 80));
        DisplayUtils.drawRoundedRect(posX, posY, width, height, new Vector4f(3, 3, 3, 3), ColorUtils.rgba(20, 20, 20, 80));
        DisplayUtils.drawShadow(posX, posY, (width * perc) - 2, height, 8, Theme.mainRectColor);
        DisplayUtils.drawRoundedRect(posX, posY, (width * perc) - 2, height, new Vector4f(3, 3, 3, 3), new Vector4i(Theme.mainRectColor, Theme.mainRectColor, Theme.mainRectColor, Theme.mainRectColor));
        ClientFonts.msMedium[16].drawCenteredString(ms, text, posX + (width / 2) + 2, posY - 2 + height / 2, -1);
    }

    @Override
    public void update(EventUpdate e) {
        Timer timer = Evaware.getInstance().getModuleManager().getTimer();

        if (!MoveUtils.isMoving()) {
            timer.violation = (float) ((double) timer.violation - ((double) timer.ticks.get() + 0.4));
        } else if (timer.moveUp.get()) {
            timer.violation -= (timer.moveUpValue.get());
        }

        timer.violation = (float) MathHelper.clamp(timer.violation, 0.0, Math.floor(timer.maxViolation));
    }
}
