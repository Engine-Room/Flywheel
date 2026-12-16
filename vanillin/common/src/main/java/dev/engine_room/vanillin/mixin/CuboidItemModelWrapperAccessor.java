package dev.engine_room.vanillin.mixin;

import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.geometry.QuadCollection;

import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(CuboidItemModelWrapper.class)
public interface CuboidItemModelWrapperAccessor {
	@Accessor("quads")
	QuadCollection vanillin$quads();

	@Accessor("tints")
	List<ItemTintSource> vanillin$tints();

	@Accessor("properties")
	ModelRenderProperties vanillin$properties();

	@Accessor("transformation")
	Matrix4fc vanillin$transformation();
}
