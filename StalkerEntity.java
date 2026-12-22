package com.allclear;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** The Announcer. Cheap custom AI: decisions every tick, pathfinding only twice a second. */
public class StalkerEntity extends Monster {
    public static final int WATCH = 0, STALK = 1, HUNT = 2;
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(StalkerEntity.class, EntityDataSerializers.INT);

    private UUID target;
    private int chapter = 1, age, watched, unwatched;

    public StalkerEntity(EntityType<? extends StalkerEntity> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    void setup(UUID player, int mode, int chapter) {
        this.target = player;
        this.chapter = chapter;
        entityData.set(MODE, mode);
    }

    public int mode() { return entityData.get(MODE); }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MODE, WATCH);
    }

    @Override
    protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        Player found = target == null ? null : level().getPlayerByUUID(target);
        if (!(found instanceof ServerPlayer p) || !p.isAlive() || ++age > 20 * 60) {
            discard();
            return;
        }
        double dist = distanceTo(p);
        Vec3 to = getEyePosition().subtract(p.getEyePosition()).normalize();
        boolean seen = p.getViewVector(1).dot(to) > 0.55 && p.hasLineOfSight(this);
        watched = seen ? watched + 1 : 0;
        unwatched = seen ? 0 : unwatched + 1;
        getLookControl().setLookAt(p, 90, 90);

        if (mode() == WATCH) {
            getNavigation().stop();
            if (watched > 30 || dist < 9 || age > 20 * 25) vanish(p, "glitch");
            return;
        }
        if (dist < 2.3 && hasLineOfSight(p)) {
            attack(p);
            return;
        }
        boolean frozen = mode() == STALK && seen;
        if (frozen) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (watched > 100) vanish(p, "glitch");
        } else if (age % 10 == 0) {
            double speed = mode() == HUNT ? 1.0 + chapter * 0.04 : 0.8 + chapter * 0.03;
            getNavigation().moveTo(p, speed);
        }
        // Late chapters: closes the distance while nobody is looking.
        if (chapter >= 7 && unwatched > 100 && dist > 12) {
            unwatched = 0;
            Vec3 back = p.position().subtract(p.getViewVector(1).multiply(7, 0, 7));
            Vec3 spot = Director.findFloor((ServerLevel) level(), this, back.x, p.getY(), back.z);
            if (spot != null) {
                teleportTo(spot.x, spot.y, spot.z);
                Net.toClient(p, Net.EFFECT, -1, "clicks");
            }
        }
    }

    private void attack(ServerPlayer p) {
        Net.toClient(p, Net.EFFECT, Fx.JUMPSCARE.ordinal(), "");
        // Frightening, never lethal.
        float damage = Math.min(2 + chapter / 2F, p.getHealth() - 2);
        if (damage > 0) p.hurt(damageSources().mobAttack(this), damage);
        discard();
    }

    private void vanish(ServerPlayer p, String sound) {
        Net.toClient(p, Net.EFFECT, -1, sound);
        discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof ServerPlayer p) vanish(p, "growl");
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
}
