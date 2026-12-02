package com.vibecraft.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import com.vibecraft.VCDimensions;
import com.vibecraft.client.VCModelLayersLayer;
import com.vibecraft.client.model.VCModelLayers;
import com.vibecraft.entity.VCBoss;

/** Renderer for the ten dimension bosses. Bigger, with a longer shadow. */
public class VCBossRenderer extends MobRenderer<VCBoss, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
	private final Identifier texture;

	public VCBossRenderer(EntityRendererProvider.Context context, VCDimensions.Dim dim) {
		super(context, new HumanoidModel<>(context.bakeLayer(VCModelLayersLayer.BOSS)), 0.9f);
		this.texture = Identifier.fromNamespaceAndPath("vibecraft", "textures/entity/" + dim.boss() + ".png");
	}

	@Override
	public HumanoidRenderState createRenderState() {
		return new HumanoidRenderState();
	}

	@Override
	public Identifier getTextureLocation(HumanoidRenderState state) {
		return texture;
	}

	@Override
	public void extractRenderState(VCBoss entity, HumanoidRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		VCModelLayers.animate(this.model, entity.walkAnimation.position(partialTick),
				entity.walkAnimation.speed(partialTick), entity.tickCount + partialTick,
				entity.yHeadRot - entity.yBodyRot, entity.getXRot());
	}
}