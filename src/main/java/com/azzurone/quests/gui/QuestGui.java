package com.azzurone.quests.gui;

import com.azzurone.quests.AzzuronesQuests;
import com.azzurone.quests.quests.PlayerQuestData;
import com.azzurone.quests.quests.QuestInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Uses the vanilla generic chest screen, so unmodified clients can use the interface. */
public final class QuestGui {
    private QuestGui() { }

    public static void openMain(ServerPlayer player) {
        ActionContainer menu = new ActionContainer(player);
        put(menu, 10, Items.BOOK, "Available quests", () -> openList(player, "available"));
        put(menu, 12, Items.WRITABLE_BOOK, "Active quests", () -> openList(player, "active"));
        put(menu, 14, Items.ENCHANTED_BOOK, "Completed quests", () -> openList(player, "completed"));
        put(menu, 16, Items.CLOCK, "Daily challenge", () -> openDaily(player));
        put(menu, 22, Items.BARRIER, "Close", player::closeContainer);
        open(player, menu, "Azzurone's Quests");
    }

    private static void openList(ServerPlayer player, String kind) {
        PlayerQuestData data = AzzuronesQuests.MANAGER.data(player);
        List<QuestInstance> quests = switch (kind) {
            case "available" -> data.available;
            case "completed" -> data.completed;
            default -> data.active;
        };
        ActionContainer menu = new ActionContainer(player);
        int limit = Math.min(quests.size(), 18);
        for (int i = 0; i < limit; i++) {
            QuestInstance quest = quests.get(i);
            put(menu, i, icon(quest), quest.title + " [" + quest.difficulty + "]", () -> openDetails(player, kind, quest.id));
        }
        if (kind.equals("available")) {
            put(menu, 22, Items.EMERALD, "Reroll an offer", () -> {
                boolean ok = AzzuronesQuests.MANAGER.reroll(player);
                player.sendSystemMessage(Component.literal(ok ? "An offer was rerolled." : "Reroll unavailable: check the configured cost, cooldown and daily limit."));
                openList(player, "available");
            });
        }
        put(menu, 26, Items.ARROW, "Back", () -> openMain(player));
        open(player, menu, kind.substring(0, 1).toUpperCase() + kind.substring(1) + " quests");
    }

    private static void openDetails(ServerPlayer player, String kind, String id) {
        PlayerQuestData data = AzzuronesQuests.MANAGER.data(player);
        List<QuestInstance> source = switch (kind) {
            case "available" -> data.available;
            case "completed" -> data.completed;
            default -> data.active;
        };
        QuestInstance quest = AzzuronesQuests.MANAGER.find(source, id);
        if (quest == null) { openList(player, kind); return; }

        ActionContainer menu = new ActionContainer(player);
        put(menu, 4, Items.PAPER, quest.description, () -> { });
        put(menu, 13, icon(quest), quest.title + " — " + quest.difficulty, () -> { });
        put(menu, 17, Items.CHEST, "Reward: " + quest.rewardJson, () -> { });
        if (kind.equals("active")) {
            String progress = quest.isBuilding()
                    ? (quest.submitted ? "Submitted for moderator review" : "Building project — admin approval required")
                    : "Progress: " + quest.progress + "/" + quest.required;
            put(menu, 17, Items.CLOCK, progress, () -> { });
            long remaining = quest.remainingMillis(System.currentTimeMillis());
            put(menu, 19, Items.CLOCK, "Time remaining: " + (remaining / 3_600_000L) + "h " + ((remaining / 60_000L) % 60) + "m", () -> { });
            put(menu, 21, Items.CHEST, "Reward: " + quest.rewardJson, () -> { });
            put(menu, 11, Items.RED_CONCRETE, "Abandon quest", () -> {
                AzzuronesQuests.MANAGER.abandon(player, id); openList(player, "active");
            });
            if (quest.isBuilding()) put(menu, 15, Items.PAPER, quest.submitted ? "Awaiting admin review" : "Submit for approval", () -> {
                boolean ok = AzzuronesQuests.MANAGER.submit(player, id);
                player.sendSystemMessage(Component.literal(ok ? "Building quest submitted for review." : "This building quest is not ready to submit."));
                openList(player, "active");
            });
        } else if (kind.equals("completed")) {
            put(menu, 11, Items.GOLD_INGOT, quest.rewardClaimed ? "Reward already claimed" : "Claim reward", () -> {
                boolean ok = AzzuronesQuests.MANAGER.claim(player, id);
                player.sendSystemMessage(Component.literal(ok ? "Reward claimed." : "Reward unavailable or already claimed."));
                openList(player, "completed");
            });
        } else {
            put(menu, 11, Items.LIME_CONCRETE, "Accept quest", () -> {
                boolean ok = AzzuronesQuests.MANAGER.accept(player, id);
                player.sendSystemMessage(Component.literal(ok ? "Quest accepted." : "Could not accept this quest."));
                openList(player, "available");
            });
            put(menu, 15, Items.RED_CONCRETE, "Reject quest", () -> {
                AzzuronesQuests.MANAGER.reject(player, id); openList(player, "available");
            });
        }
        put(menu, 26, Items.ARROW, "Back", () -> openList(player, kind));
        open(player, menu, "Quest details");
    }

