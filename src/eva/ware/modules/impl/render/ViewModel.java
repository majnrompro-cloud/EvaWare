package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;
import com.mojang.blaze3d.matrix.MatrixStack;

import com.mojang.blaze3d.platform.GlStateManager;
import eva.ware.events.EventDisplay;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.impl.combat.HitAura;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.utils.render.CustomFramebuffer;
import eva.ware.utils.render.KawaseBlur;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.shader.impl.Outline;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;
import org.lwjgl.opengl.GL11;


@ModuleRegister(name = "ViewModel", category = Category.Render)
public class ViewModel extends Module {

    public BooleanSetting glassHand = new BooleanSetting("GlassHand", false);
    public BooleanSetting swingAnim = new BooleanSetting("SwingAnim", true);
    public ModeSetting animationMode = new ModeSetting("Мод", "4", "1", "2", "3", "4", "5", "6").setVisible(() -> swingAnim.get());
    public SliderSetting swingPower = new SliderSetting("Сила", 5, 1.0f, 10.0f, 0.05f).setVisible(() -> swingAnim.get());
    public SliderSetting swingSpeed = new SliderSetting("Скорость", 8, 3.0f, 10.0f, 1.0f).setVisible(() -> swingAnim.get());
    public SliderSetting scale = new SliderSetting("Размер", 1, 0.5f, 1.5f, 0.05f);
    public final BooleanSetting onlyAura = new BooleanSetting("Только с HitAura", false).setVisible(() -> swingAnim.get());

    public final SliderSetting x = new SliderSetting("Позиция X", 0.0F, -2.0f, 2.0f, 0.1F);
    public final SliderSetting y = new SliderSetting("Позиция Y", 0.0F, -2.0f, 2.0f, 0.1F);
    public final SliderSetting z = new SliderSetting("Позиция Z", 0.0F, -2.0f, 2.0f, 0.1F);

    public HitAura hitAura;
    boolean flag;
    public CustomFramebuffer hands = new CustomFramebuffer(false).setLinear();
    public CustomFramebuffer mask = new CustomFramebuffer(false).setLinear();

    public ViewModel(HitAura hitAura) {
        this.hitAura = hitAura;
        addSettings(glassHand, swingAnim, animationMode, swingPower, swingSpeed, scale, onlyAura, x, y, z);
    }

    @Subscribe
    public void onRender(EventDisplay e) {
        if (e.getType() != EventDisplay.Type.HIGH) {
            return;
        }

        if (mc.gameSettings.getPointOfView() == PointOfView.FIRST_PERSON && glassHand.get()) {
            KawaseBlur.blur.updateBlur(3, 4);
            GlStateManager.pushMatrix();
            GlStateManager.enableBlend();
            GlStateManager.enableAlphaTest();
            ColorUtils.setColor(ColorUtils.getColor(0));
            KawaseBlur.blur.render(() -> {
                hands.draw();
            });

            Outline.registerRenderCall(() -> {
                hands.draw();
            });


            GlStateManager.disableAlphaTest();
            GlStateManager.popMatrix();
        }
    }

    public static void setSaturation(float saturation) {
        float[] saturationMatrix = {0.3086f * (1.0f - saturation) + saturation, 0.6094f * (1.0f - saturation), 0.0820f * (1.0f - saturation), 0, 0, 0.3086f * (1.0f - saturation), 0.6094f * (1.0f - saturation) + saturation, 0.0820f * (1.0f - saturation), 0, 0, 0.3086f * (1.0f - saturation), 0.6094f * (1.0f - saturation), 0.0820f * (1.0f - saturation) + saturation, 0, 0, 0, 0, 0, 1, 0};
        GL11.glLoadMatrixf(saturationMatrix);
    }

    public void animationProcess(MatrixStack stack, float swingProgress, Runnable runnable) {
        float anim = (float) Math.sin(swingProgress * (Math.PI / 2) * 2);
        float sin1 = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);
        float sin2 = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);

        if (onlyAura.get() && (hitAura.getTarget() == null)) {
            return;
        }

        switch (animationMode.get()) {
            case "5" -> {
                stack.scale(scale.get(), scale.get(), scale.get());
                stack.translate(0f, 0.1f, -0.1);
                stack.rotate(Vector3f.YP.rotationDegrees(60));
                stack.rotate(Vector3f.ZP.rotationDegrees(-60));
                stack.rotate(Vector3f.YP.rotationDegrees((sin2 * sin1) * -5));
                stack.rotate(Vector3f.XP.rotationDegrees(-10 - (swingPower.get() * 10) * anim));
                stack.rotate(Vector3f.XP.rotationDegrees(-60));
            }

            case "6" -> {
                stack.scale(scale.get(), scale.get(), scale.get());
                stack.translate(0f, 0.1f, -0.1);
                stack.translate(0.5, -0.1, 0);
                stack.rotate(Vector3f.XP.rotationDegrees(sin2 * -45));
                stack.translate(-0.5, 0.1, 0);

                stack.translate(0.5, -0.1, 0);
                stack.rotate(Vector3f.YP.rotationDegrees(sin2 * -20));
                stack.translate(-0.5, 0.1, 0);

                stack.rotate(Vector3f.YP.rotationDegrees(50));
                stack.rotate(Vector3f.XP.rotationDegrees(-90));
                stack.rotate(Vector3f.YP.rotationDegrees(50));
            }
            
            case "1" -> {
                stack.scale(scale.get(), scale.get(), scale.get());
                stack.translate(0.4f, 0.1f, -0.5);
                stack.rotate(Vector3f.YP.rotationDegrees(90));
                stack.rotate(Vector3f.ZP.rotationDegrees(-60));
                stack.rotate(Vector3f.XP.rotationDegrees(-90 - (swingPower.get() * 10) * anim));
            }
            case "2" -> {
                stack.scale(scale.get(), scale.get(), scale.get());
                stack.translate(0.0, 0, 0);
                stack.rotate(Vector3f.YP.rotationDegrees(15 * anim));

                stack.rotate(Vector3f.ZP.rotationDegrees(-60 * anim));
                stack.rotate(Vector3f.XP.rotationDegrees((-90 - (swingPower.get())) * anim));
            }
            case "3" -> {
                stack.scale(scale.get(), scale.get(), scale.get());
                stack.translate(0.4f, 0, -0.5f);
                stack.rotate(Vector3f.YP.rotationDegrees(90));
                stack.rotate(Vector3f.ZP.rotationDegrees(-30));
                stack.rotate(Vector3f.XP.rotationDegrees(-90 - (swingPower.get() * 10) * anim));
            }
            default -> {
                stack.scale(scale.get(), scale.get(), scale.get());
                runnable.run();
            }
        }
    }

}
