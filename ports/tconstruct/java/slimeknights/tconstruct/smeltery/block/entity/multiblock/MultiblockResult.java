package slimeknights.tconstruct.smeltery.block.entity.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import javax.annotation.Nullable;

/**
 * Result of attempting to form a multiblock, for error message and the position causing the error
 */
public final class MultiblockResult {
  /**
   * Successful result, used when no error
   */
  public static final MultiblockResult SUCCESS = new MultiblockResult(true, null, Component.empty());
  /**
   * If true, this result was successful
   */
  private final boolean success;
  /**
   * Position to highlight for errors
   */
  @Nullable
  private final BlockPos pos;
  /**
   * Message to display for errors
   */
  private final Component message;

  /**
   * Creates an error for the given arguments
   * @param pos  Position that caused the issue, may be null if no position
   * @return  Multiblock result
   */
  public static MultiblockResult error(@Nullable BlockPos pos, Component error) {
    return new MultiblockResult(false, pos, error);
  }

  /**
   * Creates an error for the given arguments
   * @param pos     Position that caused the issue, may be null if no position
   * @param key     Translation key
   * @param params  Error parameters
   * @return  Multiblock result
   */
  public static MultiblockResult error(@Nullable BlockPos pos, String key, Object... params) {
    return error(pos, Component.translatable(key, params));
  }

  /**
   * If true, this result was successful
   */
  public boolean isSuccess() {
    return this.success;
  }

  /**
   * Position to highlight for errors
   */
  @Nullable
  public BlockPos getPos() {
    return this.pos;
  }

  /**
   * Message to display for errors
   */
  public Component getMessage() {
    return this.message;
  }

  /**
   * Creates a new {@code MultiblockResult} instance.
   *
   * @param success If true, this result was successful
   * @param pos Position to highlight for errors
   * @param message Message to display for errors
   */
  private MultiblockResult(final boolean success, @Nullable final BlockPos pos, final Component message) {
    this.success = success;
    this.pos = pos;
    this.message = message;
  }
}
