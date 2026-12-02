package com.azzurone.quests.storage;
import com.azzurone.quests.quests.PlayerQuestData;
import com.google.gson.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
public final class QuestStorage {
    private final Path file; private final Gson gson=new GsonBuilder().setPrettyPrinting().create();
    private final Map<UUID,PlayerQuestData> players=new HashMap<>();
    public QuestStorage(Path file){this.file=file;}
    public void load() throws IOException { if(!Files.exists(file))return; JsonObject root=JsonParser.parseString(Files.readString(file)).getAsJsonObject(); for(var e:root.entrySet())players.put(UUID.fromString(e.getKey()),gson.fromJson(e.getValue(),PlayerQuestData.class)); }
    public void save() throws IOException {Files.createDirectories(file.getParent());JsonObject root=new JsonObject();players.forEach((id,d)->root.add(id.toString(),gson.toJsonTree(d)));Path tmp=file.resolveSibling(file.getFileName()+".tmp");Files.writeString(tmp,gson.toJson(root));try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}}
    public PlayerQuestData get(UUID id){return players.computeIfAbsent(id,k->new PlayerQuestData());}
    public int playerCount(){return players.size();}
}
