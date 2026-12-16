package dev.engine_room.vanillin.mixin;

import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SelectItemModel.class)
public interface SelectItemModelAccessor {
	@Accessor("property")
	SelectItemModelProperty vanillin$property();

	@Accessor("models")
	SelectItemModel.ModelSelector vanillin$models();
}
