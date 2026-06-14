package eva.ware.ui.clickgui.components.settings;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.render.Cursors;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.render.rect.DisplayUtils;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import ru.hogoshi.Animation;
import ru.hogoshi.util.Easings;
import eva.ware.ui.clickgui.components.builder.Component;

/**
 * BooleanComponent
 */
public class BooleanComponent extends Component {

    private final BooleanSetting setting;

    public BooleanComponent(BooleanSetting setting) {
        this.setting = setting;
        setHeight(16);
        animation = animation.animate(setting.get() ? 1 : 0, 0.2, Easings.CIRC_OUT);
    }

    private Animation animation = new Animation();
    private float width, height;
    private boolean hovered = false;

    @Override
    public void render(MatrixStack stack, float mouseX, float mouseY) {
        // TODO Auto-generated method stub
        super.render(stack, mouseX, mouseY);
        animation.update();
        Fonts.montserrat.drawText(stack, setting.getName(), getX() + 5, getY() + 6.5f / 2f + 1, ColorUtils.rgb(255, 255, 255), 6.5f, 0.02f);

        width = 15;
        height = 7;
        DisplayUtils.drawRoundedRect(getX() + getWidth() - width - 7, getY() + getHeight() / 2f - height / 2f, width, height, 3f, ColorUtils.setAlpha(Theme.textColor, 10));
        int color = ColorUtils.interpolate(Theme.mainRectColor, Theme.rectColor, 1 - (float) animation.getValue());
        DisplayUtils.drawCircle((float) (getX() + getWidth() - width - 7 + 4 + (7 * animation.getValue())), getY() + getHeight() / 2f - height / 2f + 3.5f, 5f, color);
        DisplayUtils.drawShadowCircle((float) (getX() + getWidth() - width - 7 + 4 + (7 * animation.getValue())), getY() + getHeight() / 2f - height / 2f + 3.5f, 7f, ColorUtils.setAlpha(color, (int) (128 * animation.getValue())));
        
        if (isHovered(mouseX, mouseY)) {
            if (MathUtil.isHovered(mouseX, mouseY, getX() + getWidth() - width - 7, getY() + getHeight() / 2f - height / 2f, width,
                    height)) {
                if (!hovered) {
                    GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.HAND);
                    hovered = true;
                }
            } else {
                if (hovered) {
                    GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.ARROW);
                    hovered = false;
                }
            }
        }
    }

    @Override
    public void mouseClick(float mouseX, float mouseY, int mouse) {
        if (mouse == 0 && MathUtil.isHovered(mouseX, mouseY, getX() + getWidth() - width - 7, getY() + getHeight() / 2f - height / 2f, width,
                height)) {
            setting.set(!setting.get());
            animation = animation.animate(setting.get() ? 1 : 0, 0.2, Easings.CIRC_OUT);
            SoundUtil.playSound(setting.get() ? "guienablecheckbox.wav" : "guidisablecheckbox.wav");
        }
        super.mouseClick(mouseX, mouseY, mouse);
    }

    @Override
    public boolean isVisible() {
        return setting.visible.get();
    }

}