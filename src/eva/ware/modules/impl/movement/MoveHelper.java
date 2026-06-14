package eva.ware.modules.impl.movement;

import com.google.common.eventbus.Subscribe;
import eva.ware.events.*;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.utils.client.ClientUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.player.MoveUtils;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.EditSignScreen;
import net.minecraft.client.gui.screen.inventory.AnvilScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.item.Items;
import net.minecraft.item.UseAction;
import net.minecraft.network.IPacket;
import net.minecraft.network.play.client.CClickWindowPacket;
import net.minecraft.network.play.client.CHeldItemChangePacket;
import net.minecraft.network.play.client.CPlayerTryUseItemPacket;
import net.minecraft.potion.Effects;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

@ModuleRegister(name = "MoveHelper", category = Category.Movement)
public class MoveHelper extends Module {

    private final List<IPacket<?>> packet = new ArrayList<>();
    public StopWatch stopWatchInv = new StopWatch();
    boolean eActiveNoSlow = false;
    boolean jumped = false;
    private StopWatch timerUtil = new StopWatch();

    public final BooleanSetting noJumpDelay = new BooleanSetting("NoJumpDelay", true);
    public final BooleanSetting dragonFly = new BooleanSetting("DragonFly", false);
    public final BooleanSetting invMove = new BooleanSetting("InvMove", true);
    public final BooleanSetting noSlow = new BooleanSetting("NoSlow", true);
    private final ModeSetting noSlowMode = new ModeSetting("NoSlow Mode", "Matrix", "Matrix", "Grim", "GrimNew").setVisible(() -> noSlow.get());

    public final BooleanSetting noWeb = new BooleanSetting("NoWeb", false);
    public ModeSetting noWebMode = new ModeSetting("NoWeb Mode", "Motion", "Motion", "Matrix").setVisible(() -> noWeb.get());
    public SliderSetting jumpMotion = new SliderSetting("Сила прыжка", 0, 0, 10, 0.5f).setVisible(() -> noWebMode.is("Matrix"));
    public SliderSetting speed = new SliderSetting("Скорость", 1, 0.1f, 2, 0.2f).setVisible(() -> noWeb.get());


    public final BooleanSetting levitationControl = new BooleanSetting("LevitationControl", false);
    public ModeSetting lcMode = new ModeSetting("LC Mode", "Control", "Remove", "Control").setVisible(() -> levitationControl.get());
    public SliderSetting moveUp = new SliderSetting("Скорость вверх", 1, 1, 5, 0.1f).setVisible(() -> lcMode.is("Control") && levitationControl.get());
    public SliderSetting moveDown = new SliderSetting("Скорость вниз", 1, 1, 5, 0.1f).setVisible(() -> lcMode.is("Control") && levitationControl.get());

    public MoveHelper() {
        addSettings(noJumpDelay, invMove, dragonFly, noSlow, noSlowMode, noWeb, noWebMode, jumpMotion, speed, levitationControl, lcMode, moveUp, moveDown);
    }

    @Subscribe
    public void onEating(NoSlowEvent e) {
        handleEventUpdate(e);
    }

    @Subscribe
    public void onClose(InventoryCloseEvent e) {
        if (ClientUtil.isConnectedToServer("funtime") && invMove.get()) {
            if (mc.currentScreen instanceof InventoryScreen && !packet.isEmpty() && MoveUtils.isMoving()) {
                new Thread(() -> {
                    stopWatchInv.reset();
                    try {
                        Thread.sleep(300);
                    } catch (InterruptedException ex) {
                        throw new RuntimeException(ex);
                    }
                    for (IPacket p : packet) {
                        mc.player.connection.sendPacketWithoutEvent(p);
                    }
                    packet.clear();
                }).start();
                e.cancel();
            }
        }
    }

    @Subscribe
    public void onPacket(EventPacket e) {
        if (ClientUtil.isConnectedToServer("funtime") && invMove.get()) {
            if (e.getPacket() instanceof CClickWindowPacket p && MoveUtils.isMoving()) {
                if (mc.currentScreen instanceof InventoryScreen) {
                    packet.add(p);
                    e.cancel();
                }
            }
        }
    }

