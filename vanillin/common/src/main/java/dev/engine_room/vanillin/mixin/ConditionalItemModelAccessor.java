package dev.engine_room.vanillin.mixin;

import net.minecraft.client.renderer.item.ConditionalItemModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.conditional.ItemModelPropertyTest;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ConditionalItemModel.class)
public interface ConditionalItemModelAccessor {
	@Accessor("property")
	ItemModelPropertyTest vanillin$property();

	@Accessor("onTrue")
	ItemModel vanillin$onTrue();

	@Accessor("onFalse")
	ItemModel vanillin$onFalse();
}
