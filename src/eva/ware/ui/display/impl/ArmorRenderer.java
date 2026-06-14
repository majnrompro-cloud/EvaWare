package eva.ware.ui.display.impl;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.Evaware;
import eva.ware.events.EventDisplay;
import eva.ware.modules.impl.render.Crosshair;
import eva.ware.ui.display.ElementRenderer;
import eva.ware.utils.client.ClientUtil;
import eva.ware.utils.drag.Dragging;
import eva.ware.utils.math.MathUtil;

import eva.ware.utils.text.font.ClientFonts;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ResourceLocation;

import java.util.Iterator;

@FieldDefaults(level = AccessLevel.PRIVATE)
@RequiredArgsConstructor
public class ArmorRenderer implements ElementRenderer {

    private static final ResourceLocation TOTEM_TEXTURE = new ResourceLocation("minecraft", "textures/item/totem_of_undying.png");
    float animation;
    @Override
    public void render(EventDisplay eventDisplay) {
        animation = MathUtil.lerp(animation, mc.currentScreen instanceof ChatScreen ? window.getScaledHeight() - 33 : window.getScaledHeight() - (16 + 2), 15);

        int posX = (int) (scaled().x / 2 + 95);
        int posY = (int) animation;
        float addX = 0, addY = 0;

        Crosshair crosshair = Evaware.getInstance().getModuleManager().getCrosshair();
        if (crosshair.isState() && crosshair.mode.is("Орбиз") && !crosshair.staticCrosshair.get() && mc.gameSettings.getPointOfView() == PointOfView.FIRST_PERSON) {
            addX = crosshair.getAnimatedYaw();
            addY = crosshair.getAnimatedPitch();
        }

        float totemX = window.getScaledWidth() / 2f + 5 + addX;
        float totemY = window.getScaledHeight() / 2f - 5f + addY;
        float size = 14;

        int countItems = this.countItems(Items.TOTEM_OF_UNDYING);
        countItems += this.countItemsInOffhand(Items.TOTEM_OF_UNDYING);

        if (countItems > 0) {
            mc.getTextureManager().bindTexture(TOTEM_TEXTURE);
            AbstractGui.blit(eventDisplay.getMatrixStack(), totemX, totemY, 0.0F, 0.0F, size, size, size, size);;
            ClientFonts.msMedium[20].drawStringWithOutline(eventDisplay.getMatrixStack(), String.valueOf(countItems), totemX + size, totemY, -1);
        }

        for (ItemStack itemStack : mc.player.getArmorInventoryList()) {
            if (itemStack.isEmpty()) continue;

            mc.getItemRenderer().renderItemAndEffectIntoGUI(itemStack, posX, posY);
            mc.getItemRenderer().renderItemOverlayIntoGUI(mc.fontRenderer, itemStack, posX, posY, null);

            posX += 16 + 2;
        }
    }

    private int countItems(Item item) {
        int i = 0;
        Iterator iterator = mc.player.inventory.mainInventory.iterator();

        while(iterator.hasNext()) {
            ItemStack itemStack = (ItemStack)iterator.next();
            if (itemStack.getItem() == item) {
                i += itemStack.getCount();
            }
        }

        return i;
    }

    private int countItemsInOffhand(Item item) {
        ItemStack offhand = mc.player.getHeldItemOffhand();
        return offhand.getItem() == item ? offhand.getCount() : 0;
    }
}
