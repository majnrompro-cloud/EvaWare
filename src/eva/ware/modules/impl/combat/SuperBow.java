package eva.ware.modules.impl.combat;

import com.google.common.eventbus.Subscribe;

import net.minecraft.item.BowItem;
import net.minecraft.network.play.client.CPlayerDiggingPacket;
import net.minecraft.network.play.client.CPlayerPacket;
import net.minecraft.network.play.client.CEntityActionPacket;
import net.minecraft.util.Hand;
import eva.ware.events.EventPacket;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.SliderSetting;

@ModuleRegister(name = "SuperBow", category = Category.Combat)
public class SuperBow extends Module {
	
	private final SliderSetting power = new SliderSetting("Сила", 40f, 1f, 100f, 1f);
	
	public SuperBow() {
		addSettings(power);
	}
	
	@Subscribe
	public void onPacket(EventPacket e) {
		if (e.isSend()) {
			if (e.getPacket() instanceof CPlayerDiggingPacket) {
				CPlayerDiggingPacket packet = (CPlayerDiggingPacket) ((EventPacket) e).getPacket();
				if (packet.getAction() == CPlayerDiggingPacket.Action.RELEASE_USE_ITEM
						&& mc.player.getHeldItem(Hand.MAIN_HAND).getItem() instanceof BowItem) {
					mc.player.connection
							.sendPacket(new CEntityActionPacket(mc.player, CEntityActionPacket.Action.START_SPRINTING));
					for (int i = 0; i < power.get(); i++) {
						mc.player.connection.sendPacket(new CPlayerPacket.PositionPacket(mc.player.getPosX(),
								mc.player.getPosY() + 1.0E-10, mc.player.getPosZ(), false));
						mc.player.connection.sendPacket(new CPlayerPacket.PositionPacket(mc.player.getPosX(),
								mc.player.getPosY() - 1.0E-10, mc.player.getPosZ(), true));
					}
				}
			}
		}
	}
}
