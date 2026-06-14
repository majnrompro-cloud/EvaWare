package eva.ware.modules.impl.misc;

import com.google.common.eventbus.Subscribe;
import eva.ware.events.EventMotion;
import eva.ware.events.EventPacket;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.*;
import eva.ware.utils.math.StopWatch;
import net.minecraft.network.IPacket;
import net.minecraft.util.math.vector.Vector3d;

import java.util.concurrent.CopyOnWriteArrayList;

@ModuleRegister(name = "Blink", category = Category.Misc)
public class Blink extends Module {

    private final CopyOnWriteArrayList<IPacket> packets = new CopyOnWriteArrayList<>();
    private BooleanSetting delay = new BooleanSetting("Пульс", false);
    private SliderSetting delayS = new SliderSetting("Задержка", 100, 50, 1000, 50).setVisible(() -> delay.get());

    public Blink() {
        addSettings(delay, delayS);
    }

    private long started;

    @Override
    public void onEnable() {
        super.onEnable();
        started = System.currentTimeMillis();
        lastPos = mc.player.getPositionVec();
    }

    float animation;

    public StopWatch stopWatch = new StopWatch();

    Vector3d lastPos = new Vector3d(0, 0, 0);


    @Subscribe
    public void onPacket(EventPacket e) {
        if (mc.player != null && mc.world != null && !mc.isSingleplayer() && !mc.player.getShouldBeDead()) {
            if (e.isSend()) {
                packets.add(e.getPacket());
                e.cancel();
            }
        } else toggle();
    }

    @Subscribe
    public void onMotion(EventMotion e) {
        if ((System.currentTimeMillis() - started) >= 29900) {
            toggle();
        }
        if (delay.get() && stopWatch.isReached(delayS.get().longValue())) {
            for (IPacket packet : packets) {
                mc.player.connection.getNetworkManager().sendPacketWithoutEvent(packet);
            }
            packets.clear();
            started = System.currentTimeMillis();
            stopWatch.reset();
        }
    }


    @Override
    public void onDisable() {
        super.onDisable();
        for (IPacket packet : packets) {
            mc.player.connection.sendPacket(packet);
        }

        packets.clear();
    }
}
