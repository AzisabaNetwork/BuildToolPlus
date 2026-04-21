package net.azisaba.buildtoolplus;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
public class BuildToolPreviewSync implements Listener, PluginMessageListener {
    public static final String CHANNEL = "buildtoolplus:preview";
    private static final int PROTOCOL_VERSION = 1;
    private static final byte CLIENT_HELLO = 0;
    private static final byte SERVER_STATE = 1;

    private final BuildToolPlus plugin;
    private final SettingsManager settingsManager;

    public BuildToolPreviewSync(BuildToolPlus plugin, SettingsManager settingsManager) {
        this.plugin = plugin;
        this.settingsManager = settingsManager;
    }

    public void sync(Player player) {
        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        try {
            ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(byteStream);
            out.writeByte(SERVER_STATE);
            out.writeInt(PROTOCOL_VERSION);
            out.writeInt(data.getMode().ordinal());
            out.writeInt(data.getBuildAmount());
            out.writeBoolean(data.isSurfacePlacement());
            out.writeBoolean(data.isReplaceMode());
            out.writeBoolean(data.isOffHandEnabled());
            out.writeBoolean(data.isUndoEnabled());
            out.writeInt(data.peekNextAlignment().ordinal());
            writeLocation(out, settingsManager.getPos1(player.getUniqueId()));
            writeLocation(out, settingsManager.getPos2(player.getUniqueId()));
            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, byteStream.toByteArray());
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to sync preview state to " + player.getName() + ": " + e.getMessage());
        }
    }

    public void clear(Player player) {
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel)) {
            return;
        }

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            byte packetType = in.readByte();
            if (packetType != CLIENT_HELLO) {
                return;
            }
            int protocol = in.readInt();
            if (protocol != PROTOCOL_VERSION) {
                plugin.getLogger().info("Ignoring preview hello from " + player.getName() + " due to protocol mismatch: " + protocol);
                return;
            }
            sync(player);
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to parse preview hello from " + player.getName() + ": " + e.getMessage());
        }
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        settingsManager.clearSelection(event.getPlayer().getUniqueId());
        sync(event.getPlayer());
    }

    private void writeLocation(DataOutputStream out, Location location) throws IOException {
        out.writeBoolean(location != null);
        if (location == null) {
            return;
        }
        out.writeInt(location.getBlockX());
        out.writeInt(location.getBlockY());
        out.writeInt(location.getBlockZ());
    }
}
