// ------------------------------------------------------------------------------------------------
//
// SG Craft - Packet Handling
//
// ------------------------------------------------------------------------------------------------

package gcewing.sg.packets;

import static gcewing.sg.utils.BaseBlockUtils.getTileEntityPos;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

import org.joml.Vector3i;

import gcewing.sg.SGAddressing;
import gcewing.sg.SGCraft;
import gcewing.sg.guis.DHDTE;
import gcewing.sg.interfaces.ChannelInput;
import gcewing.sg.interfaces.ChannelOutput;
import gcewing.sg.tileentities.SGBaseTE;
import gcewing.sg.utils.BaseUtils;

public class SGChannel extends BaseDataChannel {

    protected static BaseDataChannel channel;

    public SGChannel(String name) {
        super(name);
        channel = this;
    }

    public static void sendConnectOrDisconnectToServer(SGBaseTE te, String address) {
        ChannelOutput data = channel.openServer("ConnectOrDisconnect");
        writeCoords(data, te);
        data.writeUTF(address);
        data.close();
    }

    @ServerMessageHandler("ConnectOrDisconnect")
    public void handleConnectOrDisconnectFromClient(EntityPlayer player, ChannelInput data) {
        Vector3i pos = readCoords(data);
        String address = data.readUTF();
        SGBaseTE te = isLoaded(player, pos) ? SGBaseTE.at(player.worldObj, pos) : null;
        SGCraft.log.debug(String.format("SGChannel.handleConnectOrDisconnectFromClient: %s %s %s", pos, address, te));
        if (te != null && te.isLinkedToController && getControllerInReach(player, te.linkedPos) != null)
            te.connectOrDisconnect(address, player);
    }

    public static void sendEnteredAddressToServer(DHDTE te, String address) {
        ChannelOutput data = channel.openServer("EnteredAddress");
        writeCoords(data, te);
        data.writeUTF(address);
        data.close();
    }

    @ServerMessageHandler("EnteredAddress")
    public void handleEnteredAddressFromClient(EntityPlayer player, ChannelInput data) {
        Vector3i pos = readCoords(data);
        String address = data.readUTF();
        DHDTE te = getControllerInReach(player, pos);
        if (te == null || !SGAddressing.validSymbols(address)) return;

        SGBaseTE gate = te.getLinkedStargateTE();
        int maxLength = gate != null ? gate.getNumChevrons() : 0;
        if (address.length() <= maxLength) te.setEnteredAddress(address);
    }

    private static boolean isLoaded(EntityPlayer player, Vector3i pos) {
        return player.worldObj.blockExists(pos.x, pos.y, pos.z);
    }

    private static DHDTE getControllerInReach(EntityPlayer player, Vector3i pos) {
        if (!isLoaded(player, pos) || !isInReach(player, pos)) return null;
        return DHDTE.at(player.worldObj, pos);
    }

    private static boolean isInReach(EntityPlayer player, Vector3i pos) {
        double reach = 8;
        if (player instanceof EntityPlayerMP playerMP) {
            // Some items let a player click from further away
            reach = Math.max(reach, playerMP.theItemInWorldManager.getBlockReachDistance() + 1);
        }
        return player.getDistanceSq(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5) <= reach * reach;
    }

    public static void writeCoords(ChannelOutput data, TileEntity te) {
        BaseUtils.writeBlockPos(data, getTileEntityPos(te));
    }

    public Vector3i readCoords(ChannelInput data) {
        return BaseUtils.readBlockPos(data);
    }

}
