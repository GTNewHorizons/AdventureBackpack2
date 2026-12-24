package com.darkona.adventurebackpack.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;

import com.darkona.adventurebackpack.block.TileAdventureBackpack;
import com.darkona.adventurebackpack.common.Constants.Source;
import com.darkona.adventurebackpack.common.ServerActions;
import com.darkona.adventurebackpack.config.ConfigHandler;
import com.darkona.adventurebackpack.inventory.ContainerBackpack;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class SleepingBagPacket implements IMessageHandler<SleepingBagPacket.SleepingBagMessage, IMessage> {

    @Override
    public IMessage onMessage(SleepingBagMessage message, MessageContext ctx) {
        if (ctx.side.isServer()) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;

            if (player == null || player.isDead) return null;
            if (!(player.openContainer instanceof ContainerBackpack)) return null;

            ContainerBackpack container = (ContainerBackpack) player.openContainer;
            if (container.getSource() == Source.TILE) {
                TileAdventureBackpack te = (TileAdventureBackpack) container.getInventoryBackpack();
                if (te.getWorldObj() != player.worldObj) return null;
                ServerActions.toggleSleepingBag(player, true, te.xCoord, te.yCoord, te.zCoord);
            } else if (container.getSource() == Source.WEARING && ConfigHandler.portableSleepingBag) {
                int posX = MathHelper.floor_double(player.posX);
                // from eye height, so standing on a slab counts as the block above it
                int posY = MathHelper.floor_double(player.boundingBox.minY + 1.62) - 1;
                int posZ = MathHelper.floor_double(player.posZ);
                ServerActions.toggleSleepingBag(player, false, posX, posY, posZ);
            }
        }
        return null;
    }

    public static class SleepingBagMessage implements IMessage {

        public SleepingBagMessage() {}

        @Override
        public void fromBytes(ByteBuf buf) {}

        @Override
        public void toBytes(ByteBuf buf) {}
    }
}
