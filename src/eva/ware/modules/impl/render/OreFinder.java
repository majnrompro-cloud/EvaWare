package eva.ware.modules.impl.render;

import com.google.common.eventbus.Subscribe;

import eva.ware.events.*;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeListSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.font.Fonts;
import net.minecraft.block.*;
import net.minecraft.network.play.client.*;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.optifine.render.RenderUtils;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

@ModuleRegister(name = "OreFinder", category = Category.Render)
public class OreFinder extends Module {
    CopyOnWriteArrayList<BlockPos> waiting = new CopyOnWriteArrayList<>();
    public ModeSetting mode = new ModeSetting("Тип", "Bypass", "Default", "Bypass");

    public SliderSetting up = new SliderSetting("Вверх", 5, 0, 30, 1).setVisible(() -> mode.is("Bypass"));

    public SliderSetting down = new SliderSetting("Вниз", 5, 0, 30, 1).setVisible(() -> mode.is("Bypass"));
    public SliderSetting radius = new SliderSetting("Радиус", 20, 0, 30, 1).setVisible(() -> mode.is("Bypass"));
    public SliderSetting delay = new SliderSetting("Задержка", 13, 0, 40, 1).setVisible(() -> mode.is("Bypass"));
    public SliderSetting skip = new SliderSetting("Пропуск", 3, 1, 5, 1).setVisible(() -> mode.is("Bypass"));


    public ModeListSetting ores = new ModeListSetting("Искать",
            new BooleanSetting("Уголь", false),
            new BooleanSetting("Железо", false),
            new BooleanSetting("Редстоун", false),
            new BooleanSetting("Золото", false),
            new BooleanSetting("Эмеральды", false),
            new BooleanSetting("Алмазы", false),
            new BooleanSetting("Незерит", false),
            new BooleanSetting("Лазурит", false)
    );

    public OreFinder() {
        addSettings(mode, radius, up, down, delay, skip, ores);
    }

    CopyOnWriteArrayList<BlockPos> clicked = new CopyOnWriteArrayList<>();
    StopWatch stopWatch = new StopWatch();
    BlockPos clicking;
    Thread thread;

    @Override
    public void onDisable() {
        super.onDisable();
        if (thread != null) {
            thread.interrupt();
            thread.stop();
        }
        clicking = null;
        clicked.clear();
        waiting.clear();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (mode.is("Bypass")) {
            waiting = removeEveryOther(getBlocks(), skip.get().intValue());
            thread = new Thread(() -> {
                if (mc.player != null) {
                    for (BlockPos click : waiting) {
                        mc.player.connection.sendPacket(new CPlayerDiggingPacket(CPlayerDiggingPacket.Action.START_DESTROY_BLOCK, click, Direction.UP));
                        clicked.add(click);
                        clicking = click;
                    }
                }
            });
            thread.start();
        }
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if (mode.is("Default")) {
            if (stopWatch.isReached(2000)) {
                waiting = removeEveryOther(getBlocks(), 1);
                thread = new Thread(() -> {
                    if (mc.player != null) {
                        for (BlockPos click : waiting) {
                            clicked.add(click);
                            clicking = click;
                        }
                    }
                });
                thread.start();
                stopWatch.reset();
            }
        }
    }

