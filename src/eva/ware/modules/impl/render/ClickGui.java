package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;
import eva.ware.Evaware;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BindSetting;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.ui.notify.impl.WarningNotify;
import org.lwjgl.glfw.GLFW;

@ModuleRegister(name = "ClickGui", category = Category.Render)
public class ClickGui extends Module {

    public static BindSetting bind = new BindSetting("Кнопка открытия", GLFW.GLFW_KEY_RIGHT_SHIFT);
    public static BooleanSetting gradient = new BooleanSetting("Градиент", true);
    public static BooleanSetting background = new BooleanSetting("Фон", true);
    public static BooleanSetting blur = new BooleanSetting("Размыть", false);
    public static SliderSetting blurPower = new SliderSetting("Сила размытия", 2, 1, 4, 1).setVisible(() -> blur.get());
    public static BooleanSetting images = new BooleanSetting("Картинки", true);
    public static ModeSetting imageType = new ModeSetting("Текстура", "MyLove", "MyLove", "CatGirl", "Pinky", "KisKis", "FurryMaid", "Nyashka", "Miku", "Novoura").setVisible(() -> images.get());

    public ClickGui() {
        addSettings(bind, background, gradient, blur, blurPower, images, imageType);
    }

    @Override
    public void onDisable() {
        super.onDisable();
    }

    @Override
    public void onEnable() {
        super.onEnable();
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        toggle();
        Evaware.getInstance().getNotifyManager().add(0, new WarningNotify("Зачем, броу?", 3000));
    }
}
