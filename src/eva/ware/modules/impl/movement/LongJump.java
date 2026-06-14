package eva.ware.modules.impl.movement;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.*;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.player.InventoryUtil;
import eva.ware.utils.player.MouseUtil;
import eva.ware.utils.player.MoveUtils;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Pose;
import net.minecraft.network.play.client.CConfirmTeleportPacket;
import net.minecraft.network.play.server.SPlayerPositionLookPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockRayTraceResult;

@ModuleRegister(name = "LongJump", category = Category.Movement)
public class LongJump extends Module {
    public ModeSetting mode = new ModeSetting("Мод", "Slap", "Slap", "FlagBoost", "InstantLong");

    public LongJump() {
        addSettings(mode);
    }

    boolean placed;
    int counter;
    public StopWatch slapTimer = new StopWatch();
    public StopWatch flagTimer = new StopWatch();

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if (mode.is("Slap") && !mc.player.isInWater()) {
            int slot = InventoryUtil.getSlotInInventoryOrHotbar();
            if (slot == -1) {
                print("У вас нет полублоков в хотбаре!");
                toggle();
                return;
            }
            int old = mc.player.inventory.currentItem;
            if (MouseUtil.rayTraceResult(2, mc.player.rotationYaw, 90, mc.player) instanceof BlockRayTraceResult result) {
                if (MoveUtils.isMoving()) {
                    if (mc.player.fallDistance >= 0.8 && mc.world.getBlockState(mc.player.getPosition()).isAir() && !mc.world.getBlockState(result.getPos()).isAir() && mc.world.getBlockState(result.getPos()).isSolid() && !(mc.world.getBlockState(result.getPos()).getBlock() instanceof SlabBlock) && !(mc.world.getBlockState(result.getPos()).getBlock() instanceof StairsBlock)) {
                        mc.player.inventory.currentItem = slot;
                        placed = true;
                        mc.playerController.processRightClickBlock(mc.player, mc.world, Hand.MAIN_HAND, result);
                        mc.player.inventory.currentItem = old;
                        mc.player.fallDistance = 0;
                    }
                    mc.gameSettings.keyBindJump.pressed = false;
                    if ((mc.player.isOnGround() && !mc.gameSettings.keyBindJump.pressed) && placed && mc.world.getBlockState(mc.player.getPosition()).isAir() && !mc.world.getBlockState(result.getPos()).isAir() && mc.world.getBlockState(result.getPos()).isSolid() && !(mc.world.getBlockState(result.getPos()).getBlock() instanceof SlabBlock) && slapTimer.isReached(750)) {
                        mc.player.setPose(Pose.STANDING);
                        slapTimer.reset();
                        placed = false;
                    } else if ((mc.player.isOnGround() && !mc.gameSettings.keyBindJump.pressed)) {
                        mc.player.jump();
                        placed = false;
                    }
                }
            } else {
                if ((mc.player.isOnGround() && !mc.gameSettings.keyBindJump.pressed)) {
                    mc.player.jump();
                    placed = false;
                }
            }
        }

        if (mode.is("FlagBoost")) {
            if (mc.player.motion.y != -0.0784000015258789) {
                flagTimer.reset();
            }

            if (!MoveUtils.isMoving()) {
                flagTimer.setTime(flagTimer.getTime() + 50L);
            }

            if (flagTimer.isReached(100) && MoveUtils.isMoving()) {
                flagHop();
                mc.player.motion.y = 1.0;
            }
        }

        if (mode.is("InstantLong") && mc.player.hurtTime == 7) {
            MoveUtils.setCuttingSpeed(6.603774070739746);
            mc.player.motion.y = 0.42;
        }
    }
    @Subscribe
    public void onMoving(MovingEvent e) {
    }
    @Subscribe
    public void onPacket(EventPacket e) {
        if (mode.is("Slap")) {
            if (e.getPacket() instanceof SPlayerPositionLookPacket p) {
                placed = false;
                counter = 0;
                mc.player.setPose(Pose.STANDING);
            }
        }

        if (mode.is("FlagBoost")) {
            if (e.isReceive()) {
                if (e.getPacket() instanceof SPlayerPositionLookPacket look) {
                    mc.player.setPosition(look.getX(), look.getY(), look.getZ());
                    mc.player.connection.sendPacket(new CConfirmTeleportPacket(look.getTeleportId()));
                    flagHop();
                    e.cancel();
                }
            }
        }
    }

    public void flagHop() {
        mc.player.motion.y = 0.4229;
        MoveUtils.setSpeed(1.953f);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        counter = 0;
        placed = false;
    }


}
