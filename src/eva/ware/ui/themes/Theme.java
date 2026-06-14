package eva.ware.ui.themes;

import com.google.common.eventbus.Subscribe;
import eva.ware.Evaware;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.ModuleManager;
import eva.ware.modules.impl.render.HUD;
import eva.ware.utils.render.color.ColorUtils;

public class Theme {

    ModuleManager moduleManager = Evaware.getInstance().getModuleManager();
    HUD hud = moduleManager.getHud();

    public static int textColor, darkTextColor, mainRectColor, darkMainRectColor, rectColor;

    public Theme() {
        Evaware.getInstance().getEventBus().register(this);
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        updateTheme();
    }

    public void updateTheme() {
        if (hud.theme.is("Синий")) {
            textColor = ColorUtils.rgb(124, 144, 222);
            darkMainRectColor = ColorUtils.rgb(33, 37, 54);
            mainRectColor = ColorUtils.rgb(48, 57, 94);
            rectColor = ColorUtils.rgb(69, 101, 181);
            darkTextColor = ColorUtils.rgb(95, 112, 176);
        }

        if (hud.theme.is("Фиолетовый")) {
            textColor = ColorUtils.rgb(165, 124, 222);
            darkMainRectColor = ColorUtils.rgb(45, 33, 54);
            mainRectColor = ColorUtils.rgb(76, 48, 94);
            rectColor = ColorUtils.rgb(119, 69, 181);
            darkTextColor = ColorUtils.rgb(129, 95, 176);
        }

        if (hud.theme.is("Красный")) {
            textColor = ColorUtils.rgb(222, 124, 124);
            darkMainRectColor = ColorUtils.rgb(54, 33, 33);
            mainRectColor = ColorUtils.rgb(94, 48, 48);
            rectColor = ColorUtils.rgb(181, 69, 69);
            darkTextColor = ColorUtils.rgb(176, 95, 100);
        }

        if (hud.theme.is("Зеленый")) {
            textColor = ColorUtils.rgb(124, 222, 137);
            darkMainRectColor = ColorUtils.rgb(33, 54, 35);
            mainRectColor = ColorUtils.rgb(48, 94, 57);
            rectColor = ColorUtils.rgb(69, 181, 101);
            darkTextColor = ColorUtils.rgb(95, 176, 106);
        }

        if (hud.theme.is("Темный")) {
            textColor = ColorUtils.rgb(255, 255, 255);
            darkMainRectColor = ColorUtils.rgb(20,20,20);
            mainRectColor = ColorUtils.rgb(48, 48, 48);
            rectColor = ColorUtils.rgb(61, 61, 61);
            darkTextColor = ColorUtils.rgb(100, 100, 100);
        }
    }

}
