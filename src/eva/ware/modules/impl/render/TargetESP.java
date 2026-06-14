package eva.ware.modules.impl.render;

import static com.mojang.blaze3d.platform.GlStateManager.GL_QUADS;
import static net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_COLOR_TEX;
import static net.minecraft.util.math.MathHelper.cos;
import static net.minecraft.util.math.MathHelper.sin;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.events.*;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.math.MathUtil;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.util.math.vector.Quaternion;
import org.lwjgl.opengl.GL11;

import com.google.common.eventbus.Subscribe;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;

import eva.ware.Evaware;
import eva.ware.events.EventDisplay.Type;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.impl.combat.HitAura;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.utils.math.Vector4i;
import eva.ware.utils.projections.ProjectionUtil;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3d;
import eva.ware.utils.animations.*;
import eva.ware.utils.animations.impl.*;

@ModuleRegister(name = "TargetESP", category = Category.Render)
public class TargetESP extends Module {
	public ModeSetting mode = new ModeSetting("Мод", "Маркер", "Маркер", "Призраки");
    private final Animation alpha = new DecelerateAnimation(600, 255);
    private final HitAura hitAura;
    private LivingEntity currentTarget;
    private static long startTime = System.currentTimeMillis();

    public TargetESP(HitAura hitAura) {
        this.hitAura = hitAura;
        addSettings(mode);
    }
    
    @Subscribe
    private void onUpdate(EventUpdate e) {
        boolean bl = (Evaware.getInstance().getModuleManager().getHitAura().isState() || Evaware.getInstance().getModuleManager().getTPInfluence().isState());
        if (hitAura.getTarget() != null) {
            currentTarget = hitAura.getTarget();
        }

        this.alpha.setDirection(bl && hitAura.getTarget() != null ? Direction.FORWARDS : Direction.BACKWARDS);
    }