    @Subscribe
    public void onMotion(EventMotion e) {
        if (levitationControl.get()) {
            if (lcMode.is("Control")) {
                if (mc.player.isPotionActive(Effects.LEVITATION)) {
                    int amplifier = mc.player.getActivePotionEffect(Effects.LEVITATION).getAmplifier();
                    if (mc.gameSettings.keyBindJump.pressed)
                        mc.player.motion.y = (((0.05D * (double) (amplifier + 1) - mc.player.motion.y) * 0.2D) * moveUp.get());
                    else if (mc.gameSettings.keyBindSneak.pressed)
                        mc.player.motion.y = (-(((0.05D * (double) (amplifier + 1) - mc.player.motion.y) * 0.2D) * moveDown.get()));
                    else mc.player.motion.y = (0);
                }
            }
        }
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if (invMove.get()) {
            if (mc.player != null) {
                final KeyBinding[] pressedKeys = {mc.gameSettings.keyBindForward, mc.gameSettings.keyBindBack, mc.gameSettings.keyBindLeft, mc.gameSettings.keyBindRight, mc.gameSettings.keyBindJump, mc.gameSettings.keyBindSprint};
                if (ClientUtil.isConnectedToServer("funtime")) {
                    if (!stopWatchInv.isReached(400)) {
                        for (KeyBinding keyBinding : pressedKeys) {
                            keyBinding.setPressed(false);
                        }
                        return;
                    }
                }


                if (mc.currentScreen instanceof ChatScreen || mc.currentScreen instanceof EditSignScreen || mc.currentScreen instanceof AnvilScreen) {
                    return;
                }

                updateKeyBindingState(pressedKeys);
            }
        }

        if (noJumpDelay.get()) {
            mc.player.jumpTicks = 0;
        }

        if (noWeb.get()) {
            if (noWebMode.is("Motion")) {
                if (mc.world.getBlockState(new BlockPos(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ())).getBlock() != Blocks.AIR && mc.world.getBlockState(new BlockPos(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ())).getBlock() == Blocks.COBWEB) {
                    mc.player.motion.y = 0.0;
                    if (mc.gameSettings.keyBindJump.isKeyDown()) {
                        mc.player.motion.y = 1.2000000476837158;
                    }

                    if (mc.gameSettings.keyBindSneak.isKeyDown()) {
                        mc.player.motion.y = -1.2000000476837158;
                    }

                    MoveUtils.setMotion(speed.get());
                }
            }

            if (noWebMode.is("Matrix")) {
                if (mc.world.getBlockState(new BlockPos(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ())).getBlock() != Blocks.AIR && mc.world.getBlockState(new BlockPos(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ())).getBlock() == Blocks.COBWEB) {
                    mc.player.motion.y += 2;
                } else if (mc.world.getBlockState(new BlockPos(mc.player.getPosX(), mc.player.getPosY(), mc.player.getPosZ())).getBlock() == Blocks.COBWEB) {
                    mc.player.motion.y += jumpMotion.get();
                    MoveUtils.setSpeed(speed.get());
                    mc.gameSettings.keyBindJump.pressed = false;
                }
            }
        }

        if (levitationControl.get() && lcMode.is("Remove")) {
            if (mc.player.isPotionActive(Effects.LEVITATION)) {
                mc.player.removeActivePotionEffect(Effects.LEVITATION);
            }
        }

        if (dragonFly.get()) {
            if (mc.player.abilities.isFlying) {
                MoveUtils.setMotion(1.0);
                mc.player.motion.y = 0.0;
                if (mc.gameSettings.keyBindJump.isKeyDown()) {
                    mc.player.motion.y = 0.25;
                    if (mc.player.moveForward == 0.0f && !mc.gameSettings.keyBindLeft.isKeyDown() && !mc.gameSettings.keyBindRight.isKeyDown()) {
                        mc.player.motion.y = 0.5;
                    }
                }

                if (mc.gameSettings.keyBindSneak.isKeyDown()) {
                    mc.player.motion.y = -0.25;
                    if (mc.player.moveForward == 0.0f && !mc.gameSettings.keyBindLeft.isKeyDown() && !mc.gameSettings.keyBindRight.isKeyDown()) {
                        mc.player.motion.y = -0.5;
                    }
                }
            }
        }
    }

    private void updateKeyBindingState(KeyBinding[] keyBindings) {
        for (KeyBinding keyBinding : keyBindings) {
            boolean isKeyPressed = InputMappings.isKeyDown(mc.getMainWindow().getHandle(), keyBinding.getDefault().getKeyCode());
            keyBinding.setPressed(isKeyPressed);
        }
    }