    private static void openDaily(ServerPlayer player) {
        QuestInstance quest = AzzuronesQuests.MANAGER.daily(player);
        PlayerQuestData data = AzzuronesQuests.MANAGER.data(player);
        ActionContainer menu = new ActionContainer(player);
        put(menu, 4, Items.PAPER, quest.description, () -> { });
        put(menu, 13, Items.CLOCK, quest.title + " — " + (data.dailyCompleted ? "Completed" : data.dailyAccepted ? quest.progress + "/" + quest.required : "Available"), () -> { });
        put(menu, 17, Items.EXPERIENCE_BOTTLE, "Completed daily quests: " + data.dailyLevel, () -> { });
        if (!data.dailyAccepted && !data.dailyCompleted) {
            put(menu, 11, Items.LIME_CONCRETE, "Accept daily challenge", () -> {
                boolean ok = AzzuronesQuests.MANAGER.acceptDaily(player);
                player.sendSystemMessage(Component.literal(ok ? "Daily challenge accepted." : "Could not accept the daily challenge."));
                openDaily(player);
            });
            put(menu, 15, Items.EMERALD, "Reroll daily challenge (5 diamonds)", () -> {
                boolean ok = AzzuronesQuests.MANAGER.rerollDaily(player);
                player.sendSystemMessage(Component.literal(ok ? "Daily challenge rerolled." : "Daily reroll unavailable."));
                openDaily(player);
            });
        }
        put(menu, 26, Items.ARROW, "Back", () -> openMain(player));
        open(player, menu, "Daily challenge");
    }

    private static ItemStack icon(QuestInstance quest) {
        Item item = switch (quest.type) {
            case "BUILDING" -> Items.BRICKS;
            case "HUNTING" -> Items.ROTTEN_FLESH;
            case "MINING" -> Items.COBBLESTONE;
            case "CRAFTING" -> Items.CRAFTING_TABLE;
            case "TRAVEL" -> Items.COMPASS;
            default -> Items.CHEST;
        };
        return new ItemStack(item);
    }

    private static void put(ActionContainer menu, int slot, Item item, String name, Runnable action) {
        put(menu, slot, new ItemStack(item), name, action);
    }

    private static void put(ActionContainer menu, int slot, ItemStack stack, String name, Runnable action) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        menu.setItem(slot, stack);
        menu.setAction(slot, action);
    }

    private static void open(ServerPlayer player, ActionContainer menu, String title) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, inventory, ignored) -> ChestMenu.threeRows(syncId, inventory, menu),
                Component.literal(title)));
        menu.arm();
    }

    private static final class ActionContainer extends SimpleContainer {
        private final ServerPlayer player;
        private final Runnable[] actions = new Runnable[27];
        private boolean armed;
        private boolean fired;

        private ActionContainer(ServerPlayer player) { super(27); this.player = player; }
        private void setAction(int slot, Runnable action) { actions[slot] = action; }
        private void arm() { armed = true; }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

        @Override public ItemStack removeItem(int slot, int amount) {
            if (armed && !fired && !getItem(slot).isEmpty()) fire(slot);
            return ItemStack.EMPTY;
        }

        @Override public ItemStack removeItemNoUpdate(int slot) {
            if (armed && !fired && !getItem(slot).isEmpty()) fire(slot);
            return ItemStack.EMPTY;
        }

        @Override public void setItem(int slot, ItemStack stack) {
            ItemStack before = getItem(slot).copy();
            super.setItem(slot, stack);
            if (armed && !fired && !before.isEmpty() && stack.isEmpty()) fire(slot);
        }

        private void fire(int slot) {
            fired = true;
            Runnable action = actions[slot];
            player.getServer().execute(() -> {
                player.closeContainer();
                if (action != null) action.run();
            });
        }
    }
}
