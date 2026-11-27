package com.wildminds.smithing;

import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * The tools a tool station puts together: which parts (the head first, then the handle, then the binding or guard),
 * what they mine, and how they hold up beside their head's material. A hammer breaks three by three.
 */
public enum ToolType {
   PICKAXE("pickaxe", List.of(Part.PICK_HEAD, Part.TOOL_HANDLE, Part.TOOL_BINDING), BlockTags.MINEABLE_WITH_PICKAXE, 1.0F, 1.0F, 1.0F, 1.0F, 1.2F),
   HATCHET("hatchet", List.of(Part.AXE_HEAD, Part.TOOL_HANDLE, Part.TOOL_BINDING), BlockTags.MINEABLE_WITH_AXE, 1.0F, 1.0F, 1.6F, 4.5F, 0.9F),
   SHOVEL("shovel", List.of(Part.SHOVEL_HEAD, Part.TOOL_HANDLE, Part.TOOL_BINDING), BlockTags.MINEABLE_WITH_SHOVEL, 1.0F, 1.0F, 1.0F, 1.5F, 1.0F),
   SWORD("sword", List.of(Part.SWORD_BLADE, Part.TOOL_HANDLE, Part.SWORD_GUARD), BlockTags.SWORD_EFFICIENT, 1.1F, 1.0F, 1.5F, 3.0F, 1.6F),
   HAMMER("hammer", List.of(Part.HAMMER_HEAD, Part.TOOL_HANDLE, Part.TOOL_BINDING), BlockTags.MINEABLE_WITH_PICKAXE, 2.5F, 0.4F, 1.8F, 4.0F, 0.8F);

   public final String id;
   public final List<Part> parts;
   public final TagKey<Block> mines;
   public final float durability;
   public final float speed;
   /** Times the head's damage, and the tool's own damage beside it. */
   public final float attackScale;
   public final float attackBase;
   /** Swings a second. */
   public final float attackSpeed;

   ToolType(String id, List<Part> parts, TagKey<Block> mines, float durability, float speed, float attackScale, float attackBase, float attackSpeed) {
      this.id = id;
      this.parts = parts;
      this.mines = mines;
      this.durability = durability;
      this.speed = speed;
      this.attackScale = attackScale;
      this.attackBase = attackBase;
      this.attackSpeed = attackSpeed;
   }

   /** The tool {@code parts} (in any order) make, if any. */
   public static @Nullable ToolType of(List<Part> parts) {
      for (ToolType t : values()) {
         if (parts.size() == t.parts.size() && parts.containsAll(t.parts) && t.parts.containsAll(parts)) {
            return t;
         }
      }

      return null;
   }

   /** A weapon rather than a digging tool (looting, not fortune). */
   public boolean weapon() {
      return this == SWORD;
   }
}
