package dev.aeenchantment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

final class PlayerExperience {
    private static final int MAX_LEVEL = 21_863;

    private PlayerExperience() {
    }

    static int total(Player player) {
        int level = player.experienceLevel;
        if (level < 0 || level > MAX_LEVEL) {
            return -1;
        }
        int cost = nextLevelCost(level);
        int progress = Math.clamp(Math.round(player.experienceProgress * cost), 0, cost - 1);
        long total = pointsAtLevel(level) + progress;
        return total <= Integer.MAX_VALUE ? (int) total : -1;
    }

    static int pointsForLevelChange(Player player, int current, int levelChange) {
        int level = player.experienceLevel;
        int targetLevel = Math.clamp(level + levelChange, 0, MAX_LEVEL + 1);
        if (targetLevel == 0 && levelChange < 0) {
            return current;
        }
        int progress = (int) (current - pointsAtLevel(level));
        long target = pointsAtLevel(targetLevel) + (long) progress * nextLevelCost(targetLevel) / nextLevelCost(level);
        return (int) Math.abs(target - current);
    }

    static void setTotal(ServerPlayer player, int points) {
        int low = 0;
        int high = MAX_LEVEL;
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (pointsAtLevel(middle) <= points) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        // Use the server setters so the new level and progress are sent without awarding XP score.
        player.setExperienceLevels(low);
        player.setExperiencePoints((int) (points - pointsAtLevel(low)));
        player.totalExperience = points;
    }

    private static long pointsAtLevel(long level) {
        if (level <= 16) {
            return level * (level + 6);
        }
        if (level <= 31) {
            return (5 * level * level - 81 * level) / 2 + 360;
        }
        return (9 * level * level - 325 * level) / 2 + 2220;
    }

    private static int nextLevelCost(int level) {
        return (int) (pointsAtLevel(level + 1) - pointsAtLevel(level));
    }
}
