package eva.ware.modules.impl.combat;

import com.google.common.eventbus.Subscribe;

import eva.ware.Evaware;
import eva.ware.config.FriendStorage;
import eva.ware.events.EventInput;
import eva.ware.events.EventMotion;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.modules.settings.impl.BooleanSetting;
import eva.ware.modules.settings.impl.ModeListSetting;
import eva.ware.modules.settings.impl.ModeSetting;
import eva.ware.modules.settings.impl.SliderSetting;
import eva.ware.ui.oldclickgui.ClickGuiScreen;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.SensUtils;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.player.*;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.entity.player.RemoteClientPlayerEntity;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.IngameMenuScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.monster.SlimeEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.item.UseAction;
import net.minecraft.network.play.client.CHeldItemChangePacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector2f;
import net.minecraft.util.math.vector.Vector3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static java.lang.Math.hypot;
import static net.minecraft.util.math.MathHelper.clamp;
import static net.minecraft.util.math.MathHelper.wrapDegrees;

@ModuleRegister(name = "HitAura", category = Category.Combat)
public class HitAura extends Module {
    @Getter
    final ModeSetting type = new ModeSetting("Тип", "Плавная", "Плавная", "Резкая", "FunTime");
    final ModeSetting speedType = new ModeSetting("Скорость ротации", "Средняя", "Быстрая", "Средняя", "Медленная").setVisible(() -> !type.is("FunTime"));
    final SliderSetting attackRange = new SliderSetting("Дистанция аттаки", 3f, 2.5f, 6f, 0.05f);
    final SliderSetting elytraRange = new SliderSetting("Дистанция на элитре", 6f, 0f, 16f, 0.05f);
    final SliderSetting preRange = new SliderSetting("Дистанция наводки", 0.3f, 0f, 3f, 0.05f).setVisible(() -> !type.is("Резкая"));
    final SliderSetting tick = new SliderSetting("Тики", 2f, 1f, 10f, 1f).setVisible(() -> type.is("Резкая"));
    final ModeListSetting targets = new ModeListSetting("Таргеты",
            new BooleanSetting("Игроки", true),
            new BooleanSetting("Голые", true),
            new BooleanSetting("Мобы", false),
            new BooleanSetting("Животные", false),
            new BooleanSetting("Друзья", false),
            new BooleanSetting("Голые невидимки", true),
            new BooleanSetting("Невидимки", true)
    );

    final ModeListSetting consider = new ModeListSetting("Учитывать",
            new BooleanSetting("Хп", true),
            new BooleanSetting("Броню", true),
            new BooleanSetting("Дистанцию", true),
            new BooleanSetting("Баффы", true)
    );

    @Getter
    final ModeListSetting options = new ModeListSetting("Опции",
            new BooleanSetting("Только криты", true),
            new BooleanSetting("Ломать щит", true),
            new BooleanSetting("Отжимать щит", false),
            new BooleanSetting("Ускорять ротацию при атаке", false),
            new BooleanSetting("Синхронизировать с TPS", false),
            new BooleanSetting("Фокусировать одну цель", true),
            new BooleanSetting("Коррекция движения", true),
            new BooleanSetting("Оптимальная дистанция атаки", false),
            new BooleanSetting("Резольвер", true)
    );

    @Getter
    final ModeListSetting moreOptions = new ModeListSetting("Триггеры",
            new BooleanSetting("Проверка луча", true),
            new BooleanSetting("Перелетать противника", true),
            new BooleanSetting("Бить через стены", true),
            new BooleanSetting("Не бить если кушаешь", false),
            new BooleanSetting("Не бить если в гуи", false)
    );
    final SliderSetting elytraForward = new SliderSetting("Значение перелета", 3.5f, 0.5f, 8, 0.05f).setVisible(() -> moreOptions.getValueByName("Перелетать противника").get());

