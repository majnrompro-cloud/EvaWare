package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;

import eva.ware.Evaware;
import eva.ware.events.EventDisplay;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.*;
import eva.ware.ui.display.impl.*;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.drag.Dragging;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.font.Fonts;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;

import java.awt.*;

@FieldDefaults(level = AccessLevel.PRIVATE)
@ModuleRegister(name = "HUD", category = Category.Render)
public class HUD extends Module {

    public final ModeListSetting elements = new ModeListSetting("Элементы",
            new BooleanSetting("Ватермарка", true),
            new BooleanSetting("Информация", true),
            new BooleanSetting("Лист эффектов", true),
            new BooleanSetting("Лист модеров", true),
            new BooleanSetting("Лист биндов", true),
            new BooleanSetting("Лист событий (ReallyWorld)", false),
            new BooleanSetting("Таргет худ", true),
            new BooleanSetting("Таймер", false),
            new BooleanSetting("Уведомления", true),
            new BooleanSetting("Броня", true)
    );

    public final ModeSetting waterMarkMode = new ModeSetting("Вид ватермарки", "Обычный", "Обычный", "Плитка", "Время", "Табличка").setVisible(() -> elements.getValueByName("Ватермарка").get());
    public final ModeSetting tHudMode = new ModeSetting("Вид т-худа", "Обычный", "Обычный", "Неон").setVisible(() -> elements.getValueByName("Таргет худ").get());
    public final ModeListSetting waterMarkOptions = new ModeListSetting("Отображать в вт", new BooleanSetting("Фпс", true), new BooleanSetting("Пинг", true), new BooleanSetting("Сервер", true)).setVisible(() -> elements.getValueByName("Ватермарка").get() && waterMarkMode.is("Обычный"));
    public final ModeListSetting infoOptions = new ModeListSetting("Отображать в инфо", new BooleanSetting("Координаты", true), new BooleanSetting("Скорость", true), new BooleanSetting("ТПС", true)).setVisible(() -> elements.getValueByName("Информация").get());

    public static final ModeSetting theme = new ModeSetting("Тема", "Синий",
            "Синий", "Фиолетовый", "Темный", "Красный", "Зеленый"
    );

    final WatermarkRenderer watermarkRenderer;
    final InfoRenderer infoRenderer;
    final PotionRenderer potionRenderer;
    final TimerRenderer timerRenderer;
    final KeyBindRenderer keyBindRenderer;
    final TargetInfoRenderer targetInfoRenderer;
    final ArmorRenderer armorRenderer;
    final StaffListRenderer staffListRenderer;
    final SchedulesRenderer schedulesRenderer;

    @Subscribe
    private void onUpdate(EventUpdate e) {
        if (mc.gameSettings.showDebugInfo) {
            return;
        }

        if (elements.getValueByName("Лист модеров").get()) staffListRenderer.update(e);
        if (elements.getValueByName("Таймер").get()) timerRenderer.update(e);
        if (elements.getValueByName("Лист событий (ReallyWorld)").get()) schedulesRenderer.update(e);
    }


    @Subscribe
    private void onDisplay(EventDisplay e) {
        if (mc.gameSettings.showDebugInfo || e.getType() != EventDisplay.Type.POST) {
            return;
        }

        if (elements.getValueByName("Информация").get()) infoRenderer.render(e);
        if (elements.getValueByName("Лист событий (ReallyWorld)").get()) schedulesRenderer.render(e);
        if (elements.getValueByName("Лист эффектов").get()) potionRenderer.render(e);
        if (elements.getValueByName("Лист биндов").get()) keyBindRenderer.render(e);
        if (elements.getValueByName("Лист модеров").get()) staffListRenderer.render(e);
        if (elements.getValueByName("Таргет худ").get()) targetInfoRenderer.render(e);
        if (elements.getValueByName("Ватермарка").get()) watermarkRenderer.render(e);
        if (elements.getValueByName("Броня").get()) armorRenderer.render(e);
        if (elements.getValueByName("Таймер").get()) timerRenderer.render(e);
    }

    public HUD() {
        watermarkRenderer = new WatermarkRenderer();
        infoRenderer = new InfoRenderer();
        Dragging potions = Evaware.getInstance().createDrag(this, "Potions", 278, 5);
        armorRenderer = new ArmorRenderer();
        Dragging timerInfo = Evaware.getInstance().createDrag(this, "Timer", 300, 20);
        Dragging keyBinds = Evaware.getInstance().createDrag(this, "KeyBinds", 185, 5);
        Dragging dragging = Evaware.getInstance().createDrag(this, "TargetHUD", 74, 128);
        Dragging staffList = Evaware.getInstance().createDrag(this, "StaffList", 96, 5);
        Dragging schedules = Evaware.getInstance().createDrag(this, "Schedules", 165, 5);
        potionRenderer = new PotionRenderer(potions);
        keyBindRenderer = new KeyBindRenderer(keyBinds);
        staffListRenderer = new StaffListRenderer(staffList);
        targetInfoRenderer = new TargetInfoRenderer(dragging);
        timerRenderer = new TimerRenderer(timerInfo);
        schedulesRenderer = new SchedulesRenderer(schedules);
        addSettings(elements, waterMarkMode, tHudMode, waterMarkOptions, infoOptions, theme);
    }

    public static int getColor(int firstColor, int secondColor, int index, float mult) {
        return ColorUtils.gradient(firstColor, secondColor, (int) (index * mult), 10);
    }
}