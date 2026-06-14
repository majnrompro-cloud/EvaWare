package eva.ware.modules.impl.misc;

import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;

@ModuleRegister(name = "BetterMinecraft", category = Category.Misc)
public class BetterMinecraft extends Module {

    public final BooleanSetting smoothCamera = new BooleanSetting("Плавная камера", true);
    public final BooleanSetting smoothTab = new BooleanSetting("Плавный таб", true); // пот
    public final BooleanSetting betterTab = new BooleanSetting("Улучшенный таб", true);
    public final BooleanSetting betterChat = new BooleanSetting("Улучшенный чат", true);

    public BetterMinecraft() {
        addSettings(smoothCamera, betterTab);
    }
}