    @Subscribe
    public void onRender(WorldEvent e) {
        if (this.alpha.finished(Direction.BACKWARDS)) {
            return;
        }

    	if (mode.is("Призраки")) {
            if (this.currentTarget != null && this.currentTarget != mc.player) {
                MatrixStack ms = new MatrixStack();
                ms.push();

                RenderSystem.pushMatrix();
                RenderSystem.disableLighting();
                RenderSystem.depthMask(false);
                RenderSystem.enableBlend();
                RenderSystem.shadeModel(7425);
                RenderSystem.disableCull();
                RenderSystem.disableAlphaTest();
                RenderSystem.blendFuncSeparate(770, 1, 0, 1);

                double x = currentTarget.getPosX();
                double y = currentTarget.getPosY() + currentTarget.getHeight() / 2f;
                double z = currentTarget.getPosZ();
                double radius = 0.7f;
                float speed = 30;
                float size = 0.40f;
                double distance = 25;
                int length = 24;
                int maxAlpha = 255;
                int alphaFactor = 20;
                ActiveRenderInfo camera = mc.getRenderManager().info;
                ms.translate(-mc.getRenderManager().info.getProjectedView().getX(), -mc.getRenderManager().info.getProjectedView().getY(), -mc.getRenderManager().info.getProjectedView().getZ());
                Vector3d interpolated = MathUtil.interpolate(currentTarget.getPositionVec(), new Vector3d(currentTarget.lastTickPosX, currentTarget.lastTickPosY, currentTarget.lastTickPosZ), e.getPartialTicks());
                interpolated.y += 0.75f;

                ms.translate(interpolated.x + 0.2f, interpolated.y + currentTarget.getHeight() / 4, interpolated.z);

                mc.getTextureManager().bindTexture(new ResourceLocation("eva/images/glow.png"));

                // Первый призрак
                for (int i = 0; i < length; i++) {
                    Quaternion r = camera.getRotation().copy();

                    buffer.begin(GL_QUADS, POSITION_COLOR_TEX);

                    double angle = 0.15f * (System.currentTimeMillis() - startTime - (i * distance)) / (speed);
                    double s = sin(angle) * radius;
                    double c = cos(angle) * radius;

                    ms.translate(s, c, -c);
                    ms.translate(-size / 2f, -size / 2f, 0);
                    ms.rotate(r);
                    ms.translate(size / 2f, size / 2f, 0);

                    int color = ColorUtils.getColor();
//                    int alpha = (int) ((MathHelper.clamp(maxAlpha - (i * alphaFactor), 0, maxAlpha)));
                    int alpha = 1;
                    buffer.pos(ms.getLast().getMatrix(), 0, -size, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(0, 0).endVertex();
                    buffer.pos(ms.getLast().getMatrix(), -size, -size, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(0, 1).endVertex();
                    buffer.pos(ms.getLast().getMatrix(), -size, 0, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(1, 1).endVertex();
                    buffer.pos(ms.getLast().getMatrix(), 0, 0, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(1, 0).endVertex();

                    tessellator.draw();

                    ms.translate(-size / 2f, -size / 2f, 0);
                    r.conjugate();
                    ms.rotate(r);
                    ms.translate(size / 2f, size / 2f, 0);

                    ms.translate(-s, -c, c);
                }

                // Второй призрак
                for (int i = 0; i < length; i++) {
                    Quaternion r = camera.getRotation().copy();

                    buffer.begin(GL_QUADS, POSITION_COLOR_TEX);

                    double angle = 0.15f * (System.currentTimeMillis() - startTime - (i * distance)) / (speed);
                    double s = sin(angle) * radius;
                    double c = cos(angle) * radius;

                    ms.translate(-s, s, -c);
                    ms.translate(-size / 2f, -size / 2f, 0);
                    ms.rotate(r);
                    ms.translate(size / 2f, size / 2f, 0);

                    int color = ColorUtils.getColor();
//                    int alpha = (int) ((MathHelper.clamp(maxAlpha - (i * alphaFactor), 0, maxAlpha)) * this.alpha.getOutput());
                    int alpha = 1;
                    buffer.pos(ms.getLast().getMatrix(), 0, -size, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(0, 0).endVertex();
                    buffer.pos(ms.getLast().getMatrix(), -size, -size, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(0, 1).endVertex();
                    buffer.pos(ms.getLast().getMatrix(), -size, 0, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(1, 1).endVertex();
                    buffer.pos(ms.getLast().getMatrix(), 0, 0, 0).color(ColorUtils.reAlphaInt(color, (int) (alpha * this.alpha.getOutput()))).tex(1, 0).endVertex();

                    tessellator.draw();

                    ms.translate(-size / 2f, -size / 2f, 0);
                    r.conjugate();
                    ms.rotate(r);
                    ms.translate(size / 2f, size / 2f, 0);

                    ms.translate(s, -s, c);
                }

                ms.translate(-x, -y, -z);
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
                RenderSystem.enableCull();
                RenderSystem.enableAlphaTest();
                RenderSystem.depthMask(true);
                RenderSystem.popMatrix();
                ms.pop();
            }
    	}
    }

    @Subscribe
    private void onDisplay(EventDisplay display) {
        if (this.alpha.finished(Direction.BACKWARDS)) {
            return;
        }

        if (display.getType() != Type.PRE) {
            return;
        }
        
        if (mode.is("Маркер")) {
            if (this.currentTarget != null && this.currentTarget != mc.player) {
                double sin = Math.sin(System.currentTimeMillis() / 1000.0);
                double distance = mc.player.getDistance(currentTarget);
                float maxSize = (float) getScale(currentTarget.getPositionVec(), 10);
                float size = Math.max(maxSize - (float)distance, 20.0F);

                Vector3d interpolated = currentTarget.getPositon(display.getPartialTicks());
                Vector2f pos = ProjectionUtil.project(interpolated.x, interpolated.y + currentTarget.getHeight() / 2f, interpolated.z);
                GlStateManager.pushMatrix();
                GlStateManager.translatef(pos.x, pos.y, 0);
                GlStateManager.rotatef((float) sin * 360, 0, 0, 1);
                GlStateManager.translatef(-pos.x, -pos.y, 0);

                if (pos != null) {
                    DisplayUtils.drawImageAlpha(new ResourceLocation("eva/images/target.png"), pos.x - size / 2f, pos.y - size / 2f, size, size, new Vector4i(
                            ColorUtils.setAlpha(Theme.mainRectColor, (int)(alpha.getOutput())),
                            ColorUtils.setAlpha(Theme.mainRectColor, (int) (alpha.getOutput())),
                            ColorUtils.setAlpha(Theme.mainRectColor, (int)(alpha.getOutput())),
                            ColorUtils.setAlpha(Theme.mainRectColor, (int)(alpha.getOutput()))
                    ));
                    GlStateManager.popMatrix();
                }
            }
        }
    }

    public double getScale(Vector3d position, double size) {
        Vector3d cam = mc.getRenderManager().info.getProjectedView();
        double distance = cam.distanceTo(position);
        double fov = mc.gameRenderer.getFOVModifier(mc.getRenderManager().info, mc.getRenderPartialTicks(), true);

        return Math.max(10f, 1000 / distance) * (size / 30f) / (fov == 70 ? 1 : fov / 70.0f);
    }
}
