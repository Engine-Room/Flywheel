package dev.engine_room.vanillin.mixin;

import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RangeSelectItemModel.class)
public interface RangeSelectItemModelAccessor {
	@Accessor("property")
	RangeSelectItemModelProperty vanillin$property();

	@Accessor("thresholds")
	float[] vanillin$thresholds();

	@Accessor("models")
	ItemModel[] vanillin$models();

	@Accessor("fallback")
	ItemModel vanillin$fallback();
}
