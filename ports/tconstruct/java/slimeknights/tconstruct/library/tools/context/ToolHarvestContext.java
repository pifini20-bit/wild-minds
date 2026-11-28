package slimeknights.tconstruct.library.tools.context;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import javax.annotation.Nullable;

/**
 * Context for harvest related modifier hooks
 */
public class ToolHarvestContext {
  /**
   * World containing the harvested block
   */
  private final ServerLevel world;
  /**
   * Living entity harvesting the block
   */
  private final LivingEntity living;
  /**
   * Player harvesting the block, null if not a player
   */
  @Nullable
  private final ServerPlayer player;
  @Nullable
  private final Projectile projectile;
  /**
   * State being harvested
   */
  private final BlockState state;
  /**
   * Position being harvested
   */
  private final BlockPos pos;
  /**
   * Side of the block being hit
   */
  private final Direction sideHit;
  /**
   * If true, this block can be harvested by the tool
   */
  private final boolean canHarvest;
  /**
   * If true, the tool is effective on the block
   */
  private final boolean isEffective;
  /* AOE context */
  /**
   * If true, this block is not the originally targeted block
   */
  private final boolean isAOE;
  /**
   * Originally targeted position for AOE blocks. Will be the same as {@link #pos} for the original block
   */
  private final BlockPos targetedPos;
  /**
   * Originally targeted block state. Will be the same as {@link #state} for the original block
   */
  private final BlockState targetedState;

  public ToolHarvestContext(ServerLevel world, ServerPlayer player, @Nullable Projectile projectile, BlockState state, BlockPos pos, Direction sideHit, boolean canHarvest, boolean isEffective) {
    this(world, player, player, projectile, state, pos, sideHit, canHarvest, isEffective, false, pos, state);
  }

  public ToolHarvestContext(ServerLevel world, ServerPlayer player, BlockState state, BlockPos pos, Direction sideHit, boolean canHarvest, boolean isEffective) {
    this(world, player, null, state, pos, sideHit, canHarvest, isEffective);
  }

  public ToolHarvestContext(ServerLevel world, LivingEntity living, BlockState state, BlockPos pos, Direction sideHit, boolean canHarvest, boolean isEffective) {
    this.world = world;
    this.living = living;
    this.player = living instanceof ServerPlayer ? (ServerPlayer) living : null;
    this.projectile = null;
    this.state = state;
    this.pos = pos;
    this.canHarvest = canHarvest;
    this.isEffective = isEffective;
    this.sideHit = sideHit;
    this.isAOE = false;
    this.targetedPos = pos;
    this.targetedState = state;
  }

  /**
   * Creates a copy of this context for the given position
   */
  public ToolHarvestContext forPosition(BlockPos pos, BlockState state) {
    return new ToolHarvestContext(world, living, player, projectile, state, pos, this.sideHit, state.canHarvestBlock(world, pos, player), true, true, targetedPos, targetedState);
  }

  /**
   * Checks if this is a projectile
   */
  public boolean isProjectile() {
    return projectile != null;
  }

  /**
   * World containing the harvested block
   */
  public ServerLevel getWorld() {
    return this.world;
  }

  /**
   * Living entity harvesting the block
   */
  public LivingEntity getLiving() {
    return this.living;
  }

  /**
   * Player harvesting the block, null if not a player
   */
  @Nullable
  public ServerPlayer getPlayer() {
    return this.player;
  }

  @Nullable
  public Projectile getProjectile() {
    return this.projectile;
  }

  /**
   * State being harvested
   */
  public BlockState getState() {
    return this.state;
  }

  /**
   * Position being harvested
   */
  public BlockPos getPos() {
    return this.pos;
  }

  /**
   * Side of the block being hit
   */
  public Direction getSideHit() {
    return this.sideHit;
  }

  /**
   * If true, this block can be harvested by the tool
   */
  public boolean canHarvest() {
    return this.canHarvest;
  }

  /**
   * If true, the tool is effective on the block
   */
  public boolean isEffective() {
    return this.isEffective;
  }

  /**
   * If true, this block is not the originally targeted block
   */
  public boolean isAOE() {
    return this.isAOE;
  }

  /**
   * Originally targeted position for AOE blocks. Will be the same as {@link #pos} for the original block
   */
  public BlockPos getTargetedPos() {
    return this.targetedPos;
  }

  /**
   * Originally targeted block state. Will be the same as {@link #state} for the original block
   */
  public BlockState getTargetedState() {
    return this.targetedState;
  }

  /**
   * Creates a new {@code ToolHarvestContext} instance.
   *
   * @param world World containing the harvested block
   * @param living Living entity harvesting the block
   * @param player Player harvesting the block, null if not a player
   * @param projectile
   * @param state State being harvested
   * @param pos Position being harvested
   * @param sideHit Side of the block being hit
   * @param canHarvest If true, this block can be harvested by the tool
   * @param isEffective If true, the tool is effective on the block
   * @param isAOE If true, this block is not the originally targeted block
   * @param targetedPos Originally targeted position for AOE blocks. Will be the same as {@link #pos} for the original block
   * @param targetedState Originally targeted block state. Will be the same as {@link #state} for the original block
   */
  private ToolHarvestContext(final ServerLevel world, final LivingEntity living, @Nullable final ServerPlayer player, @Nullable final Projectile projectile, final BlockState state, final BlockPos pos, final Direction sideHit, final boolean canHarvest, final boolean isEffective, final boolean isAOE, final BlockPos targetedPos, final BlockState targetedState) {
    this.world = world;
    this.living = living;
    this.player = player;
    this.projectile = projectile;
    this.state = state;
    this.pos = pos;
    this.sideHit = sideHit;
    this.canHarvest = canHarvest;
    this.isEffective = isEffective;
    this.isAOE = isAOE;
    this.targetedPos = targetedPos;
    this.targetedState = targetedState;
  }
}
