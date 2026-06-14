package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.EventDisplay;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import lombok.Getter;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.util.math.RayTraceResult.Type;

import java.awt.*;

@ModuleRegister(name = "Crosshair", category = Category.Render)
public class Crosshair extends Module {

    public final ModeSetting mode = new ModeSetting("Вид", "Орбиз", "Орбиз", "Класический", "Круг");

    public final BooleanSetting staticCrosshair = new BooleanSetting("Статический", false).setVisible(() -> mode.is("Орбиз"));
    private float lastYaw;
    private float lastPitch;

    @Getter
    public float animatedYaw, x;
    @Getter
    public float animatedPitch, y;

    private float animation;
    private float animationSize;

    private final int outlineColor = Color.BLACK.getRGB();
    private final int entityColor = Color.RED.getRGB();

    public Crosshair() {
        addSettings(mode, staticCrosshair);
    }

    @Subscribe
    public void onDisplay(EventDisplay e) {
        if (mc.player == null || mc.world == null || e.getType() != EventDisplay.Type.POST) {
            return;
        }

        x = mc.getMainWindow().getScaledWidth() / 2f;
        y = mc.getMainWindow().getScaledHeight() / 2f;

        switch (mode.getIndex()) {
            case 0 -> {
                float size = 5;

                animatedYaw = MathUtil.fast(animatedYaw, ((lastYaw - mc.player.rotationYaw) + mc.player.moveStrafing) * size, 5);
                animatedPitch = MathUtil.fast(animatedPitch, ((lastPitch - mc.player.rotationPitch) + mc.player.moveForward) * size, 5);
                animation = MathUtil.fast(animation, mc.objectMouseOver.getType() == Type.ENTITY ? 1 : 0, 5);

                int color = ColorUtils.interpolate(Theme.rectColor, Theme.mainRectColor, 1 - animation);

                if (!staticCrosshair.get()) {
                    x += animatedYaw;
                    y += animatedPitch;
                }

                animationSize = MathUtil.fast(animationSize, (1 - mc.player.getCooledAttackStrength(1)) * 3, 10);

                float radius = 3 + (staticCrosshair.get() ? 0 : animationSize);
                if (mc.gameSettings.getPointOfView() == PointOfView.FIRST_PERSON) {
                    DisplayUtils.drawShadowCircle(x, y, radius * 2, ColorUtils.setAlpha(color, 64));
                    DisplayUtils.drawCircle(x, y, radius, color);
                }
                lastYaw = mc.player.rotationYaw;
                lastPitch = mc.player.rotationPitch;
            }

            case 1 -> {
                if (mc.gameSettings.getPointOfView() != PointOfView.FIRST_PERSON) return;

                float cooldown = 1 - mc.player.getCooledAttackStrength(0);
                animationSize = MathUtil.fast(animationSize, (1 - mc.player.getCooledAttackStrength(0)), 10);
                float thickness = 1;
                float length = 3;
                float gap = 2 + 8 * animationSize;

                int color = mc.pointedEntity != null ? entityColor : -1;

                drawOutlined(x - thickness / 2, y - gap - length, thickness, length, color);
                drawOutlined(x - thickness / 2, y + gap, thickness, length, color);

                drawOutlined(x - gap - length, y - thickness / 2, length, thickness, color);
                drawOutlined(x + gap, y - thickness / 2, length, thickness, color);
            }

            case 2 -> {
                animationSize = MathUtil.fast(animationSize, (1 - mc.player.getCooledAttackStrength(1)) * 260, 10);
                if (mc.gameSettings.getPointOfView() == PointOfView.FIRST_PERSON) {
                    DisplayUtils.drawCircleWithFill(x, y, 0, 360, 3.8f, 3, false, ColorUtils.rgb(23,21,21));
                    DisplayUtils.drawCircleWithFill(x, y, animationSize, 360, 3.8f, 3, false, HUD.getColor(Theme.rectColor, Theme.mainRectColor, 16, 0));
                }
            }
        }
    }

    private void drawOutlined(
            final float x,
            final float y,
            final float w,
            final float h,
            final int hex
    ) {
        DisplayUtils.drawRectW(x - 0.5, y - 0.5, w + 1, h + 1, outlineColor); // бля че за хуйня поч его хуярит салат что наделал
        DisplayUtils.drawRectW(x, y, w, h, hex);
    }
}
