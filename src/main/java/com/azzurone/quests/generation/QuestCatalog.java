package com.azzurone.quests.generation;
import com.azzurone.quests.config.QuestConfig;
import com.azzurone.quests.quests.*;
import java.util.*;
public final class QuestCatalog {
    private final List<QuestDefinition> pool=new ArrayList<>();
    private final QuestConfig config;
    public QuestCatalog(QuestConfig c){ this.config=c;
        add(c.collectionEnabled,"oak_logs","Timber Run","Collect {n} oak logs.",QuestType.COLLECTION,"minecraft:oak_log",new int[]{32,64,96,160},3);
        add(c.collectionEnabled,"spruce_logs","Northern Timber","Collect {n} spruce logs.",QuestType.COLLECTION,"minecraft:spruce_log",new int[]{32,64,96,160},2);
        add(c.collectionEnabled,"cobblestone","Stone Stockpile","Collect {n} cobblestone.",QuestType.COLLECTION,"minecraft:cobblestone",new int[]{64,128,256,512},3);
        add(c.collectionEnabled,"iron","Iron Reserves","Collect {n} iron ingots.",QuestType.COLLECTION,"minecraft:iron_ingot",new int[]{16,32,48,64},3);
        add(c.collectionEnabled,"gold","Golden Supply","Collect {n} gold ingots.",QuestType.COLLECTION,"minecraft:gold_ingot",new int[]{8,16,32,48},2);
        add(c.collectionEnabled,"diamonds","A Rare Find","Collect {n} diamonds.",QuestType.COLLECTION,"minecraft:diamond",new int[]{2,4,8,12},1);
        add(c.collectionEnabled,"wheat","Harvest Season","Collect {n} wheat.",QuestType.COLLECTION,"minecraft:wheat",new int[]{24,48,96,160},3);
        add(c.collectionEnabled,"bread","Food for the Road","Collect {n} bread.",QuestType.COLLECTION,"minecraft:bread",new int[]{16,32,48,64},2);
        add(c.collectionEnabled,"leather","Leatherworker's Order","Collect {n} leather.",QuestType.COLLECTION,"minecraft:leather",new int[]{8,16,24,40},2);
        add(c.collectionEnabled,"ender_pearls","Ender Relics","Collect {n} ender pearls.",QuestType.COLLECTION,"minecraft:ender_pearl",new int[]{4,8,12,16},1);
        add(c.huntingEnabled,"zombies","Night Watch","Defeat {n} zombies.",QuestType.HUNTING,"minecraft:zombie",new int[]{5,10,20,35},3);
        add(c.huntingEnabled,"skeletons","Bone Collector","Defeat {n} skeletons.",QuestType.HUNTING,"minecraft:skeleton",new int[]{4,8,16,28},3);
        add(c.huntingEnabled,"creepers","Creeper Control","Defeat {n} creepers.",QuestType.HUNTING,"minecraft:creeper",new int[]{3,6,12,20},2);
        add(c.huntingEnabled,"spiders","Web Clearer","Defeat {n} spiders.",QuestType.HUNTING,"minecraft:spider",new int[]{5,10,18,30},2);
        add(c.huntingEnabled,"endermen","Ender Pursuit","Defeat {n} endermen.",QuestType.HUNTING,"minecraft:enderman",new int[]{1,2,4,7},1);
        add(c.miningEnabled,"coal_ore","Coal Contract","Mine {n} coal ore blocks.",QuestType.MINING,"minecraft:coal_ore",new int[]{12,24,48,80},3);
        add(c.miningEnabled,"iron_ore","Deep Prospecting","Mine {n} iron ore blocks.",QuestType.MINING,"minecraft:iron_ore",new int[]{8,16,32,48},3);
        add(c.miningEnabled,"copper_ore","Copper Rush","Mine {n} copper ore blocks.",QuestType.MINING,"minecraft:copper_ore",new int[]{12,24,48,80},2);
        add(c.miningEnabled,"diamond_ore","Diamond Prospector","Mine {n} diamond ore blocks.",QuestType.MINING,"minecraft:diamond_ore",new int[]{1,2,4,6},1);
        add(c.craftingEnabled,"torch","Light the Way","Craft {n} torches.",QuestType.CRAFTING,"minecraft:torch",new int[]{32,64,96,128},3);
        add(c.craftingEnabled,"bookshelf","A Place for Knowledge","Craft {n} bookshelves.",QuestType.CRAFTING,"minecraft:bookshelf",new int[]{2,4,8,12},2);
        add(c.craftingEnabled,"bread_craft","Baker's Batch","Craft {n} bread.",QuestType.CRAFTING,"minecraft:bread",new int[]{12,24,48,64},2);
        add(c.travelEnabled,"travel_1000","Far from Home","Travel {n} blocks on foot.",QuestType.TRAVEL,"distance",new int[]{500,1000,2500,5000},2);
        addBuilding(c.buildingEnabled,"starter_hut","Starter Hut","Build a furnished starter hut. Submit it for moderator approval.",QuestDifficulty.EASY,2);
        addBuilding(c.buildingEnabled,"farmhouse","Farmhouse","Build a farmhouse with a working crop area. Submit it for moderator approval.",QuestDifficulty.MEDIUM,2);
        addBuilding(c.buildingEnabled,"medieval_house","Medieval House","Build a detailed medieval-style house. Submit it for moderator approval.",QuestDifficulty.HARD,2);
        addBuilding(c.buildingEnabled,"mansion","Mansion","Build a large mansion with interior furnishing. Submit it for moderator approval.",QuestDifficulty.LEGENDARY,1);
        addBuilding(c.buildingEnabled,"castle","Castle or Town Hall","Build a landmark castle or town hall. Submit it for moderator approval.",QuestDifficulty.LEGENDARY,1);
    }
    private void add(boolean enabled,String key,String title,String desc,QuestType type,String target,int[] amounts,int weight){if(!enabled)return;for(QuestDifficulty d:QuestDifficulty.values()){int i=d.ordinal();pool.add(new QuestDefinition(key+"_"+d.name().toLowerCase(),title,desc,type,d,target,amounts[i],rewards(d),false,weight));}}
    private void addBuilding(boolean enabled,String key,String title,String desc,QuestDifficulty difficulty,int weight){
        if(!enabled)return;
        int emeralds; String item; int amount;
        switch(key){
            case "starter_hut" -> {emeralds=6;item="minecraft:oak_log";amount=16;}
            case "farmhouse" -> {emeralds=12;item="minecraft:bone";amount=12;}
            case "medieval_house" -> {emeralds=20;item="minecraft:redstone";amount=16;}
            case "mansion" -> {emeralds=28;item="minecraft:redstone";amount=24;}
            default -> {emeralds=40;item="minecraft:redstone";amount=32;}
        }
        List<QuestDefinition.RewardSpec> buildingRewards=List.of(
            new QuestDefinition.RewardSpec("item","minecraft:emerald",emeralds),
            new QuestDefinition.RewardSpec("item",item,amount),
            new QuestDefinition.RewardSpec("xp","",Math.max(0,config.rewardsXp.getOrDefault(difficulty.name(),0)))
        );
        pool.add(new QuestDefinition(key,title,desc,QuestType.BUILDING,difficulty,"admin_review",1,buildingRewards,true,weight));
    }
    private List<QuestDefinition.RewardSpec> rewards(QuestDifficulty d){String key=d.name();return List.of(new QuestDefinition.RewardSpec("xp","",Math.max(0,config.rewardsXp.getOrDefault(key,0))));}
    public List<QuestDefinition> all(){return Collections.unmodifiableList(pool);}
    public List<QuestDefinition> dailyPool(){
        List<QuestDefinition> result=new ArrayList<>();
        result.add(new QuestDefinition("daily_oak","Timber Delivery","Collect {n} oak logs.",QuestType.COLLECTION,QuestDifficulty.EASY,"minecraft:oak_log",32,rewards(QuestDifficulty.EASY),false,1));
        result.add(new QuestDefinition("daily_wheat","Harvest Request","Collect {n} wheat.",QuestType.COLLECTION,QuestDifficulty.EASY,"minecraft:wheat",24,rewards(QuestDifficulty.EASY),false,1));
        result.add(new QuestDefinition("daily_zombies","Night Patrol","Defeat {n} zombies.",QuestType.HUNTING,QuestDifficulty.EASY,"minecraft:zombie",8,rewards(QuestDifficulty.EASY),false,1));
        return result;
    }
}
