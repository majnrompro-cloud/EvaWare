package eva.ware.modules.impl.combat;

import com.google.common.eventbus.Subscribe;
import com.viaversion.viaversion.util.MathUtil;
import eva.ware.Evaware;
import eva.ware.events.EventMotion;
import eva.ware.events.WorldEvent;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.*;
import eva.ware.utils.player.PathUtil;
import eva.ware.utils.render.color.ColorUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.play.client.CPlayerPacket;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.optifine.render.RenderUtils;

import static org.lwjgl.opengl.GL11.*;

@ModuleRegister(name = "TPInfluence", category = Category.Combat)
public class TPInfluence extends Module {
    public ModeSetting mode = new ModeSetting("Мод", "VanillaH", "VanillaH", "VanillaVH", "StepV", "StepVH", "StepHG");
    public SliderSetting range = new SliderSetting("Дистанция", 15, 10, 100, 1);
    public SliderSetting step = new SliderSetting("Расстояние", 5, 2, 50, 1);

    public BooleanSetting render = new BooleanSetting("Визуализация", true);

    private PathUtil path;

    public TPInfluence() {
        addSettings(mode, range, step, render);
    }

    @Subscribe
    public void onRender(WorldEvent e) {
        if (render.get() && path != null && Evaware.getInstance().getModuleManager().getHitAura().getTarget() != null) {
            for (Vector3d vec : path.getPath()) {
                glPushMatrix();

                Vector3d renderOffset = mc.getRenderManager().info.getProjectedView();

                glTranslated(-renderOffset.x, -renderOffset.y, -renderOffset.z);
                float half = Evaware.getInstance().getModuleManager().getHitAura().getTarget().getWidth() / 2;
                RenderUtils.drawBox(new AxisAlignedBB(vec.x - half, vec.y, vec.z - half, vec.x + half, vec.y + Evaware.getInstance().getModuleManager().getHitAura().getTarget().getHeight(), vec.z + half), ColorUtils.setAlpha(-1, getAlpha()));
                glPopMatrix();
            }
        }
    }

    @Subscribe
    public void onMotion(EventMotion e) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        if (Evaware.getInstance().getModuleManager().getHitAura().getTarget() == null) {
            path = null;
            return;
        }

        path = new PathUtil(mc.player.getPositionVec(), Evaware.getInstance().getModuleManager().getHitAura().getTarget().getPositionVec());
        path.calculatePath(step.get());

        if (path != null && Evaware.getInstance().getModuleManager().getHitAura().getStopWatch().hasTimeElapsed()
//                Evaware.getInstance().getModuleManager().getHitAura().ticks == Evaware.getInstance().getModuleManager().getHitAura().tick.get()
        ) {
            for (Vector3d vec : path.getPath()) {
                sendPosition(vec, mode.get());
            }
        }
    }

    public static int getAlpha() {
        Vector3d from = mc.player.getPositionVec();
        Vector3d to = Evaware.getInstance().getModuleManager().getHitAura().getTarget().getPositionVec();
        double maxDistance = Evaware.getInstance().getModuleManager().getHitAura().maxRange();
        double distance = (float) from.distanceTo(to);
        double normalizedDistance = MathUtil.clamp((int) (distance / maxDistance), 0, 1);

        int alpha = (int) (255 * (1 - normalizedDistance));

        return alpha;
    }

    private void sendPosition(Vector3d vec, String mode) {
        int grInt = mc.player.onGround ? 1 : 0;
        switch (mode) {
            case "StepVH":
                sendPacket(vec.x, vec.y + 0.15, vec.z);
                sendPacket(vec.x, vec.y, vec.z);
                break;
            case "StepV":
                sendPacket(vec.x, vec.y, vec.z);
                sendPacket(vec.x, vec.y + (grInt == 1 ? 0.1 : -1.0E-13), vec.z);
                break;
            case "StepHG":
                sendPacket(vec.x, vec.y - positive(grInt - 1) * 1.0E-4 * 2.0, vec.z);
                break;
            case "VanillaVH":
                sendPacket(vec.x, vec.y + 0.0016, vec.z);
                break;
            case "VanillaH":
                sendPacket(vec.x, vec.y, vec.z);
        }
    }

    private void sendPacket(double x, double y, double z) {
        mc.getConnection().sendPacket(new CPlayerPacket.PositionPacket(x, y, z, false));
    }

    private double positive(double val) {
        return val < 0.0 ? -val : val;
    }

    private double calculate(double val1, double val2, double val3) {
        return Math.sqrt(val1 * val1 + val2 * val2 + val3 * val3);
    }

    private double calculate(double val1, double val2) {
        return Math.sqrt(val1 * val1 + val2 * val2);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        path = null;
    }
}
