package slimeknights.tconstruct.library.modifiers.modules.build;

import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.ApiStatus.Internal;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.util.JsonHelper;
import slimeknights.mantle.util.typed.TypedMap;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ToolStatsModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.ModifierModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition;
import slimeknights.tconstruct.library.modifiers.modules.util.ModifierCondition.ConditionalModule;
import slimeknights.tconstruct.library.modifiers.modules.util.ModuleBuilder.Context;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.stat.IToolStat;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

public record SetStatModule<T>(IToolStat<T> stat, T value, ModifierCondition<IToolContext> condition)
   implements ModifierModule,
   ToolStatsModifierHook,
   ConditionalModule<IToolContext> {
   private static final List<ModuleHook<?>> DEFAULT_HOOKS = HookProvider.defaultHooks(ModifierHooks.TOOL_STATS);
   public static final RecordLoadable<SetStatModule<?>> LOADER = new RecordLoadable<SetStatModule<?>>() {
      public SetStatModule<?> deserialize(JsonObject json, TypedMap context) {
         return deserialize(json, ToolStats.LOADER.getIfPresent(json, "stat", context), context);
      }

      private static <T> SetStatModule<T> deserialize(JsonObject json, IToolStat<T> stat, TypedMap context) {
         return new SetStatModule<>(stat, stat.deserialize(JsonHelper.getElement(json, "value")), ModifierCondition.CONTEXT_FIELD.get(json, context));
      }

      public void serialize(SetStatModule<?> object, JsonObject json) {
         ModifierCondition.CONTEXT_FIELD.serialize(object, json);
         json.add("stat", ToolStats.LOADER.serialize(object.stat));
         serializeValue(object, json);
      }

      private static <T> void serializeValue(SetStatModule<T> module, JsonObject json) {
         json.add("value", module.stat.serialize(module.value));
      }

      public SetStatModule<?> decode(FriendlyByteBuf buffer, TypedMap context) {
         return decode(buffer, ToolStats.LOADER.decode(buffer, context), context);
      }

      private static <T> SetStatModule<T> decode(FriendlyByteBuf buffer, IToolStat<T> stat, TypedMap context) {
         return new SetStatModule<>(stat, stat.fromNetwork(buffer), ModifierCondition.CONTEXT_FIELD.decode(buffer, context));
      }

      public void encode(FriendlyByteBuf buffer, SetStatModule<?> object) {
         ToolStats.LOADER.encode(buffer, object.stat);
         writeValue(object, buffer);
         ModifierCondition.CONTEXT_FIELD.encode(buffer, object);
      }

      private static <T> void writeValue(SetStatModule<T> object, FriendlyByteBuf buffer) {
         object.stat.toNetwork(buffer, object.value);
      }
   };

   @Internal
   public SetStatModule(IToolStat<T> stat, T value, ModifierCondition<IToolContext> condition) {
      this.stat = stat;
      this.value = value;
      this.condition = condition;
   }

   @Override
   public void addToolStats(IToolContext context, ModifierEntry modifier, ModifierStatsBuilder builder) {
      if (this.condition.matches(context, modifier) && this.stat.supports(context.getItem())) {
         this.stat.update(builder, this.value);
      }
   }

   @Override
   public List<ModuleHook<?>> getDefaultHooks() {
      return DEFAULT_HOOKS;
   }

   @Override
   public RecordLoadable<SetStatModule<?>> getLoader() {
      return LOADER;
   }

   public static <T> SetStatModule.Builder<T> set(IToolStat<T> stat) {
      return new SetStatModule.Builder<>(stat);
   }

   public static class Builder<T> extends Context<SetStatModule.Builder<T>> {
      private final IToolStat<T> stat;

      public SetStatModule<T> value(T value) {
         return new SetStatModule<>(this.stat, value, this.condition);
      }

      private Builder(IToolStat<T> stat) {
         this.stat = stat;
      }
   }
}
