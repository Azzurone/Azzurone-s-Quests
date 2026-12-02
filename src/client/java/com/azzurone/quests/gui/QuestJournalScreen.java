package com.azzurone.quests.gui;

import com.azzurone.quests.network.QuestActionPayload;
import com.azzurone.quests.network.QuestClosePayload;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public final class QuestJournalScreen extends Screen {
    private JsonObject data;
    private String tab;
    private String selectedId;
    private int page;

    public QuestJournalScreen(String json) { this(json, "available", ""); }

    public QuestJournalScreen(String json, String tab, String selectedId) {
        super(Component.literal("Azzurone's Quest Journal"));
        JsonObject parsed;
        try { parsed = JsonParser.parseString(json).getAsJsonObject(); }
        catch (Exception ignored) { parsed = new JsonObject(); }
        this.data = parsed;
        this.tab = tab == null ? "available" : tab;
        this.selectedId = selectedId == null ? "" : selectedId;
    }

    @Override protected void init() {
        int total = Math.min(640, this.width - 16);
        int left = (this.width - total) / 2;
        int tabWidth = Math.max(48, (total - 12) / 4);
        String[] tabs = {"available", "active", "completed", "daily"};
        for (int i = 0; i < tabs.length; i++) {
            String target = tabs[i];
            addRenderableWidget(Button.builder(Component.literal(cap(target)), b -> openTab(target))
                    .bounds(left + i * (tabWidth + 3), 42, tabWidth, 20).build());
        }

        if (tab.equals("daily")) {
            JsonObject daily = object(data, "daily");
            boolean accepted = bool(data, "dailyAccepted");
            boolean completed = bool(data, "dailyCompleted");
            if (!accepted && !completed) {
                addActionButton("Accept challenge", "daily_accept", "", left + 8, this.height - 48, 116);
                addActionButton("Reroll (5 diamonds)", "daily_reroll", "", left + 132, this.height - 48, 142);
            }
        } else {
            List<JsonObject> quests = questList(tab);
            int leftWidth = Math.min(220, Math.max(104, total / 3));
            int listX = left + 8;
            int listY = 76;
            int visible = Math.max(1, Math.min(7, (this.height - 190) / 24));
            int pages = Math.max(1, (quests.size() + visible - 1) / visible);
            page = Math.max(0, Math.min(page, pages - 1));
            int start = page * visible;
            for (int i = start; i < Math.min(start + visible, quests.size()); i++) {
                JsonObject quest = quests.get(i);
                String id = string(quest, "id");
                String title = string(quest, "title");
                String label = fitText(title, Math.max(40, leftWidth - 28));
                addRenderableWidget(Button.builder(Component.literal(label), b -> openQuest(id))
                        .bounds(listX, listY + (i - start) * 24, leftWidth - 16, 20).build());
            }

            if (quests.size() > visible) {
                int navY = Math.min(this.height - 76, listY + visible * 24 + 4);
                addRenderableWidget(Button.builder(Component.literal("<"), b -> { page = Math.max(0, page - 1); rebuildWidgets(); })
                        .bounds(listX, navY, 28, 18).build());
                addRenderableWidget(Button.builder(Component.literal(">"), b -> { page = Math.min(pages - 1, page + 1); rebuildWidgets(); })
                        .bounds(listX + 32, navY, 28, 18).build());
            }
            JsonObject selected = selectedQuest(quests);
            if (selected != null) {
                int actionX = left + leftWidth + 18;
                int actionWidth = Math.max(78, Math.min(142, total - leftWidth - 34));
                int actionY = this.height - 48;
                switch (tab) {
                    case "available" -> {
                        int half = Math.max(60, Math.min(142, (total - leftWidth - 40) / 2));
                        addActionButton("Accept", "accept", string(selected, "id"), actionX, actionY, half);
                        addActionButton("Reject", "reject", string(selected, "id"), actionX + half + 6, actionY, half);
                    }
                    case "active" -> {
                        addActionButton("Abandon", "abandon", string(selected, "id"), actionX, actionY, 92);
                        if (bool(selected, "building") && !bool(selected, "submitted"))
                            addActionButton("Submit build", "submit", string(selected, "id"), actionX + 98, actionY,
                                    Math.max(64, Math.min(142, total - leftWidth - 124)));
                    }
                    case "completed" -> {
                        if (!bool(selected, "rewardClaimed"))
                            addActionButton("Claim reward", "claim", string(selected, "id"), actionX, actionY, actionWidth);
                    }
                }
            }
            if (tab.equals("available"))
                addActionButton("Reroll offer", "reroll", "", left + 8, this.height - 48, 100);
        }
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(this.width - 76, this.height - 26, 68, 20).build());
    }

    public void updateData(String json) {
        try { this.data = JsonParser.parseString(json).getAsJsonObject(); }
        catch (Exception ignored) { return; }
        rebuildWidgets();
    }

    private void addActionButton(String label, String action, String id, int x, int y, int width) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> send(action, id))
                .bounds(x, y, width, 20).build());
    }

    private void openTab(String next) {
        this.tab = next;
        this.selectedId = "";
        this.page = 0;
        rebuildWidgets();
    }

    private void openQuest(String id) {
        this.selectedId = id;
        rebuildWidgets();
    }

    private void send(String action, String id) {
        ClientPlayNetworking.send(new QuestActionPayload(action, id));
    }

    private List<JsonObject> questList(String kind) {
        List<JsonObject> result = new ArrayList<>();
        if (!data.has(kind) || !data.get(kind).isJsonArray()) return result;
        JsonArray array = data.getAsJsonArray(kind);
        for (int i = 0; i < array.size(); i++)
            if (array.get(i).isJsonObject()) result.add(array.get(i).getAsJsonObject());
        return result;
    }

    private JsonObject selectedQuest(List<JsonObject> quests) {
        if (quests.isEmpty()) return null;
        if (!selectedId.isEmpty())
            for (JsonObject quest : quests)
                if (selectedId.equals(string(quest, "id"))) return quest;
        return quests.get(0);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int total = Math.min(640, this.width - 16);
        int x = (this.width - total) / 2;
        graphics.fill(x, 12, x + total, this.height - 8, 0xEE171B24);
        graphics.fill(x + 2, 14, x + total - 2, this.height - 10, 0xFF252B35);
        graphics.fill(x + 6, 17, x + total - 6, 19, 0xFFC49A52);
        graphics.text(this.font, Component.literal("AZZURONE'S QUEST JOURNAL").withStyle(Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("azzurones_quests", "quest")))), x + 10, 25, 0xFFE7D3A5, true);
        graphics.text(this.font, "A chronicle of deeds, trials and discoveries", x + 10, 33, 0xFF9DA8B5, false);

        if (tab.equals("daily")) {
            JsonObject q = object(data, "daily");
            panel(graphics, x + 8, 72, total - 16, this.height - 128);
            graphics.text(this.font, "DAILY CHALLENGE", x + 18, 84, 0xFFE7D3A5, true);
            drawQuestDetails(graphics, q, x + 18, 104, total - 40);
            graphics.text(this.font, "Completed challenges: " + integer(data, "dailyLevel"), x + 18,
                    this.height - 66, 0xFFB9C3CE, false);
            graphics.text(this.font, bool(data, "dailyCompleted") ? "STATUS: COMPLETE"
                    : bool(data, "dailyAccepted") ? "STATUS: IN PROGRESS" : "STATUS: AVAILABLE",
                    x + 18, this.height - 82, 0xFFC49A52, true);
        } else {
            List<JsonObject> quests = questList(tab);
            int leftWidth = Math.min(220, Math.max(104, total / 3));
            panel(graphics, x + 8, 72, leftWidth - 16, this.height - 128);
            graphics.text(this.font, cap(tab) + " (" + quests.size() + ")", x + 14, 63, 0xFFE7D3A5, true);
            int detailX = x + leftWidth + 10;
            int detailWidth = total - leftWidth - 18;
            panel(graphics, detailX, 72, detailWidth, this.height - 128);
            JsonObject selected = selectedQuest(quests);
            if (selected == null) {
                graphics.text(this.font, "No quests in this chapter.", detailX + 12, 90, 0xFFB9C3CE, false);
            } else {
                graphics.text(this.font, fitText(string(selected, "title"), detailWidth - 24), detailX + 12, 86, 0xFFE7D3A5, true);
                drawQuestDetails(graphics, selected, detailX + 12, 112, detailWidth - 24);
            }
        }
        graphics.fill(x + 8, this.height - 34, x + total - 8, this.height - 33, 0xFF8E7448);
        graphics.text(this.font, "SERVER-SAVED PROGRESS", x + 10, this.height - 24, 0xFF8995A3, false);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    private void drawQuestDetails(GuiGraphicsExtractor g, JsonObject q, int x, int y, int maxWidth) {
        if (q == null || q.size() == 0) return;
        g.text(this.font, string(q, "difficulty") + " • " + string(q, "type"), x, y, 0xFFB8C5D2, false);
        int safeWidth = Math.max(40, maxWidth);
        drawWrapped(g, string(q, "description"), x, y + 18, safeWidth, 10, 0xFFE0E4E8);
        int progress = integer(q, "progress");
        int required = Math.max(1, integer(q, "required"));
        int barY = y + 66;
        if (bool(q, "building")) {
            String status = bool(q, "submitted") ? "Awaiting moderator review" : "Requires a build submission";
            g.text(this.font, status, x, barY, 0xFFC49A52, false);
        } else {
            g.text(this.font, "Progress: " + progress + " / " + required, x, barY, 0xFFB9C3CE, false);
            int barWidth = Math.max(40, safeWidth);
            g.fill(x, barY + 14, x + barWidth, barY + 20, 0xFF11151B);
            int fill = (int) (Math.max(0, Math.min(1.0, (double) progress / required)) * barWidth);
            g.fill(x, barY + 14, x + fill, barY + 20, 0xFFC49A52);
        }
        long remaining = Math.max(0, q.has("remaining") ? q.get("remaining").getAsLong() : 0);
        g.text(this.font, "Time left: " + (remaining / 3_600_000L) + "h " + ((remaining / 60_000L) % 60) + "m",
                x, barY + 30, 0xFF9DA8B5, false);
        String reward = fitText(string(q, "reward"), safeWidth - this.font.width("Reward: "));
        g.text(this.font, "Reward: " + reward, x, barY + 44, 0xFFB9C3CE, false);
        if (bool(q, "rewardClaimed"))
            g.text(this.font, "REWARD CLAIMED", x, barY + 58, 0xFF8FC69A, true);
    }

    private String fitText(String value, int maxWidth) {
        if (value == null || value.isEmpty() || maxWidth <= 0) return "";
        if (this.font.width(value) <= maxWidth) return value;
        String suffix = "…";
        String result = value;
        while (!result.isEmpty() && this.font.width(result + suffix) > maxWidth)
            result = result.substring(0, result.length() - 1);
        return result.isEmpty() ? "" : result + suffix;
    }

    private void drawWrapped(GuiGraphicsExtractor g, String text, int x, int y, int maxWidth, int lineHeight, int color) {
        if (text == null || text.isBlank()) return;
        StringBuilder line = new StringBuilder();
        int row = 0;
        for (String rawWord : text.split("\\s+")) {
            String word = fitText(rawWord, maxWidth);
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (this.font.width(candidate) > maxWidth && !line.isEmpty()) {
                g.text(this.font, line.toString(), x, y + row++ * lineHeight, color, false);
                line.setLength(0);
                line.append(word);
                if (row >= 4) break;
            } else {
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
        }
        if (!line.isEmpty() && row < 4) g.text(this.font, line.toString(), x, y + row * lineHeight, color, false);
    }

    private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF171D26);
        g.fill(x, y, x + w, y + 1, 0xFF806A45);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF806A45);
        g.fill(x, y, x + 1, y + h, 0xFF806A45);
        g.fill(x + w - 1, y, x + w, y + h, 0xFF806A45);
    }

    private static JsonObject object(JsonObject source, String key) {
        return source.has(key) && source.get(key).isJsonObject() ? source.getAsJsonObject(key) : new JsonObject();
    }
    private static String string(JsonObject source, String key) {
        return source.has(key) && !source.get(key).isJsonNull() ? source.get(key).getAsString() : "";
    }
    private static int integer(JsonObject source, String key) {
        try { return source.has(key) ? source.get(key).getAsInt() : 0; }
        catch (Exception ignored) { return 0; }
    }
    private static boolean bool(JsonObject source, String key) {
        try { return source.has(key) && source.get(key).getAsBoolean(); }
        catch (Exception ignored) { return false; }
    }
    private static String cap(String value) {
        return value.isEmpty() ? value : value.substring(0, 1).toUpperCase() + value.substring(1);
    }
    @Override public void onClose() {
        if (this.minecraft.getConnection() != null && ClientPlayNetworking.canSend(QuestClosePayload.TYPE))
            ClientPlayNetworking.send(new QuestClosePayload());
        this.minecraft.gui.setScreen(null);
    }
    @Override public boolean isPauseScreen() { return false; }
}
