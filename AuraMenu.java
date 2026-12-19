package client.aura;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Aura Client ClickGUI. Every setting exposed by the original menu remains available. */
public class AuraMenu extends Screen {
    private enum Tab { COMBAT, VISUALS, UTILITY }
    private Tab selectedTab = Tab.COMBAT;
    private static final int PANEL_W = 540, PANEL_H = 350;
    private int left, top, scroll;
    private static final int CARD_H = 54, CARD_GAP = 8, COL_W = 174;

    public AuraMenu() { super(Text.literal("Aura Client")); }
    private static int accent() { return 0xFF9B6BFF; }
    private static int muted() { return 0xFF9690A8; }

    @Override protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        scroll = 0;
    }

    private int count() {
        if (selectedTab == Tab.COMBAT) return 15;
        if (selectedTab == Tab.VISUALS) return 6;
        return 4;
    }

    private String title() {
        if (selectedTab == Tab.VISUALS) return "Visual modules";
        if (selectedTab == Tab.UTILITY) return "Utility modules";
        return "Combat modules";
    }

    private String name(int i) {
        if (selectedTab == Tab.COMBAT) return new String[]{"KillAura", "Mode", "Attack range", "Rotation speed", "Target players", "Hostile mobs", "Rotate to target", "Wait for cooldown", "Line of sight", "Humanize", "Aim jitter", "Extra hit delay", "Target priority", "Attack FOV", "Crits only"}[i];
        if (selectedTab == Tab.VISUALS) return new String[]{"ESP", "ESP color", "Tracers", "ESP players", "ESP hostiles", "ESP other mobs"}[i];
        return new String[]{"PearlTarget", "Include own pearls", "PearlFollow", "Action log"}[i];
    }

    private String value(int i) {
        if (selectedTab == Tab.COMBAT) {
            switch (i) {
                case 0: return onOff(KillAura.enabled);
                case 1: return KillAura.mode.toString();
                case 2: return String.format("%.1f blocks", KillAura.range);
                case 3: return String.format("%.0f", KillAura.rotationSpeed);
                case 4: return onOff(KillAura.targetPlayers);
                case 5: return onOff(KillAura.targetHostiles);
                case 6: return onOff(KillAura.rotate);
                case 7: return onOff(KillAura.waitCooldown);
                case 8: return onOff(KillAura.requireLineOfSight);
                case 9: return onOff(KillAura.humanize);
                case 10: return String.format("%.1f", KillAura.aimJitter);
                case 11: return KillAura.maxExtraDelay + " ticks";
                case 12: return KillAura.priority.toString();
                case 13: return String.format("%.0f deg", KillAura.fov);
                case 14: return onOff(KillAura.critsOnly);
            }
        } else if (selectedTab == Tab.VISUALS) {
            switch (i) {
                case 0: return onOff(Esp.enabled);
                case 1: return Esp.colorMode.toString();
                case 2: return onOff(Esp.tracers);
                case 3: return onOff(Esp.players);
                case 4: return onOff(Esp.hostiles);
                case 5: return onOff(Esp.otherMobs);
            }
        } else {
            switch (i) {
                case 0: return onOff(PearlTarget.enabled);
                case 1: return onOff(PearlTarget.includeOwn);
                case 2: return onOff(PearlFollow.enabled) + "  •  " + PearlFollow.maxReactionTicks + " ticks";
                case 3: return onOff(ActionLog.enabled);
            }
        }
        return "";
    }

    private String description(int i) {
        if (selectedTab == Tab.COMBAT) return new String[]{"Automatic target attacks", "Switch LEGIT / HVH mode", "Maximum target distance", "Aim turn speed", "Include player entities", "Include hostile entities", "Turn toward selected target", "Respect attack cooldown", "Require visible target", "Add natural aim variation", "Random aim movement amount", "Random extra delay between hits", "Pick targets by distance / health / angle", "Only targets inside this view angle", "Hit only while falling (critical hits)"}[i];
        if (selectedTab == Tab.VISUALS) return new String[]{"Entity highlighting overlay", "Cycle available highlight colors", "Draw lines to entities", "Display player entities", "Display hostile mobs", "Display other living entities"}[i];
        return new String[]{"Track thrown ender pearls", "Also show your own pearls", "Left click: toggle  /  right click: reaction delay", "Write actions to aura-actions.csv"}[i];
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }
    private boolean enabled(int i) {
        if (selectedTab == Tab.COMBAT) {
            switch (i) {
                case 0: return KillAura.enabled; case 4: return KillAura.targetPlayers;
                case 5: return KillAura.targetHostiles; case 6: return KillAura.rotate;
                case 7: return KillAura.waitCooldown; case 8: return KillAura.requireLineOfSight;
                case 9: return KillAura.humanize; case 14: return KillAura.critsOnly;
            }
        } else if (selectedTab == Tab.VISUALS) {
            switch (i) { case 0: return Esp.enabled; case 2: return Esp.tracers; case 3: return Esp.players; case 4: return Esp.hostiles; case 5: return Esp.otherMobs; }
        } else { if (i == 0) return PearlTarget.enabled; if (i == 1) return PearlTarget.includeOwn; if (i == 2) return PearlFollow.enabled; if (i == 3) return ActionLog.enabled; }
        return false;
    }

    @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, accent());
        ctx.fill(left, top, left + PANEL_W, top + PANEL_H, 0xFF111019);
        ctx.fill(left, top, left + 145, top + PANEL_H, 0xFF171522);
        ctx.fill(left + 145, top, left + PANEL_W, top + 52, 0xFF15131F);

        ctx.fill(left + 16, top + 16, left + 43, top + 43, 0xFF7650C8);
        ctx.drawCenteredTextWithShadow(textRenderer, "A", left + 29, top + 24, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("AURA"), left + 51, top + 19, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, Text.literal("CLIENT"), left + 51, top + 31, accent());
        ctx.drawTextWithShadow(textRenderer, Text.literal("MODULES"), left + 16, top + 65, muted());
        drawTab(ctx, mouseX, mouseY, Tab.COMBAT, "Combat", 84);
        drawTab(ctx, mouseX, mouseY, Tab.VISUALS, "Visuals", 116);
        drawTab(ctx, mouseX, mouseY, Tab.UTILITY, "Utility", 148);

        ctx.drawTextWithShadow(textRenderer, Text.literal("AURA CLIENT  /  " + selectedTab.name()), left + 164, top + 17, muted());
        ctx.drawTextWithShadow(textRenderer, Text.literal(title()), left + 164, top + 31, 0xFFFFFFFF);
        ctx.fill(left + 164, top + 51, left + PANEL_W - 15, top + 52, 0xFF302A3D);

        int visibleRows = 4;
        for (int i = 0; i < count(); i++) {
            int col = i % 2, row = i / 2 - scroll;
            if (row < 0 || row >= visibleRows) continue;
            int x = left + 164 + col * (COL_W + 10), y = top + 62 + row * (CARD_H + CARD_GAP);
            int x2 = x + COL_W, y2 = y + CARD_H;
            boolean hover = mouseX >= x && mouseX <= x2 && mouseY >= y && mouseY <= y2;
            boolean active = isToggle(i) && enabled(i);
            ctx.fill(x, y, x2, y2, hover ? 0xFF292438 : 0xFF201D2B);
            ctx.fill(x, y, x + 2, y2, active ? accent() : 0xFF484252);
            ctx.drawTextWithShadow(textRenderer, Text.literal(name(i)), x + 10, y + 7, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, Text.literal(description(i)), x + 10, y + 21, muted());
            String v = value(i);
            ctx.drawTextWithShadow(textRenderer, Text.literal(v), x + 10, y + 39, active ? 0xFFDCCBFF : 0xFFB8A7D8);
        }
        if (count() > visibleRows * 2) {
            ctx.drawTextWithShadow(textRenderer, Text.literal("SCROLL  •  " + (scroll + 1) + "/" + ((count() + 1) / 2 - visibleRows + 1)), left + 164, top + PANEL_H - 19, muted());
        }
        ctx.drawTextWithShadow(textRenderer, Text.literal("RIGHT SHIFT  •  CLOSE MENU"), left + 350, top + PANEL_H - 19, muted());
        super.render(ctx, mouseX, mouseY, delta);
    }

    private boolean isToggle(int i) {
        if (selectedTab == Tab.COMBAT) return i == 0 || (i >= 4 && i <= 9) || i == 14;
        if (selectedTab == Tab.VISUALS) return i == 0 || i >= 2;
        return true;
    }

    private void drawTab(DrawContext ctx, int mx, int my, Tab tab, String label, int y) {
        int x1 = left + 12, y1 = top + y, x2 = left + 133, y2 = y1 + 26;
        boolean active = selectedTab == tab, hover = mx >= x1 && mx <= x2 && my >= y1 && my <= y2;
        if (active) ctx.fill(x1, y1, x2, y2, 0xFF33264D); else if (hover) ctx.fill(x1, y1, x2, y2, 0xFF242130);
        if (active) ctx.fill(x1, y1, x1 + 3, y2, accent());
        ctx.drawTextWithShadow(textRenderer, Text.literal(label), x1 + 12, y1 + 9, active ? 0xFFFFFFFF : muted());
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0 && button != 1) return super.mouseClicked(mx, my, button);
        if (button == 0 && hit(mx,my,left+12,top+84,left+133,top+110)) { selectedTab=Tab.COMBAT; scroll=0; return true; }
        if (button == 0 && hit(mx,my,left+12,top+116,left+133,top+142)) { selectedTab=Tab.VISUALS; scroll=0; return true; }
        if (button == 0 && hit(mx,my,left+12,top+148,left+133,top+174)) { selectedTab=Tab.UTILITY; scroll=0; return true; }
        for (int i=0;i<count();i++) {
            int col=i%2,row=i/2-scroll;
            if (row<0 || row>=4) continue;
            int x=left+164+col*(COL_W+10), y=top+62+row*(CARD_H+CARD_GAP);
            if (hit(mx,my,x,y,x+COL_W,y+CARD_H)) {
                if (button == 1) {
                    if (selectedTab == Tab.UTILITY && i == 2)
                        PearlFollow.maxReactionTicks = PearlFollow.maxReactionTicks >= 14 ? 3 : PearlFollow.maxReactionTicks + 1;
                } else activate(i);
                return true;
            }
        }
        return super.mouseClicked(mx,my,button);
    }

    private void activate(int i) {
        if (selectedTab == Tab.COMBAT) {
            switch(i) {
                case 0: KillAura.enabled=!KillAura.enabled; break;
                case 1: KillAura.applyMode(KillAura.mode == KillAura.Mode.LEGIT ? KillAura.Mode.HVH : KillAura.Mode.LEGIT); break;
                case 2: KillAura.range=KillAura.range>=6.0?2.0:KillAura.range+0.5; break;
                case 3: KillAura.rotationSpeed=KillAura.rotationSpeed>=180f?5f:KillAura.rotationSpeed+10f; break;
                case 4: KillAura.targetPlayers=!KillAura.targetPlayers; break;
                case 5: KillAura.targetHostiles=!KillAura.targetHostiles; break;
                case 6: KillAura.rotate=!KillAura.rotate; break;
                case 7: KillAura.waitCooldown=!KillAura.waitCooldown; break;
                case 8: KillAura.requireLineOfSight=!KillAura.requireLineOfSight; break;
                case 9: KillAura.humanize=!KillAura.humanize; break;
                case 10: KillAura.aimJitter=KillAura.aimJitter>=4f?0f:KillAura.aimJitter+0.5f; break;
                case 11: KillAura.maxExtraDelay=KillAura.maxExtraDelay>=5?0:KillAura.maxExtraDelay+1; break;
                case 12: KillAura.priority=KillAura.Priority.values()[(KillAura.priority.ordinal()+1)%KillAura.Priority.values().length]; break;
                case 13: KillAura.fov=KillAura.fov<=60f?360f:(KillAura.fov>=360f?180f:KillAura.fov-30f); break;
                case 14: KillAura.critsOnly=!KillAura.critsOnly; break;
            }
        } else if (selectedTab == Tab.VISUALS) {
            switch(i) {
                case 0: Esp.enabled=!Esp.enabled; break;
                case 1: Esp.colorMode=Esp.ColorMode.values()[(Esp.colorMode.ordinal()+1)%Esp.ColorMode.values().length]; break;
                case 2: Esp.tracers=!Esp.tracers; break;
                case 3: Esp.players=!Esp.players; break;
                case 4: Esp.hostiles=!Esp.hostiles; break;
                case 5: Esp.otherMobs=!Esp.otherMobs; break;
            }
        } else {
            switch(i) {
                case 0: PearlTarget.enabled=!PearlTarget.enabled; break;
                case 1: PearlTarget.includeOwn=!PearlTarget.includeOwn; break;
                case 2: PearlFollow.enabled=!PearlFollow.enabled; break;
                case 3: ActionLog.enabled=!ActionLog.enabled; break;
            }
        }
    }

    private boolean hit(double mx,double my,int x1,int y1,int x2,int y2) { return mx>=x1&&mx<=x2&&my>=y1&&my<=y2; }
    @Override public boolean mouseScrolled(double mouseX,double mouseY,double horizontalAmount,double verticalAmount) {
        int max=Math.max(0,(count()+1)/2-4);
        scroll=(int)Math.max(0,Math.min(max,scroll-(verticalAmount>0?1:-1)));
        return true;
    }
    @Override public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    @Override public boolean shouldPause() { return false; }
}
