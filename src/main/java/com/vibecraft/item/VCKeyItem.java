package com.vibecraft.item;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import com.vibecraft.VCDimensions;

/** A key that unlocks one dimension's portal. */
public class VCKeyItem extends Item {
	private final VCDimensions.Dim dim;

	public VCKeyItem(VCDimensions.Dim dim, Properties properties) {
		super(properties);
		this.dim = dim;
	}

	public VCDimensions.Dim dim() {
		return dim;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
			Consumer<Component> tooltip, TooltipFlag flag) {
		tooltip.accept(Component.translatable("item.vibecraft." + dim.id() + "_portal_key.tooltip"));
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}
}