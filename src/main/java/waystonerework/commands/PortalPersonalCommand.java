package waystonerework.commands;

import necesse.engine.commands.CommandLog;
import necesse.engine.commands.ModularChatCommand;
import necesse.engine.commands.PermissionLevel;
import necesse.engine.localization.message.LocalMessage;
import necesse.engine.network.client.Client;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import waystonerework.world.WaystoneNetworkWorldData;

/**
 * User command (no cheats required): /portal
 * In personal mode, toggles whether other players can use portals created by this player.
 */
public class PortalPersonalCommand extends ModularChatCommand {

    public PortalPersonalCommand() {
        super(
                "portal",
                "Toggles whether other players can use your global portals (used in personal mode)",
                PermissionLevel.USER,
                false
        );
    }

    @Override
    public void runModular(Client client, Server server, ServerClient serverClient, Object[] args, String[] errors, CommandLog logs) {
        if (server == null || server.world == null || server.world.worldEntity == null || serverClient == null) {
            return;
        }
        WaystoneNetworkWorldData data = WaystoneNetworkWorldData.getData(server.world.worldEntity);
        if (data == null) {
            return;
        }
        boolean nowPublic = data.togglePersonalPublic(serverClient.authentication);
        if (nowPublic) {
            logs.add(new LocalMessage("ui", "cmdportalpersonalon", "mode", data.getPortalMode()));
        } else {
            logs.add(new LocalMessage("ui", "cmdportalpersonaloff", "mode", data.getPortalMode()));
        }
    }
}
