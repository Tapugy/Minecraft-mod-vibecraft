package com.vibecraft.client.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import com.vibecraft.VCDimensions;
import com.vibecraft.client.VCModelLayersLayer;
import com.vibecraft.client.model.VCModelLayers;
import com.vibecraft.entity.VCMonster;

/** Renderer for the hostile mobs of every dimension. */
public class VCMonsterRenderer extends MobRenderer<VCMonster, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
	private final Identifier texture;

	public VCMonsterRenderer(EntityRendererProvider.Context context, VCDimensions.Dim dim) {
		super(context, new HumanoidModel<>(context.bakeLayer(VCModelLayersLayer.MONSTER)), 0.5f);
		this.texture = VCMonsterRenderer.textureFor(dim);
	}

	public static Identifier textureFor(VCDimensions.Dim dim) {
		return Identifier.fromNamespaceAndPath("vibecraft", "textures/entity/" + dim.monster() + ".png");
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
	public void extractRenderState(VCMonster entity, HumanoidRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		VCModelLayers.animate(this.model, entity.walkAnimation.position(partialTick),
				entity.walkAnimation.speed(partialTick), entity.tickCount + partialTick,
				entity.yHeadRot - entity.yBodyRot, entity.getXRot());
	}
}