package slimeknights.tconstruct.library.events;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import com.wildminds.port.neoforged.bus.api.Event;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InteractionSource;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import javax.annotation.Nullable;

public abstract class TinkerToolEvent extends Event {

  public enum Result {
    DENY, DEFAULT, ALLOW;
  }

  private Result result = Result.DEFAULT;

  public Result getResult() {
    return result;
  }

  public void setResult(Result result) {
    this.result = result;
  }

  private final ItemStack stack;
  private final IToolStackView tool;

  public TinkerToolEvent(ItemStack stack) {
    this(stack, ToolStack.from(stack));
  }

  public TinkerToolEvent(ItemStack stack, IToolStackView tool) {
    this.stack = stack;
    this.tool = tool;
  }


  /**
   * Event fired when a kama tries to harvest a crop. Set result to {@link Result#ALLOW} if you handled the harvest yourself. Set the result to {@link Result#DENY} if the block cannot be harvested.
   */
  public static class ToolHarvestEvent extends TinkerToolEvent {
    /**
     * Item context, note this is the original context, so some information (such as position) may not be accurate
     */
    private final UseOnContext context;
    private final ServerLevel world;
    private final BlockState state;
    private final BlockPos pos;
    private final InteractionSource source;

    public ToolHarvestEvent(IToolStackView tool, UseOnContext context, ServerLevel world, BlockState state, BlockPos pos, InteractionSource source) {
      super(getItem(context, source), tool);
      this.context = context;
      this.world = world;
      this.state = state;
      this.pos = pos;
      this.source = source;
    }

    /**
     * Gets the item for the event
     */
    private static ItemStack getItem(UseOnContext context, InteractionSource source) {
      Player player = context.getPlayer();
      if (player != null) {
        return player.getItemBySlot(source.getSlot(context.getHand()));
      }
      return context.getItemInHand();
    }

    /**
     * Gets the item for the event
     */
    private static ItemStack getItem(UseOnContext context, EquipmentSlot slotType) {
      Player player = context.getPlayer();
      if (player != null) {
        return player.getItemBySlot(slotType);
      }
      return context.getItemInHand();
    }

    @Nullable
    public Player getPlayer() {
      return context.getPlayer();
    }

    /**
     * Fires this event and posts the result
     */
    public Result fire() {
      NeoForge.EVENT_BUS.post(this);
      return getResult();
    }

    /**
     * Item context, note this is the original context, so some information (such as position) may not be accurate
     */
    public UseOnContext getContext() {
      return this.context;
    }

    public ServerLevel getWorld() {
      return this.world;
    }

    public BlockState getState() {
      return this.state;
    }

    public BlockPos getPos() {
      return this.pos;
    }

    public InteractionSource getSource() {
      return this.source;
    }
  }


  /**
   * Event fired when a kama or scythe tries to shear an entity
   */
  public static class ToolShearEvent extends TinkerToolEvent {
    private final Level world;
    private final Player player;
    private final Entity target;
    private final int fortune;

    public ToolShearEvent(ItemStack stack, IToolStackView tool, Level world, Player player, Entity target, int fortune) {
      super(stack, tool);
      this.world = world;
      this.player = player;
      this.target = target;
      this.fortune = fortune;
    }

    /**
     * Fires this event and posts the result
     */
    public Result fire() {
      NeoForge.EVENT_BUS.post(this);
      return getResult();
    }

    public Level getWorld() {
      return this.world;
    }

    public Player getPlayer() {
      return this.player;
    }

    public Entity getTarget() {
      return this.target;
    }

    public int getFortune() {
      return this.fortune;
    }
  }

  public TinkerToolEvent(final Result result, final ItemStack stack, final IToolStackView tool) {
    this.result = result;
    this.stack = stack;
    this.tool = tool;
  }

  public ItemStack getStack() {
    return this.stack;
  }

  public IToolStackView getTool() {
    return this.tool;
  }
}
