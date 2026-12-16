package dev.engine_room.vanillin.visuals;

import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.vanillin.Vanillin;
import dev.engine_room.vanillin.mixin.BlockStateModelWrapperAccessor;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.BlockStateModelWrapper;

import org.joml.Matrix4f;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.EntityVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.baked.BlockModelBuilder;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.engine_room.flywheel.lib.visual.AbstractVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.vanillin.item.ItemModels;
import net.minecraft.client.Minecraft;
//import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BlockStateDefinitions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

public class ItemFrameVisual extends AbstractVisual implements EntityVisual<ItemFrame>, SimpleDynamicVisual {
	public static final RendererReloadCache<BlockState, Model> BLOCK_STATE = new RendererReloadCache<>(state -> {
		BlockModel blockModel = Minecraft.getInstance()
				.getModelManager()
				.getBlockModelSet()
				.get(state);

		BlockStateModelWrapperAccessor accessor = (BlockStateModelWrapperAccessor) blockModel;

		return new BlockModelBuilder(accessor.vanillin$model())
				.build();
	});

	private final Matrix4f baseTransform = new Matrix4f();

	private final TransformedInstance frame;
	private final TransformedInstance item;
	private final ItemFrame entity;
	private BlockState lastFrameBlockState;
	private ItemStack lastItemStack;

	public ItemFrameVisual(VisualizationContext ctx, ItemFrame entity, float partialTick) {
		super(ctx, entity.level(), partialTick);

		this.entity = entity;

		lastItemStack = entity.getItem()
				.copy();

		lastFrameBlockState = getFrameBlockState(entity, lastItemStack);
		var frameModel = BLOCK_STATE.get(lastFrameBlockState);

		frame = ctx.instancerProvider()
				.instancer(InstanceTypes.TRANSFORMED, frameModel)
				.createInstance();

		frame.setTransform(baseTransform);

		item = ctx.instancerProvider()
				.instancer(InstanceTypes.TRANSFORMED, ItemModels.get(level, lastItemStack, ItemDisplayContext.FIXED))
				.createInstance();

		animate(partialTick);
	}

	public static boolean shouldVisualize(ItemFrame entity) {
		// We don't support map rendering, and we can't support exotic item models.
		ItemStack stack = entity.getItem();
		return stack.isEmpty() || (!stack.is(Items.FILLED_MAP) && ItemModels.isSupported(stack, ItemDisplayContext.FIXED));
	}

	@Override
	public void beginFrame(Context ctx) {
		animate(ctx.partialTick());
	}

	public void animate(float partialTick) {
		int light = (
				getBlockLightLevel(entity.getPos()) << 4
						| getSkyLightLevel(entity.getPos()) << 20
		);
//		var light = LightTexture.pack(getBlockLightLevel(entity.getPos()), getSkyLightLevel(entity.getPos()));

		boolean invisible = entity.isInvisible();

		Direction direction = entity.getDirection();
		var origin = visualizationContext.renderOrigin();

		float d = 0.46875f;

		float x = (float) (entity.getX() - origin.getX() + direction.getStepX() * d);
		float y = (float) (entity.getY() - origin.getY() + direction.getStepY() * d);
		float z = (float) (entity.getZ() - origin.getZ() + direction.getStepZ() * d);

		baseTransform.translation(x, y, z);
		baseTransform.rotateXYZ(Mth.DEG_TO_RAD * entity.getXRot(), Mth.DEG_TO_RAD * (180.0f - entity.getYRot()), 0.0f);

		var stack = entity.getItem();
		var frameBlockState = getFrameBlockState(entity, stack);

		if (frameBlockState != lastFrameBlockState) {
			visualizationContext.instancerProvider()
					.instancer(InstanceTypes.TRANSFORMED, BLOCK_STATE.get(frameBlockState))
					.stealInstance(frame);
			lastFrameBlockState = frameBlockState;
		}

		frame.setVisible(!invisible);

		frame.setTransform(baseTransform)
				.translate(-0.5f, -0.5f, -0.5f)
				.light(light)
				.setChanged();

		if (!ItemStack.matches(lastItemStack, stack)) {
			lastItemStack = stack.copy();
			visualizationContext.instancerProvider()
					.instancer(InstanceTypes.TRANSFORMED, ItemModels.get(level, lastItemStack, ItemDisplayContext.FIXED))
					.stealInstance(item);
		}

		item.setTransform(baseTransform);

		if (invisible) {
			item.translate(0.0F, 0.0F, 0.5F);
		} else {
			item.translate(0.0F, 0.0F, 0.4375F);
		}

		int i = entity.hasFramedMap() ? entity.getRotation() % 4 * 2 : entity.getRotation();

		item.rotateZDegrees(i * 360.0F / 8.0F);

		item.scale(0.5F, 0.5F, 0.5F);

		item.light(getLightVal(15728880, light))
				.setChanged();
	}

	@Override
	public void update(float partialTick) {

	}

	@Override
	protected void _delete() {
		frame.delete();
		item.delete();
	}

	private int getLightVal(int glowLightVal, int regularLightVal) {
		return entity.getType() == EntityType.GLOW_ITEM_FRAME ? glowLightVal : regularLightVal;
	}

	protected int getSkyLightLevel(BlockPos pos) {
		return level.getBrightness(LightLayer.SKY, pos);
	}

	protected int getBlockLightLevelBase(BlockPos pos) {
		return entity.isOnFire() ? 15 : level.getBrightness(LightLayer.BLOCK, pos);
	}

	protected int getBlockLightLevel(BlockPos pos) {
		return entity.getType() == EntityType.GLOW_ITEM_FRAME ? Math.max(5, getBlockLightLevelBase(pos)) : getBlockLightLevelBase(pos);
	}

	public static BlockState getFrameBlockState(ItemFrame entity, ItemStack item) {
		boolean isGlowFrame = entity.getType() == EntityType.GLOW_ITEM_FRAME;
		boolean map = !item.isEmpty() && entity.getFramedMapId(item) != null;
		return BlockStateDefinitions.getItemFrameFakeState(isGlowFrame, map);
	}
}
