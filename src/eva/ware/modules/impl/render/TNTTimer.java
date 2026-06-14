package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;
import eva.ware.events.EventDisplay;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.utils.animations.easing.CompactAnimation;
import eva.ware.utils.animations.easing.Easing;
import eva.ware.utils.math.MathUtil;

import eva.ware.utils.projections.ProjectionUtil;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.text.font.ClientFonts;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3d;

import java.util.HashMap;
import java.util.Map;

@ModuleRegister(name = "TNTTimer", category = Category.Render)
public class TNTTimer extends Module {

    private Map<String, CompactAnimation> animations = new HashMap<>();

    @Subscribe
    public void onDisplay(EventDisplay e) {
        for (Entity entity : mc.world.getAllEntities()) {
            if (entity instanceof TNTEntity tnt) {
                final String name = MathUtil.round(tnt.getFuse() / 20.0F, 1) + " сек";
                Vector3d pos = ProjectionUtil.interpolate(tnt, e.getPartialTicks());
                Vector2f vec = ProjectionUtil.project(pos.x, pos.y + tnt.getHeight() + 0.5, pos.z);
                if (vec == null) return;

                float width = ClientFonts.interBold[16].getWidth(name) + 4;
                float height = ClientFonts.interBold[16].getFontHeight();

                CompactAnimation easing = animations.getOrDefault(tnt.getDisplayName().getString(), null);
                if (easing == null) {
                    easing = new CompactAnimation(Easing.EASE_IN_OUT_CUBIC, 250);
                    animations.put(tnt.getDisplayName().getString(), easing);
                }

                boolean tntActive = tnt.getFuse() > 10;
                easing.run(tntActive ? 1 : 0);

                float x = (float) vec.x;
                float y = (float) vec.y;

                int black = ColorUtils.getColor(10, 10, 10, 140 * easing.getValue());
                DisplayUtils.drawRoundedRect((float) (x - width / 2 - 2), (float) y - 2, (float) (width) + 4, (float) (height) + 4, 2, black);
                ClientFonts.interBold[16].drawCenteredString(e.getMatrixStack(), name, x, y + 2.5f, ColorUtils.setAlpha(-1, (int) (255 * easing.getValue())));
            }
        }
    }

}