    private void handleEventUpdate(NoSlowEvent eventNoSlow) {
        if (mc.player.isHandActive() && noSlow.get()) {
            switch (noSlowMode.get()) {
                case "Grim" -> handleGrimMode(eventNoSlow);
                case "Matrix" -> handleMatrixMode(eventNoSlow);
                case "GrimNew" -> handleGrimNewMode(eventNoSlow);
            }
        } else {
            eActiveNoSlow = false;
            timerUtil.reset();
            mc.timer.timerSpeed = 1f;
        }
    }

    private void handleMatrixMode(NoSlowEvent eventNoSlow) {
        boolean isFalling = (double) mc.player.fallDistance > 0.725;
        float speedMultiplier;
        eventNoSlow.cancel();
        if (mc.player.isOnGround() && !mc.player.movementInput.jump) {
            if (mc.player.ticksExisted % 2 == 0) {
                boolean isNotStrafing = mc.player.moveStrafing == 0.0F;
                speedMultiplier = isNotStrafing ? 0.5F : 0.4F;
                mc.player.motion.x *= speedMultiplier;
                mc.player.motion.z *= speedMultiplier;
            }
        } else if (isFalling) {
            boolean isVeryFastFalling = (double) mc.player.fallDistance > 1.4;
            speedMultiplier = isVeryFastFalling ? 0.95F : 0.97F;
            mc.player.motion.x *= speedMultiplier;
            mc.player.motion.z *= speedMultiplier;
        }
    }

    private void handleGrimNewMode(NoSlowEvent e) {
        if ((mc.player.getHeldItemOffhand().getUseAction() != UseAction.BLOCK || mc.player.getActiveHand() != Hand.MAIN_HAND) && (mc.player.getHeldItemOffhand().getUseAction() != UseAction.EAT || mc.player.getActiveHand() != Hand.MAIN_HAND)) {
            if (mc.player.getActiveHand() == Hand.MAIN_HAND) {
                e.cancel();
                mc.player.connection.sendPacket(new CPlayerTryUseItemPacket(Hand.OFF_HAND));
            } else {
                e.cancel();
                mc.player.connection.sendPacket(new CPlayerTryUseItemPacket(Hand.MAIN_HAND));
            }
        }
    }

    private void handleGrimMode(NoSlowEvent noSlow) {
        boolean offHandActive = mc.player.isHandActive() && mc.player.getActiveHand() == Hand.OFF_HAND;
        boolean mainHandActive = mc.player.isHandActive() && mc.player.getActiveHand() == Hand.MAIN_HAND;
        if (!(mc.player.getItemInUseCount() < 25 && mc.player.getItemInUseCount() > 4) && mc.player.getHeldItemOffhand().getItem() != Items.SHIELD) {
            return;
        }
        if (mc.player.isHandActive() && !mc.player.isPassenger()) {
            mc.playerController.syncCurrentPlayItem();
            if (offHandActive && !mc.player.getCooldownTracker().hasCooldown(mc.player.getHeldItemOffhand().getItem())) {
                int old = mc.player.inventory.currentItem;
                mc.player.connection.sendPacket(new CHeldItemChangePacket(old + 1 > 8 ? old - 1 : old + 1));
                mc.player.connection.sendPacket(new CHeldItemChangePacket(mc.player.inventory.currentItem));
                mc.player.setSprinting(false);
                noSlow.cancel();
            }

            if (mainHandActive && !mc.player.getCooldownTracker().hasCooldown(mc.player.getHeldItemMainhand().getItem())) {
                mc.player.connection.sendPacket(new CPlayerTryUseItemPacket(Hand.OFF_HAND));

                if (mc.player.getHeldItemOffhand().getUseAction().equals(UseAction.NONE)) {
                    noSlow.cancel();
                }
            }
            mc.playerController.syncCurrentPlayItem();
        }
    }

    private void sendItemChangePacket() {
        if (MoveUtils.isMoving()) {
            mc.player.connection.sendPacket(new CHeldItemChangePacket((mc.player.inventory.currentItem % 8 + 1)));
            mc.player.connection.sendPacket(new CHeldItemChangePacket(mc.player.inventory.currentItem));
        }
    }

    private boolean canCancel() {
        boolean isHandActive = mc.player.isHandActive();
        boolean isLevitation = mc.player.isPotionActive(Effects.LEVITATION);
        boolean isOnGround = mc.player.isOnGround();
        boolean isJumpPressed = mc.gameSettings.keyBindJump.pressed;
        boolean isElytraFlying = mc.player.isElytraFlying();

        if (isLevitation || isElytraFlying) {
            return false;
        }

        return (isOnGround || isJumpPressed) && isHandActive;
    }
}
