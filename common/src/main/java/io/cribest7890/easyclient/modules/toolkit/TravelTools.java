package io.cribest7890.easyclient.modules.toolkit;

import io.cribest7890.easyclient.api.EasyModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import static io.cribest7890.easyclient.api.ModuleCategory.TRAVEL;
import static io.cribest7890.easyclient.modules.toolkit.ActionTool.*;

final class TravelTools {
    private static ActionTool tool(String id, String name, String help, Consumer<Minecraft> run) { return new ActionTool(id,name,help,TRAVEL,run); }
    private static BlockPos target(Minecraft mc) { return mc.hitResult instanceof BlockHitResult h && h.getType()==HitResult.Type.BLOCK ? h.getBlockPos() : mc.player.blockPosition(); }
    private static String xyz(BlockPos p) { return p.getX()+" "+p.getY()+" "+p.getZ(); }
    private static class Survey implements Consumer<Minecraft> {
        private java.lang.ref.WeakReference<ClientLevel> world = new java.lang.ref.WeakReference<>(null);
        private BlockPos start;
        public void accept(Minecraft mc) {
            BlockPos p=target(mc);
            if(world.get()!=mc.level || start==null) { world=new java.lang.ref.WeakReference<>(mc.level); start=p; say(mc,"First corner: "+xyz(p)+". Press again at the other corner."); return; }
            long x=Math.abs((long)p.getX()-start.getX())+1, y=Math.abs((long)p.getY()-start.getY())+1, z=Math.abs((long)p.getZ()-start.getZ())+1;
            say(mc,"Selection: "+x+" × "+y+" × "+z+" | "+(x*y*z)+" blocks"); start=null;
        }
    }
    static List<EasyModule> create() { return List.of(
        tool("portalmath","Portal Calculator","Copy the matching Nether or Overworld X/Z", mc->{ var p=mc.player.blockPosition(); boolean nether=mc.level.dimension().equals(Level.NETHER); if(!nether && !mc.level.dimension().equals(Level.OVERWORLD)){say(mc,"No portal conversion for this dimension.");return;} copy(mc,(nether?8L*p.getX():Math.floorDiv(p.getX(),8))+" ~ "+(nether?8L*p.getZ():Math.floorDiv(p.getZ(),8))); }),
        tool("boxsurvey","Build Survey","Mark two block corners to measure dimensions and volume",new Survey()),
        tool("chunkbounds","Chunk Corners","Report the build bounds of your current chunk",mc->{var p=mc.player.blockPosition(); int x=p.getX() & ~15,z=p.getZ() & ~15; say(mc,"Chunk bounds: "+x+", "+z+" to "+(x+15)+", "+(z+15));}),
        tool("cardinalsnap","Cardinal Snap","Face the nearest cardinal direction",mc->mc.player.setYRot(Math.round(mc.player.getYRot()/90f)*90f)),
        tool("levelcamera","Level Camera","Level your view without changing heading",mc->mc.player.setXRot(0)),
        tool("deathcompass","Death Coordinates","Read the last death location known to your player",mc->say(mc,mc.player.getLastDeathLocation().map(d->"Last death: "+xyz(d.pos())+" in "+d.dimension().identifier()).orElse("No recorded death."))),
        tool("lightprobe","Light Probe","Sample sky and block light at the aimed block's exposed face",mc->{var p=mc.hitResult instanceof BlockHitResult h && h.getType()==HitResult.Type.BLOCK?h.getBlockPos().relative(h.getDirection()):mc.player.blockPosition();say(mc,"Light at "+xyz(p)+": sky "+mc.level.getBrightness(LightLayer.SKY,p)+", block "+mc.level.getBrightness(LightLayer.BLOCK,p));}),
        tool("blockinspect","Block Inspector","Copy the targeted block's registry ID",mc->{if(mc.hitResult==null || mc.hitResult.getType()!=HitResult.Type.BLOCK){say(mc,"Aim at a block first.");return;}copy(mc,BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(target(mc)).getBlock()).toString());}),
        tool("rangefinder","Rangefinder","Measure eye-to-target distance in blocks",mc->{if(mc.hitResult==null || mc.hitResult.getType()==HitResult.Type.MISS){say(mc,"No target in reach.");return;}say(mc,String.format(Locale.ROOT,"Target: %.2f blocks",mc.player.getEyePosition().distanceTo(mc.hitResult.getLocation())));}),
        tool("lapwatch","Lap Stopwatch","Press once to start a real-time lap, again to finish",new Consumer<Minecraft>(){long start; java.lang.ref.WeakReference<ClientLevel> level=new java.lang.ref.WeakReference<>(null); public void accept(Minecraft mc){long now=System.nanoTime(); if(start==0 || level.get()!=mc.level){start=now;level=new java.lang.ref.WeakReference<>(mc.level);say(mc,"Lap started.");}else{say(mc,String.format(Locale.ROOT,"Lap: %.2f s",(now-start)/1e9));start=0;}}})
    ); }
}
