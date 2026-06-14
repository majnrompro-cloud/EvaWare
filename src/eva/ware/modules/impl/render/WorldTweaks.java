package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;
import eva.ware.Evaware;
import eva.ware.events.EventPacket;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.impl.misc.SelfDestruct;
import eva.ware.modules.settings.impl.*;
import eva.ware.ui.notify.impl.WarningNotify;
import eva.ware.utils.render.color.ColorUtils;
import net.minecraft.entity.Entity;
import net.minecraft.network.play.server.SUpdateTimePacket;
import net.minecraft.util.ResourceLocation;

import java.awt.*;

@ModuleRegister(name = "WorldTweaks", category = Category.Render)
public class WorldTweaks extends Module {

    public static ModeListSetting options = new ModeListSetting("Опции",
            new BooleanSetting("Маленький игрок", false),
            new BooleanSetting("Визуальный скин", true),
            new BooleanSetting("Кастомный туман", true),
            new BooleanSetting("Время", true)
    );

    public static ModeSetting mode = new ModeSetting("Вид", "Клиент", "Клиент", "Свой").setVisible(() -> options.getValueByName("Кастомный туман").get());
    public static ColorSetting colorFog = new ColorSetting("Цвет тумана", ColorUtils.rgb(255, 255, 255)).setVisible(() -> mode.is("Свой"));
    private static ModeSetting selfSkinType = new ModeSetting("Текстура", "Boy3", "Boy", "Boy2", "Boy3", "Sonic", "Sonic2", "Sonic3", "Sonic4", "Tails", "Shadow", "Knuckles", "Cattail", "Cattail2").setVisible(() -> options.getValueByName("Визуальный скин").get());
    private static ModeSetting time = new ModeSetting("Время", "Ночь", "Ночь", "День").setVisible(() -> options.getValueByName("Время").get());
    public static boolean child;

    public WorldTweaks() {
        addSettings(options, selfSkinType, time, mode, colorFog);
    }

    public static ResourceLocation updateSkin(ResourceLocation resourceLocation, Entity entity) {
        if (entity == mc.player) {
            if (options.getValueByName("Визуальный скин").get() && !SelfDestruct.unhooked && Evaware.getInstance().getModuleManager().getWorldTweaks().isState()) {
                resourceLocation = new ResourceLocation("eva/images/skins/" + selfSkinType.get().toLowerCase() + ".png");
            }
        }

        return resourceLocation;
    }

    @Subscribe
    public void onPacket(EventPacket e) {
        if (e.getPacket() instanceof SUpdateTimePacket p) {
            if (isEnabled("Время")) {
                if (time.get().equalsIgnoreCase("День"))
                    p.worldTime = 1000L;
                else
                    p.worldTime = 18000L;
            }
        }
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if ((!isEnabled("Маленький игрок") &&
                !isEnabled("Визуальный скин") &&
                !isEnabled("Время")
        )) {
            toggle();
            Evaware.getInstance().getNotifyManager().add(0, new WarningNotify("Включите что-нибудь!", 3000));
        }

        if (isEnabled("Маленький игрок")) {
            child = true;
        } else {
            child = false;
        }
    }

    public boolean isEnabled(String name) {
        return options.getValueByName(name).get();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        child = false;
    }
}