    public BooleanSetting wallBypass = new BooleanSetting("Wall Bypass", false).setVisible(() -> moreOptions.getValueByName("Бить через стены").get());
    public BooleanSetting noRotate = new BooleanSetting("Наводиться", false).setVisible(() -> (moreOptions.getValueByName("Не бить если кушаешь").get() || moreOptions.getValueByName("Не бить если в гуи").get()));
    public BooleanSetting smartCrits = new BooleanSetting("Умные криты", false).setVisible(() -> (options.getValueByName("Только криты").get()));
    final ModeSetting correctionType = new ModeSetting("Тип коррекции", "Незаметный", "Незаметный", "Сфокусированный").setVisible(() -> options.getValueByName("Коррекция движения").get());
    final ModeSetting critType = new ModeSetting("Крит хелпер", "None", "None", "Matrix", "NCP", "NCP+", "Grim");

    @Getter
    private final StopWatch stopWatch = new StopWatch();
    public Vector2f rotateVector = new Vector2f(0, 0);
    @Getter
    @Setter
    private LivingEntity target;
    private Entity selected;

    float health = 0f;
    int ticks = 0;
    boolean isRotated = false;
    boolean canWork = true, tpAuraRule = false;
    StopWatch yawUpdate = new StopWatch();
    StopWatch pitchUpdate = new StopWatch();

    final PotionThrower autoPotion;

    float aimDistance() {
        return (!type.is("Резкая") ? preRange.get() : 0);
    }

    float maxRange() {
        return attackDistance() + (mc.player.isElytraFlying() ? elytraRange.get() : 0) + aimDistance();
    }

    public HitAura(PotionThrower autoPotion) {
        this.autoPotion = autoPotion;
        addSettings(type, speedType, attackRange, preRange, elytraRange, tick, targets, consider, options, moreOptions, elytraForward, wallBypass, smartCrits, noRotate, correctionType, critType);
    }

    @Subscribe
    public void onInput(EventInput eventInput) {
        if (options.getValueByName("Коррекция движения").get() && correctionType.is("Незаметный") && canWork) {
            MoveUtils.fixMovement(eventInput, rotateVector.x);
        }
    }

    @Subscribe
    public void onUpdate(EventUpdate e) {
        if (!canWork) return;

        if (options.getValueByName("Фокусировать одну цель").get() && (target == null || !isValid(target)) || !options.getValueByName("Фокусировать одну цель").get()) {
            updateTarget();
        }
        
        if (options.getValueByName("Резольвер").get()) {
        	resolvePlayers();
        	releaseResolver();
        }

        if (target != null && !(autoPotion.isState() && autoPotion.isActive())) {
            float rotateSpeedYaw = (speedType.is("Средняя") ? (type.is("Плавная") ? 115 : 180) : 40);
            float rotateSpeedPitch = (speedType.is("Средняя") ? (type.is("Плавная") ? 65 : 90) : 35);
            isRotated = false;
            if (shouldPlayerFalling() && (stopWatch.hasTimeElapsed())) {
                ticks = tick.get().intValue();
                tpAuraRule = true;
                updateAttack();
                tpAuraRule = false;
            }
            if (type.is("Резкая")) {
                if (ticks > 0 || mc.player.isElytraFlying()) {
                    setRotate(rotateSpeedYaw, rotateSpeedPitch);
                    ticks--;
                } else {
                    reset();
                }
            } else {
                if (!isRotated) {
                    setRotate(rotateSpeedYaw, rotateSpeedPitch);
                }
            }

        } else {
            stopWatch.setLastMS(0);
            reset();
        }
        
        if (target != null && isRotated && !mc.player.isElytraFlying() && mc.player.getDistanceEyePos(target) <= attackDistance()) {
        	critHelper();
        }
    }

    @Subscribe
    private void onWalking(EventMotion e) {
        if (target == null || autoPotion.isState() && autoPotion.isActive() || !canWork) return;

        float yaw = rotateVector.x;
        float pitch = rotateVector.y;

        e.setYaw(yaw);
        e.setPitch(pitch);
        mc.player.rotationYawHead = yaw;
        mc.player.renderYawOffset = PlayerUtils.calculateCorrectYawOffset(yaw);
        mc.player.rotationPitchHead = pitch;
    }

