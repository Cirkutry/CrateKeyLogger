package com;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

public class CrateKeyLogger extends JavaPlugin {

    private File dataFile;
    private YamlConfiguration dataConfig;

    private List<String> allowedKeys;
    private List<String> allowedSources;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfigValues();
        createDataFile();

        getCommand("ckl").setExecutor(this);
        getCommand("ckl").setTabCompleter(this);

        getLogger().info("CrateKeyLogger enabled.");
    }

    private void loadConfigValues() {
        allowedKeys = getConfig().getStringList("key")
                .stream().map(String::toLowerCase).collect(Collectors.toList());

        allowedSources = getConfig().getStringList("source")
                .stream().map(String::toLowerCase).collect(Collectors.toList());
    }

    private void createDataFile() {
        dataFile = new File(getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            dataFile.getParentFile().mkdirs();
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
    }

    private void saveDataAsync() {
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                dataConfig.save(dataFile);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("cklogger.admin")) {
            sender.sendMessage("§cNo permission.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§eUsage: /ckl <log|stats|reload>");
            return true;
        }

        if (args[0].equalsIgnoreCase("log")) {

            if (args.length < 5) {
                sender.sendMessage("§eUsage: /ckl log <player> <key> <amount> <source>");
                return true;
            }

            String player = args[1];
            String key = args[2].toLowerCase();
            String source = args[4].toLowerCase();

            if (!allowedKeys.contains(key)) {
                sender.sendMessage("§cInvalid key type. Check config.");
                return true;
            }

            if (!allowedSources.contains(source)) {
                sender.sendMessage("§cInvalid source. Check config.");
                return true;
            }

            int amount;
            try {
                amount = Integer.parseInt(args[3]);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cAmount must be number.");
                return true;
            }

            long timestamp = Instant.now().getEpochSecond();
            String id = UUID.randomUUID().toString();

            dataConfig.set("logs." + id + ".player", player);
            dataConfig.set("logs." + id + ".key", key);
            dataConfig.set("logs." + id + ".amount", amount);
            dataConfig.set("logs." + id + ".source", source);
            dataConfig.set("logs." + id + ".timestamp", timestamp);

            saveDataAsync();
            sender.sendMessage("§aLogged successfully.");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            loadConfigValues();
            sender.sendMessage("§aCrateKeyLogger reloaded.");
            return true;
        }

        if (args[0].equalsIgnoreCase("stats")) {

            if (args.length < 2) {
                sender.sendMessage("§eUsage: /ckl stats <duration> [filters]");
                return true;
            }

            long seconds = parseDuration(args[1]);
            if (seconds <= 0) {
                sender.sendMessage("§cInvalid duration.");
                return true;
            }

            String filterPlayer = null;
            String filterKey = null;
            String filterSource = null;

            for (int i = 2; i < args.length; i++) {
                if (args[i].startsWith("player="))
                    filterPlayer = args[i].substring(7).toLowerCase();
                else if (args[i].startsWith("key="))
                    filterKey = args[i].substring(4).toLowerCase();
                else if (args[i].startsWith("source="))
                    filterSource = args[i].substring(7).toLowerCase();
            }

            long now = Instant.now().getEpochSecond();
            long cutoff = now - seconds;

            if (!dataConfig.contains("logs")) {
                sender.sendMessage("§cNo data.");
                return true;
            }

            Map<String, Integer> results = new HashMap<>();

            for (String id : dataConfig.getConfigurationSection("logs").getKeys(false)) {

                long ts = dataConfig.getLong("logs." + id + ".timestamp");
                if (ts < cutoff) continue;

                String player = dataConfig.getString("logs." + id + ".player", "").toLowerCase();
                String key = dataConfig.getString("logs." + id + ".key", "").toLowerCase();
                String source = dataConfig.getString("logs." + id + ".source", "").toLowerCase();
                int amount = dataConfig.getInt("logs." + id + ".amount");

                if (filterPlayer != null && !player.equals(filterPlayer)) continue;
                if (filterKey != null && !key.equals(filterKey)) continue;
                if (filterSource != null && !source.equals(filterSource)) continue;

                results.put(player, results.getOrDefault(player, 0) + amount);
            }

            if (results.isEmpty()) {
                if (filterPlayer != null) {
                    sender.sendMessage("§c" + filterPlayer + " has no logged data.");
                } else {
                    sender.sendMessage("§cNo data available.");
                }
                return true;
            }

            StringBuilder headerBuilder = new StringBuilder("§6--- Key Stats (");
            headerBuilder.append(args[1]);
            if (filterPlayer != null || filterKey != null || filterSource != null) {
                headerBuilder.append(", ");
                boolean first = true;
                if (filterPlayer != null) {
                    headerBuilder.append("player=").append(filterPlayer);
                    first = false;
                }
                if (filterKey != null) {
                    if (!first) headerBuilder.append(", ");
                    headerBuilder.append("key=").append(filterKey);
                    first = false;
                }
                if (filterSource != null) {
                    if (!first) headerBuilder.append(", ");
                    headerBuilder.append("source=").append(filterSource);
                }
            }
            headerBuilder.append(") ---");
            sender.sendMessage(headerBuilder.toString());
            results.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .forEach(e ->
                            sender.sendMessage("§e" + e.getKey() + " §7- §a" + e.getValue())
                    );

            return true;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command,
                                      String alias, String[] args) {

        if (!sender.hasPermission("cklogger.admin"))
            return Collections.emptyList();

        if (args.length == 1) {
            return Arrays.asList("log", "stats", "reload");
        }

        if (args[0].equalsIgnoreCase("log")) {
            if (args.length == 3)
                return allowedKeys;
            if (args.length == 5)
                return allowedSources;
        }

        if (args[0].equalsIgnoreCase("stats")) {
            if (args.length >= 3) {
                return Arrays.asList(
                        "player=",
                        "key=",
                        "source="
                );
            }
        }

        return Collections.emptyList();
    }

    private long parseDuration(String input) {
        try {
            long value = Long.parseLong(input.substring(0, input.length() - 1));
            char unit = input.charAt(input.length() - 1);

            switch (unit) {
                case 'd': return value * 86400;
                case 'h': return value * 3600;
                case 'm': return value * 60;
            }
        } catch (Exception ignored) {}
        return -1;
    }
}
