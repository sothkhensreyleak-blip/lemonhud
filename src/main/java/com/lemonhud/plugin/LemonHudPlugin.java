package com.lemonhud.plugin;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class LemonHudPlugin extends JavaPlugin implements CommandExecutor, TabCompleter {

    private final Set<UUID> hiddenPlayers = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        var cmd = getCommand("lemonhud");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }

        long interval = Math.max(5L, getConfig().getLong("settings.update-interval-ticks", 20L));
        Bukkit.getScheduler().runTaskTimer(this, this::tickHud, interval, interval);
        getLogger().info("LemonHUD enabled on Java 25!");
    }

    private void tickHud() {
        boolean autoSc = getConfig().getBoolean("settings.auto-small-caps", true);
        String template = getConfig().getString("settings.hud-text",
                "<gradient:#FACC15:#F97316><sc>Lemon HUD</sc></gradient>");

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (hiddenPlayers.contains(player.getUniqueId())) continue;
            Location loc = player.getLocation();
            String line = template
                    .replace("{player}", player.getName())
                    .replace("{x}", String.valueOf(loc.getBlockX()))
                    .replace("{y}", String.valueOf(loc.getBlockY()))
                    .replace("{z}", String.valueOf(loc.getBlockZ()))
                    .replace("{ping}", String.valueOf(player.getPing()));

            Component comp = TextFormatter.formatComponent(line, autoSc);
            player.sendActionBar(comp);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command command,
                             @NotNull String label,
                             @NotNull String[] args) {
        boolean autoSc = getConfig().getBoolean("settings.auto-small-caps", true);

        if (args.length == 0 || args[0].equalsIgnoreCase("toggle")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Players only.");
                return true;
            }
            if (hiddenPlayers.contains(player.getUniqueId())) {
                hiddenPlayers.remove(player.getUniqueId());
                player.sendMessage(TextFormatter.formatComponent(
                        getConfig().getString("settings.toggle-on", "&#22C55E<sc>Lemon HUD enabled!</sc>"), autoSc));
            } else {
                hiddenPlayers.add(player.getUniqueId());
                player.sendMessage(TextFormatter.formatComponent(
                        getConfig().getString("settings.toggle-off", "&#F97316<sc>Lemon HUD hidden.</sc>"), autoSc));
            }
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("reload")) {
            if (!sender.hasPermission("LemonHUD.admin")) {
                sender.sendMessage("No permission.");
                return true;
            }
            reloadConfig();
            sender.sendMessage(TextFormatter.formatComponent(
                    getConfig().getString("settings.reloaded", "&#22C55E<sc>Reloaded!</sc>"), autoSc));
            return true;
        }
        if (sub.equals("smallcaps") && args.length >= 2) {
            String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            sender.sendMessage(Component.text("Small Caps: " + TextFormatter.toSmallCaps(text)));
            return true;
        }
        if (sub.equals("gradient") && args.length >= 4) {
            String grad = TextFormatter.createRgbGradientLegacy(args[1], args[2],
                    String.join(" ", Arrays.copyOfRange(args, 3, args.length)));
            sender.sendMessage(Component.text("RGB: " + grad.replace('§', '&')));
            return true;
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
                                                @NotNull Command command,
                                                @NotNull String alias,
                                                @NotNull String[] args) {
        if (args.length == 1) {
            return List.of("toggle", "reload", "smallcaps", "gradient");
        }
        return List.of();
    }
}