    public void setRotate(float yawSpeed, float pitchSpeed) {
        if (mc.player.isElytraFlying() || speedType.is("Быстрая") && !type.is("FunTime")) {
            smartRotation();
        } else {
            baseRotation(yawSpeed, pitchSpeed);
        }

        if (moreOptions.getValueByName("Не бить если кушаешь").get() && mc.player.isHandActive() && mc.player.getHeldItemOffhand().getUseAction() == UseAction.EAT && !noRotate.get()) {
            rotateVector = new Vector2f(mc.player.rotationYaw, mc.player.rotationPitch);
        }

        if (moreOptions.getValueByName("Не бить если в гуи").get() && !noRotate.get()) {
            if (mc.currentScreen != null && !(mc.currentScreen instanceof ClickGuiScreen || mc.currentScreen instanceof ChatScreen || mc.currentScreen instanceof IngameMenuScreen)) {
                rotateVector = new Vector2f(mc.player.rotationYaw, mc.player.rotationPitch);
            }
        }
    }

    public float attackDistance() {
        if (options.getValueByName("Оптимальная дистанция атаки").get() && !Evaware.getInstance().getModuleManager().getTPInfluence().isState()) {
            if (!mc.player.isSwimming())
                return  3.6f;
            else
                return  3.0f;
        }

        if (Evaware.getInstance().getModuleManager().getTPInfluence().isState()) {
            return Evaware.getInstance().getModuleManager().getTPInfluence().range.get();
        }

        return attackRange.get();
    }
    
	public void resolvePlayers() {
		for (PlayerEntity player : mc.world.getPlayers()) {
			if (player instanceof RemoteClientPlayerEntity) {
				((RemoteClientPlayerEntity) player).resolve();
			}
		}
	}

	public void releaseResolver() {
		for (PlayerEntity player : mc.world.getPlayers()) {
			if (player instanceof RemoteClientPlayerEntity) {
				((RemoteClientPlayerEntity) player).releaseResolver();
			}
		}
	}

    private void updateTarget() {
        List<LivingEntity> targets = new ArrayList<>();

        for (Entity entity : mc.world.getAllEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!this.isValid(living)) continue;

            targets.add(living);
        }

        if (targets.isEmpty()) {
            target = null;
            return;
        }

        if (targets.size() == 1) {
            target = targets.get(0);
            return;
        }

