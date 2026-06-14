package eva.ware.modules.impl.combat;

import com.google.common.eventbus.Subscribe;
import eva.ware.Evaware;
import eva.ware.config.FriendStorage;
import eva.ware.events.EventInput;
import eva.ware.events.EventMotion;
import eva.ware.events.EventUpdate;
import eva.ware.events.WorldEvent;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.impl.render.HUD;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeListSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.player.InventoryUtil;
import eva.ware.utils.player.MouseUtil;
import eva.ware.utils.player.MoveUtils;
import lombok.Getter;
import net.minecraft.block.AirBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.EnderCrystalEntity;
import net.minecraft.entity.item.FallingBlockEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.Items;
import net.minecraft.network.play.client.CAnimateHandPacket;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IWorldReader;
import net.optifine.render.RenderUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@ModuleRegister(name = "CrystalAura", category = Category.Combat)
public class CrystalAura extends Module {

    public final ModeListSetting options = new ModeListSetting("Опции",
            new BooleanSetting("Не взрывать себя", true),
            new BooleanSetting("Коррекция движения", false),
            new BooleanSetting("Ставить кристаллы", true),
            new BooleanSetting("Ротация", true),
            new BooleanSetting("Визуализация", true)
    );

    private final ModeSetting distanceMode = new ModeSetting("Тип радиуса", "Vanilla", "Vanilla", "Custom");
    private final SliderSetting customDistance = new SliderSetting("Радиус", 5, 2.5f, 6, 0.05f).setVisible(() -> distanceMode.is("Custom"));
    private final SliderSetting customUp = new SliderSetting("Вверх", 2, 1, 6, 0.05f);
    private final SliderSetting customDown = new SliderSetting("Вниз", 2, 1, 6, 0.05f);
    private final SliderSetting breakDelay = new SliderSetting("Задержка (мс)", 100, 0, 500, 1);

    public CrystalAura() {
        addSettings(options, distanceMode, customDistance, customUp, customDown, breakDelay);
    }

    private Entity crystalTarget = null;
    public Vector2f rotate = new Vector2f(0, 0);
    private Vector3d obsidianVec = new Vector3d(0,0,0);
    private BlockPos closestObsidian = null;
    private Entity closestCrystal;
    private List<BlockPos> obsidianPositions = new ArrayList<>();
    private StopWatch stopWatch = new StopWatch();
    private boolean crystalAttack = false;

    double distance() {
        return distanceMode.is("Vanilla") ? mc.playerController.getBlockReachDistance() : customDistance.get();
    }

    public boolean check() {
        return (crystalTarget != null || closestObsidian != null) && rotate != null && options.getValueByName("Коррекция движения").get() && (options.getValueByName("Ротация").get());
    }

    @Override
    public void onDisable() {
        reset();

        super.onDisable();
    }

    @Subscribe
    public void onRender3D(WorldEvent e) {
        if (options.getValueByName("Визуализация").get()) {
            if (obsidianVec != null) {
                RenderUtils.drawBlockBox(new BlockPos(obsidianVec.getX(), obsidianVec.getY(), obsidianVec.getZ()), Theme.mainRectColor);
            }
        }
    }

    @Subscribe
    public void onMoveInput(EventInput e) {
        if (check()) {
            MoveUtils.fixMovement(e, rotate.x);
        }
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        findAndAttackCrystal();
        findAndClickObsidian();
    }

    private void findAndAttackCrystal() {
        closestCrystal = null;
        double closestDistanceToTarget = Double.MAX_VALUE;
        double maxDistanceToCrystal = distance();

        if (!options.getValueByName("Ставить кристаллы").get()) {
            crystalAttack = true;
        }

        for (Entity entity : mc.world.getAllEntities()) {
            if (entity instanceof EnderCrystalEntity enderCrystal) {
                double distanceToCrystal = mc.player.getDistance(enderCrystal);
                if (distanceToCrystal > maxDistanceToCrystal) {
                    continue;
                }

                if (mc.player.getPosY() >= enderCrystal.getPosY() && options.getValueByName("Не взрывать себя").get()) {
                    continue;
                }

                if (distanceToCrystal < closestDistanceToTarget) {
                    closestDistanceToTarget = distanceToCrystal;
                    closestCrystal = enderCrystal;
                }
            }
        }

        if (closestCrystal != null && crystalAttack) {
            crystalTarget = closestCrystal;
            if (stopWatch.isReached(breakDelay.get().longValue())) {
                mc.playerController.attackEntity(mc.player, closestCrystal);
                mc.player.connection.sendPacket(new CAnimateHandPacket(Hand.MAIN_HAND));
                crystalTarget = null;
                stopWatch.reset();
            }
        } else {
            reset();
        }
    }


