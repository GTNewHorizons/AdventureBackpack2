package com.darkona.adventurebackpack.client.gui;

import java.util.Collection;
import java.util.Iterator;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.GuiIngameForge;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

import org.lwjgl.opengl.GL11;

import com.darkona.adventurebackpack.common.Constants;
import com.darkona.adventurebackpack.config.ConfigHandler;
import com.darkona.adventurebackpack.inventory.IInventoryTanks;
import com.darkona.adventurebackpack.item.ItemHose;
import com.darkona.adventurebackpack.reference.LoadedMods;
import com.darkona.adventurebackpack.reference.ModInfo;
import com.darkona.adventurebackpack.util.LogHelper;
import com.darkona.adventurebackpack.util.ThaumcraftUtils;
import com.darkona.adventurebackpack.util.Wearing;

import codechicken.lib.render.TextureUtils;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class GuiOverlay extends Gui {

    private static final ResourceLocation GUI_ICONS = new ResourceLocation("textures/gui/icons.png");
    static final ResourceLocation GUI_INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");
    static final ResourceLocation TANKS_OVERLAY = new ResourceLocation(ModInfo.MOD_ID, "textures/gui/overlay.png");
    static final int BUFF_ICON_SIZE = 18;
    static final int BUFF_ICON_SPACING = 2; // 2 pixels between buff icons
    private static final int BUFF_ICON_BASE_U_OFFSET = 0;
    private static final int BUFF_ICON_BASE_V_OFFSET = 198;
    private static final int BUFF_ICONS_PER_ROW = 8;
    static final int TANK_WIDTH = 10;
    static final int TANK_HEIGHT = 23;

    private static final RenderItem itemRender = new RenderItem();

    private final Minecraft mc;
    private final FontRenderer fontRenderer;

    private int screenWidth;

    public GuiOverlay(Minecraft mc) {
        super();

        // We need this to invoke the render engine.
        this.mc = mc;
        this.fontRenderer = mc.fontRenderer;
        itemRender.renderWithColor = false;
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public void onRenderExperienceBar(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.EXPERIENCE) return;

        EntityPlayer player = mc.thePlayer;
        screenWidth = event.resolution.getScaledWidth();
        int screenHeight = event.resolution.getScaledHeight();
        GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_TRANSFORM_BIT);

        if (ConfigHandler.bossBarIndent != 0) {
            if (GuiIngameForge.renderBossHealth) {
                GuiIngameForge.renderBossHealth = false;
                LogHelper.info("Forge boss bar render: disabled");
            }
            drawBossBar();
        }

        if (ConfigHandler.statusOverlay) {
            int xStep = ConfigHandler.statusOverlayLeft ? BUFF_ICON_SIZE + BUFF_ICON_SPACING
                    : -BUFF_ICON_SIZE - BUFF_ICON_SPACING;
            int xPos = getPotionIconsX(screenWidth, player);
            int yPos = getPotionIconsY(screenHeight);

            Collection activePotionEffects = this.mc.thePlayer.getActivePotionEffects();
            if (!activePotionEffects.isEmpty()
                    && (!LoadedMods.DASHBOARD || DashboardHud.beginPotionIcons(screenWidth, screenHeight))) {
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                this.mc.renderEngine.bindTexture(GUI_INVENTORY);

                for (Iterator activeEffect = activePotionEffects.iterator(); activeEffect.hasNext(); xPos += xStep) {
                    PotionEffect potionEffect = (PotionEffect) activeEffect.next();
                    Potion potion = Potion.potionTypes[potionEffect.getPotionID()];

                    // yes potion should not be null here, but it sometimes does
                    // let the vanilla crash itself, no need to report this to us
                    if (potion == null) {
                        continue;
                    }

                    if (potion.hasStatusIcon()) {
                        this.mc.renderEngine.bindTexture(GUI_INVENTORY);
                        int iconIndex = potion.getStatusIconIndex();
                        this.drawTexturedModalRect(
                                xPos,
                                yPos,
                                BUFF_ICON_BASE_U_OFFSET + iconIndex % BUFF_ICONS_PER_ROW * BUFF_ICON_SIZE,
                                BUFF_ICON_BASE_V_OFFSET + iconIndex / BUFF_ICONS_PER_ROW * BUFF_ICON_SIZE,
                                BUFF_ICON_SIZE,
                                BUFF_ICON_SIZE);
                    }
                    potion.renderInventoryEffect(xPos - 6, yPos - 7, potionEffect, this.mc);
                }
                if (LoadedMods.DASHBOARD) DashboardHud.endRender();
            }
        }

        if (ConfigHandler.tanksOverlay) {
            IInventoryTanks inv = Wearing.getWearingWearableInv(player);
            if (inv != null && (!LoadedMods.DASHBOARD || DashboardHud.beginTanks(screenWidth, screenHeight))) {
                inv.openInventory();

                int textureHeight = TANK_HEIGHT;
                int textureWidth = TANK_WIDTH;

                int xPos = getTanksX(screenWidth);
                int yPos = getTanksY(screenHeight);

                int tankX = xPos;
                GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

                if (inv.getTanksArray().length == 1 && ConfigHandler.tanksOverlayRight) {
                    tankX += textureWidth + 1; // case for copter, stick lonely tank to window border
                }
                for (FluidTank tank : inv.getTanksArray()) {
                    mc.renderEngine.bindTexture(TANKS_OVERLAY);
                    drawTexturedModalRect(tankX, yPos, 10, 0, textureWidth, textureHeight);
                    drawTank(tank, tankX + 1, yPos + 1, textureHeight - 2, textureWidth - 2);
                    ++tankX;
                    tankX += textureWidth;
                }
                if (Wearing.isWearingBackpack(player)) {
                    int[] u = { 10, 10 };
                    int[] v = { 0, 0 };
                    int[] xStart = { xPos, xPos + textureWidth + 1 };
                    int[] yStart = { yPos, yPos };
                    short tank = -1;
                    if (Wearing.isHoldingHose(player)) {
                        tank = (short) (ItemHose.getHoseTank(player.getHeldItem()));
                    }
                    if (tank > -1) {
                        u[0] = (tank == 0) ? 0 : 10;
                        u[1] = (tank == 1) ? 0 : 10;
                    }
                    mc.renderEngine.bindTexture(TANKS_OVERLAY);
                    drawTexturedModalRect(xStart[0], yStart[0], u[0], v[0], textureWidth, textureHeight); // Left Tank
                    drawTexturedModalRect(xStart[1], yStart[0], u[1], v[1], textureWidth, textureHeight); // Right Tank
                    RenderHelper.enableStandardItemLighting();
                    RenderHelper.enableGUIStandardItemLighting();
                    if (ConfigHandler.enableToolsRender) {
                        ItemStack upperStack = inv.getStackInSlot(Constants.TOOL_UPPER);
                        ItemStack lowerStack = inv.getStackInSlot(Constants.TOOL_LOWER);
                        int itemX = xStart[0] - textureWidth;
                        int itemY = yStart[0];
                        drawItemStack(upperStack, itemX, itemY);
                        drawItemStack(lowerStack, itemX, itemY + 8);
                    }
                    RenderHelper.disableStandardItemLighting();
                }
                if (LoadedMods.DASHBOARD) DashboardHud.endRender();
            }
        }
        GL11.glPopAttrib();
    }

    static int getPotionIconsX(int screenWidth, EntityPlayer player) {
        int x = ConfigHandler.statusOverlayLeft ? ConfigHandler.statusOverlayIndentH
                : screenWidth - BUFF_ICON_SIZE - ConfigHandler.statusOverlayIndentH;
        if (player != null && LoadedMods.THAUMCRAFT
                && ConfigHandler.statusOverlayThaumcraft
                && ConfigHandler.statusOverlayLeft
                && ConfigHandler.statusOverlayTop == !ThaumcraftUtils.DIAL_BOTTOM
                && ThaumcraftUtils.isTool(player.inventory.getCurrentItem())) {
            x += 50; // do not overlap thaumcraft GUI
        }
        return x;
    }

    static int getPotionIconsY(int screenHeight) {
        return ConfigHandler.statusOverlayTop ? ConfigHandler.statusOverlayIndentV
                : screenHeight - BUFF_ICON_SIZE - ConfigHandler.statusOverlayIndentV;
    }

    static int getTanksX(int screenWidth) {
        return ConfigHandler.tanksOverlayRight ? screenWidth - (TANK_WIDTH * 2) - ConfigHandler.tanksOverlayIndentH
                : ConfigHandler.tanksOverlayIndentH;
    }

    static int getTanksY(int screenHeight) {
        return ConfigHandler.tanksOverlayBottom ? screenHeight - TANK_HEIGHT - ConfigHandler.tanksOverlayIndentV
                : ConfigHandler.tanksOverlayIndentV;
    }

    private void drawTank(FluidTank tank, int startX, int startY, int height, int width) {
        int liquidPerPixel = tank.getCapacity() / height;
        FluidStack fluid = tank.getFluid();
        if (fluid != null) {
            try {
                IIcon icon = fluid.getFluid().getStillIcon();
                TextureUtils.bindAtlas(fluid.getFluid().getSpriteNumber());
                int top = startY + height - (fluid.amount / liquidPerPixel);
                for (int j = startY + height - 1; j >= top; j--) {
                    for (int i = startX; i <= startX + width - 1; i++) {
                        GL11.glPushMatrix();
                        if (j >= top + 5) {
                            GL11.glColor4f(0.9f, 0.9f, 0.9f, 1);
                        } else {
                            GL11.glColor4f(1, 1, 1, 1);
                        }
                        GuiTank.drawFluidPixelFromIcon(i, j, icon, 1, 1, 0, 0, 0, 0, 1);
                        GL11.glPopMatrix();
                    }
                }
            } catch (Exception oops) {
                LogHelper.error("Exception while trying to render the fluid in the GUI");
            }
        }
    }

    private void drawItemStack(ItemStack stack, int x, int y) {
        if (stack == null) return;

        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 32.0F);
        GL11.glScalef(0.5f, 0.5f, 0.5f);

        FontRenderer font = stack.getItem().getFontRenderer(stack);
        if (font == null) font = fontRenderer;
        itemRender.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), stack, 0, 0);

        GL11.glPopMatrix();
    }

    private void drawBossBar() {
        if (BossStatus.bossName != null && BossStatus.statusBarTime > 0) {
            --BossStatus.statusBarTime;
            GL11.glEnable(GL11.GL_BLEND);
            int barWidth = 182;
            int posX = screenWidth / 2 - barWidth / 2;
            int posY = ConfigHandler.bossBarIndent;
            int bossHealthWidth = (int) (BossStatus.healthScale * (barWidth + 1));
            this.mc.getTextureManager().bindTexture(GUI_ICONS);
            this.drawTexturedModalRect(posX, posY, 0, 74, barWidth, 5);
            this.drawTexturedModalRect(posX, posY, 0, 74, barWidth, 5);
            if (bossHealthWidth > 0) this.drawTexturedModalRect(posX, posY, 0, 79, bossHealthWidth, 5);
            String s = BossStatus.bossName;
            fontRenderer
                    .drawStringWithShadow(s, screenWidth / 2 - fontRenderer.getStringWidth(s) / 2, posY - 10, 16777215);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glDisable(GL11.GL_BLEND);
        }
    }
}
