// DropDown.java

package eva.ware.ui.clickgui;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.platform.GlStateManager;
import eva.ware.Evaware;
import eva.ware.modules.api.Category;
import eva.ware.modules.impl.render.ClickGui;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.client.ClientUtil;
import eva.ware.utils.client.IMinecraft;
import eva.ware.utils.client.Vec2i;
import eva.ware.utils.render.Cursors;
import eva.ware.utils.render.GifUtils;
import eva.ware.utils.render.KawaseBlur;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.rect.DisplayUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.glfw.GLFW;
import ru.hogoshi.Animation;
import ru.hogoshi.util.Easings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DropDown extends Screen implements IMinecraft {
    private static final Animation animation = new Animation();
    private static final Animation gradientAnimation = new Animation();
    public static float scale = 1.0F;

    private final List<Panel> panels = new ArrayList<>();

    private float updownPanel = 130;
    private float movePanel = 0;

    public DropDown(ITextComponent titleIn) {
        super(titleIn);
        Category[] categories = Category.values();
        for (Category category : categories) {
            panels.add(new Panel(category));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        SoundUtil.playSound("guiopen.wav");
        animation.animate(1, 0.25f, Easings.BACK_OUT);
        gradientAnimation.animate(1, 0.25f, Easings.EXPO_OUT);
        super.init();
    }

    @Override
    public void closeScreen() {
        SoundUtil.playSound("guiclose.wav");
        super.closeScreen();
        GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.ARROW);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        boolean ctrlDown = GLFW.glfwGetKey(mc.getMainWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(mc.getMainWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        if (ctrlDown) {
            movePanel += delta * 5;
        } else {
            updownPanel -= delta * 20;
        }

        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        animation.update();
        gradientAnimation.update();
        if (animation.getValue() < 0.1 && gradientAnimation.getValue() < 0.1) {
            closeScreen();
        }

        float off = 10.0F;
        float width = (float) panels.size() * 130;
        updateScaleBasedOnScreenWidth();
        int windowWidth = ClientUtil.calc(mc.getMainWindow().getScaledWidth());
        int windowHeight = ClientUtil.calc(mc.getMainWindow().getScaledHeight());
        Vec2i fixMouse = adjustMouseCoordinates(mouseX, mouseY);
        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        mouseX = fix.getX();
        mouseY = fix.getY();

        ClickGui clickGui = Evaware.getInstance().getModuleManager().getClickGui();

        if (clickGui.background.get()) {
            DisplayUtils.drawContrast(1 - (float) (gradientAnimation.getValue() / 3f) * 0.7f);
            DisplayUtils.drawWhite((float) gradientAnimation.getValue() * 0.7f);
        }

        if (clickGui.blur.get()) {
            KawaseBlur.blur.updateBlur(clickGui.blurPower.get() - 1, clickGui.blurPower.get().intValue());
            KawaseBlur.blur.BLURRED.draw();
        }

        if (clickGui.gradient.get()) {
            DisplayUtils.drawRectHorizontalW(0, 0 - scaled().y / 4, Minecraft.getInstance().getMainWindow().getScaledWidth(), (Minecraft.getInstance().getMainWindow().getScaledHeight() + scaled().y / 3) / gradientAnimation.getValue(), ColorUtils.setAlpha(Theme.mainRectColor, (int) (255 * gradientAnimation.getValue())),ColorUtils.rgba(0,0,0,0 ));
        }

        if (clickGui.images.get()) {
            GifUtils gifUtils = new GifUtils();
            String image = clickGui.imageType.get().toLowerCase();
            String path = "eva/images/gui/";
            int totalFrames = 0;
            int frameDelay = 0;
            boolean fromZero = false;

            if (clickGui.imageType.is("Miku")) {
                totalFrames = 9;
                frameDelay = 40;
            } else if (clickGui.imageType.is("Novoura")) {
                totalFrames = 4;
                frameDelay = 80;
            }

            if (Arrays.asList("Miku", "Novoura").contains(clickGui.imageType.get())) {
                int i = gifUtils.getFrame(totalFrames, frameDelay, fromZero);
                path = "eva/images/gif/" + clickGui.imageType.get().toLowerCase() + "/frame_" + i;
                image = "";
            }

            int size = (int) (512f / 2);
            float x1 = (float) (windowWidth - size);
            float x2 = windowWidth;
            float y1 = windowHeight - size;
            float y2 = windowHeight;
            DisplayUtils.drawImage(new ResourceLocation(path + image + ".png"), x1, y1, x2 - x1, y2 - y1, ColorUtils.reAlphaInt(-1, (int) (255 * (gradientAnimation.getValue()))));
        }


        GlStateManager.pushMatrix();
        GlStateManager.translatef((float) windowWidth / 2.0F, (float) windowHeight / 2.0F, 0.0F);
        GlStateManager.scaled(animation.getValue(), animation.getValue(), 1.0);
        GlStateManager.scaled((double) scale, (double) scale, 1.0);
        GlStateManager.translatef((float) (-windowWidth) / 2.0F, (float) (-windowHeight) / 2.0F, 0.0F);

        for (Panel panel : panels) {
            panel.setY((float) windowHeight / 2.0F - 110.0F - updownPanel);
            panel.setX(((windowWidth / 2f) - (width / 2f) + panel.getCategory().ordinal() * (120 + off) + off / 2f) - movePanel);

            float animationValue = (float) animation.getValue() * scale;
            float halfAnimationValueRest = (1.0F - animationValue) / 2.0F;
            float testX = panel.getX() + panel.getWidth() * halfAnimationValueRest;
            float testY = panel.getY() + panel.getHeight() * halfAnimationValueRest;
            float testW = panel.getWidth() * animationValue;
            float testH = panel.getHeight() * animationValue;
            testX = testX * animationValue + ((float) windowWidth - testW) * halfAnimationValueRest;
            Scissor.push();
            Scissor.setFromComponentCoordinates(0,0, scaled().x, scaled().y);
            panel.render(matrixStack, (float) mouseX, (float) mouseY);
            Scissor.unset();
            Scissor.pop();
        }

        GlStateManager.popMatrix();
        mc.gameRenderer.setupOverlayRendering();

        GlStateManager.pushMatrix();
        GlStateManager.translatef((float) windowWidth / 2.0F, (float) windowHeight / 2.0F, 0.0F);
        GlStateManager.scaled(animation.getValue(), animation.getValue(), 1.0);
        GlStateManager.scaled((double) scale, (double) scale, 1.0);
        GlStateManager.translatef((float) (-windowWidth) / 2.0F, (float) (-windowHeight) / 2.0F, 0.0F);
        GlStateManager.popMatrix();
    }



    private void updateScaleBasedOnScreenWidth() {
        float totalPanelWidth = (float) panels.size() * 115.0F;
        float screenWidth = (float) mc.getMainWindow().getScaledWidth();
        if (totalPanelWidth >= screenWidth) {
            scale = screenWidth / totalPanelWidth;
            scale = MathHelper.clamp(scale, 0.5F, 1.0F);
        } else {
            scale = 1.0F;
        }
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (Panel panel : panels) {
            panel.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 256) {
            animation.animate(0.0, 0.25, Easings.BACK_OUT);
            gradientAnimation.animate(0.0, 0.25, Easings.EXPO_OUT);
            return false;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    private Vec2i adjustMouseCoordinates(int mouseX, int mouseY) {
        int windowWidth = mc.getMainWindow().getScaledWidth();
        int windowHeight = mc.getMainWindow().getScaledHeight();
        float adjustedMouseX = ((float) mouseX - (float) windowWidth / 2.0F) / scale + (float) windowWidth / 2.0F;
        float adjustedMouseY = ((float) mouseY - (float) windowHeight / 2.0F) / scale + (float) windowHeight / 2.0F;
        return new Vec2i((int) adjustedMouseX, (int) adjustedMouseY);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Vec2i fixMouse = adjustMouseCoordinates((int) mouseX, (int) mouseY);
        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        mouseX = (double) fix.getX();
        mouseY = (double) fix.getY();


        for (Panel panel : panels) {
            panel.mouseClick((float) mouseX, (float) mouseY, button);
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        Vec2i fixMouse = adjustMouseCoordinates((int) mouseX, (int) mouseY);
        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        mouseX = (double) fix.getX();
        mouseY = (double) fix.getY();

        for (Panel panel : panels) {
            panel.mouseRelease((float) mouseX, (float) mouseY, button);
        }

        return super.mouseReleased(mouseX, mouseY, button);
    }
    public static Animation getAnimation() {
        return animation;
    }
}
