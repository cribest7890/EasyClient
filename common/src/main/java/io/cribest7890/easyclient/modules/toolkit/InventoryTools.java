package io.cribest7890.easyclient.modules.toolkit;

import io.cribest7890.easyclient.api.EasyModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.*;
import static io.cribest7890.easyclient.api.ModuleCategory.INVENTORY;
import static io.cribest7890.easyclient.modules.toolkit.ActionTool.*;

final class InventoryTools {
    private static ActionTool tool(String id,String name,String help,Consumer<Minecraft> run){return new ActionTool(id,name,help,INVENTORY,run);}
    private static void cycle(Minecraft mc, Predicate<ItemStack> match){var inv=mc.player.getInventory();for(int i=1;i<=9;i++){int slot=(inv.getSelectedSlot()+i)%9;if(match.test(inv.getItem(slot))){inv.setSelectedSlot(slot);return;}}say(mc,"No matching hotbar slot.");}
    private static Map<String,Integer> tally(Minecraft mc,boolean blocks){Map<String,Integer> counts=new TreeMap<>();for(int i=0;i<36;i++){var s=mc.player.getInventory().getItem(i);if(!s.isEmpty() && (!blocks || s.getItem() instanceof BlockItem))counts.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),Integer::sum);}return counts;}
    static List<EasyModule> create(){return List.of(
        tool("stackcensus","Stack Census","Count exact matches for the held stack across 36 slots",mc->{var held=mc.player.getMainHandItem();if(held.isEmpty()){say(mc,"Hold an item first.");return;}int n=0;for(int i=0;i<36;i++){var s=mc.player.getInventory().getItem(i);if(ItemStack.isSameItemSameComponents(held,s))n+=s.getCount();}say(mc,held.getHoverName().getString()+": "+n);}),
        tool("packmanifest","Pack Manifest","Copy a sorted inventory list with totals",mc->{var m=tally(mc,false);mc.keyboardHandler.setClipboard(String.join("\n",m.entrySet().stream().map(e->e.getKey()+" × "+e.getValue()).toList()));say(mc,"Copied inventory manifest: "+m.size()+" item types.");}),
        tool("emptyhand","Empty Hand","Select the next empty hotbar slot",mc->cycle(mc,ItemStack::isEmpty)),
        tool("snackslot","Food Finder","Select the next hotbar food without eating it",mc->cycle(mc,s->s.has(DataComponents.FOOD))),
        tool("lightkit","Torch Finder","Select a torch, soul torch or lantern",mc->cycle(mc,s->s.is(Items.TORCH)||s.is(Items.SOUL_TORCH)||s.is(Items.LANTERN))),
        tool("buildpalette","Block Palette","Cycle through building blocks on the hotbar",mc->cycle(mc,s->s.getItem() instanceof BlockItem)),
        tool("freshspare","Fresh Spare","Select the least damaged hotbar copy of the held tool",mc->{var inv=mc.player.getInventory();var held=mc.player.getMainHandItem();if(!held.isDamageableItem()){say(mc,"Hold a damageable tool first.");return;}int best=inv.getSelectedSlot();for(int i=0;i<9;i++){var s=inv.getItem(i);if(s.is(held.getItem()) && s.getDamageValue()<inv.getItem(best).getDamageValue())best=i;}inv.setSelectedSlot(best);}),
        tool("itemidentifier","Item Identifier","Copy the held item's namespaced registry ID",mc->{var s=mc.player.getMainHandItem();if(s.isEmpty()){say(mc,"Hold an item first.");return;}copy(mc,BuiltInRegistries.ITEM.getKey(s.getItem()).toString());}),
        tool("materialbudget","Material Budget","Summarize building supplies as stacks and loose blocks",mc->{int n=tally(mc,true).values().stream().mapToInt(Integer::intValue).sum();say(mc,n+" building blocks ("+(n/64)+" × 64 + "+(n%64)+")");}),
        tool("projectilekit","Projectile Kit","Cycle bow, crossbow and trident hotbar slots",mc->cycle(mc,s->s.is(Items.BOW)||s.is(Items.CROSSBOW)||s.is(Items.TRIDENT)))
    );}
}
