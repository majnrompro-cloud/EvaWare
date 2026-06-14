package eva.ware.ui.mainmenu;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.platform.GlStateManager;
import eva.ware.Evaware;
import eva.ware.config.AltConfig;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.client.IMinecraft;
import eva.ware.utils.client.Vec2i;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.math.Vector4i;

import eva.ware.utils.player.MouseUtil;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.gl.Stencil;
import eva.ware.utils.shader.ShaderUtil;
import eva.ware.utils.text.font.ClientFonts;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Session;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector4f;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class AltScreen extends Screen implements IMinecraft {

    public AltScreen() {
        super(new StringTextComponent(""));
    }

    public final StopWatch timer = new StopWatch();

    public final List<Alt> alts = new ArrayList<>();

    public float scroll;
    public float scrollAn;

    private String altName = "";
    private boolean typing;
    float minus = 14;

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        super.render(matrixStack, mouseX, mouseY, partialTicks);

        MainWindow mainWindow = mc.getMainWindow();

        scrollAn = MathUtil.lerp(scrollAn, scroll, 5);

        for (float i=0;i<1488;i++) {
            if(timer.isReached(10)){
                MainScreen.o++;
                i=0;
                timer.reset();
            }
        }

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();

        ShaderUtil.MainMenuShader.attach();
        ShaderUtil.MainMenuShader.setUniform("time", MainScreen.o/22);
        ShaderUtil.MainMenuShader.setUniform("width", (float)mainWindow.getWidth());
        ShaderUtil.MainMenuShader.setUniform("height", (float)mainWindow.getHeight());

        DisplayUtils.drawQuads(0, 0, mainWindow.getScaledWidth(), mainWindow.getScaledHeight(), 7);

        ShaderUtil.MainMenuShader.detach();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
        mc.gameRenderer.setupOverlayRendering(2);

        float offset = 6f;
        float width = 250f, height = 270f;
        float x = mc.getMainWindow().getScaledWidth() / 2f - width / 2f, y = mc.getMainWindow().getScaledHeight() / 2f - height / 2f;

        // Квадрат фона
        DisplayUtils.drawShadow(x - offset, y - offset, width + offset * 2f, height + offset * 2f, 8, ColorUtils.rgba(31, 26, 43, 140));
        DisplayUtils.drawRoundedRect(x - offset, y - offset, width + offset * 2f, height + offset * 2f, 4, ColorUtils.rgba(31, 26, 43, 140));

        // Первый заголовок
        float textLogoWidth = ClientFonts.msSemiBold[22].getWidth("AltManager") / 2;
        DisplayUtils.drawShadow(x + offset + (width / 2) - textLogoWidth - 6, y + (offset / 2), textLogoWidth * 2 + 4, ClientFonts.msSemiBold[22].getFontHeight(), 12, ColorUtils.reAlphaInt(-1, 40));
        ClientFonts.msSemiBold[22].drawCenteredString(matrixStack, "AltManager", x + (width / 2), y + (offset / 2) + 3, -1);

        // Квадратик для ввода ника
        DisplayUtils.drawShadow(x + offset, y + offset + 20f, width - offset * 2f, 20f, 8, ColorUtils.rgba(35, 30, 48, 160));
        DisplayUtils.drawRoundedRect(x + offset, y + offset + 20f, width - offset * 2f, 20f, 2f, ColorUtils.rgba(35, 30, 48, 160));

        Scissor.push();
        Scissor.setFromComponentCoordinates(x + offset, y + offset + 20f, width - offset - 20, 20f);
        ClientFonts.msSemiBold[15].drawString(matrixStack, typing ? (altName + (typing ? "|" : "")) : "Укажите свой ник!", x + offset + 4f, y + offset + 28f, ColorUtils.rgb(152, 152, 152));
        Scissor.unset();
        Scissor.pop();

        // Знак для ввода рандомного ника
        int col = ColorUtils.rgb(38, 33, 54);
        DisplayUtils.drawRoundedRect(x + width - offset - 20f, y + offset + 20f, ClientFonts.interBold[22].getWidth("?") + 12f, 20, new Vector4f(0, 0, 3, 3), new Vector4i(col, col, col, col));
        ClientFonts.interBold[22].drawCenteredString(matrixStack, "?", x + width - offset - 10f, y + offset + 26f, -1);

        // Второй заголовок
        DisplayUtils.drawShadow(x + (width / 2) - (ClientFonts.msSemiBold[22].getWidth("Accounts") / 2) - 3, y + offset + 63f - minus - 4, ClientFonts.msSemiBold[22].getWidth("Accounts") + 6, ClientFonts.msSemiBold[22].getFontHeight() + 6, 12, ColorUtils.reAlphaInt(-1, 25));
        ClientFonts.msSemiBold[22].drawCenteredString(matrixStack, "Accounts", x + (width / 2), y + offset + 63f - minus, -1);
        // Вывод никнеймов
        DisplayUtils.drawShadow(x + offset, y + offset + 80f - minus, width - offset * 2f, 177.5f + minus, 8, ColorUtils.rgba(35, 30, 48, 160));
        DisplayUtils.drawRoundedRect(x + offset, y + offset + 80f - minus, width - offset * 2f, 177.5f + minus, 2f, ColorUtils.rgba(35, 30, 48, 160));

        // Надпись при пустом листе аккаунтов
        if (alts.isEmpty()) ClientFonts.msSemiBold[22].drawCenteredString(matrixStack, "Чота пустенько >_<", x + width / 2f, y + offset + 168.75f - minus, -1);

        // Основной функционал для показа аккаунтов
        float size = 0f, iter = scrollAn, offsetAccounts = 0f;
        Scissor.push();
        Scissor.setFromComponentCoordinates(x + offset, y + offset + 80f - minus, width - offset * 2f, 177.5f + minus);
        for (Alt alt : alts) {
            float scrollY = y + iter * 22f;
            int color = (mc.session.getUsername().equals(alt.name)) ? ColorUtils.rgba(88, 230, 78, 170) : ColorUtils.rgba(46, 42, 59, 140);
            DisplayUtils.drawShadow(x + offset + 2f, scrollY + offset + 82f + offsetAccounts - minus, width - offset * 2f - 4f, 20f, 6, color);
            DisplayUtils.drawRoundedRect(x + offset + 2f, scrollY + offset + 82f + offsetAccounts - minus, width - offset * 2f - 4f, 20f, 2f, color);

            ClientFonts.msSemiBold[15].drawString(matrixStack, alt.name, x + offset + 24f, scrollY + offset + 90f + offsetAccounts - minus, -1);

            Stencil.initStencilToWrite();
            DisplayUtils.drawRoundedRect(x + offset + 4f + 0.5f, scrollY + offset + 84f + offsetAccounts - minus, 16, 16, 2f, Color.BLACK.getRGB());
            Stencil.readStencilBuffer(1);
            mc.getTextureManager().bindTexture(alt.skin);
            AbstractGui.drawScaledCustomSizeModalRect(x + offset + 4f + 0.5f, scrollY + offset + 84f + offsetAccounts - minus, 8F, 8F, 8F, 8F, 16, 16, 64, 64);
            Stencil.uninitStencilBuffer();

            iter++;
            size++;
        }
        scroll = MathHelper.clamp(scroll, size > 8 ? -size + 4 : 0, 0);
        Scissor.unset();
        Scissor.pop();

        // Показ текущего ника
        ClientFonts.msSemiBold[12].drawCenteredString(matrixStack, "Ваш ник - " + mc.session.getUsername() + ".", x + (width / 2), y + height - offset / 2 + 1, ColorUtils.rgb(180, 180, 180));

        mc.gameRenderer.setupOverlayRendering();
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (!altName.isEmpty() && typing)
                altName = altName.substring(0, altName.length() - 1);
        }

        if (keyCode == GLFW.GLFW_KEY_ENTER) {
            if (!altName.isEmpty() && altName.length() >= 3) {
                alts.add(new Alt(altName));
                AltConfig.updateFile();
                SoundUtil.playSound("friendadd.wav");
            }
            typing = false;
            altName = "";
        }

        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (typing) {
                typing = false;
                altName = "";
            }
        }

        boolean ctrlDown = GLFW.glfwGetKey(mc.getMainWindow().getHandle(), GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(mc.getMainWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        if (typing) {
            if (ctrlDown && keyCode == GLFW.GLFW_KEY_V) {
                try {
                    altName += GLFW.glfwGetClipboardString(mc.getMainWindow().getHandle());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            if (ctrlDown && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                try {
                    altName = "";
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (altName.length() <= 20) altName += Character.toString(codePoint);
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Vec2i fixed = MathUtil.getMouse2i((int) mouseX, (int) mouseY);
        mouseX = fixed.getX();
        mouseY = fixed.getY();

        float offset = 6f;
        float width = 250f, height = 270f;
        float x = mc.getMainWindow().getScaledWidth() / 2f - width / 2f, y = mc.getMainWindow().getScaledHeight() / 2f - height / 2f;

        if (DisplayUtils.isInRegion(mouseX, mouseY, x + width - offset - 20f, y + offset + 22f, ClientFonts.msSemiBold[22].getWidth("?") + 12f, 20)) {
            alts.add(new Alt(Evaware.getInstance().randomNickname()));
            AltConfig.updateFile();
            SoundUtil.playSound("friendadd.wav");
        }
        if (DisplayUtils.isInRegion(mouseX, mouseY, x + offset, y + offset + 25f, width - offset - 22, 20f) && !DisplayUtils.isInRegion(mouseX, mouseY, x + width - offset - 12.5f, y + offset + 31f, ClientFonts.msSemiBold[22].getWidth("?"), ClientFonts.msSemiBold[22].getFontHeight())) {
            typing = !typing;
        }

        // Основной функционал позволяющий позволяющий брать/удалять ник
        float iter = scrollAn, offsetAccounts = 0f;
        Iterator<Alt> iterator = alts.iterator();
        while (iterator.hasNext()) {
            Alt account = iterator.next();

            float scrollY = y + iter * 22f;

            if (DisplayUtils.isInRegion(mouseX, mouseY, x + offset + 2f, scrollY + offset + 80f + offsetAccounts - minus, width - offset * 2f - 4f, 20f)) {
                if (button == 0) {
                    SoundUtil.playSound("warning.wav");
                    mc.session = new Session(account.name, "", "", "mojang");
                } else if (button == 1) {
                    iterator.remove();
                    AltConfig.updateFile();
                    SoundUtil.playSound("friendremove.wav");
                }
            }

            iter++;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        Vec2i fixed = MathUtil.getMouse2i((int) mouseX, (int) mouseY);
        mouseX = fixed.getX();
        mouseY = fixed.getY();

        // Скролл
        float offset = 6f;
        float width = 250f, height = 270f;
        float x = mc.getMainWindow().getScaledWidth() / 2f - width / 2f, y = mc.getMainWindow().getScaledHeight() / 2f - height / 2f;

        if (MouseUtil.isHovered(mouseX, mouseY, x + offset, y + offset + 80f, width - offset * 2f, 177.5f)) scroll += delta * 1;
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void init(Minecraft minecraft, int width, int height) {
        super.init(minecraft, width, height);
    }

    @Override
    public void tick() {
        super.tick();
    }
}
