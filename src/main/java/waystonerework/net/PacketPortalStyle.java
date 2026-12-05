package waystonerework.net;

import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import waystonerework.WaystoneReworkMod;

/**
 * Syncs the server's active /portalstyle (valheim or necesse) to clients so the
 * crafting menu enables only the active variant's recipe.
 */
public class PacketPortalStyle extends Packet {

    public final String portalStyle;

    public PacketPortalStyle(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.portalStyle = reader.getNextString();
    }

    public PacketPortalStyle(String portalStyle) {
        this.portalStyle = portalStyle;
        PacketWriter writer = new PacketWriter(this);
        writer.putNextString(portalStyle != null ? portalStyle : "valheim");
    }

    @Override
    public void processClient(NetworkPacket packet, Client client) {
        WaystoneReworkMod.clientPortalStyle = this.portalStyle;
    }
}
