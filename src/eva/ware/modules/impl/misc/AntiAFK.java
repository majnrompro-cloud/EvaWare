package eva.ware.modules.impl.misc;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.utils.player.MoveUtils;
import org.apache.commons.lang3.RandomStringUtils;

import java.util.concurrent.ThreadLocalRandom;

@ModuleRegister(name = "AntiAFK", category = Category.Misc)
public class AntiAFK extends Module {

    @Subscribe
    private void onUpdate(EventUpdate e) {
        if (MoveUtils.isMoving()) return;
        if (mc.player.ticksExisted % 200 != 0) return;

        if (mc.player.isOnGround()) mc.player.jump();
        mc.player.rotationYaw += ThreadLocalRandom.current().nextFloat(-10, 10);
        mc.player.sendChatMessage("/" + RandomStringUtils.randomAlphabetic(5));
    }
}
