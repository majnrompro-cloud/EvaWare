package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.*;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.render.rect.DisplayUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.play.server.SDestroyEntitiesPacket;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3d;
import ru.hogoshi.Animation;
import ru.hogoshi.util.Easings;

import java.util.ArrayList;
import java.util.List;

import static eva.ware.utils.math.MathUtil.randomInt;

@ModuleRegister(name = "DeathEffect", category = Category.Render)
public class DeathEffect extends Module {
    private Animation animate = new Animation();
    private boolean useAnimation;

    private final BooleanSetting onlyPlayer = new BooleanSetting("Только на игроков", true);

    LivingEntity target;
    long time;
    public StopWatch stopWatch = new StopWatch();

    private float yaw, pitch;

    private final List<Vector3d> position = new ArrayList<>();

    private int current;

    private Vector3d setPosition;

    public DeathEffect() {
        addSettings(onlyPlayer);
    }

    @Subscribe
    public void onPacket(AttackEvent e) {
        if (mc.player == null || mc.world == null)
            return;

        // НЕ БЕЙТЕ X5
        if (onlyPlayer.get()) {
            if (e.entity instanceof PlayerEntity)
                target = (LivingEntity) e.entity;
        } else {
            target = (LivingEntity) e.entity;
        }
        time = System.currentTimeMillis();

    }

    @Subscribe
    public void onPacket(EventPacket e) {
        if (mc.player == null || mc.world == null)
            return;

        if (e.getPacket() instanceof SDestroyEntitiesPacket p) {
            for (int ids : p.getEntityIDs()) {
                if (target != null) {
                    if (ids == mc.player.getEntityId())
                        continue;

                    if (time + 400 >= System.currentTimeMillis() && target.getEntityId() == ids) {
                        if (((LivingEntity) mc.world.getEntityByID(ids)).getHealth() < 5) {
                            onKill(target);
                            target = null;
                        }
                    }
                }
            }
        }

    }

    public float back;

    @Subscribe
    public void onUpdate(EventMotion e) {
        if (mc.player == null || mc.world == null)
            return;

        if (useAnimation) {
            if (mc.player.ticksExisted % 5 == 0)
                current++;
            Vector3d player = new Vector3d(
                    MathUtil.interpolate(mc.player.getPosX(), mc.player.lastTickPosX, mc.getRenderPartialTicks()),
                    MathUtil.interpolate(mc.player.getPosY(), mc.player.lastTickPosY, mc.getRenderPartialTicks()),
                    MathUtil.interpolate(mc.player.getPosZ(), mc.player.lastTickPosZ, mc.getRenderPartialTicks()))
                    .add(0, mc.player.getEyeHeight(), 0);

            position.add(player);
        }

        if (target != null) {
            if (time + 1000 >= System.currentTimeMillis() && target.getHealth() <= 0f) {
                onKill(target);
                target = null;
            }

        }

        if (stopWatch.isReached(500)) {
            animate = animate.animate(0, 1f, Easings.CIRC_OUT);
        }
        if (stopWatch.isReached(2000)) {
            useAnimation = false;
            last = null;
        }
    }

    public Vector2f last;

    @Subscribe
    public void onCameraController(CameraEvent e) {
        if (useAnimation) {
            mc.getRenderManager().info.setDirection(
                    (float) (yaw + (6 * animate.getValue())),
                    (float) (pitch + (6 * animate.getValue())));

            back = MathUtil.fast(back, stopWatch.isReached(1000) ? 1 : 0, 10);
            Vector3d player = new Vector3d(
                    MathUtil.interpolate(mc.player.getPosX(), mc.player.lastTickPosX, mc.getRenderPartialTicks()),
                    MathUtil.interpolate(mc.player.getPosY(), mc.player.lastTickPosY, mc.getRenderPartialTicks()),
                    MathUtil.interpolate(mc.player.getPosZ(), mc.player.lastTickPosZ, mc.getRenderPartialTicks()))
                    .add(0, mc.player.getEyeHeight(), 0);

            if (setPosition != null) {
                mc.getRenderManager().info.setDirection(
                        (float) MathUtil.interpolate((float) (yaw + (6 * animate.getValue())),
                                mc.player.getYaw(e.partialTicks), 1 - back),
                        (float) MathUtil.interpolate((float) (pitch + (6 * animate.getValue())),
                                mc.player.getPitch(e.partialTicks), 1 - back));
                mc.getRenderManager().info.setPosition(MathUtil.interpolate(setPosition, player, 1 - back));
            }
            mc.getRenderManager().info.moveForward(2f * animate.getValue());

        }

    }

    @Subscribe
    public void onDisplay(EventDisplay e) {
        if (mc.player == null || mc.world == null || e.getType() != EventDisplay.Type.POST) {
            return;
        }
        animate.update();
        if (useAnimation && setPosition != null && position.size() > 1) {
            setPosition = MathUtil.fast(setPosition, position.get(current), 1);
            DisplayUtils.drawWhite((float) animate.getValue());

        }
    }

    public void onKill(LivingEntity entity) {
        position.clear();
        current = 0;
        animate = animate.animate(1, 1f, Easings.CIRC_OUT);
        useAnimation = true;
        stopWatch.reset();
        Vector3d player = new Vector3d(
                MathUtil.interpolate(mc.player.getPosX(), mc.player.lastTickPosX, mc.getRenderPartialTicks()),
                MathUtil.interpolate(mc.player.getPosY(), mc.player.lastTickPosY, mc.getRenderPartialTicks()),
                MathUtil.interpolate(mc.player.getPosZ(), mc.player.lastTickPosZ, mc.getRenderPartialTicks()))
                .add(0, mc.player.getEyeHeight(), 0);

        setPosition = player;
        SoundUtil.playSound("fragsfx.wav");
        yaw = mc.player.getYaw(mc.getRenderPartialTicks());
        pitch = mc.player.getPitch(mc.getRenderPartialTicks());
    }

    public void createSound() {
        // фуууух, у меня дцп нет..
        String[] soundFiles = {"strikesf-1.wav", "strikesf-2.wav", "strikesf-3.wav", "strikesf-4.wav"};
        int randomIndex = randomInt(0, soundFiles.length - 1);
        SoundUtil.playSound(soundFiles[randomIndex]);
    }

}
