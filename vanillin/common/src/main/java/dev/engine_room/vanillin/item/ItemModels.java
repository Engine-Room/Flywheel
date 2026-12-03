package dev.engine_room.vanillin.item;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.engine_room.vanillin.mixin.ConditionalItemModelAccessor;
import dev.engine_room.vanillin.mixin.CuboidItemModelWrapperAccessor;
import dev.engine_room.vanillin.mixin.RangeSelectItemModelAccessor;
import dev.engine_room.vanillin.mixin.SelectItemModelAccessor;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.item.ConditionalItemModel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.Materials;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.memory.MemoryBlock;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.SimpleModel;
import dev.engine_room.flywheel.lib.model.SimpleQuadMesh;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.engine_room.flywheel.lib.vertex.FullVertexView;
import dev.engine_room.vanillin.Vanillin;
//import dev.engine_room.vanillin.mixin.item.ItemOverridesAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//import net.minecraft.client.renderer.ItemBlockRenderTypes;
//import net.minecraft.client.renderer.block.model.BakedQuad;
//import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
//import net.minecraft.client.resources.model.BakedModel;
//import net.minecraft.client.resources.model.ModelResourceLocation;
//import net.minecraft.client.resources.model.MultiPartBakedModel;
//import net.minecraft.client.resources.model.SimpleBakedModel;
//import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
//import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;

public class ItemModels {
	public static final TagKey<Item> NO_INSTANCING = TagKey.create(Registries.ITEM, Vanillin.id("no_instancing"));

	private static final Model EMPTY_MODEL = new SimpleModel(List.of());
	private static final RendererReloadCache<BakedMeshKey, Mesh> MESH_CACHE = new RendererReloadCache<>(key -> bakeMesh(key.model(), key.displayContext()));
	private static final RendererReloadCache<BakedModelKey, Model> MODEL_CACHE = new RendererReloadCache<>(key -> bakeModel(key.model(), key.displayContext(), key.material(), key.foil()));

//	private static final ModelResourceLocation TRIDENT_MODEL = ModelResourceLocation.vanilla("trident", "inventory");
//	private static final ModelResourceLocation SPYGLASS_MODEL = ModelResourceLocation.vanilla("spyglass", "inventory");

//	private static final @Nullable Direction[] DIRECTIONS = new Direction[]{Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};

	private static final Set<Identifier> ALLOWED_OVERRIDES = new HashSet<>();

