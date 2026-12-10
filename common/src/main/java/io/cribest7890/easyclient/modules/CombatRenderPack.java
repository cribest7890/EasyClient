package io.cribest7890.easyclient.modules;

import io.cribest7890.easyclient.api.*;
import io.cribest7890.easyclient.api.event.*;
import io.cribest7890.easyclient.api.setting.*;
import io.cribest7890.easyclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;

public final class CombatRenderPack {
    private CombatRenderPack() {}

    public static void registerAll(ModuleManager m) {
        m.register(new EasyModule("teamguard", "Team Guard", "Skip attacks against allied players", ModuleCategory.PVP) {
            @Override public void onAttackEntity(AttackEntityEvent e) {
                if (e.target() instanceof Player p && e.player().isAlliedTo(p)) e.cancel();
            }
        });
        m.register(new EasyModule("petguard", "Pet Guard", "Prevent accidental attacks on your tamed animals", ModuleCategory.PVP) {
            @Override public void onAttackEntity(AttackEntityEvent e) {
                if (e.target() instanceof TamableAnimal pet && pet.isOwnedBy(e.player())) e.cancel();
            }
        });
        m.register(new EasyModule("swingcoach", "Swing Coach", "Warn locally about early melee swings", ModuleCategory.PVP) {
            private final NumberSetting threshold = addSetting(new NumberSetting("charge", "Minimum charge percent", 90, 10, 100, 5));
            private long last;
            @Override public void onAttackEntity(AttackEntityEvent e) {
                float charge = e.player().getAttackStrengthScale(0f);
                long now = System.nanoTime();
                if (!e.isCancelled() && charge * 100 < threshold.get() && (last == 0 || now - last >= 1_000_000_000L)) {
                    last = now;
                    Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("Early swing: " + Math.round(charge * 100) + "% charged"));
                }
            }
        });
        m.register(new EasyModule("chargepip", "Charge Meter", "Show weapon recharge beneath the crosshair after a swing", ModuleCategory.PVP) {
            private final ColorSetting color = addSetting(new ColorSetting("color", "Charge bar color", 0xFF72E1AD));
            @Override public void onHudRender(HudRenderEvent e) {
                if (!visible(e)) return;
                float n = e.client().player.getAttackStrengthScale(0f);
                if (n >= 1) return;
                int x = e.width()/2 - 12, y = e.height()/2 + 14;
                e.graphics().fill(x,y,x+24,y+3,0x99000000);
                e.graphics().fill(x,y,x+Math.round(24*n),y+3,color.get());
            }
        });
        m.register(new Layer("cinemabars", "Cinema Bars", "Draw cinematic letterbox bars", 0xFF000000) {
            final NumberSetting amount = addSetting(new NumberSetting("height", "Percent per bar", 8, 1, 25, 1));
            void draw(HudRenderEvent e, int c) {
                int h=(int)Math.round(e.height()*amount.get()/100d);
                e.graphics().fill(0,0,e.width(),h,c); e.graphics().fill(0,e.height()-h,e.width(),e.height(),c);
            }
        });
        m.register(new Layer("thirdsguide", "Composition Grid", "Draw rule-of-thirds guides for framing screenshots", 0x66FFFFFF) {
            void draw(HudRenderEvent e, int c) {
                for(int i=1;i<=2;i++){int x=e.width()*i/3,y=e.height()*i/3;e.graphics().fill(x,0,x+1,e.height(),c);e.graphics().fill(0,y,e.width(),y+1,c);}
            }
        });
        m.register(new Layer("aimdot", "Center Dot", "Add a colored center point for visibility", 0xFF64FFCF) {
            final NumberSetting size = addSetting(new NumberSetting("radius", "Dot radius", 1, 0, 4, 1));
            void draw(HudRenderEvent e,int c){int x=e.width()/2,y=e.height()/2,r=size.get().intValue();e.graphics().fill(x-r,y-r,x+r+1,y+r+1,c);}
        });
        m.register(new Layer("hurtborder", "Damage Border", "Flash the screen edges when the local player takes damage", 0x99F04858) {
            void draw(HudRenderEvent e,int c){int t=e.client().player.hurtTime;if(t<=0)return; int w=e.width(),h=e.height(),b=3;
                int shade=(c&0xffffff)|((Math.min(t,10)*(c>>>24)/10)<<24);
                e.graphics().fill(0,0,w,b,shade);e.graphics().fill(0,h-b,w,h,shade);e.graphics().fill(0,b,b,h-b,shade);e.graphics().fill(w-b,b,w,h-b,shade);}
        });
    }

    private static boolean visible(HudRenderEvent e) { return e.client().player != null && e.client().gui.screen() == null; }
    private abstract static class Layer extends EasyModule {
        private final ColorSetting color;
        Layer(String id,String name,String description,int argb) { super(id,name,description,ModuleCategory.RENDER);color=addSetting(new ColorSetting("color","Overlay color",argb)); }
        abstract void draw(HudRenderEvent e,int c);
        @Override public final void onHudRender(HudRenderEvent e){if(visible(e))draw(e,color.get());}
    }
}
