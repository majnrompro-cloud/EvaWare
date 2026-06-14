package eva.ware.modules.impl.movement;

import com.google.common.eventbus.Subscribe;

import eva.ware.Evaware;
import eva.ware.events.EventMotion;
import eva.ware.events.EventPacket;
import eva.ware.events.EventUpdate;
import eva.ware.events.MovingEvent;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeListSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.player.InventoryUtil;
import eva.ware.utils.player.MoveUtils;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.item.Items;
import net.minecraft.network.play.client.*;
import net.minecraft.network.play.server.SPlayerPositionLookPacket;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;

@ModuleRegister(name = "Fly", category = Category.Movement)
public class Fly extends Module {

    private final ModeSetting mode = new ModeSetting("Мод", "Vanilla", "Vanilla", "MatrixJump", "MatrixGlide",
            "Grim", "FunTime", "BlockPlace", "MatrixChunk", "AAC");

    // speed
    private final SliderSetting horizontal = new SliderSetting("По горизонтали", 1f, 0f, 5f, 0.1f).setVisible(() -> !mode.is("BlockPlace") && !mode.is("FunTime") && !mode.is("AAC") && !mode.is("Grim"));
    private final SliderSetting vertical = new SliderSetting("По вертикали", 0.5f, 0f, 5f, 0.1f).setVisible(() -> !mode.is("BlockPlace") && !mode.is("FunTime") && !mode.is("AAC") && !mode.is("Grim") && !mode.is("MatrixChunk"));

    // vanilla
    private BooleanSetting superbow = new BooleanSetting("Дергать Y", false).setVisible(() -> mode.is("Vanilla"));

    // block place
    final ModeListSetting options = new ModeListSetting("Опции", new BooleanSetting("Авто прыжок", false), new BooleanSetting("Ротация", true)).setVisible(() -> mode.is("BlockPlace"));
    private final ModeSetting speedMode = new ModeSetting("Тип скорости", "Vanilla", "Vanilla", "Motion").setVisible(() -> this.mode.is("BlockPlace"));
    public SliderSetting vanillaSpeed = new SliderSetting("Скорость Vanilla", 1f, 1.f, 2f, 0.01f).setVisible(() -> this.mode.is("BlockPlace") && this.speedMode.is("Vanilla"));
    public SliderSetting motionSpeed = new SliderSetting("Скорость Motion", 0.3f, 0.1f, 1.0f, 0.01f).setVisible(() -> this.mode.is("BlockPlace") && this.speedMode.is("Motion"));

    // matrix chunk
    public BooleanSetting upWard = new BooleanSetting("Вверх", true).setVisible(() -> mode.is("MatrixChunk"));
    public BooleanSetting downWard = new BooleanSetting("Вниз", true).setVisible(() -> mode.is("MatrixChunk"));
    public BooleanSetting autoUp = new BooleanSetting("Поднимать", true).setVisible(() -> mode.is("MatrixChunk"));
    public BooleanSetting smoothSpeed = new BooleanSetting("Плавная скорость", true).setVisible(() -> mode.is("MatrixChunk"));
    public BooleanSetting noVanillaKick = new BooleanSetting("Vanilla Disabler", true).setVisible(() -> mode.is("MatrixChunk"));

    public Fly() {
        addSettings(mode, horizontal, vertical, superbow, options, speedMode, vanillaSpeed, motionSpeed, upWard, downWard, autoUp, smoothSpeed, noVanillaKick);
    }

    public Entity vehicle;
    int tickerFinalling;
    boolean enableGround;
    StopWatch timeFlying = new StopWatch();

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if (mc.player == null || mc.world == null)
            return;

        if (options.getValueByName("Авто прыжок").get() && mc.player.isOnGround() && mode.is("BlockPlace") && !MoveUtils.isMoving()) {
            mc.player.jump();
        }

