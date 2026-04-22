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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
public class BuildToolPreviewSync implements Listener, PluginMessageListener {
    public static final String CHANNEL = BuildToolPreviewApi.CHANNEL;

    private final BuildToolPlus plugin;
    private final SettingsManager settingsManager;
    private final Map<UUID, Integer> clientProtocols = new ConcurrentHashMap<>();

    public BuildToolPreviewSync(BuildToolPlus plugin, SettingsManager settingsManager) {
        this.plugin = plugin;
        this.settingsManager = settingsManager;
    }

    public void sync(Player player) {
        int protocol = clientProtocols.getOrDefault(player.getUniqueId(), BuildToolPreviewApi.PROTOCOL_V2);
        if (protocol <= BuildToolPreviewApi.PROTOCOL_V1) {
            sendV1(player);
            return;
        }
        sendV2(player);
    }

    private void sendV1(Player player) {
        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        try {
            ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(byteStream);
            out.writeByte(BuildToolPreviewApi.SERVER_STATE);
            out.writeInt(BuildToolPreviewApi.PROTOCOL_V1);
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

    private void sendV2(Player player) {
        SettingsManager.PlayerBuildData data = settingsManager.getPlayerData(player.getUniqueId());
        try {
            ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(byteStream);
            out.writeByte(BuildToolPreviewApi.SERVER_STATE);
            out.writeInt(BuildToolPreviewApi.PROTOCOL_V2);
            out.writeInt(data.getMode().ordinal());
            out.writeInt(data.getBuildAmount());
            out.writeBoolean(data.isSurfacePlacement());
            out.writeBoolean(data.isReplaceMode());
            out.writeBoolean(data.isOffHandEnabled());
            out.writeBoolean(data.isUndoEnabled());
            out.writeInt(data.peekNextAlignment().ordinal());
            writeLocation(out, settingsManager.getPos1(player.getUniqueId()));
            writeLocation(out, settingsManager.getPos2(player.getUniqueId()));

            boolean pending = data.isTemplatePlacementPending();
            out.writeBoolean(pending);
            if (pending) {
                TemplateSnapshot snapshot = plugin.getTemplateManager().getTemplate(data.getSelectedTemplateName());
                if (snapshot != null) {
                    out.writeUTF(snapshot.getName());
                    out.writeInt(snapshot.getSizeX());
                    out.writeInt(snapshot.getSizeY());
                    out.writeInt(snapshot.getSizeZ());
                    out.writeInt(snapshot.getBlockCount());
                } else {
                    out.writeUTF("");
                    out.writeInt(0);
                    out.writeInt(0);
                    out.writeInt(0);
                    out.writeInt(0);
                }
            }

            out.flush();
            player.sendPluginMessage(plugin, CHANNEL, byteStream.toByteArray());
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to sync preview state to " + player.getName() + ": " + e.getMessage());
        }
    }

    public void clear(Player player) {
        clientProtocols.remove(player.getUniqueId());
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel)) {
            return;
        }

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            byte packetType = in.readByte();
            if (packetType != BuildToolPreviewApi.CLIENT_HELLO) {
                return;
            }
            int protocol = in.readInt();
            if (protocol != BuildToolPreviewApi.PROTOCOL_V1 && protocol != BuildToolPreviewApi.PROTOCOL_V2) {
                plugin.getLogger().info("Ignoring preview hello from " + player.getName() + " due to protocol mismatch: " + protocol);
                return;
            }
            clientProtocols.put(player.getUniqueId(), protocol);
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
