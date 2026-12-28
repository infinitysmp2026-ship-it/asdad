package com.pixy.bot;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Stage 10 glue: owns the TeamModel (saved in config/pixybot-teams.txt), applies team kits to new team bots, and turns
 * "a player hit my bot" into a priority threat. Everything runs on the server thread.
 */
public final class TeamManager {
    static TeamModel model = new TeamModel();
    /** set by MassSpawner for the duration of one spawn call: the bot that gets named in it joins this team */
    static String spawnTeam;
    private static final Set<UUID> KITTED = new HashSet<>();
    private static final long RETALIATE_TICKS = 20L * 60;
    private static boolean warned;

    private TeamManager() { }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("pixybot-teams.txt"); }

    static void load() {
        try { if (Files.exists(file())) model = TeamModel.load(Files.readAllLines(file())); }
        catch (Exception e) { PixyBotMod.LOGGER.error("Could not read pixybot-teams.txt, starting without teams", e); }
    }

    static void save() {
        try { Files.write(file(), model.save()); }
        catch (Exception e) { PixyBotMod.LOGGER.error("Could not save pixybot-teams.txt", e); }
    }

    static String nameOf(Entity e) { return e instanceof ServerPlayer p ? p.getGameProfile().name() : null; }

    /** loyalty: may this bot choose this player as a target? (never a teammate) */
    static boolean mayTarget(PixyBotPlayer bot, ServerPlayer p) {
        return p != null && model.mayTarget(bot.getGameProfile().name(), p.getGameProfile().name());
    }

    static boolean enemies(Entity a, Entity b) {
        String x = nameOf(a), y = nameOf(b);
        return x != null && y != null && model.enemies(x, y);
    }

    /** called inside BotManager.spawnUnique right after the name was chosen */
    static void claimSpawn(String botName) {
        if (spawnTeam != null && model.addBot(spawnTeam, botName)) save();
    }

    static void onBotRemoved(String botName) {
        if (model.teamOf(botName) != null) { model.removeBot(botName); save(); }
        TargetBook.forgetBot(botName);
    }

    static void register() {
        load();
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            try { onDamage(entity, source, amount); }
            catch (RuntimeException e) { if (!warned) { warned = true; PixyBotMod.LOGGER.error("Team damage hook error (reported once)", e); } }
            return true;                                  // watches only, never vetoes
        });
    }

    /** every 20 ticks: new team bots receive their team's kit ONCE (never re-applied behind the admin's back) */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        Set<UUID> live = new HashSet<>();
        for (PixyBotPlayer b : BotManager.all()) {
            live.add(b.getUUID());
            if (!b.isAlive() || b.tickCount < 40 || KITTED.contains(b.getUUID())) continue;
            TeamModel.Team t = model.teamOf(b.getGameProfile().name());
            if (t == null || t.kit == null) continue;
            KitSpec k = KitManager.get(t.kit);
            KITTED.add(b.getUUID());
            if (k != null) KitManager.apply(b, k);
        }
        KITTED.retainAll(live);
    }

    /** a kit was (re)assigned by command: let the next tick() apply it to these bots */
    static void forgetKitted(String team) {
        TeamModel.Team t = model.get(team);
        if (t == null) return;
        KITTED.removeIf(id -> {
            for (PixyBotPlayer b : BotManager.all()) if (b.getUUID().equals(id) && t.bots.contains(b.getGameProfile().name().toLowerCase(java.util.Locale.ROOT))) return true;
            return false;
        });
    }

    private static void onDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof PixyBotPlayer victim) || amount <= 0f) return;
        if (!(source.getEntity() instanceof ServerPlayer attacker) || attacker == victim) return;
        PixyConfig cfg = PixyConfig.I;
        String vn = victim.getGameProfile().name(), an = attacker.getGameProfile().name();
        long now = victim.botServer().getTickCount();

        // ---- team retaliation: a bot of a team answers anyone who is not a teammate (during war, or a teamless player)
        TeamModel.Team vt = model.teamOf(vn);
        if (vt != null && !model.sameTeam(vn, an) && (model.teamOf(an) == null || model.enemies(vn, an))) {
            engage(victim, attacker, now);
            for (PixyBotPlayer mate : BotManager.all()) {                // teammates close by help, but only if they are free
                if (mate == victim || !mate.isAlive() || !model.sameTeam(mate.getGameProfile().name(), vn)) continue;
                if (mate.brain().currentTarget() != null) continue;      // never interrupt a running fight
                if (mate.distanceToSqr(victim) > cfg.assistRadius * cfg.assistRadius) continue;
                engage(mate, attacker, now);
            }
        }
        // ---- God Horn: only a bot that really carries the designated horn starts the global activation
        if (!model.sameTeam(vn, an) && GodHorn.holds(victim)) GodHorn.activate(attacker, victim);
    }

    private static void engage(PixyBotPlayer bot, ServerPlayer enemy, long now) {
        bot.brain().setRetaliation(enemy, now + RETALIATE_TICKS);
        if (!bot.isHunting()) bot.activate(HunterMode.hornCount());
    }
}