        switch (mode.get()) {
            case "Vanilla" -> {
                updatePlayerMotion();
            }

            case "MatrixChunk" -> {
                MoveUtils.setSpeed((float) (smoothSpeed.get() ? MoveUtils.getSpeed() / 5.0 : MoveUtils.getSpeed() / 30.0), smoothSpeed.get() ? 0.3F : 0.0F);
            }

            case "FunTime" -> {
                if (mc.player.fallDistance > 3) {
                    mc.player.connection.sendPacket(new CEntityActionPacket(mc.player, CEntityActionPacket.Action.START_SPRINTING));
                    for (int i1 = 0; i1 < 60; i1++) {
                        mc.player.connection.sendPacket(new CPlayerPacket.PositionRotationPacket(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ(), mc.player.rotationYaw, mc.player.rotationPitch, true));
                        for (int i = 0; i < 3; i++) {
                            mc.player.connection.sendPacket(new CPlayerPacket.PositionRotationPacket(mc.player.getPosX(), mc.player.getPosY() + 1e-10, mc.player.getPosZ(), mc.player.rotationYaw, mc.player.rotationPitch, false));
                        }
                        mc.player.connection.sendPacket(new CPlayerPacket.PositionRotationPacket(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ(), mc.player.rotationYaw, mc.player.rotationPitch, true));
                    }
                    mc.player.connection.sendPacket(new CPlayerPacket.PositionRotationPacket(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ(), mc.player.rotationYaw, mc.player.rotationPitch, true));
                    mc.player.connection.sendPacket(new CAnimateHandPacket(Hand.OFF_HAND));
                    if (!mc.player.isSprinting())
                        mc.player.connection.sendPacket(new CEntityActionPacket(mc.player, CEntityActionPacket.Action.STOP_SPRINTING));
                    mc.player.fallDistance = 0;
                }
            }

            case "MatrixJump" -> { // Matrix Jump
                if (mc.player.isOnGround())
                    mc.player.jump();
                else {
                    MoveUtils.setMotion(Math.min(horizontal.get(), 1.97f));
                    mc.player.motion.y = vertical.get();
                }
            }

            case "MatrixGlide" -> { // Matrix Glide
                MoveUtils.setMotion(horizontal.get());
                mc.player.motion.y = -0.003;
            }

            case "BlockPlace" -> {
                if (speedMode.is("Vanilla") && mc.player.isOnGround()) {
                    mc.player.motion.x *= vanillaSpeed.get();
                    mc.player.motion.z *= vanillaSpeed.get();
                }
                if (speedMode.is("Motion") && mc.player.isOnGround()) {
                    MoveUtils.setMotion(motionSpeed.get());
                }
                BlockPos posBelow;
                if (!mc.world.getBlockState(posBelow = mc.player.getPosition().down()).getMaterial().isReplaceable()) break;

                placeBlockUnderPlayer(posBelow, (MoveUtils.isMoving() ? 0.2f : 0.1f));
            }

            case "Grim" -> {
                int crate;
                mc.player.multiplyMotionXZ(0.0F);
                crate = 10;
                float ySpeed = 0.02F * (float)crate;
                mc.player.motion.y = mc.player.isJumping ? (double)ySpeed : (mc.player.isSneaking() ? (double)(-ySpeed) : 0.0);
                float speed = 0.05F * (float)crate;
                MoveUtils.setSpeed(speed);

                for(int i = 0; i < crate; ++i) {
                    mc.player.connection.sendPacket(new CPlayerPacket(false));
                }
            }
            
            case "AAC" -> {
                if (!mc.player.isJumping && !posBlock(mc.player.getPosX(), mc.player.getPosY() - 0.044, mc.player.getPosZ())) {
                    this.enableGround = false;
                }

                if (mc.player.onGround && mc.player.collidedVertically) {
                    this.enableGround = true;
                }

                double setedMotY = mc.player.isJumping ? (enableGround ? (double)mc.player.getJumpUpwardsMotion() : mc.player.motion.y) : mc.player.motion.y;
                mc.player.motion.y = setedMotY;
                if (MoveUtils.getSpeed() > 0.19) {
                    mc.player.jumpMovementFactor = 0.17F;
                }

                mc.player.multiplyMotionXZ(1.005F);
            }
        }
    }

    @Subscribe
    public void onMove(MovingEvent e) {
        double motion;
        float curMotion;
        if (mode.is("MatrixChunk") && mc.player.fallDistance != 0.0F) {
            curMotion = horizontal.get() / 10.0F;
            motion = smoothSpeed.get() ? MoveUtils.getCuttingSpeed() / 1.3 : 0.0;
            if (mc.player.fallDistance != 0.0F || !autoUp.get()) {
                motion = (mc.player.isJumping && upWard.get() ? 8.2675F : 9.4675F) * curMotion;
            }

            if (!MoveUtils.moveKeysPressed() && smoothSpeed.get()) {
                MoveUtils.setSpeed((float) motion, 0.6F);
            } else {
                MoveUtils.setCuttingSpeed(motion / 1.06);
                MoveUtils.setSpeed((float) motion);
            }
        }
    }

    @Subscribe
    public void onMotion(EventMotion e) {
        if (options.getValueByName("Ротация").get() && mode.is("BlockPlace")) {
            if (Evaware.getInstance().getModuleManager().getHitAura().isState() && Evaware.getInstance().getModuleManager().getHitAura().getTarget() != null) {
                return;
            }
            mc.player.rotationPitchHead = 90.0f;
            e.setPitch(90.0f);
        }

        if (mode.is("MatrixChunk")) {
            if (mc.player.onGround && mc.player.fallDistance == 0.0F && autoUp.get()) {
                MoveUtils.setSpeed(0);
                mc.player.jumpMovementFactor = 0.0F;
                if (!mc.player.isJumping) {
                    mc.player.motion.y = mc.player.getJumpUpwardsMotion();
                }

                return;
            }

            if (mc.player.fallDistance != 0.0F) {
                ++this.tickerFinalling;
                if (mc.player.isJumping && this.upWard.get() && MoveUtils.moveKeysPressed() && MoveUtils.getCuttingSpeed() > 0.1) {
                    mc.player.motion.y = mc.player.fallDistance != 0.0F ? 0.42 : (noVanillaKick.get() ? -0.02 : 0.0);
                    if (tickerFinalling % 2 == 0) {
                        mc.player.motion.y = noVanillaKick.get() ? -0.05 : -1.0E-6;
                    }
                } else if (!mc.player.isSneaking() || !this.downWard.get()) {
                    if (noVanillaKick.get() && timeFlying.isReached(50)) {
                        mc.player.motion.y = (0.035 * (float)(this.tickerFinalling % 2 != 1 ? -1 : 1));
                    } else {
                        mc.player.motion.y = 0.0;
                        mc.player.motion.y = -1.0E-6;
                    }
                }
            } else {
                this.tickerFinalling = 0;
                this.timeFlying.reset();
            }
        }
    }

    public void onToggle(boolean actived) {
        if (actived) {
            this.timeFlying.reset();
            if (mode.is("MatrixChunk")) {
                this.tickerFinalling = 0;
            }
        }
    }

    @Subscribe
    public void onPacket(EventPacket e) {
        if (mc.player == null || mc.world == null)
            return;

        switch (mode.get()) {
            case "MatrixJump" -> { // Matrix Jump
                if (e.getPacket() instanceof SPlayerPositionLookPacket p) {
                    if (mc.player == null) toggle();
                    mc.player.setPosition(p.getX(), p.getY(), p.getZ());
                    mc.player.connection.sendPacket(new CConfirmTeleportPacket(p.getTeleportId()));
                    e.cancel();
                    toggle();
                }
            }
        }
    }

    public static boolean posBlock(double x, double y, double z) {
        return mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.AIR && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.WATER && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.LAVA && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.CAKE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.TALL_GRASS && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.STONE_BUTTON && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.FLOWER_POT && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.CHORUS_FLOWER && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.FLOWER_POT && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.SUNFLOWER && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.VINE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.ACACIA_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.ACACIA_FENCE_GATE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.BIRCH_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.BIRCH_FENCE_GATE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.DARK_OAK_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.DARK_OAK_FENCE_GATE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.JUNGLE_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.JUNGLE_FENCE_GATE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.NETHER_BRICK_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.OAK_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.OAK_FENCE_GATE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.SPRUCE_FENCE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.SPRUCE_FENCE_GATE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.ENCHANTING_TABLE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.END_PORTAL_FRAME && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.PLAYER_HEAD && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.DAYLIGHT_DETECTOR && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.DAYLIGHT_DETECTOR && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.PURPUR_SLAB && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.STONE_SLAB && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.DEAD_BUSH && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.REDSTONE_WIRE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.REDSTONE_TORCH && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.TORCH && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.REDSTONE_WIRE && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.WATER && mc.world.getBlockState(new BlockPos(x, y, z)).getBlock() != Blocks.SNOW;
    }

    public static void placeBlockUnderPlayer(BlockPos pos, float fallDistance) {
        int blockSlot = InventoryUtil.findBlockInHotbar();
        if (blockSlot == -1) {
            return;
        }
        if (mc.player.fallDistance > fallDistance) {
            int lastSlot = mc.player.inventory.currentItem;
            mc.player.inventory.currentItem = blockSlot;
            Vector3d vector3d = new Vector3d(pos.getX(), pos.getY(), pos.getZ());
            mc.playerController.processRightClickBlock(mc.player, mc.world, Hand.MAIN_HAND, new BlockRayTraceResult(vector3d, Direction.UP, pos,false));
            mc.player.connection.sendPacket(new CAnimateHandPacket(Hand.MAIN_HAND));
            mc.player.inventory.currentItem = lastSlot;
        }
    }

    private void updatePlayerMotion() {
        double motionX = mc.player.getMotion().x;
        double motionY = getMotionY();
        double motionZ = mc.player.getMotion().z;

        MoveUtils.setMotion(horizontal.get());
        mc.player.motion.y = motionY;
        
        if (superbow.get()) {
        	float i = 0;
        	if (mc.player.ticksExisted % 2 == 0)
        		i = 0.1f;
        	else
        		i = -0.1f;
        	if (!(mc.gameSettings.keyBindSneak.pressed || mc.gameSettings.keyBindJump.pressed))
        		mc.player.motion.y += i;
        }
    }

    private double getMotionY() {
        return mc.gameSettings.keyBindSneak.pressed ? -vertical.get()
                : mc.gameSettings.keyBindJump.pressed ? vertical.get() : 0;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        onToggle(true);
    }

    @Override
    public void onDisable() {
        super.onDisable();
        onToggle(false);
        mc.player.abilities.isFlying = false;
    }
}
