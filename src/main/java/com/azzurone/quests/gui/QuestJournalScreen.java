package com.azzurone.quests.gui;
import com.azzurone.quests.network.QuestActionPayload;
import com.azzurone.quests.network.QuestClosePayload;
import com.google.gson.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import java.util.*;

public final class QuestJournalScreen extends Screen {
 private static final int GOLD=0xFFE7BD62, EDGE=0xFF80633A, TEXT=0xFFE9EDF2, MUTED=0xFF9DA8B5, BG=0xF0181E28, PANEL=0xFF202733, GREEN=0xFF83C98A, RED=0xFFE07862;
 private JsonObject data; private String tab,selectedId; private int page; private List<Hit> hits=List.of();
 public QuestJournalScreen(String json){this(json,"available","");}
 public QuestJournalScreen(String json,String tab,String selectedId){super(Component.literal("Azzurone's Quest Journal"));try{data=JsonParser.parseString(json).getAsJsonObject();}catch(Exception e){data=new JsonObject();}this.tab=tab==null?"available":tab;this.selectedId=selectedId==null?"":selectedId;}
 @Override protected void init(){buildHits();}
 public void updateData(String json){try{data=JsonParser.parseString(json).getAsJsonObject();buildHits();}catch(Exception ignored){}}
 private Box box(){int w=Math.min(760,Math.max(300,width-28)),h=Math.min(430,Math.max(210,height-24)),x=(width-w)/2,y=(height-h)/2,p=14,t=y+61,c=y+96,f=y+h-61,lw=Math.max(112,Math.min(250,(w-3*p)/3)),dx=x+p+lw+8,dw=w-(dx-x)-p,rh=h<280?27:34,step=rh+5,ly=c+27,bot=f-8,vis=Math.max(1,Math.min(8,(bot-ly-25)/step));return new Box(x,y,w,h,p,t,c,f,lw,dx,dw,ly,bot,rh,step,vis);}
 private void buildHits(){Box b=box();List<Hit> a=new ArrayList<>();String[] tabs={"available","active","completed","daily"};int tw=(b.w-2*b.p-15)/4;for(int i=0;i<4;i++){String t=tabs[i];a.add(new Hit(b.x+b.p+i*(tw+5),b.tabs,tw,25,cap(t),t.equals(tab)?GOLD:MUTED,()->openTab(t)));}
  if(tab.equals("daily")){if(!bool(data,"dailyAccepted")&&!bool(data,"dailyCompleted")){int w=(b.w-3*b.p-8)/2;a.add(action(b.x+b.p,b.footer,w,"Accept challenge",GREEN,"daily_accept",""));a.add(action(b.x+2*b.p+w+8,b.footer,w,"Reroll · 5 diamonds",GOLD,"daily_reroll",""));}}
  else{List<JsonObject> qs=quests(tab);int pages=Math.max(1,(qs.size()+b.visible-1)/b.visible);page=Math.max(0,Math.min(page,pages-1));for(int i=page*b.visible;i<Math.min((page+1)*b.visible,qs.size());i++){String id=str(qs.get(i),"id");int r=i-page*b.visible;a.add(new Hit(b.x+b.p+5,b.listY+r*b.step,b.listW-10,b.rowH,"",TEXT,()->{selectedId=id;buildHits();}));}
   if(pages>1){a.add(new Hit(b.x+b.p+5,b.bottom-22,30,18,"‹",TEXT,()->{page=Math.max(0,page-1);buildHits();}));a.add(new Hit(b.x+b.p+41,b.bottom-22,30,18,"›",TEXT,()->{page=Math.min(pages-1,page+1);buildHits();}));}
   JsonObject q=selected(qs);if(q!=null){String id=str(q,"id");int gap=7,n=tab.equals("available")?2:1,w=(b.dw-2*b.p-(n-1)*gap)/n;
    if(tab.equals("available")){a.add(action(b.dx+b.p,b.footer,w,"✓  Accept",GREEN,"accept",id));a.add(action(b.dx+b.p+w+gap,b.footer,w,"✕  Reject",RED,"reject",id));}
    else if(tab.equals("active")){if(bool(q,"building")&&!bool(q,"submitted")){a.add(action(b.dx+b.p,b.footer,w,"Submit build",GREEN,"submit",id));a.add(action(b.dx+b.p+w+gap,b.footer,w,"Abandon",RED,"abandon",id));}else a.add(action(b.dx+b.p,b.footer,b.dw-2*b.p,"Abandon quest",RED,"abandon",id));}
    else if(tab.equals("completed")&&!bool(q,"rewardClaimed"))a.add(action(b.dx+b.p,b.footer,b.dw-2*b.p,"Claim reward",GREEN,"claim",id));}
   if(tab.equals("available"))a.add(action(b.x+b.p,b.footer,Math.min(130,b.listW-2*b.p),"↻  Reroll offer",GOLD,"reroll",""));
  }a.add(new Hit(b.x+b.w-78,b.y+b.h-29,66,19,"Close",MUTED,this::onClose));hits=a;}
 private Hit action(int x,int y,int w,String label,int color,String act,String id){return new Hit(x,y,w,25,label,color,()->ClientPlayNetworking.send(new QuestActionPayload(act,id)));}
 private void openTab(String t){tab=t;selectedId="";page=0;buildHits();}
 @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick){if(event.button()==1)for(Hit h:hits)if(h.inside(event.x(),event.y())){h.run.run();return true;}return super.mouseClicked(event,doubleClick);}
 @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){Box b=box();buildHits();g.fill(0,0,width,height,0x55070A10);g.fill(b.x-3,b.y-3,b.x+b.w+3,b.y+b.h+3,0xFF090D13);g.fill(b.x,b.y,b.x+b.w,b.y+b.h,BG);border(g,b.x,b.y,b.w,b.h,EDGE);g.fill(b.x+7,b.y+7,b.x+b.w-7,b.y+9,GOLD);
  g.text(font,Component.literal("AZZURONE'S QUEST JOURNAL").withStyle(Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("azzurones_quests","quest")))),b.x+b.p,b.y+17,0xFFE9D6AD,true);g.text(font,"A chronicle of deeds, trials and discoveries",b.x+b.p,b.y+32,MUTED,false);g.fill(b.x+b.p,b.tabs-8,b.x+b.w-b.p,b.tabs-7,0xFF51452F);for(Hit h:hits)drawButton(g,h,mx,my);if(tab.equals("daily"))drawDaily(g,b);else drawPanels(g,b);g.fill(b.x+b.p,b.y+b.h-36,b.x+b.w-b.p,b.y+b.h-35,0xFF51452F);g.text(font,"SERVER-SAVED PROGRESS",b.x+b.p,b.y+b.h-26,0xFF7F8B99,false);super.extractRenderState(g,mx,my,delta);}
 private void drawPanels(GuiGraphicsExtractor g,Box b){int lx=b.x+b.p;panel(g,lx,b.content,b.listW,b.footer-b.content-8);panel(g,b.dx,b.content,b.dw,b.footer-b.content-8);List<JsonObject> qs=quests(tab);g.text(font,cap(tab)+" quests · "+qs.size(),lx+9,b.content+8,GOLD,true);
  for(int i=page*b.visible;i<Math.min((page+1)*b.visible,qs.size());i++){JsonObject q=qs.get(i);int r=i-page*b.visible,y=b.listY+r*b.step;boolean sel=q==selected(qs);g.fill(lx+5,y,lx+b.listW-5,y+b.rowH,sel?0xFF3B3428:0xFF252D38);border(g,lx+5,y,b.listW-10,b.rowH,sel?GOLD:0xFF48515D);String type=str(q,"type"),mark=switch(type.toUpperCase(Locale.ROOT)){case "CRAFTING"->"C";case "MINING"->"M";case "HUNTING"->"H";case "TRAVEL"->"T";case "BUILDING"->"B";default->"◆";};g.fill(lx+13,y+7,lx+29,y+23,0xFF3B3428);border(g,lx+13,y+7,16,16,EDGE);g.text(font,mark,lx+18,y+11,GOLD,true);g.text(font,fit(str(q,"title"),b.listW-48),lx+35,y+6,sel?0xFFFFD77D:TEXT,true);g.text(font,fit(pretty(str(q,"difficulty"))+" · "+pretty(type),b.listW-48),lx+35,y+19,MUTED,false);}
  if(qs.isEmpty())g.text(font,"No quests in this chapter yet.",lx+10,b.listY+12,MUTED,false);int pages=Math.max(1,(qs.size()+b.visible-1)/b.visible);if(pages>1)g.text(font,(page+1)+" / "+pages,lx+80,b.bottom-18,MUTED,false);JsonObject q=selected(qs);if(q==null){g.text(font,"Choose a quest to inspect its details.",b.dx+b.p,b.content+18,MUTED,false);return;}
  int x=b.dx+b.p,right=b.dx+b.dw-b.p,y=b.content+13;g.text(font,fit(str(q,"title"),b.dw-2*b.p),x,y,GOLD,true);y+=18;badge(g,x,y,pretty(str(q,"difficulty")),0xFF344B37,GREEN);badge(g,x+font.width(pretty(str(q,"difficulty")))+22,y,pretty(str(q,"type")),0xFF403729,0xFFE4C17A);g.fill(x,y+18,right,y+19,0xFF655336);y+=29;
  // The lower status area is reserved first. The description and rewards may use
  // only the space above it, so variable-length quest text can never collide.
  int panelBottom=b.footer-8;
  int panelHeight=panelBottom-b.content;
  boolean compact=panelBottom-y<60;
  if(compact){
   // On short scaled GUI heights, keep badges and status in separate rows.
   int progressY=y+4,timeY=panelBottom-13;
   if(bool(q,"building"))g.text(font,bool(q,"submitted")?"Awaiting moderator review":"Build submission required",x,progressY,GOLD,false);
   else{int p=integer(q,"progress"),req=Math.max(1,integer(q,"required"));g.text(font,"PROGRESS",x,progressY,TEXT,true);String progressValue=p+" / "+req;g.text(font,progressValue,right-font.width(progressValue),progressY,GOLD,true);}
   long left=Math.max(0,longVal(q,"remaining"));g.text(font,"◷  TIME LEFT  "+(left/3600000)+"h "+((left/60000)%60)+"m",x,timeY,MUTED,false);
   if(bool(q,"rewardClaimed"))g.text(font,"REWARD CLAIMED",right-font.width("REWARD CLAIMED"),timeY,GREEN,true);
   return;
  }
  int timeY=panelBottom-13,barY=panelBottom-27,progressY=panelBottom-44;
  int contentLimit=progressY-8;
  int descSpace=Math.max(0,contentLimit-y);
  int descLimit=Math.min(2,descSpace/10);
  int descLines=descLimit>0?wrapped(g,str(q,"description"),x,y,right-x,10,TEXT,descLimit):0;
  y+=descLines*10+6;
  if(y+10<=contentLimit){
   g.text(font,"REWARDS",x,y,GOLD,true);g.fill(x+58,y+5,right,y+6,0xFF655336);y+=12;
   if(y+22<=contentLimit)drawRewardStrip(g,q,x,y,right-x);
  }
  if(bool(q,"building")){g.text(font,bool(q,"submitted")?"Awaiting moderator review":"Build submission required",x,progressY,GOLD,false);}
  else{int p=integer(q,"progress"),req=Math.max(1,integer(q,"required")),w=right-x;g.text(font,"PROGRESS",x,progressY,TEXT,true);String progressValue=p+" / "+req;g.text(font,progressValue,right-font.width(progressValue),progressY,GOLD,true);g.fill(x,barY,right,barY+7,0xFF10151C);int f=(int)(Math.max(0,Math.min(1d,(double)p/req))*w);if(f>0)g.fill(x,barY,x+f,barY+7,GOLD);border(g,x,barY,w,7,0xFF59616B);}
  long left=Math.max(0,longVal(q,"remaining"));g.text(font,"◷  TIME LEFT  "+(left/3600000)+"h "+((left/60000)%60)+"m",x,timeY,MUTED,false);if(bool(q,"rewardClaimed"))g.text(font,"REWARD CLAIMED",right-font.width("REWARD CLAIMED"),timeY,GREEN,true);}
 private void drawDaily(GuiGraphicsExtractor g,Box b){panel(g,b.x+b.p,b.content,b.w-2*b.p,b.footer-b.content-8);JsonObject q=obj(data,"daily");int x=b.x+b.p+14,y=b.content+16;g.text(font,"DAILY CHALLENGE",x,y,GOLD,true);y+=25;g.text(font,fit(str(q,"title"),b.w-2*b.p-28),x,y,TEXT,true);y+=20;badge(g,x,y,"DAILY",0xFF403729,GOLD);badge(g,x+55,y,pretty(str(q,"type")),0xFF303D4A,0xFFB9C8D8);y+=27;wrapped(g,str(q,"description"),x,y,b.w-2*b.p-28,12,TEXT,4);y+=58;y=drawRewards(g,q,x,y,b.w-2*b.p-28);g.text(font,"Completed challenges: "+integer(data,"dailyLevel"),x,y+16,MUTED,false);g.text(font,"STATUS  "+(bool(data,"dailyCompleted")?"COMPLETE":bool(data,"dailyAccepted")?"IN PROGRESS":"AVAILABLE"),x,y+32,GOLD,true);}
 private void drawRewardStrip(GuiGraphicsExtractor g,JsonObject q,int x,int y,int max){
  List<String> items=new ArrayList<>();
  try{JsonArray a=JsonParser.parseString(str(q,"reward")).getAsJsonArray();for(JsonElement e:a){if(!e.isJsonObject())continue;JsonObject r=e.getAsJsonObject();String k=str(r,"kind"),v=str(r,"value");int n=integer(r,"amount");if(k.equalsIgnoreCase("xp"))items.add("✦  "+n+" XP");else if(k.equalsIgnoreCase("item"))items.add(n+" × "+itemName(v));else if(!k.isBlank())items.add(pretty(k)+" × "+n);}}catch(Exception ignored){}
  if(items.isEmpty())items.add("No reward specified");
  int cx=x,shown=0;
  for(int i=0;i<items.size();i++){
   String label=items.get(i);int remaining=items.size()-i;
   String display=remaining>1&&font.width(label)+22>max-(cx-x)?fit(label,max-(cx-x)-22):label;
   int w=Math.min(max,Math.max(72,font.width(display)+22));
   if(cx+w>x+max){String more="+"+remaining+" more";int mw=Math.min(max,Math.max(48,font.width(more)+14));if(cx+mw<=x+max){g.fill(cx,y,cx+mw,y+21,0xFF292F39);border(g,cx,y,mw,21,EDGE);g.text(font,more,cx+7,y+6,MUTED,false);}break;}
   g.fill(cx,y,cx+w,y+21,0xFF292F39);border(g,cx,y,w,21,EDGE);g.text(font,fit(display,w-12),cx+7,y+6,0xFFFFD77D,false);cx+=w+6;shown++;
  }
 }
 private int drawRewards(GuiGraphicsExtractor g,JsonObject q,int x,int y,int max){List<String> items=new ArrayList<>();try{JsonArray a=JsonParser.parseString(str(q,"reward")).getAsJsonArray();for(JsonElement e:a){if(!e.isJsonObject())continue;JsonObject r=e.getAsJsonObject();String k=str(r,"kind"),v=str(r,"value");int n=integer(r,"amount");if(k.equalsIgnoreCase("xp"))items.add("✦  "+n+" XP");else if(k.equalsIgnoreCase("item"))items.add(n+" × "+itemName(v));else if(!k.isBlank())items.add(pretty(k)+" × "+n);}}catch(Exception ignored){}if(items.isEmpty())items.add("No reward specified");int cx=x;for(String s:items){int w=Math.min(max,Math.max(86,font.width(s)+22));if(cx+w>x+max){cx=x;y+=25;}g.fill(cx,y,cx+w,y+21,0xFF292F39);border(g,cx,y,w,21,EDGE);g.text(font,fit(s,w-12),cx+7,y+6,0xFFFFD77D,false);cx+=w+6;}return y+25;}
 private void drawButton(GuiGraphicsExtractor g,Hit h,int mx,int my){boolean hover=h.inside(mx,my);g.fill(h.x,h.y,h.x+h.w,h.y+h.h,0xFF090D13);g.fill(h.x+1,h.y+1,h.x+h.w-1,h.y+h.h-1,hover?0xFF46515F:0xFF303946);border(g,h.x,h.y,h.w,h.h,hover?GOLD:0xFF66717D);if(!h.label.isEmpty()){String s=fit(h.label,h.w-10);g.text(font,s,h.x+(h.w-font.width(s))/2,h.y+(h.h-8)/2,hover?0xFFFFE2A0:h.tint,true);}}
 private void badge(GuiGraphicsExtractor g,int x,int y,String s,int bg,int fg){int w=font.width(s)+14;g.fill(x,y,x+w,y+15,bg);border(g,x,y,w,15,EDGE);g.text(font,s,x+7,y+4,fg,true);}
 private int wrapped(GuiGraphicsExtractor g,String s,int x,int y,int max,int step,int color,int limit){if(s.isBlank())return 0;StringBuilder line=new StringBuilder();int rows=0;for(String word:s.split("\\s+")){String c=line.isEmpty()?word:line+" "+word;if(font.width(c)>max&&!line.isEmpty()){g.text(font,line.toString(),x,y+rows++*step,color,false);line.setLength(0);if(rows>=limit)return rows;line.append(word);}else{if(!line.isEmpty())line.append(' ');line.append(word);}}if(!line.isEmpty()&&rows<limit)g.text(font,fit(line.toString(),max),x,y+rows++*step,color,false);return rows;}
 private String fit(String s,int max){if(s==null||s.isEmpty()||max<=0)return "";if(font.width(s)<=max)return s;while(!s.isEmpty()&&font.width(s+"…")>max)s=s.substring(0,s.length()-1);return s.isEmpty()?"":s+"…";}
 private static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h){g.fill(x,y,x+w,y+h,PANEL);border(g,x,y,w,h,EDGE);g.fill(x+5,y+5,x+w-5,y+6,0xFF343D49);}
 private static void border(GuiGraphicsExtractor g,int x,int y,int w,int h,int c){g.fill(x,y,x+w,y+1,c);g.fill(x,y+h-1,x+w,y+h,c);g.fill(x,y,x+1,y+h,c);g.fill(x+w-1,y,x+w,y+h,c);}
 private List<JsonObject> quests(String k){List<JsonObject> a=new ArrayList<>();if(data.has(k)&&data.get(k).isJsonArray())for(JsonElement e:data.getAsJsonArray(k))if(e.isJsonObject())a.add(e.getAsJsonObject());return a;}
 private JsonObject selected(List<JsonObject> a){if(a.isEmpty())return null;for(JsonObject q:a)if(!selectedId.isEmpty()&&selectedId.equals(str(q,"id")))return q;return a.get(Math.min(page*box().visible,a.size()-1));}
 private static JsonObject obj(JsonObject o,String k){return o.has(k)&&o.get(k).isJsonObject()?o.getAsJsonObject(k):new JsonObject();}
 private static String str(JsonObject o,String k){try{return o.has(k)&&!o.get(k).isJsonNull()?o.get(k).getAsString():"";}catch(Exception e){return "";}}
 private static int integer(JsonObject o,String k){try{return o.has(k)?o.get(k).getAsInt():0;}catch(Exception e){return 0;}}
 private static long longVal(JsonObject o,String k){try{return o.has(k)?o.get(k).getAsLong():0;}catch(Exception e){return 0;}}
 private static boolean bool(JsonObject o,String k){try{return o.has(k)&&o.get(k).getAsBoolean();}catch(Exception e){return false;}}
 private static String cap(String s){return s.isEmpty()?s:s.substring(0,1).toUpperCase(Locale.ROOT)+s.substring(1);}
 private static String pretty(String s){if(s==null||s.isBlank())return "General";String t=s.toLowerCase(Locale.ROOT);return t.substring(0,1).toUpperCase(Locale.ROOT)+t.substring(1);}
 private static String itemName(String id){String p=id.contains(":")?id.substring(id.indexOf(':')+1):id;StringBuilder b=new StringBuilder();for(String w:p.replace('_',' ').split(" ")){if(b.length()>0)b.append(' ');b.append(w.substring(0,1).toUpperCase(Locale.ROOT)).append(w.substring(1));}return b.toString();}
 @Override public void onClose(){if(minecraft.getConnection()!=null&&ClientPlayNetworking.canSend(QuestClosePayload.TYPE))ClientPlayNetworking.send(new QuestClosePayload());minecraft.gui.setScreen(null);}
 @Override public boolean isPauseScreen(){return false;}
 private record Hit(int x,int y,int w,int h,String label,int tint,Runnable run){boolean inside(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
 private record Box(int x,int y,int w,int h,int p,int tabs,int content,int footer,int listW,int dx,int dw,int listY,int bottom,int rowH,int step,int visible){}
}