package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.utils.animations.easing.CompactAnimation;
import eva.ware.utils.animations.easing.Easing;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;

@ModuleRegister(name = "FullBright", category = Category.Render)
public class FullBright extends Module {
    private final ModeSetting mode = new ModeSetting("Мод", "Gamma", "Gamma", "Potion");
    private final CompactAnimation animation = new CompactAnimation(Easing.EASE_OUT_QUART, 500);
    private final BooleanSetting dynamic = new BooleanSetting("Динамический", false).setVisible(() -> mode.is("Gamma"));
    private final SliderSetting bright = new SliderSetting("Яркость", 2.5f, 1, 5, 0.1f).setVisible(() -> !dynamic.get() && mode.is("Gamma"));

    private float originalGamma;
    private boolean isGammaChanged = false;

    public FullBright() {
        addSettings(mode, dynamic, bright);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        saveGamma();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        restoreGamma();
        mc.player.removeActivePotionEffect(new EffectInstance(Effects.NIGHT_VISION).getPotion());
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if (mode.is("Gamma")) {
            mc.player.removeActivePotionEffect(new EffectInstance(Effects.NIGHT_VISION).getPotion());
            if (dynamic.get()) {
                float lightLevel = mc.player.getBrightness();
                animation.run(calculateGamma(lightLevel));
                float gamma = (float) animation.getValue();
                setGamma(gamma);
            } else {
                setGamma(bright.get());
            }
        } else {
            mc.player.addPotionEffect(new EffectInstance(Effects.NIGHT_VISION, 16360, 0));
        }
    }

    private float calculateGamma(float lightLevel) {
        float minGamma = 0.5f;
        float maxGamma = 5.0f;
        float gammaRange = maxGamma - minGamma;
        float lightRange = 1;
        float gamma = minGamma + (gammaRange * (1.0f - lightLevel / lightRange));
        return gamma;
    }

    public void saveGamma() {
        originalGamma = (float) mc.gameSettings.gamma;
    }

    public void setGamma(float newGamma) {
        saveGamma();
        mc.gameSettings.gamma = newGamma;
        isGammaChanged = true;
    }

    public void restoreGamma() {
        if (isGammaChanged) {
            mc.gameSettings.gamma = originalGamma;
            isGammaChanged = false;
        }
    }
}