        targets.sort(Comparator.comparingDouble(entity -> MathUtil.entity(entity, consider.getValueByName("Хп").get(), consider.getValueByName("Броню").get(), consider.getValueByName("Дистанцию").get(), maxRange(), consider.getValueByName("Баффы").get())));
        target = targets.get(0);
    }

    float lastYaw, lastPitch;

    private void smartRotation() {
        isRotated = true;
        Vector3d vec3d = target.getPositionVec().add(0, clamp(mc.player.getPosYEye() - target.getPosY(), 0, target.getHeight() * (mc.player.getDistanceEyePos(target) / attackDistance())), 0).subtract(mc.player.getEyePosition(1.0F));

        if (mc.player.isElytraFlying()) {
            if (moreOptions.getValueByName("Перелетать противника").get()) {
                Vector3d targetPosition = target.getPositionVec();
                Vector3d scale = target.getForward().normalize().scale(elytraForward.get());
                vec3d = targetPosition.add(scale);
            } else {
                vec3d = MathUtil.getVector(target);
            }
        }
        double vecX = vec3d.x - ((mc.player.isElytraFlying() && moreOptions.getValueByName("Перелетать противника").get()) ? mc.player.getPosX() : 0);
        double vecY = vec3d.y - ((mc.player.isElytraFlying() && moreOptions.getValueByName("Перелетать противника").get()) ? mc.player.getPosY() : 0);
        double vecZ = vec3d.z - ((mc.player.isElytraFlying() && moreOptions.getValueByName("Перелетать противника").get()) ? mc.player.getPosZ() : 0);
        float[] rotations = new float[]{(float)Math.toDegrees(Math.atan2(vecZ, vecX)) - 90.0F, (float)(-Math.toDegrees(Math.atan2(vecY, Math.hypot(vecX, vecZ))))};
        float deltaYaw = MathHelper.wrapDegrees(MathUtil.calculateDelta(rotations[0], rotateVector.x));
        float deltaPitch = MathUtil.calculateDelta(rotations[1], rotateVector.y);
        float limitedYaw = Math.min(Math.max(Math.abs(deltaYaw), 1.0F), 360);
        float limitedPitch = Math.min(Math.max(Math.abs(deltaPitch), 1.0F), 90);
        float finalYaw = rotateVector.x + (deltaYaw > 0.0F ? limitedYaw : -limitedYaw);
        float finalPitch = MathHelper.clamp(rotateVector.y + (deltaPitch > 0.0F ? limitedPitch : -limitedPitch), -90.0F, 90.0F);
        float gcd = SensUtils.getGCDValue();
        finalYaw = finalYaw - (finalYaw - rotateVector.x) % gcd;
        finalPitch = finalPitch - (finalPitch - rotateVector.y) % gcd;

        rotateVector = new Vector2f(finalYaw, finalPitch);

        if (options.getValueByName("Коррекция движения").get()) {
            mc.player.rotationYawOffset = finalYaw;
        }
    }

    private void baseRotation(float rotationYawSpeed, float rotationPitchSpeed) {
        Vector3d vec = target.getPositionVec().add(0, clamp(mc.player.getPosYEye() - target.getPosY(), 0, target.getHeight() * (mc.player.getDistanceEyePos(target) / attackDistance())), 0).subtract(mc.player.getEyePosition(1.0F));
        isRotated = true;

        float yawToTarget = (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(vec.z, vec.x)) - 90);
        float pitchToTarget = (float) (-Math.toDegrees(Math.atan2(vec.y, hypot(vec.x, vec.z))));
        float yawDelta = (wrapDegrees(yawToTarget - rotateVector.x));
        float pitchDelta = (wrapDegrees(pitchToTarget - rotateVector.y));
        int roundYawDelta = (int) Math.abs(yawDelta);
        int roundPitchDelta = (int) Math.abs(pitchDelta);
        float yaw, pitch;

        switch (type.get()) {
            case "FunTime" -> {
                double yawSpeed, pitchSpeed;

                if (MouseUtil.getMouseOver(target, rotateVector.x, rotateVector.y, attackDistance()) != null) {
                    yawSpeed = MathUtil.randomWithUpdate(5, 25, 200, yawUpdate);
                    pitchSpeed = 0;
                } else {
                    yawSpeed = MathUtil.randomWithUpdate(19, 113, 60, yawUpdate);
                    pitchSpeed = MathUtil.randomWithUpdate(2, 17, 40, pitchUpdate);
                }

                float clampedYaw = (float) Math.min(Math.max(roundYawDelta, 1.0f), yawSpeed);
                float clampedPitch = (float) Math.min(Math.max(roundPitchDelta * 0.33f, 1.0f), pitchSpeed);

                yaw = rotateVector.x + (yawDelta > 0 ? clampedYaw : -clampedYaw);
                pitch = clamp(rotateVector.y + (pitchDelta > 0 ? clampedPitch : -clampedPitch), -90, 90);

                float gcd = SensUtils.getGCDValue();
                yaw -= (yaw - rotateVector.x) % gcd;
                pitch -= (pitch - rotateVector.y) % gcd;

                rotateVector = new Vector2f(yaw, pitch);

                lastYaw = clampedYaw;
                lastPitch = clampedPitch;

                if (options.getValueByName("Коррекция движения").get()) {
                    mc.player.rotationYawOffset = yaw;
                }
            }

            case "Плавная" -> {
                float clampedYaw = Math.min(Math.max(roundYawDelta, 1.0f), rotationYawSpeed);
                float clampedPitch = Math.min(Math.max(Math.abs(pitchDelta) * 0.33f, 1.0f), rotationPitchSpeed);

                if (Math.abs(clampedYaw - lastYaw) <= 3.0f) {
                    clampedYaw = lastYaw + 3.1f;
                }

                yaw = rotateVector.x + (yawDelta > 0 ? clampedYaw : -clampedYaw);
                pitch = clamp(rotateVector.y + (pitchDelta > 0 ? clampedPitch : -clampedPitch), -89.0F, 89.0F);

                float gcd = SensUtils.getGCDValue();
                yaw -= (yaw - rotateVector.x) % gcd;
                pitch -= (pitch - rotateVector.y) % gcd;

                rotateVector = new Vector2f(yaw, pitch);

                lastYaw = clampedYaw;
                lastPitch = clampedPitch;

                if (options.getValueByName("Коррекция движения").get()) {
                    mc.player.rotationYawOffset = yaw;
                }
            }
            case "Резкая" -> {
                yaw = rotateVector.x + yawDelta;
                pitch = clamp(rotateVector.y + pitchDelta, -90, 90);

                float gcd = SensUtils.getGCDValue();
                yaw -= (yaw - rotateVector.x) % gcd;
                pitch -= (pitch - rotateVector.y) % gcd;

                rotateVector = new Vector2f(yaw, pitch);

                if (options.getValueByName("Коррекция движения").get()) {
                    mc.player.rotationYawOffset = yaw;
                }
            }
        }
    }

    public void critHelper() {
        switch (critType.get()) {
            case "None"-> {
                return;
            }

            case "Matrix" -> {
                if (mc.player.isJumping && mc.player.motion.getY() < -0.1 && mc.player.fallDistance > 0.5 && MoveUtils.getMotion() < 0.12) {
                    mc.player.motion.y = -1.0;
                }
            }

            case "NCP" -> {
                if (!mc.player.isJumping || mc.player.fallDistance == 0.0f) break;
                mc.player.motion.y -= 0.078;
            }

            case "NCP+" -> {
                if ((mc.player.fallDistance > 0.7 && mc.player.fallDistance < 0.8) && target != null) {
                    mc.timer.timerSpeed = 2.0f;
                } else {
                    mc.timer.timerSpeed = 1;
                }
            }

            case "Grim" -> {
                if (mc.player.isJumping && mc.player.fallDistance > 0.0F && (double)mc.player.fallDistance <= 1.2 && !MoveUtils.moveKeysPressed()) {
                    mc.player.jumpTicks = 0;
                    if (mc.timer.timerSpeed == 1.0) {
                        mc.timer.timerSpeed = 1.0049999952316284f;
                    }
                }
            }
        }
    }

    private void updateAttack() {
        selected = MouseUtil.getMouseOver(target, rotateVector.x, rotateVector.y, attackDistance());
        if ((mc.player.getDistanceEyePos(target)) > attackDistance()) {
            return;
        }

        if (moreOptions.getValueByName("Проверка луча").get() && !moreOptions.getValueByName("Перелетать противника").get() && !mc.player.isElytraFlying()) {
	        if (selected == null) {
	            return;
	        }
        }

        if (mc.player.isBlocking() && options.getValueByName("Отжимать щит").get()) {
            mc.playerController.onStoppedUsingItem(mc.player);
        }

        if (!moreOptions.getValueByName("Бить через стены").get()) {
            if (!mc.player.canEntityBeSeen(target)) {
                return;
            }
        } else {
            if (wallBypass.get() && !mc.player.canEntityBeSeen(target)) {
                target.getPosition().add(MathUtil.random(-0.15F, 0.15F), target.getBoundingBox().getYSize(), MathUtil.random(-0.15F, 0.15F));
            }
        }

        if (moreOptions.getValueByName("Не бить если кушаешь").get()) {
            if (mc.player.isHandActive() && mc.player.getHeldItemOffhand().getUseAction() == UseAction.EAT) {
                return;
            }
        }

        if (moreOptions.getValueByName("Не бить если в гуи").get()) {
            if (mc.currentScreen != null && !(mc.currentScreen instanceof ClickGuiScreen || mc.currentScreen instanceof ChatScreen || mc.currentScreen instanceof IngameMenuScreen))
                return;
        }

        tpAuraRule = true;

        if (options.getValueByName("Ускорять ротацию при атаке").get()) {
            setRotate(70, 45);
        }

        stopWatch.setLastMS(500);
        Criticals.cancelCrit = true;
        if (Evaware.getInstance().getModuleManager().getCriticals().isState()) Evaware.getInstance().getModuleManager().getCriticals().sendCrit();
        mc.playerController.attackEntity(mc.player, target);
        mc.player.swingArm(Hand.MAIN_HAND);
        Criticals.cancelCrit = false;

        if (target instanceof PlayerEntity player && options.getValueByName("Ломать щит").get()) {
            breakShieldPlayer(player);
        }
    }

    public boolean shouldPlayerFalling() {
        return AttackUtil.isPlayerFalling(options.getValueByName("Только криты").get() && !(Evaware.getInstance().getModuleManager().getCriticals().isState()), smartCrits.get(), options.getValueByName("Синхронизировать с TPS").get());
    }

    private boolean isValid(LivingEntity entity) {
        if (entity instanceof ClientPlayerEntity) return false;

        if (entity.ticksExisted < 3) return false;
        if ((mc.player.getDistanceEyePos(entity)) > maxRange()) return false;

        if (entity instanceof PlayerEntity p) {
            if (AntiBot.isBot(entity)) {
                return false;
            }
            if (!targets.getValueByName("Друзья").get() && FriendStorage.isFriend(p.getName().getString())) {
                return false;
            }

            if (p.getName().getString().equalsIgnoreCase(mc.player.getName().getString())) return false;
        }

        if (entity instanceof PlayerEntity && !targets.getValueByName("Игроки").get()) {
            return false;
        }
        if (entity instanceof PlayerEntity && entity.getTotalArmorValue() == 0 && !targets.getValueByName("Голые").get()) {
            return false;
        }
        if (entity instanceof PlayerEntity && entity.isInvisible() && entity.getTotalArmorValue() == 0 && !targets.getValueByName("Голые невидимки").get()) {
            return false;
        }

        if (entity instanceof PlayerEntity && entity.isInvisible() && !targets.getValueByName("Невидимки").get()) {
            return false;
        }

        if (entity instanceof PlayerEntity && ((PlayerEntity) entity).isCreative()) {
            return false;
        }

        if ((entity instanceof MonsterEntity || entity instanceof SlimeEntity || entity instanceof VillagerEntity) && !targets.getValueByName("Мобы").get()) {
            return false;
        }
        if (entity instanceof AnimalEntity && !targets.getValueByName("Животные").get()) {
            return false;
        }

        return !entity.isInvulnerable() && entity.isAlive() && !(entity instanceof ArmorStandEntity);
    }

    private void breakShieldPlayer(PlayerEntity entity) {
        if (entity.isBlocking()) {
            int invSlot = InventoryUtil.getInstance().getAxeInInventory(false);
            int hotBarSlot = InventoryUtil.getInstance().getAxeInInventory(true);

            if (hotBarSlot == -1 && invSlot != -1) {
                int bestSlot = InventoryUtil.getInstance().findBestSlotInHotBar();
                mc.playerController.windowClick(0, invSlot, 0, ClickType.PICKUP, mc.player);
                mc.playerController.windowClick(0, bestSlot + 36, 0, ClickType.PICKUP, mc.player);

                mc.player.connection.sendPacket(new CHeldItemChangePacket(bestSlot));
                mc.playerController.attackEntity(mc.player, entity);
                mc.player.swingArm(Hand.MAIN_HAND);
                mc.player.connection.sendPacket(new CHeldItemChangePacket(mc.player.inventory.currentItem));

                mc.playerController.windowClick(0, bestSlot + 36, 0, ClickType.PICKUP, mc.player);
                mc.playerController.windowClick(0, invSlot, 0, ClickType.PICKUP, mc.player);
            }

            if (hotBarSlot != -1) {
                mc.player.connection.sendPacket(new CHeldItemChangePacket(hotBarSlot));
                mc.playerController.attackEntity(mc.player, entity);
                mc.player.swingArm(Hand.MAIN_HAND);
                mc.player.connection.sendPacket(new CHeldItemChangePacket(mc.player.inventory.currentItem));
            }
        }
    }


    private void reset() {
        if (options.getValueByName("Коррекция движения").get()) {
            mc.player.rotationYawOffset = Integer.MIN_VALUE;
        }
        rotateVector = new Vector2f(mc.player.rotationYaw, mc.player.rotationPitch);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        reset();
        target = null;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        reset();
        stopWatch.setLastMS(0);
        target = null;
        mc.timer.timerSpeed = 1;
    }
}
