package waystonerework.containers;

import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.inventory.container.Container;
import necesse.inventory.container.customAction.EmptyCustomAction;
import necesse.inventory.container.customAction.StringCustomAction;
import necesse.level.maps.Level;
import waystonerework.WaystoneReworkMod;
import waystonerework.objects.GlobalPortalObjectEntity;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * Shared container for both Valheim Portal (name-only UI) and Globalstone (name + Teleport button UI).
 */
public class PortalMenuContainer extends Container {

    public final GlobalPortalObjectEntity objectEntity;
    public final boolean isGlobalstone;
    public final String currentName;
    public final int statusOrdinal;
    public final boolean canUse;

    public final StringCustomAction renamePortal;
    public final EmptyCustomAction teleportAction;

    public PortalMenuContainer(NetworkClient client, int uniqueSeed, ObjectEntity oe, Packet content) {
        super(client, uniqueSeed);
        this.objectEntity = (oe instanceof GlobalPortalObjectEntity) ? (GlobalPortalObjectEntity) oe : null;

        PacketReader reader = new PacketReader(content);
        this.isGlobalstone = reader.getNextBoolean();
        this.currentName = reader.getNextString();
        this.statusOrdinal = reader.getNextByteUnsigned();
        this.canUse = reader.getNextBoolean();

        this.renamePortal = this.registerAction(new StringCustomAction() {
            @Override
            protected void run(String newName) {
                if (client.isServer() && objectEntity != null && !objectEntity.removed()) {
                    ServerClient sc = client.getServerClient();
                    Level level = objectEntity.getLevel();
                    objectEntity.setPortalNameFromServer(newName);
                    if (isGlobalstone) {
                        // Re-open with refreshed link status so the Teleport button updates immediately
                        Packet updated = getContainerContent(level, objectEntity, sc);
                        PacketOpenContainer pkt = PacketOpenContainer.ObjectEntity(
                                WaystoneReworkMod.PORTAL_MENU_CONTAINER,
                                objectEntity,
                                updated
                        );
                        ContainerRegistry.openAndSendContainer(sc, pkt);
                    } else {
                        sc.closeContainer(true);
                    }
                }
            }
        });

        this.teleportAction = this.registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                if (client.isServer() && objectEntity != null && !objectEntity.removed() && isGlobalstone) {
                    ServerClient sc = client.getServerClient();
                    Level level = objectEntity.getLevel();
                    WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
                    if (network != null) {
                        WaystoneNetworkWorldData.PortalRecord rec = network.getPortal(
                                level.getIdentifier(), objectEntity.tileX, objectEntity.tileY);
                        if (rec != null) {
                            network.teleportThroughPortal(level, sc, rec, false);
                        }
                    }
                }
            }
        });
    }

    public WaystoneNetworkWorldData.PortalLinkStatus getLinkStatus() {
        WaystoneNetworkWorldData.PortalLinkStatus[] values = WaystoneNetworkWorldData.PortalLinkStatus.values();
        if (statusOrdinal >= 0 && statusOrdinal < values.length) {
            return values[statusOrdinal];
        }
        return WaystoneNetworkWorldData.PortalLinkStatus.UNPAIRED;
    }

    @Override
    public boolean isValid(ServerClient client) {
        if (!super.isValid(client)) {
            return false;
        }
        if (this.objectEntity == null || this.objectEntity.removed() || client.playerMob == null) {
            return false;
        }
        return client.playerMob.getDistance(this.objectEntity.getCenterX(), this.objectEntity.getCenterY()) <= 256.0f;
    }

    public static Packet getContainerContent(Level level, GlobalPortalObjectEntity oe, ServerClient client) {
        Packet packet = new Packet();
        PacketWriter writer = new PacketWriter(packet);

        writer.putNextBoolean(oe.isGlobalstone);
        writer.putNextString(oe.getPortalName() != null ? oe.getPortalName() : "");

        WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
        WaystoneNetworkWorldData.PortalLinkStatus status = WaystoneNetworkWorldData.PortalLinkStatus.UNNAMED;
        boolean canUse = true;

        if (network != null) {
            WaystoneNetworkWorldData.PortalRecord rec = network.getPortal(level.getIdentifier(), oe.tileX, oe.tileY);
            if (rec != null) {
                status = network.getLinkStatus(level, rec);
                canUse = network.canClientUsePortal(rec, client);
            }
        }

        writer.putNextByteUnsigned(status.ordinal());
        writer.putNextBoolean(canUse);
        return packet;
    }
}
