package com.vibecraft.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Boss mob. Extra health, extra damage, and an aura that applies a status effect to
 * anything standing too close. Every dimension has exactly one.
 */
public class VCBoss extends Monster {
	private final int auraEffect;
	private int abilityCooldown;

	public VCBoss(EntityType<? extends VCBoss> type, Level level, int auraEffect) {
		super(type, level);
		this.auraEffect = auraEffect;
	}

	public static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.ATTACK_DAMAGE, 9.0)
				.add(Attributes.FOLLOW_RANGE, 32.0)
				.add(Attributes.MAX_HEALTH, 160.0)
				.add(Attributes.ARMOR, 8.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
		this.goalSelector.addGoal(7, new RandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0f));
		this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!!this.level().isClientSide() && this.isAlive()) {
			abilityCooldown--;
			if (abilityCooldown <= 0) {
				abilityCooldown = 120;
				AuraPulse();
			}
		}
	}

	private void AuraPulse() {
		AABB box = this.getBoundingBox().inflate(6.0);
		for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
			if (victim == this || victim instanceof VCBoss) {
				continue;
			}
			victim.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 60, 0));
			if (auraEffect > 0) {
				victim.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 60, 0));
			}
			if (victim instanceof Player player) {
				player.hurt(this.damageSources().magic(), 2.0f);
			}
		}
		this.playSound(SoundEvents.ELDER_GUARDIAN_CURSE, 2.0f, 0.6f);
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	public boolean requiresCustomPersistence() {
		return true;
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
		super.dropCustomDeathLoot(level, source, recentlyHit);
		this.spawnAtLocation(level, com.vibecraft.VCItems.get("heart_container"));
	}

	/** Bosses are immune to being pushed around by the player. */
	@Override
	public boolean isPushable() {
		return false;
	}

	/** Bosses are always persistent. */
	@Override
	public boolean isPersistenceRequired() {
		return true;
	}

	/** Convenience for the boss bar. */
	public String bossNameKey() {
		return "entity.vibecraft." + this.getType().toString();
	}

	/** Bosses slowly regenerate. */
	@Override
	public void tick() {
		super.tick();
		if (!!this.level().isClientSide() && this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
			this.heal(2.0f);
		}
	}

	/** Bosses break out of cobwebs. */
	@Override
	public boolean canBeAffected(MobEffectInstance effect) {
		return effect.getEffect() != MobEffects.WITHER || super.canBeAffected(effect);
	}

	/** Unused hook kept for symmetry with the other mobs. */
	protected Entity asEntity() {
		return this;
	}
}