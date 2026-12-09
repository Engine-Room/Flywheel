package dev.engine_room.vanillin.visuals;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.model.part.MeshTree;
import dev.engine_room.flywheel.lib.model.part.ModelTree;
import net.minecraft.client.model.geom.ModelLayers;

import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.jspecify.annotations.Nullable;

import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visual.TickableVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.part.InstanceTree;
import dev.engine_room.flywheel.lib.model.part.ModelTrees;
import dev.engine_room.flywheel.lib.visual.AbstractEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import dev.engine_room.vanillin.mixin.BlockModelRenderStateAccessor;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class MinecartVisual<T extends AbstractMinecart> extends AbstractEntityVisual<T> implements SimpleTickableVisual, SimpleDynamicVisual {
	private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/minecart/minecart.png");
	private static final Material MATERIAL = SimpleMaterial.builder()
			.texture(TEXTURE)
			.mipmap(false)
			.build();

	private static final Object2BooleanMap<BlockState> HAS_SPECIAL_RENDERER_CACHE = new Object2BooleanOpenHashMap<>();

	private static final BlockModelResolver BLOCK_MODEL_RESOLVER = new BlockModelResolver(Minecraft.getInstance().getModelManager());
	private static final BlockModelRenderState BLOCK_MODEL_RENDER_STATE = new BlockModelRenderState();
	private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();

	private static final ModelLayerLocation BODY_LAYER = ModelLayers.MINECART;

	private final InstanceTree instances;
	@Nullable
	private TransformedInstance contents;

	private final Matrix4fStack stack = new Matrix4fStack(2);

	private BlockState blockState;

	public MinecartVisual(VisualizationContext ctx, T entity, float partialTick, ModelLayerLocation layerLocation) {
		super(ctx, entity, partialTick);

		instances = InstanceTree.create(instancerProvider(), ModelTrees.of(BODY_LAYER, MATERIAL, () -> {
			MeshTree meshTree = MeshTree.of(BODY_LAYER);

			Map<String, ModelTree> children = new HashMap<>();

			Model sideModel = null;
			for (int i = 0; i < meshTree.childCount(); i++) {
				String childName = meshTree.childName(i);
				MeshTree childTree = meshTree.child(i);
				if (childName.equals("bottom")) { // bottom
					children.put(childName, new ModelTree(new SingleMeshModel(childTree.mesh(), MATERIAL), childTree.initialPose(), new HashMap<>()));
				} else { // side
					if (sideModel == null) {
						sideModel = new SingleMeshModel(childTree.mesh(), MATERIAL);
					}
					children.put(childName, new ModelTree(sideModel, childTree.initialPose(), new HashMap<>()));
				}
			}

			return new ModelTree(null, meshTree.initialPose(), children);
		}));
		blockState = entity.getDisplayBlockState();
		contents = createContentsInstance();

		updateInstances(partialTick);
		updateLight(partialTick);
	}

	@Nullable
	private TransformedInstance createContentsInstance() {
		RenderShape shape = blockState.getRenderShape();

		if (hasSpecialRenderer(blockState)) {
			instances.visible(false);
			return null;
		}

		if (shape == RenderShape.INVISIBLE) {
			return null;
		}

		return instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.block(blockState))
				.createInstance();
	}

	@Override
	public void tick(TickableVisual.Context context) {
		BlockState displayBlockState = entity.getDisplayBlockState();

		if (displayBlockState != blockState) {
			blockState = displayBlockState;
			if (contents != null) {
				contents.delete();
			}
			contents = createContentsInstance();
		}
	}

	@Override
	public void beginFrame(DynamicVisual.Context context) {
		if (!isVisible(context.frustum())) {
			return;
		}

		if (!instances.visible()) {
			return;
		}

		updateInstances(context.partialTick());
	}

	private void updateInstances(float partialTick) {
		stack.identity();

		double posX = Mth.lerp(partialTick, entity.xOld, entity.getX());
		double posY = Mth.lerp(partialTick, entity.yOld, entity.getY());
		double posZ = Mth.lerp(partialTick, entity.zOld, entity.getZ());

		var renderOrigin = renderOrigin();
		stack.translate((float) (posX - renderOrigin.getX()), (float) (posY - renderOrigin.getY()), (float) (posZ - renderOrigin.getZ()));

		long randomBits = entity.getId() * 493286711L;
		randomBits = randomBits * randomBits * 4392167121L + randomBits * 98761L;
		float nudgeX = (((float) (randomBits >> 16 & 7L) + 0.5f) / 8.0f - 0.5F) * 0.004f;
		float nudgeY = (((float) (randomBits >> 20 & 7L) + 0.5f) / 8.0f - 0.5F) * 0.004f;
		float nudgeZ = (((float) (randomBits >> 24 & 7L) + 0.5f) / 8.0f - 0.5F) * 0.004f;
		stack.translate(nudgeX, nudgeY, nudgeZ);

		MinecartBehavior behaviour = entity.getBehavior();
		if (behaviour instanceof NewMinecartBehavior nmb) {
			newRender(partialTick, nmb);
		} else if (behaviour instanceof OldMinecartBehavior omb) {
			oldRender(partialTick, omb, posX, posY, posZ);
		}

		float hurtTime = entity.getHurtTime() - partialTick;
		float damage = entity.getDamage() - partialTick;

		if (damage < 0) {
			damage = 0;
		}

		if (hurtTime > 0) {
			stack.rotateX((Mth.sin(hurtTime) * hurtTime * damage / 10.0F * (float) entity.getHurtDir()) * Mth.DEG_TO_RAD);
		}

		if (contents != null) {
			int displayOffset = entity.getDisplayOffset();
			stack.pushMatrix();
			stack.scale(0.75F, 0.75F, 0.75F);
			stack.translate(-0.5F, (float) (displayOffset - 8) / 16, 0.5F);
			stack.rotateY(90 * Mth.DEG_TO_RAD);
			updateContents(contents, stack, partialTick);
			stack.popMatrix();
		}

		stack.scale(-1.0F, -1.0F, 1.0F);
		instances.updateInstances(stack);

		// TODO: Use LightUpdatedVisual/ShaderLightVisual if possible.
		updateLight(partialTick);
	}

	private void newRender(float partialTick, NewMinecartBehavior behavior) {
		stack.rotateY(behavior.getCartLerpYRot(partialTick) * Mth.DEG_TO_RAD);
		stack.rotateZ(-behavior.getCartLerpXRot(partialTick) * Mth.DEG_TO_RAD);
		stack.translate(0.0F, 0.375F, 0.0F);
	}

	private void oldRender(float partialTick, OldMinecartBehavior behavior, double posX, double posY, double posZ) {
		Vec3 pos = behavior.getPos(posX, posY, posZ);
		float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
		float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
		if (pos != null) {
			Vec3 frontPos = behavior.getPosOffs(posX, posY, posZ, 0.3F);
			Vec3 backPos = behavior.getPosOffs(posX, posY, posZ, -0.3F);

			if (frontPos != null && backPos != null) {
				stack.translate((float) (pos.x - posX), (float) ((frontPos.y + backPos.y) / 2.0D - posY), (float) (pos.z - posZ));
				Vec3 vec = backPos.add(-frontPos.x, -frontPos.y, -frontPos.z);
				if (vec.length() != 0.0D) {
					vec = vec.normalize();
					yaw = (float) (Math.atan2(vec.z, vec.x) * 180.0D / Math.PI);
					pitch = (float) (Math.atan(vec.y) * 73.0D);
				}
			}
		}

		stack.translate(0.0F, 0.375F, 0.0F);
		stack.rotateY((180 - yaw) * Mth.DEG_TO_RAD);
		stack.rotateZ(-pitch * Mth.DEG_TO_RAD);
	}

	protected void updateContents(TransformedInstance contents, Matrix4f pose, float partialTick) {
		contents.setTransform(pose)
				.setChanged();
	}

	public void updateLight(float partialTick) {
		int packedLight = computePackedLight(partialTick);
		instances.traverse(instance -> {
			instance.light(packedLight)
					.setChanged();
		});
		FlatLit.relight(packedLight, contents);
	}

	@Override
	protected void _delete() {
		instances.delete();
		if (contents != null) {
			contents.delete();
		}
	}

	public static boolean shouldSkipRender(AbstractMinecart minecart) {
		BlockState state = minecart.getDisplayBlockState();
		if (state.getRenderShape() == RenderShape.INVISIBLE) {
			return true;
		} else {
			return !hasSpecialRenderer(state);
		}
	}

	private static boolean hasSpecialRenderer(BlockState state) {
		return HAS_SPECIAL_RENDERER_CACHE.computeIfAbsent(state, (BlockState k) -> {
			BLOCK_MODEL_RESOLVER.update(
					BLOCK_MODEL_RENDER_STATE,
					k,
					BLOCK_DISPLAY_CONTEXT
			);

			return ((BlockModelRenderStateAccessor) BLOCK_MODEL_RENDER_STATE).vanillin$getSpecialRenderer() != null;
		});
	}

	public static void clearSpecialRendererCache() {
		HAS_SPECIAL_RENDERER_CACHE.clear();
	}
}
