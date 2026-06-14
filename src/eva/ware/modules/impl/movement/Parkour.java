package eva.ware.modules.impl.movement;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.utils.player.MoveUtils;

@ModuleRegister(name = "Parkour", category = Category.Movement)
public class Parkour extends Module {

    @Subscribe
    private void onUpdate(EventUpdate e) {
        if (MoveUtils.isBlockUnder(0.001f) && mc.player.isOnGround()) {
            mc.player.jump();
        }
    }

}
