package menu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.client.CloudStatus;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class Main implements ClientModInitializer {
    static final class Module {
        final String name, category; boolean on; float anim;
        Module(String n, String c) { name = n; category = c; }
    }
    static final List<Module> MODULES = new ArrayList<>();
    static Module add(String n, String c) { Module m = new Module(n, c); MODULES.add(m); return m; }
    static final Module AURA = add("Mob Aura", "Combat"), FLY = add("Fly", "Movement"),
        SPEED = add("Speed", "Movement"), JUMP = add("Jump Boost", "Movement"),
        NOFALL = add("No Fall", "Player"), HASTE = add("Fast Mine", "Player"),
        BRIGHT = add("Fullbright", "Visual"), ESP = add("Mob ESP", "Visual"), TRIGGER = add("TriggerBot", "Combat"),
        TOTEM = add("Auto Totem", "Combat"), SPRINT = add("Auto Sprint", "Movement"),
        STEP = add("Step", "Movement"), REACH = add("Reach", "Player"), FPS = add("FPS Booster", "Client"),
        INSTA = add("Insta Kill", "Combat"), STRONG = add("Strength", "Combat"),
        NODELAY = add("No Attack Delay", "Combat"), GOD = add("God Mode", "Player"),
        NODARK = add("Anti Darkness", "Visual");
    private Runnable restore;
    static boolean wasDown;
    private boolean wasFlying;

    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        // Singleplayer only: does nothing on servers or LAN-published worlds
        if (mc.player == null || server == null || server.isPublished()) return;

        boolean down = GLFW.glfwGetKey(mc.getWindow().handle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown && mc.screen == null) mc.setScreen(new MenuScreen());
        wasDown = down;

        var player = mc.player;
        if (FLY.on) { player.getAbilities().mayfly = true; wasFlying = true; }
        else if (wasFlying) {
            boolean keep = player.isCreative() || player.isSpectator();
            player.getAbilities().mayfly = keep;
            if (!keep) player.getAbilities().flying = false;
            wasFlying = false;
        }

        if (AURA.on && mc.screen == null && player.getAttackStrengthScale(0) >= 1) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof Enemy && e instanceof LivingEntity l && l.isAlive() && player.distanceTo(e) < (REACH.on ? 6 : 4)) {
                    mc.gameMode.attack(player, e);
                    player.swing(InteractionHand.MAIN_HAND);
                    break;
                }
            }
        }

        if (SPRINT.on && player.zza > 0 && !player.horizontalCollision) player.setSprinting(true);

        if (TRIGGER.on && mc.screen == null && player.getAttackStrengthScale(0) >= 1
                && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Enemy) {
            mc.gameMode.attack(player, hit.getEntity());
            player.swing(InteractionHand.MAIN_HAND);
        }

        var o = mc.options;
        if (FPS.on && restore == null) {
            int view = o.renderDistance().get(), sim = o.simulationDistance().get();
            boolean shadows = o.entityShadows().get(), vsync = o.enableVsync().get();
            var clouds = o.cloudStatus().get();
            restore = () -> {
                o.renderDistance().set(view); o.simulationDistance().set(sim);
                o.entityShadows().set(shadows); o.enableVsync().set(vsync); o.cloudStatus().set(clouds);
            };
            o.renderDistance().set(Math.min(view, 8)); o.simulationDistance().set(Math.min(sim, 6));
            o.entityShadows().set(false); o.enableVsync().set(false); o.cloudStatus().set(CloudStatus.OFF);
        } else if (!FPS.on && restore != null) { restore.run(); restore = null; }

        UUID id = player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;
            sp.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(STEP.on ? 1.1 : 0.6);
            sp.getAttribute(Attributes.BLOCK_INTERACTION_RANGE).setBaseValue(REACH.on ? 12 : 4.5);
            sp.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).setBaseValue(REACH.on ? 6 : 3);
            if (TOTEM.on && sp.getOffhandItem().isEmpty()) {
                var inv = sp.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    sp.setItemInHand(InteractionHand.OFF_HAND, inv.getItem(i).split(1));
                    break;
                }
            }
            sp.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(INSTA.on ? 2000 : 1);
            sp.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(NODELAY.on ? 1024 : 4);
            if (STRONG.on) sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 9, false, false));
            if (GOD.on) {
                sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 4, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 4, false, false));
            }
            if (NODARK.on) sp.removeEffect(MobEffects.DARKNESS);
            if (NOFALL.on || FLY.on) sp.resetFallDistance();
            if (SPEED.on) sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 3, false, false));
            if (JUMP.on) sp.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 2, false, false));
            if (HASTE.on) sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 3, false, false));
            if (BRIGHT.on) sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            if (ESP.on) for (LivingEntity l : sp.level().getEntitiesOfClass(LivingEntity.class,
                    sp.getBoundingBox().inflate(48), x -> x instanceof Enemy))
                l.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        });
    }
}
