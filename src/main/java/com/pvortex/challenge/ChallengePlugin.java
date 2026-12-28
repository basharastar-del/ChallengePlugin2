package com.pvortex.challenge;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class ChallengePlugin extends JavaPlugin implements CommandExecutor {

    private BukkitTask mainTask;
    private boolean running = false;
    private final Random random = new Random();

    private final List<ColorTarget> colors = List.of(
            new ColorTarget("أخضر (GREEN)", List.of("GREEN", "LIME", "EMERALD"), NamedTextColor.GREEN),
            new ColorTarget("أحمر (RED)", List.of("RED", "CRIMSON"), NamedTextColor.RED),
            new ColorTarget("أزرق (BLUE)", List.of("BLUE", "CYAN", "LAPIS"), NamedTextColor.BLUE),
            new ColorTarget("أصفر (YELLOW)", List.of("YELLOW", "GOLD"), NamedTextColor.YELLOW),
            new ColorTarget("أبيض (WHITE)", List.of("WHITE", "QUARTZ", "SNOW"), NamedTextColor.WHITE),
            new ColorTarget("أسود (BLACK)", List.of("BLACK", "OBSIDIAN", "COAL"), NamedTextColor.DARK_GRAY),
            new ColorTarget("برتقالي (ORANGE)", List.of("ORANGE", "COPPER"), NamedTextColor.GOLD),
            new ColorTarget("بنفسجي (PURPLE)", List.of("PURPLE", "MAGENTA", "AMETHYST"), NamedTextColor.LIGHT_PURPLE)
    );

    private List<Material> validMaterials;

    @Override
    public void onEnable() {
        getCommand("chal").setExecutor(this);
        validMaterials = Arrays.stream(Material.values())
                .filter(Material::isItem)
                .filter(m -> !m.isAir())
                .filter(m -> m.getMaxStackSize() > 0)
                .toList();
        getLogger().info("ChallengePlugin enabled!");
    }

    @Override
    public void onDisable() {
        stopChallenge();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("استخدم: /chal start أو /chal stop", NamedTextColor.YELLOW));
            return true;
        }
        if (args[0].equalsIgnoreCase("start")) {
            if (running) {
                sender.sendMessage(Component.text("التحدي شغّال بالفعل!", NamedTextColor.RED));
                return true;
            }
            startChallenge();
            Bukkit.broadcast(Component.text("تم تشغيل التحدي! كل دقيقة تحدي جديد!", NamedTextColor.GREEN));
            return true;
        } else if (args[0].equalsIgnoreCase("stop")) {
            stopChallenge();
            Bukkit.broadcast(Component.text("تم إيقاف التحدي.", NamedTextColor.RED));
            return true;
        }
        return false;
    }

    private void startChallenge() {
        running = true;
        mainTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!running) {
                    cancel();
                    return;
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    triggerInventoryTwist(player);
                    triggerColorChallenge(player);
                }
            }
        }.runTaskTimer(this, 1200L, 1200L);
    }

    private void stopChallenge() {
        running = false;
        if (mainTask != null) {
            mainTask.cancel();
            mainTask = null;
        }
    }

    private void triggerInventoryTwist(Player player) {
        PlayerInventory inv = player.getInventory();
        List<Integer> nonEmptySlots = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && !item.getType().isAir()) {
                nonEmptySlots.add(i);
            }
        }
        if (nonEmptySlots.isEmpty()) return;

        int chosenSlot = nonEmptySlots.get(random.nextInt(nonEmptySlots.size()));
        ItemStack oldItem = inv.getItem(chosenSlot);
        if (oldItem == null) return;

        if (random.nextBoolean()) {
            inv.setItem(chosenSlot, null);
            player.sendMessage(Component.text("تم حذف آيتم: " + oldItem.getType().name() + " من إنفنتوريك!", NamedTextColor.RED));
        } else {
            Material newMat = validMaterials.get(random.nextInt(validMaterials.size()));
            int amount = Math.min(oldItem.getAmount(), newMat.getMaxStackSize());
            inv.setItem(chosenSlot, new ItemStack(newMat, Math.max(1, amount)));
            player.sendMessage(Component.text("تم تبديل " + oldItem.getType().name() + " إلى " + newMat.name() + "!", NamedTextColor.AQUA));
        }
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
    }

    private void triggerColorChallenge(Player player) {
        ColorTarget target = colors.get(random.nextInt(colors.size()));

        player.sendMessage(Component.text("=================================", NamedTextColor.GOLD));
        player.sendMessage(Component.text("تحدي! أوقف على بلوكة لون: ", NamedTextColor.WHITE)
                .append(Component.text(target.displayName, target.textColor))
                .append(Component.text(" خلال 15 ثانية!", NamedTextColor.YELLOW)));
        player.sendMessage(Component.text("=================================", NamedTextColor.GOLD));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1.5f);

        new BukkitRunnable() {
            int secondsLeft = 15;

            @Override
            public void run() {
                if (!running || !player.isOnline()) {
                    cancel();
                    return;
                }
                if (secondsLeft <= 0) {
                    if (isStandingOnColor(player, target)) {
                        player.sendMessage(Component.text("كفو! نجيت هذه المرة!", NamedTextColor.GREEN));
                        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
                    } else {
                        player.sendMessage(Component.text("خسرت! جاري مسح المنطقة 32x32 تحتك!", NamedTextColor.DARK_RED));
                        player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.8f);
                        deleteArea32x32(player.getLocation());
                    }
                    cancel();
                    return;
                }
                player.sendActionBar(Component.text("اللون: " + target.displayName + " | الوقت: " + secondsLeft + " ثانية", target.textColor));
                secondsLeft--;
            }
        }.runTaskTimer(this, 0L, 20L);
    }

    private boolean isStandingOnColor(Player player, ColorTarget target) {
        Block blockBelow = player.getLocation().clone().subtract(0, 0.5, 0).getBlock();
        String name = blockBelow.getType().name();
        for (String keyword : target.keywords) {
            if (name.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private void deleteArea32x32(Location loc) {
        World world = loc.getWorld();
        if (world == null) return;
        int centerX = loc.getBlockX();
        int centerZ = loc.getBlockZ();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight() - 1;

        for (int x = centerX - 16; x < centerX + 16; x++) {
            for (int z = centerZ - 16; z < centerZ + 16; z++) {
                for (int y = minY; y <= maxY; y++) {
                    Block b = world.getBlockAt(x, y, z);
                    if (!b.getType().isAir()) {
                        b.setType(Material.AIR, false);
                    }
                }
            }
        }
    }

    private record ColorTarget(String displayName, List<String> keywords, NamedTextColor textColor) {}
}
