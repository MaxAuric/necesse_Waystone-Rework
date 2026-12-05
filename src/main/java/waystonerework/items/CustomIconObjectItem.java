package waystonerework.items;

import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.gameNetworkData.GNDItemMap;
import necesse.engine.network.server.ServerClient;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.objectEntity.ObjectEntity;
import necesse.gfx.gameTexture.GameTexture;
import necesse.inventory.InventoryItem;
import necesse.inventory.item.placeableItem.objectItem.ObjectItem;
import necesse.level.gameObject.GameObject;
import necesse.level.maps.Level;
import waystonerework.objects.GlobalPortalObjectEntity;
import waystonerework.objects.GlobalstoneObject;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * ObjectItem that loads a simplified 32x32 inventory icon from resources/items/<iconName>.png
 * while the placed world object renders its detailed multi-tile animated spritesheet.
 * Also records ownerAuth, ownerName, and teamID on the placed portal/globalstone and
 * displays localized feedback if placement is blocked inside an Incursion.
 */
public class CustomIconObjectItem extends ObjectItem {

    private final String iconName;

    public CustomIconObjectItem(GameObject object, String iconName) {
        super(object);
        this.iconName = iconName;
    }

    @Override
    public void loadItemTextures() {
        this.itemTexture = GameTexture.fromFile("items/" + iconName);
    }

    @Override
    public boolean onPlaceObject(
            GameObject object,
            Level level,
            int layerID,
            int tileX,
            int tileY,
            int rotation,
            ServerClient client,
            InventoryItem item
    ) {
        boolean placed = super.onPlaceObject(object, level, layerID, tileX, tileY, rotation, client, item);
        if (placed && level.isServer()) {
            ObjectEntity oe = level.entityManager.getObjectEntity(tileX, tileY);
            if (oe instanceof GlobalPortalObjectEntity) {
                GlobalPortalObjectEntity portalOE = (GlobalPortalObjectEntity) oe;
                long ownerAuth = client != null ? client.authentication : -1L;
                String ownerName = client != null ? client.getName() : "";
                int teamID = client != null ? client.getTeamID() : -1;
                portalOE.setOwnerInfo(ownerAuth, ownerName, teamID);

                WaystoneNetworkWorldData network = WaystoneNetworkWorldData.getData(level);
                if (network != null) {
                    network.registerPortal(
                            level,
                            tileX,
                            tileY,
                            object instanceof GlobalstoneObject,
                            ownerAuth,
                            ownerName,
                            teamID,
                            ""
                    );
                }
                portalOE.syncFromNetwork();
            }
        }
        return placed;
    }

    @Override
    public InventoryItem onAttemptPlace(
            Level level,
            int x,
            int y,
            PlayerMob player,
            InventoryItem item,
            GNDItemMap mapContent,
            String error
    ) {
        if ("incursionblocked".equals(error) && level != null && level.isServer() && player != null && player.isServerClient()) {
            player.getServerClient().sendChatMessage(new LocalMessage("waystonerework", "incursionblocked"));
            player.endAttackHandler(false);
            return item;
        }
        return super.onAttemptPlace(level, x, y, player, item, mapContent, error);
    }
}
