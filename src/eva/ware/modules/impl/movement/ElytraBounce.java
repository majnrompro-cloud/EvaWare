package eva.ware.modules.impl.movement;

import com.google.common.eventbus.Subscribe;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ElytraItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.play.client.CEntityActionPacket;

@ModuleRegister(name = "ElytraBounce", category = Category.Movement)
public class ElytraBounce extends Module {

    ItemStack currentStack = ItemStack.EMPTY;

    @Subscribe
    private void onUpdate(EventUpdate e) {
        this.currentStack = mc.player.getItemStackFromSlot(EquipmentSlotType.CHEST);
        if (this.currentStack.getItem() == Items.ELYTRA) {
            if (mc.player.isOnGround() && !mc.player.isInWater() && !mc.player.isSwimming()) {
                mc.player.jump();
            } else if (ElytraItem.isUsable(this.currentStack) && !mc.player.isElytraFlying() && !mc.player.isInWater() && !mc.player.isSwimming()) {
                mc.player.startFallFlying();
                mc.player.connection.sendPacket(new CEntityActionPacket(mc.player, CEntityActionPacket.Action.START_FALL_FLYING));
            }
        }
    }

}