    private void findAndClickObsidian() {
        int crystal = InventoryUtil.getInstance().getSlotInInventoryOrHotbar(Items.END_CRYSTAL, true);
        if (crystal == -1 || !options.getValueByName("Ставить кристаллы").get()) return;

        double closestDistanceToTarget = Double.MAX_VALUE;
        double maxDistanceToObsidian = distance() * 2;
        closestObsidian = null;
        obsidianPositions.clear();
        crystalAttack = false;

        for (Entity entity : mc.world.getAllEntities()) {
            if (entity == mc.player || FriendStorage.isFriend(entity.getName().getString()) || entity instanceof EnderCrystalEntity || entity instanceof ArrowEntity || entity instanceof ProjectileItemEntity || entity instanceof ItemEntity || entity instanceof ThrowableEntity || entity instanceof FallingBlockEntity) {
                continue;
            }

            for (int x = (int) -distance(); x <= distance(); x++) {
                for (int z = (int) -distance(); z <= distance(); z++) {
                    for (int y = -customDown.get().intValue(); y <= customUp.get().intValue(); y++) {
                        BlockPos pos = new BlockPos(entity.getPosX() + x, entity.getPosY() - 0.5f + y, entity.getPosZ() + z);
                        if (mc.world.getBlockState(pos).getBlock() == Blocks.OBSIDIAN) {
                            Block blockAbove = mc.world.getBlockState(pos.up()).getBlock();
                            if (!(blockAbove instanceof AirBlock)) {
                                continue;
                            }

                            if (pos.getY() < mc.player.getPosY() && options.getValueByName("Не взрывать себя").get() && !mc.player.isCreative() || !entity.isAlive() || AntiBot.isBot(entity)) {
                                continue;
                            }

                            if (entity.getPosition().equals(pos.up()) || mc.player.getPosition().equals(pos.up())) {
                                continue;
                            }

                            if (entity.getPosY() - 0.5f < pos.getY()) {
                                continue;
                            }

                            double distanceToPlayer = mc.player.getDistanceSq(Vector3d.copyCentered(pos));
                            if (distanceToPlayer > maxDistanceToObsidian) {
                                continue;
                            }

                            double distanceToTarget = entity.getDistanceSq(Vector3d.copyCentered(pos));
                            if (distanceToTarget < closestDistanceToTarget) {
                                closestDistanceToTarget = distanceToTarget;
                                closestObsidian = pos;
                                obsidianPositions.clear();
                                obsidianPositions.add(closestObsidian);

                                if (entity.getPosY() + 0.5f > pos.getY() && Evaware.getInstance().getModuleManager().getHitAura().isState() && Evaware.getInstance().getModuleManager().getHitAura().getTarget() != null && Evaware.getInstance().getModuleManager().getHitAura().canWork) {
                                    Evaware.getInstance().getModuleManager().getHitAura().canWork = false;
                                    Evaware.getInstance().getModuleManager().getHitAura().setTarget(null);
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!obsidianPositions.isEmpty()) {
            int last = mc.player.inventory.currentItem;
            mc.player.inventory.currentItem = crystal;
            obsidianVec = new Vector3d(closestObsidian.getX() + 0.5, closestObsidian.getY() + 0.5, closestObsidian.getZ() + 0.5);
            BlockRayTraceResult rayTraceResult = new BlockRayTraceResult(obsidianVec, Direction.UP, closestObsidian, false);
            mc.playerController.processRightClickBlock(mc.player, mc.world, Hand.MAIN_HAND, rayTraceResult);
            mc.player.connection.sendPacket(new CAnimateHandPacket(Hand.MAIN_HAND));
            crystalAttack = true;
            mc.player.inventory.currentItem = last;
        }
    }

    @Subscribe
    public void onMotion(EventMotion e) {
        if (obsidianVec != null && crystalTarget == null && options.getValueByName("Ротация").get()) {
            rotate = MathUtil.rotationToVec(obsidianVec);
            applyRotation(e, rotate);
        } else if (closestCrystal != null && options.getValueByName("Ротация").get()) {
            rotate = MathUtil.rotationToEntity(closestCrystal);
            applyRotation(e, rotate);
        }
    }

    private void applyRotation(EventMotion e, Vector2f rotate) {
        e.setYaw(rotate.x);
        e.setPitch(rotate.y);
        mc.player.renderYawOffset = rotate.x;
        mc.player.rotationYawHead = rotate.x;
        mc.player.rotationPitchHead = rotate.y;

        if (options.getValueByName("Коррекция движения").get()) {
            mc.player.rotationYawOffset = rotate.x;
        }
    }

    public void reset() {
        closestObsidian = null;
        closestCrystal = null;
        crystalTarget = null;
        obsidianVec = null;
        obsidianPositions.clear();
        crystalAttack = false;
        Evaware.getInstance().getModuleManager().getHitAura().canWork = true;
        if (options.getValueByName("Коррекция движения").get()) {
            mc.player.rotationYawOffset = Integer.MIN_VALUE;
        }
    }
}