    @Subscribe
    public void onPacket(EventPacket e) {
        if (thread != null) {
            if (thread.isAlive()) {
                if (e.isSend()) {
                    if (mode.is("Bypass")) {
                        if (e.getPacket() instanceof CPlayerPacket) {
                            e.cancel();
                        }
                        if (e.getPacket() instanceof CAnimateHandPacket) {
                            e.cancel();
                        }
                        if (e.getPacket() instanceof CPlayerTryUseItemPacket) {
                            e.cancel();
                        }
                        if (e.getPacket() instanceof CHeldItemChangePacket) {
                            e.cancel();
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    public void onMotion(EventMotion e) {
        if (thread != null) {
            if (thread.isAlive()) {
                e.cancel();
            }
        }
    }

    @Subscribe
    public void onDisplay(EventDisplay e) {
        if (mode.is("Bypass")) {
            float width = 100;
            float heigth = 15;

            DisplayUtils.drawRoundedRect(mc.getMainWindow().getScaledWidth() / 2f - width / 2, 10, width, heigth, 4, ColorUtils.rgba(10, 10, 10, 128));
            float x = mc.getMainWindow().getScaledWidth() / 2f - width / 2;
            Fonts.montserrat.drawText(e.getMatrixStack(), clicked.size() + "/" + waiting.size(), x + 5, 15, -1, 8);
            long millis = ((long) waiting.size() * delay.get().intValue()) - clicked.size() * delay.get().intValue();
            String time = String.format("%02d:%02d", TimeUnit.MILLISECONDS.toMinutes(millis) - TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(millis)), TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis)));
            Fonts.montserrat.drawText(e.getMatrixStack(), time, x + width - Fonts.montserrat.getWidth(time, 8) - 5, 14, -1, 8);
        }
    }

    @Subscribe
    public void onWorld(WorldEvent e) {
        if (clicked != null && clicking != null) {
            RenderUtils.drawBlockBox(clicking, ColorUtils.rgba(83, 252, 154, 255));
            for (BlockPos click : clicked) {
                int color = isValid(click);
                if (color != -1) {
                    RenderUtils.drawBlockBox(click, color);
                }
            }
        }
    }


    private static <T> CopyOnWriteArrayList<T> removeEveryOther(CopyOnWriteArrayList<T> inList, int offset) {
        if (offset == 1) return inList;
        CopyOnWriteArrayList<T> outList = new CopyOnWriteArrayList<>();
        @SuppressWarnings("unchecked")
        T[] ts = (T[]) inList.toArray();
        for (int i = 0; i < ts.length; i++) {
            if (i % offset == 0) {
                outList.add(ts[i]);
            }
        }
        return outList;
    }

    CopyOnWriteArrayList<BlockPos> getBlocks() {
        CopyOnWriteArrayList<BlockPos> blocks = new CopyOnWriteArrayList<>();
        BlockPos start = mc.player.getPosition();
        int dis = (mode.is("Bypass") ? radius.get().intValue() : 25);
        int up = (mode.is("Bypass") ? this.up.get().intValue() : 25);
        int down = (mode.is("Bypass") ? this.down.get().intValue() : 25);
        for (int y = up; y >= -down; y--)
            for (int x = dis; x >= -dis; x--)

                for (int z = dis; z >= -dis; z--) {
                    BlockPos pos = start.add(x, y, z);

                    if (pos.getY() > 0) {
                        Block block = mc.world.getBlockState(pos).getBlock();
                        if (mode.is("Bypass")) {
                            if (block instanceof AirBlock) continue;
                        }
                        if (mode.is("Default")) {
                            if (!(block == Blocks.COAL_ORE) && ores.getValueByName("Уголь").get()
                                    || !(block == Blocks.DIAMOND_ORE) && ores.getValueByName("Алмазы").get()
                                    || !(block == Blocks.EMERALD_ORE) && ores.getValueByName("Эмеральды").get()
                                    || (block == Blocks.GOLD_ORE) && ores.getValueByName("Золото").get()
                                    || (block == Blocks.REDSTONE_ORE) && ores.getValueByName("Редстоун").get()
                                    || (block == Blocks.ANCIENT_DEBRIS) && ores.getValueByName("Незерит").get()
                                    || (block == Blocks.IRON_ORE) && ores.getValueByName("Железо").get())
                                continue;
                        }
                        blocks.add(pos);
                    }

                }
        return blocks;
    }

    private int isValid(BlockPos pos) {
        BlockState state = mc.world.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof OreBlock ore) {
            if (ore == Blocks.COAL_ORE && ores.get(0).get()) {
                return ColorUtils.rgba(12, 12, 12, 255);
            }
            if (ore == Blocks.IRON_ORE && ores.get(1).get()) {
                return ColorUtils.rgba(122, 122, 122, 255);
            }
            if (ore == Blocks.REDSTONE_ORE && ores.get(2).get()) {
                return ColorUtils.rgba(255, 82, 82, 255);
            }
            if (ore == Blocks.GOLD_ORE && ores.get(3).get()) {
                return ColorUtils.rgba(247, 255, 102, 255);
            }
            if (ore == Blocks.EMERALD_ORE && ores.get(4).get()) {
                return ColorUtils.rgba(116, 252, 101, 255);
            }
            if (ore == Blocks.DIAMOND_ORE && ores.get(5).get()) {
                return ColorUtils.rgba(77, 219, 255, 255);
            }
            if (ore == Blocks.ANCIENT_DEBRIS && ores.get(6).get()) {
                return ColorUtils.rgba(105, 60, 12, 255);
            }
            if (ore == Blocks.LAPIS_ORE && ores.get(7).get()) {
                return ColorUtils.rgba(41, 41, 255, 255);
            }
        }
        return -1;
    }
}