	static {
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("lefthanded"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("cooldown"));
//		ALLOWED_OVERRIDES.add(ItemModelGenerators.TRIM_TYPE_PREDICATE_ID);
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("custom_model_data"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("pull"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("brushing"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("pulling"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("filled"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("charged"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("firework"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("broken"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("cast"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("blocking"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("throwing"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("level"));
		ALLOWED_OVERRIDES.add(Identifier.withDefaultNamespace("tooting"));
	}

	public static boolean isSupported(ItemStack stack) {
		return !stack.is(NO_INSTANCING) && isSupported(getModel(stack), stack);
	}

//	private static boolean doesNotHaveItemColors(Item item) {
//		return VanillinXplat.INSTANCE.itemColors(item) == null;
//	}

	public static ItemModel getModel(ItemStack stack) {
		return Minecraft.getInstance()
				.getModelManager()
				.getItemModel(stack.get(DataComponents.ITEM_MODEL));
	}

	private static @Nullable ItemModel getDeeperModel(ItemModel model, ItemStack itemStack, @Nullable ClientLevel clientLevel) {
		Class<? extends ItemModel> c = model.getClass();

		if (c == CuboidItemModelWrapper.class) {
			return model;
		}

		if (c == SelectItemModel.class) {
			SelectItemModelAccessor selectItemModel = (SelectItemModelAccessor) model;
			return getDeeperModel(
					selectItemModel.vanillin$models().get(
						selectItemModel.vanillin$property().get(
								itemStack,
								null,
								null,
								42,
								ItemDisplayContext.GROUND
						),
						clientLevel
					),
					itemStack,
					clientLevel
			);
		}

		if (c == RangeSelectItemModel.class) {
			RangeSelectItemModelAccessor rangeSelectItemModel = (RangeSelectItemModelAccessor) model;
			float needle = rangeSelectItemModel.vanillin$property().get(
					itemStack,
					null,
					null,
					42
			);
			float[] haystack = rangeSelectItemModel.vanillin$thresholds();
			int index = 0;

			if (haystack.length < 16) {
				for(int i = 0; i < haystack.length; ++i) {
					if (haystack[i] > needle) {
						index = i - 1;
					}
				}

				index = haystack.length - 1;
			} else {
				int idx = Arrays.binarySearch(haystack, needle);
				if (idx < 0) {
					int insertionPoint = ~idx;
					index = insertionPoint - 1;
				} else {
					index = idx;
				}
			}

			return getDeeperModel(
					rangeSelectItemModel.vanillin$models()[index],
					itemStack,
					clientLevel
			);
		}

		if (c == ConditionalItemModel.class) {
			ConditionalItemModelAccessor rangeSelectItemModel = (ConditionalItemModelAccessor) model;
			boolean test = rangeSelectItemModel.vanillin$property().get(
					itemStack,
					null,
					null,
					42,
					ItemDisplayContext.GROUND
			);

			return getDeeperModel(
					test ? rangeSelectItemModel.vanillin$onTrue() : rangeSelectItemModel.vanillin$onFalse(),
					itemStack,
					clientLevel
			);
		}

		return null;
	}

	@Nullable
	public static ItemModel getActualItemModel(@Nullable ClientLevel clientLevel, ItemStack itemStack, ItemDisplayContext displayContext) {
		if (itemStack.isEmpty()) {
			return EmptyModel.INSTANCE;
		}

		var model = getModel(itemStack);

		boolean notEquipped = displayContext == ItemDisplayContext.GUI || displayContext == ItemDisplayContext.GROUND || displayContext == ItemDisplayContext.FIXED;
//		if (itemStack.is(Items.TRIDENT) && !notEquipped) {
//			return EmptyModel.INSTANCE;
//		}

		if (notEquipped) {
			ItemModel deeperModel = getDeeperModel(model, itemStack, clientLevel);

			if (deeperModel == null) {
				return EmptyModel.INSTANCE;
			}

			model = deeperModel;
		}

		Vanillin.LOGGER.info("getActualItemModel: {} {}", itemStack, model);

		return model;
	}

	public static boolean isSupported(ItemModel model, @Nullable ItemStack itemStack) {
		Class<? extends ItemModel> c = model.getClass();

		if (c == CuboidItemModelWrapper.class) {
			return ((CuboidItemModelWrapperAccessor)model).vanillin$tints().isEmpty(); // does not have item colors
		}

		if (itemStack == null) {
			return false;
		}

		ItemModel deeperModel = getDeeperModel(model, itemStack, null);

		return deeperModel != null && isSupported(deeperModel, itemStack);
	}

	public static Model get(Level level, ItemStack itemStack, ItemDisplayContext displayContext) {
//		boolean cull = displayContext == ItemDisplayContext.GUI || displayContext.firstPerson() || !(itemStack.getItem() instanceof BlockItem block) || !(block.getBlock() instanceof HalfTransparentBlock) && !(block.getBlock() instanceof StainedGlassPaneBlock);

		// Visuals all hold references to Level so use that as the parameter type for convenience and cast here.
		ClientLevel clientLevel = (level instanceof ClientLevel) ? (ClientLevel) level : null;

		ItemModel model = getActualItemModel(clientLevel, itemStack, displayContext);

		if (model == EmptyModel.INSTANCE) {
			return EMPTY_MODEL;
		}

		CuboidItemModelWrapperAccessor accessor = (CuboidItemModelWrapperAccessor) model;

		List<BakedQuad> quads = accessor.vanillin$quads().getAll();
		if (quads.isEmpty()) {
			return EMPTY_MODEL;
		}

		RenderType renderType = quads.getFirst().materialInfo().itemRenderType();

		Material material = ModelUtil.getItemMaterial(renderType);

//		RenderType renderType;
//		if (itemStack.getItem() instanceof BlockItem block) {
//			boolean translucent = block.getBlock() instanceof HalfTransparentBlock || block.getBlock() instanceof StainedGlassPaneBlock;
//			renderType = translucent ? Sheets.cutoutBlockItemSheet() : Sheets.translucentBlockItemSheet();
//		} else {
//			renderType = Sheets.cutoutItemSheet();
//		}
//
//		Material material = ModelUtil.getItemMaterial(renderType);
//
		if (material == null) {
			material = Materials.TRANSLUCENT_ITEM_ENTITY_ITEM;
		}
//
//		if (itemStack.getItem() instanceof BlockItem && material.transparency() == Transparency.TRANSLUCENT) {
//			material = SimpleMaterial.builderOf(material)
//					.transparency(Transparency.ORDER_INDEPENDENT)
//					.build();
//		}
//
//		// Visuals all hold references to Level so use that as the parameter type for convenience and cast here.
//		ClientLevel clientLevel = (level instanceof ClientLevel) ? (ClientLevel) level : null;
//
//		ItemModel model = getActualItemModel(clientLevel, itemStack, displayContext);
//
//		if (model == EmptyModel.INSTANCE) {
//			return EMPTY_MODEL;
//		}

		return MODEL_CACHE.get(new BakedModelKey(model, displayContext, material, itemStack.hasFoil()));
	}

	public static Model bakeModel(ItemModel model, ItemDisplayContext displayContext, Material material, boolean foil) {
		var mesh = MESH_CACHE.get(new BakedMeshKey(model, displayContext));

		if (foil) {
			return new SimpleModel(List.of(new Model.ConfiguredMesh(material, mesh), new Model.ConfiguredMesh(Materials.GLINT, mesh)));
		} else {
			return new SingleMeshModel(mesh, material);
		}
	}

	public static Mesh bakeMesh(ItemModel model, ItemDisplayContext displayContext) {
		CuboidItemModelWrapperAccessor accessor = ((CuboidItemModelWrapperAccessor)model);

		var poseStack = new PoseStack();

		accessor.vanillin$properties().transforms()
				.getTransform(displayContext)
				.apply(displayContext.leftHand(), poseStack.last());

		// Write all BakedQuads into a list first to get a count so we can allocate memory ahead of time.
		List<BakedQuad> allQuads = accessor.vanillin$quads().getAll();

		int vertexCount = allQuads.size() * 4;
		var memoryBlock = MemoryBlock.mallocTracked(vertexCount * FullVertexView.STRIDE);
		var meshVertices = new FullVertexView();

		meshVertices.nativeMemoryOwner(memoryBlock);
		meshVertices.ptr(memoryBlock.ptr());
		meshVertices.vertexCount(vertexCount);

		Vector4f position = new Vector4f();
		Vector3f normal = new Vector3f();

		Matrix4f poseMatrix = poseStack.last()
				.pose();
		Matrix3f normalMatrix = poseStack.last()
				.normal();

		int vertex = 0;

		for (BakedQuad quad : allQuads) {
			SodiumAnimatedTextureCompat.add(quad.materialInfo().sprite());

			Direction direction = quad.direction();

			normal.set(direction.getStepX(), direction.getStepY(), direction.getStepZ());
			normal.mul(normalMatrix);

			for (int k = 0; k < 4; k++) {
				position.set(quad.position(k), 1.0f);
				position.mul(poseMatrix);

				float u = UVPair.unpackU(quad.packedUV(k));
				float v = UVPair.unpackV(quad.packedUV(k));

				meshVertices.x(vertex, position.x());
				meshVertices.y(vertex, position.y());
				meshVertices.z(vertex, position.z());
				meshVertices.r(vertex, 1.0f);
				meshVertices.g(vertex, 1.0f);
				meshVertices.b(vertex, 1.0f);
				meshVertices.a(vertex, 1.0f);
				meshVertices.u(vertex, u);
				meshVertices.v(vertex, v);
				meshVertices.overlay(vertex, OverlayTexture.NO_OVERLAY);
				meshVertices.light(vertex, 0);
				meshVertices.normalX(vertex, normal.x());
				meshVertices.normalY(vertex, normal.y());
				meshVertices.normalZ(vertex, normal.z());

				vertex++;
			}
		}

		return new SimpleQuadMesh(meshVertices);
	}

	public record BakedModelKey(ItemModel model, ItemDisplayContext displayContext, Material material, boolean foil) {

	}

	public record BakedMeshKey(ItemModel model, ItemDisplayContext displayContext) {

	}
}
