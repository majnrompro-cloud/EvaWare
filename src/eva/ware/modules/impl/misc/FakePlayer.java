package eva.ware.modules.impl.misc;

import com.google.common.eventbus.Subscribe;
import com.mojang.authlib.GameProfile;
import eva.ware.events.EventUpdate;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import net.minecraft.client.entity.player.RemoteClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.UUID;

@ModuleRegister(name = "FakePlayer", category = Category.Misc)
public class FakePlayer extends Module {

    private boolean spawn = false;
    private RemoteClientPlayerEntity fakePlayer;

    public FakePlayer() {

    }

    @Subscribe
    private void onUpdate(EventUpdate e) {
        this.spawn = true;
    }

    private void spawnFakePlayer() {
        UUID var1 = UUID.nameUUIDFromBytes("1337".getBytes());
        this.fakePlayer = new RemoteClientPlayerEntity(FakePlayer.mc.world, new GameProfile(var1, "Eva Bot"));
        this.fakePlayer.copyLocationAndAnglesFrom(mc.player);
        this.fakePlayer.rotationYawHead = mc.player.rotationYawHead;
        this.fakePlayer.renderYawOffset = mc.player.renderYawOffset;
        this.fakePlayer.rotationPitchHead = mc.player.rotationPitchHead;
        this.fakePlayer.container = mc.player.container;
        this.fakePlayer.inventory = mc.player.inventory;
        this.fakePlayer.setHealth(1337.0f);
        FakePlayer.mc.world.addEntity(1337, this.fakePlayer);
    }

    @Override
    public void onDisable() {
        this.removeFakePlayer();
        this.spawn = false;
        super.onDisable();
    }

    @Override
    public void onEnable() {
        this.spawnFakePlayer();
        super.onEnable();
    }

    protected float[] rotations(PlayerEntity player) {
        return new float[0];
    }

    private void removeFakePlayer() {
        FakePlayer.mc.world.removeEntityFromWorld(1337);
    }

}
