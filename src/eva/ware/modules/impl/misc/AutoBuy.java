package eva.ware.modules.impl.misc;

import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BindSetting;

@ModuleRegister(name = "AutoBuy", category = Category.Misc)
public class AutoBuy extends Module {

    public BindSetting setting = new BindSetting("Кнопка открытия", -1);

    public AutoBuy() {
        addSettings(setting);
    }
}
