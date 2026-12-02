package com.vibecraft.entity;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/** A passive mob that can be bred with its dimension's food item. */
public class VCPassive extends Animal {
	private static final Map<EntityType<?>, Ingredient> TEMPTS = new HashMap<>();

	private final Ingredient tempt;

	public VCPassive(EntityType<? extends VCPassive> type, Level level) {
		super(type, level);
		this.tempt = TEMPTS.get(type);
	}

	private static String nameOf(EntityType<?> type) {
		String s = type.toString();
		int idx = s.indexOf(':');
		return idx >= 0 ? s.substring(idx + 1) : s;
	}

	/** Called once per type during registration. */
	public static void setTempt(EntityType<?> type, Ingredient ingredient) {
		TEMPTS.put(type, ingredient);
	}

	public static AttributeSupplier.Builder attributes() {
		return Animal.createAnimalAttributes()
				.add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.MAX_HEALTH, 14.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new BreedGoal(this, 1.0));
		if (tempt != null) {
			this.goalSelector.addGoal(2, new TemptGoal(this, 1.2, tempt, false));
		}
		this.goalSelector.addGoal(3, new FollowParentGoal(this, 1.1));
		this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0f));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return tempt != null && tempt.test(stack);
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return com.vibecraft.VCEntities.passive(nameOf(getType()))
				.create(level, net.minecraft.world.entity.EntitySpawnReason.BREEDING);
	}

	@Override
	public SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor level,
			net.minecraft.world.DifficultyInstance difficulty,
			net.minecraft.world.entity.EntitySpawnReason reason, SpawnGroupData data) {
		return super.finalizeSpawn(level, difficulty, reason, data);
	}
}