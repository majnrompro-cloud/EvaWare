package eva.ware.ui.clickgui;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.Evaware;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.ui.clickgui.components.builder.IBuilder;
import eva.ware.ui.clickgui.components.builder.Component;
import eva.ware.ui.clickgui.components.ModuleComponent;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.text.font.ClientFonts;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class Panel implements IBuilder {

    private final Category category;
    protected float x;
    protected float y;
    protected final float width = 120;
    protected float height;

    private List<ModuleComponent> modules = new ArrayList<>();
    private float scroll, animatedScrool;

    public Panel(Category category) {
        this.category = category;

        for (Module module : Evaware.getInstance().getModuleManager().getModules()) {
            if (module.getCategory() == category) {
                ModuleComponent component = new ModuleComponent(module);
                component.setPanel(this);
                modules.add(component);
            }
        }

        updateHeight();
    }

    public void updateHeight() {
        float dynamicHeight = 20;

        for (ModuleComponent component : modules) {
            if (component.isOpen()) {
                dynamicHeight += component.getHeight() + 0.5f;
            }
        }

        dynamicHeight += 10;
        this.height = Math.max(25f, dynamicHeight);
    }

    @Override
    public void render(MatrixStack stack, float mouseX, float mouseY) {

        animatedScrool = MathUtil.fast(animatedScrool, scroll, 10);
        float headerFont = 9;

        updateHeight();

        float dynamicHeight = 20;
        for (ModuleComponent component : modules) {
            dynamicHeight += component.getHeight() + 0.5f;
        }
        dynamicHeight += 10;
        height = Math.max(height, dynamicHeight);

        DisplayUtils.drawStyledShadowRect(x, y, width, height);
        DisplayUtils.drawRoundedRect(x + 2, y + 2, ClientFonts.icons_wex[35].getWidth(category.getIcon()) + 5, ClientFonts.icons_wex[35].getFontHeight() + 2, 4, ColorUtils.setAlpha(Theme.rectColor, 70));
        Fonts.montserrat.drawCenteredText(stack, category.name(), x + width / 2f, y + 11 - Fonts.montserrat.getHeight(headerFont) / 2f, ColorUtils.rgb(255, 255, 255), headerFont, 0.1f);
        ClientFonts.icons_wex[35].drawString(stack, category.getIcon(), x + 5, y + 14 - ClientFonts.icons_wex[30].getFontHeight() / 2f, ColorUtils.getColor(255, 255, 255, 255));
        DisplayUtils.drawRectHorizontalW(x, y + 18 + Fonts.montserrat.getHeight(headerFont) / 2f, width, 2.5f, ColorUtils.rgba(0,0,0,0), ColorUtils.rgba(0,0,0, (int) (255 * 0.25f)));
        drawComponents(stack, mouseX, mouseY);
    }

    float max = 0;

    private void drawComponents(MatrixStack stack, float mouseX, float mouseY) {

        float animationValue = (float) DropDown.getAnimation().getValue() * DropDown.scale;

        float halfAnimationValueRest = (1 - animationValue) / 2f;
        float height = getHeight();
        float testX = getX() + (getWidth() * halfAnimationValueRest);
        float testY = getY() + (height * halfAnimationValueRest);
        float testW = getWidth() * animationValue;
        float testH = height * animationValue;

        testX = testX * animationValue + ((Minecraft.getInstance().getMainWindow().getScaledWidth() - testW) * halfAnimationValueRest);

        Scissor.push();
        Scissor.setFromComponentCoordinates(testX, testY, testW, testH);
        float offset = -1;
        float header = 25;

        if (max > height - header - 10) {
            scroll = MathHelper.clamp(scroll, -max + height - header - 10, 0);
            animatedScrool = MathHelper.clamp(animatedScrool, -max + height - header - 10, 0);
        } else {
            scroll = 0;
            animatedScrool = 0;
        }

        for (ModuleComponent component : modules) {
            component.setX(getX() + 2);
            component.setY(getY() + header + offset + 3 + animatedScrool);
            component.setWidth(getWidth() - 4);
            component.setHeight(20);
            component.animation.update();
            if (component.animation.getValue() > 0) {
                float componentOffset = 0;
                for (Component component2 : component.getComponents()) {
                    if (component2.isVisible())
                        componentOffset += component2.getHeight();
                }
                componentOffset *= component.animation.getValue();
                component.setHeight(component.getHeight() + componentOffset);
            }
            component.render(stack, mouseX, mouseY);
            offset += component.getHeight() + 0.5f;
        }
        max = offset;

        Scissor.unset();
        Scissor.pop();

    }

    @Override
    public void mouseClick(float mouseX, float mouseY, int button) {
        for (ModuleComponent component : modules) {
            component.mouseClick(mouseX, mouseY, button);
        }
    }


    @Override
    public void keyPressed(int key, int scanCode, int modifiers) {
        for (ModuleComponent component : modules) {
            component.keyPressed(key, scanCode, modifiers);
        }
    }

    @Override
    public void charTyped(char codePoint, int modifiers) {
        for (ModuleComponent component : modules) {
            component.charTyped(codePoint, modifiers);
        }
    }

    @Override
    public void mouseRelease(float mouseX, float mouseY, int button) {
        for (ModuleComponent component : modules) {
            component.mouseRelease(mouseX, mouseY, button);
        }
    }

}