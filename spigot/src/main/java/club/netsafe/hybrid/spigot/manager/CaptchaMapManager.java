package club.netsafe.hybrid.spigot.manager;

import club.netsafe.hybrid.spigot.HybridSpigot;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * @author HCFAlerts
 * @project Hybrid
 * @org NetSafe LLC
 * @date 21/09/25
 */

public class CaptchaMapManager {

    private final HybridSpigot plugin;
    private final Map<UUID, String> playerCodes;

    public CaptchaMapManager(HybridSpigot plugin) {
        this.plugin = plugin;
        this.playerCodes = new HashMap<>();
    }

    public void giveCaptchaMap(Player player, String code) {
        playerCodes.put(player.getUniqueId(), code);

        ItemStack mapItem = createCaptchaMap(code);

        player.getInventory().clear();
        player.getInventory().setItem(4, mapItem);
        player.updateInventory();

        player.sendMessage("§b§lCAPTCHA §8» §7Has recibido un mapa con un código.");
        player.sendMessage("§7Escribe el código que ves en el mapa en el chat.");
    }

    @SuppressWarnings("deprecation")
    private ItemStack createCaptchaMap(String code) {
        ItemStack mapItem = new ItemStack(Material.MAP);
        MapMeta mapMeta = (MapMeta) mapItem.getItemMeta();

        MapView mapView = Bukkit.createMap(Bukkit.getWorlds().get(0));

        for (MapRenderer renderer : mapView.getRenderers()) {
            mapView.removeRenderer(renderer);
        }

        mapView.addRenderer(new CaptchaMapRenderer(code));

        try {
            mapMeta.getClass().getMethod("setMapView", MapView.class).invoke(mapMeta, mapView);
        } catch (Exception e) {
            short mapId = mapView.getId();
            mapItem.setDurability(mapId);
        }

        mapMeta.setDisplayName("§b§lCAPTCHA CODE");
        mapItem.setItemMeta(mapMeta);

        return mapItem;
    }

    public String getPlayerCode(Player player) {
        return playerCodes.get(player.getUniqueId());
    }

    public void removePlayerCode(Player player) {
        playerCodes.remove(player.getUniqueId());
    }

    public boolean hasCode(Player player) {
        return playerCodes.containsKey(player.getUniqueId());
    }

    private static class CaptchaMapRenderer extends MapRenderer {
        private final String code;
        private boolean rendered = false;

        public CaptchaMapRenderer(String code) {
            this.code = code;
        }

        @Override
        public void render(MapView mapView, MapCanvas mapCanvas, Player player) {
            if (rendered) return;

            for (int x = 0; x < 128; x++) {
                for (int y = 0; y < 128; y++) {
                    mapCanvas.setPixel(x, y, (byte) 34);
                }
            }

            drawBorder(mapCanvas);

            drawText(mapCanvas, "CAPTCHA CODE", 20, 20, (byte) 114);

            drawLargeText(mapCanvas, code, 10, 50, (byte) 30);

            drawText(mapCanvas, "Escribe este codigo", 15, 90, (byte) 114);
            drawText(mapCanvas, "en el chat", 30, 100, (byte) 114);

            rendered = true;
        }

        private void drawBorder(MapCanvas canvas) {
            byte borderColor = (byte) 114;

            for (int x = 0; x < 128; x++) {
                canvas.setPixel(x, 0, borderColor);
                canvas.setPixel(x, 1, borderColor);
                canvas.setPixel(x, 126, borderColor);
                canvas.setPixel(x, 127, borderColor);
            }

            for (int y = 0; y < 128; y++) {
                canvas.setPixel(0, y, borderColor);
                canvas.setPixel(1, y, borderColor);
                canvas.setPixel(126, y, borderColor);
                canvas.setPixel(127, y, borderColor);
            }
        }

        private void drawText(MapCanvas canvas, String text, int x, int y, byte color) {
            for (int i = 0; i < text.length() && x + i * 6 < 128; i++) {
                char c = text.charAt(i);
                drawChar(canvas, c, x + i * 6, y, color);
            }
        }

        private void drawLargeText(MapCanvas canvas, String text, int x, int y, byte color) {
            for (int i = 0; i < text.length() && x + i * 12 < 128; i++) {
                char c = text.charAt(i);
                drawLargeChar(canvas, c, x + i * 12, y, color);
            }
        }

        private void drawChar(MapCanvas canvas, char c, int x, int y, byte color) {
            for (int dx = 0; dx < 5; dx++) {
                for (int dy = 0; dy < 7; dy++) {
                    if (shouldDrawPixel(c, dx, dy)) {
                        if (x + dx < 128 && y + dy < 128) {
                            canvas.setPixel(x + dx, y + dy, color);
                        }
                    }
                }
            }
        }

        private void drawLargeChar(MapCanvas canvas, char c, int x, int y, byte color) {
            for (int dx = 0; dx < 10; dx++) {
                for (int dy = 0; dy < 14; dy++) {
                    if (shouldDrawPixel(c, dx / 2, dy / 2)) {
                        if (x + dx < 128 && y + dy < 128) {
                            canvas.setPixel(x + dx, y + dy, color);
                        }
                    }
                }
            }
        }

        private boolean shouldDrawPixel(char c, int x, int y) {
            switch (c) {
                case 'A':
                    return (x == 0 && y > 2) || (x == 4 && y > 2) ||
                           (y == 2 && x > 0 && x < 4) || (y == 4 && x > 0 && x < 4) ||
                           (y == 0 && x > 0 && x < 4);
                case 'B':
                    return (x == 0) || (y == 0 && x < 4) || (y == 3 && x < 3) || (y == 6 && x < 4) || (x == 3 && (y == 1 || y == 2 || y == 4 || y == 5));
                case 'C':
                    return (x == 0 && y > 0 && y < 6) || (y == 0 && x > 0) || (y == 6 && x > 0);
                default:
                    return (x == 0 || x == 4 || y == 0 || y == 6);
            }
        }
    }
}