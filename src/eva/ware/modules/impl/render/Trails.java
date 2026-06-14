package eva.ware.modules.impl.render;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadLocalRandom;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.platform.GlStateManager;
import eva.ware.Evaware;
import eva.ware.events.EventDisplay;
import eva.ware.events.EventUpdate;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.ui.notify.impl.WarningNotify;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.player.MoveUtils;
import eva.ware.utils.projections.ProjectionUtil;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.font.Fonts;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.gui.screen.IngameMenuScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3f;
import org.lwjgl.opengl.GL11;

import com.google.common.eventbus.Subscribe;
import com.mojang.blaze3d.systems.RenderSystem;

import eva.ware.events.WorldEvent;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.render.color.ColorUtils;
import lombok.Getter;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;

@ModuleRegister(name = "Trails", category = Category.Render)
public class Trails extends Module {
    private SliderSetting delay = new SliderSetting("Длина", 5, 1, 5, 1);
	public Trails() {
		addSettings(delay);
	}

    @Subscribe
    public void onRender(WorldEvent event) {
        MatrixStack matrixStack = event.getStack();
        for (PlayerEntity entity : mc.world.getPlayers()) {
            entity.points.removeIf(p -> p.time.isReached(delay.get().longValue() * 100));
            if (entity instanceof ClientPlayerEntity) {
                if (entity == mc.player && mc.gameSettings.getPointOfView() == PointOfView.FIRST_PERSON)
                    continue;
                Vector3d player = new Vector3d(MathUtil.interpolate(entity.getPosX(), entity.lastTickPosX, event.getPartialTicks()), MathUtil.interpolate(entity.getPosY(), entity.lastTickPosY, event.getPartialTicks()), MathUtil.interpolate(entity.getPosZ(), entity.lastTickPosZ, event.getPartialTicks()));
                entity.points.add(new Point(player));
            }
        }

        RenderSystem.pushMatrix();

        Vector3d projection = mc.getRenderManager().info.getProjectedView();
        RenderSystem.translated(-projection.x, -projection.y, -projection.z);
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.disableTexture();
        RenderSystem.blendFunc(770, 771);
        RenderSystem.shadeModel(7425);
        RenderSystem.disableAlphaTest();
        RenderSystem.depthMask(false);
        RenderSystem.lineWidth(3);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);

        // render
        for (Entity entity : mc.world.getAllEntities()) {
            GL11.glBegin(GL11.GL_QUAD_STRIP);

            List<Point> points = entity.points;

            for (Point point : points) {

                float dynamicHeight = entity.getHeight();

                if (WorldTweaks.child) {
                    dynamicHeight = entity.getHeight() / 2;
                }

                float index = points.indexOf(point);

                float alpha = index / points.size();
                ColorUtils.setAlphaColor(ColorUtils.getColor(points.indexOf(point)), alpha * 0.5f);
                GL11.glVertex3d(point.getPosition().x, point.getPosition().y, point.getPosition().z);
                GL11.glVertex3d(point.getPosition().x, point.getPosition().y + dynamicHeight, point.getPosition().z);
            }

            GL11.glEnd();

            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (Point point : points) {

                float index = points.indexOf(point);

                float alpha = index / points.size();
                ColorUtils.setAlphaColor(ColorUtils.getColor(points.indexOf(point)), alpha);
                GL11.glVertex3d(point.getPosition().x, point.getPosition().y, point.getPosition().z);
            }
            GL11.glEnd();

            GL11.glBegin(GL11.GL_LINE_STRIP);
            for (Point point : points) {

                float index = points.indexOf(point);

                float dynamicHeight = entity.getHeight();

                if (WorldTweaks.child) {
                    dynamicHeight = entity.getHeight() / 2;
                }

                float alpha = index / points.size();
                ColorUtils.setAlphaColor(ColorUtils.getColor(points.indexOf(point)), alpha);
                GL11.glVertex3d(point.getPosition().x, point.getPosition().y + dynamicHeight, point.getPosition().z);
            }
            GL11.glEnd();

        }
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_DONT_CARE);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);

        RenderSystem.enableTexture();
        RenderSystem.disableBlend();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableCull();
        RenderSystem.shadeModel(7424);
        RenderSystem.depthMask(true);
        RenderSystem.popMatrix();
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {

    }

    @Getter
    public static class Point {

        private final Vector3d position;
        private final StopWatch time = new StopWatch();

        public Point(Vector3d position) {
            this.position = position;
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
    }

}
