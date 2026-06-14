package eva.ware.modules.impl.movement;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.EventUpdate;
import eva.ware.events.MovingEvent;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.player.InventoryUtil;
import eva.ware.utils.player.MoveUtils;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.item.*;
import net.minecraft.network.play.client.CEntityActionPacket;
import net.minecraft.network.play.client.CEntityActionPacket.Action;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;

import static eva.ware.utils.player.InventoryUtil.getHotbarSlotOfItem;

@ModuleRegister(name = "ElytraFly", category = Category.Movement)
public class ElytraFly extends Module {
	private final StopWatch stopWatch = new StopWatch();
	private final StopWatch stopWatch1 = new StopWatch();
    public static long lastStartFalling;

    public ModeSetting mode = new ModeSetting("Мод", "Matrix", "Matrix", "Matrix Glide", "Firework");

    private SliderSetting motionY = new SliderSetting("Скорость Y", 0.2f, 0.1f, 0.5f, 0.01f).setVisible(() -> mode.is("Matrix"));
    private SliderSetting motionX = new SliderSetting("Скорость XZ", 1.2f, 0.1f, 5f, 0.1f).setVisible(() -> !mode.is("Firework"));
	private BooleanSetting autojump = new BooleanSetting("Авто прыжок", false).setVisible(() -> mode.is("Matrix"));
	private BooleanSetting saveMe = new BooleanSetting("Спасать", false).setVisible(() -> mode.is("Matrix"));
	private final SliderSetting timerStartFireWork = new SliderSetting("Таймер фейерверка", 400, 50, 1500, 10).setVisible(() -> mode.is("Firework"));
	private final BooleanSetting onlyGrimBypass = new BooleanSetting("Обход Grim", true).setVisible(() -> mode.is("Firework"));

	public ElytraFly() {
    	addSettings(mode, motionX, motionY, autojump, saveMe, timerStartFireWork, onlyGrimBypass);
    }
    
	@Subscribe
	public void onMoving(MovingEvent e) {
		if (mode.is("Matrix Glide")) {
			int elytra = InventoryUtil.getSlotIDFromItem(Items.ELYTRA);
			if (elytra == -1) {
				return;
			}
			Vector3d motion = ((MovingEvent) e).motion;
			if (System.currentTimeMillis() - lastStartFalling > 1000) {
				disabler(elytra);
			}
			if (System.currentTimeMillis() - lastStartFalling < 800 && !mc.player.isSneaking()) {
				motion.y = motionY.get().doubleValue();
			} else {
				motion.y -= 0.05;
			}
			mc.player.jump();
			mc.player.motion.y = motion.y;
		}
	}

	@Override
	public void onDisable() {
		super.onDisable();
		stopWatch.reset();
		stopWatch1.reset();
	}
    
    @Subscribe
    public void onUpdate(EventUpdate e) {
		if (mode.is("Firework")) {

			long elytraSwapTime = 550;
			boolean launchRocket = true;

			if (onlyGrimBypass.get()) {
				elytraSwapTime = 0;
				if (mc.player.getActiveHand() == Hand.MAIN_HAND && mc.player.getHeldItemMainhand().getUseAction() == UseAction.EAT) {
					launchRocket = false;
				}
			}

	        for (int i = 0; i < 9; i++) {
				if (mc.player.inventory.getStackInSlot(i).getItem() == Items.ELYTRA && mc.world.getBlockState(new BlockPos(mc.player.getPosX(), mc.player.getPosY() - 0.01, mc.player.getPosZ())).getBlock() == Blocks.AIR && !mc.player.isOnGround() && !mc.player.isInWater() && !mc.player.isInLava() && !mc.player.isElytraFlying()) {
					if (stopWatch1.isReached(elytraSwapTime)) {
						mc.playerController.windowClick(0, 6, i, ClickType.SWAP, mc.player);
						mc.player.startFallFlying();
						mc.player.connection.sendPacket(new CEntityActionPacket(mc.player, CEntityActionPacket.Action.START_FALL_FLYING));
						mc.playerController.windowClick(0, 6, i, ClickType.SWAP, mc.player);
						stopWatch1.reset();
					}

					if (stopWatch.isReached(timerStartFireWork.get().longValue())) {
						if (mc.player.isElytraFlying() && launchRocket) {
							InventoryUtil.inventorySwapClick(Items.FIREWORK_ROCKET, false);
							stopWatch.reset();
						}
					}
	            }
	        }
		}

    	if (mode.is("Matrix")) {
			int elytra = getHotbarSlotOfItem();
			if (MoveUtils.reason(false)) {
				return;
			}
			if (elytra == -1) {
				return;
			}
			if (mc.player.onGround) {
				if (autojump.get()) {
					mc.player.jump();
				}
				stopWatch.reset();
			} else if (stopWatch.isReached(350)) {

				if (mc.player.ticksExisted % 2 == 0) {
					disabler(elytra);

				}

				mc.player.motion.y = mc.player.ticksExisted % 2 != 0 ? -0.25 : 0.25;


				if (!mc.player.isSneaking() && mc.gameSettings.keyBindJump.pressed) {
					mc.player.motion.y = motionY.get();
				}
				if (mc.gameSettings.keyBindSneak.isKeyDown()) {
					mc.player.motion.y = -motionY.get();
				}
				MoveUtils.setMotion(motionX.get());

			}

			if (saveMe.get()) {
				if ((!MoveUtils.isBlockUnder(4f) || mc.player.collidedHorizontally || mc.player.collidedVertically)) {
					mc.player.getRidingEntity().motion.y += motionY.get();
				}
			}
    	}
    }
    
	public static void disabler(int elytra) {
		if (elytra != -2) {
			mc.playerController.windowClick(0, elytra, 1, ClickType.PICKUP, mc.player);
			mc.playerController.windowClick(0, 6, 1, ClickType.PICKUP, mc.player);
		}
		mc.getConnection().sendPacket(new CEntityActionPacket(mc.player, Action.START_FALL_FLYING));
		mc.getConnection().sendPacket(new CEntityActionPacket(mc.player, Action.START_FALL_FLYING));
		if (elytra != -2) {
			mc.playerController.windowClick(0, 6, 1, ClickType.PICKUP, mc.player);
			mc.playerController.windowClick(0, elytra, 1, ClickType.PICKUP, mc.player);
		}
		lastStartFalling = System.currentTimeMillis();
	}

}
