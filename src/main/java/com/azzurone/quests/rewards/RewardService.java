package com.azzurone.quests.rewards;
import com.azzurone.quests.quests.*;
import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
public final class RewardService {
    public void grant(ServerPlayer player, QuestInstance quest){
        JsonArray specs=JsonParser.parseString(quest.rewardJson).getAsJsonArray();
        grantSpecs(player, specs);
    }
    public void grantDaily(ServerPlayer player, String kind){
        JsonArray specs = new JsonArray();
        switch (kind) {
            case "oak" -> { addItem(specs, "minecraft:emerald", 8); addItem(specs, "minecraft:oak_log", 8); }
            case "wheat" -> { addItem(specs, "minecraft:bone", 12); addItem(specs, "minecraft:bread", 8); }
            case "zombie" -> { addItem(specs, "minecraft:redstone", 12); addItem(specs, "minecraft:emerald", 6); }
        }
        grantSpecs(player, specs);
    }
    private void addItem(JsonArray specs, String id, int amount) {
        JsonObject o = new JsonObject(); o.addProperty("kind", "item"); o.addProperty("value", id); o.addProperty("amount", amount); specs.add(o);
    }
    private void grantSpecs(ServerPlayer player, JsonArray specs) {
        for(JsonElement element:specs){JsonObject o=element.getAsJsonObject();String kind=o.get("kind").getAsString(),value=o.get("value").getAsString();int amount=o.get("amount").getAsInt();
            switch(kind){case "item"->{var holder=BuiltInRegistries.ITEM.get(Identifier.parse(value)).orElse(null);if(holder==null)continue;int left=amount;int maxStack=new ItemStack(holder).getMaxStackSize();while(left>0){int n=Math.min(left,maxStack);ItemStack stack=new ItemStack(holder,n);if (!player.getInventory().add(stack)) { player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Your inventory is full; some quest rewards could not be added.")); }left-=n;}}
                case "xp"->player.giveExperiencePoints(amount);
                case "command"->{String command=value.replace("{player}",player.getName().getString());player.level().getServer().getCommands().performPrefixedCommand(player.createCommandSourceStack(),command);}
                default->{}}
        }
    }
}
