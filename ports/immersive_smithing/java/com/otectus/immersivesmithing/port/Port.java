package com.otectus.immersivesmithing.port;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.TransmuteRecipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.Stream;

/**
 * The 1.20.1 calls Immersive Smithing makes that 26.2 lost, in one place (Fabric 26.2 port): recipe ids and results,
 * ingredient contents, the 1.20.1 JSON forms of items and ingredients, and items and text on the network.
 */
public final class Port {
    // ---- Recipes: 26.2 keeps a recipe's id on its holder only ----

    private static final Map<Recipe<?>, Identifier> IDS = new WeakHashMap<>();

    /** The recipes of a manager as 1.20.1's {@code getRecipes()}, each one's id remembered for {@link #id}. */
    public static List<Recipe<?>> recipes(Collection<RecipeHolder<?>> holders) {
        List<Recipe<?>> out = new ArrayList<>(holders.size());
        synchronized (IDS) {
            for (RecipeHolder<?> holder : holders) {
                IDS.put(holder.value(), holder.id().identifier());
                out.add(holder.value());
            }
        }
        return out;
    }

    public static Identifier id(Recipe<?> recipe) {
        synchronized (IDS) {
            Identifier id = IDS.get(recipe);
            return id != null ? id : Identifier.fromNamespaceAndPath("immersive_smithing", "unknown_" + Integer.toHexString(System.identityHashCode(recipe)));
        }
    }

    /**
     * 1.20.1's {@code RecipeManager.replaceRecipes}: the manager then holds exactly these recipes (with the ids {@link #id}
     * knows), and its property sets and displays are rebuilt.
     */
    public static void replaceRecipes(net.minecraft.server.MinecraftServer server, Collection<Recipe<?>> recipes) {
        List<RecipeHolder<?>> holders = new ArrayList<>(recipes.size());
        for (Recipe<?> r : recipes) {
            holders.add(new RecipeHolder<>(net.minecraft.resources.ResourceKey.create(Registries.RECIPE, id(r)), r));
        }
        net.minecraft.world.item.crafting.RecipeManager manager = server.getRecipeManager();
        manager.recipes = net.minecraft.world.item.crafting.RecipeMap.create(holders);
        manager.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
    }

    /** A recipe's result as 1.20.1's {@code getResultItem}, for the recipe kinds that have a fixed one (else empty). */
    public static ItemStack result(Recipe<?> recipe) {
        ItemStackTemplate template = switch (recipe) {
            case ShapedRecipe r -> r.result;
            case ShapelessRecipe r -> r.result;
            case SmithingTransformRecipe r -> r.result;
            case TransmuteRecipe r -> r.result;
            case SingleItemRecipe r -> r.result();
            default -> null;
        };
        return template == null ? ItemStack.EMPTY : template.create();
    }

    /** A recipe's ingredients as 1.20.1's {@code getIngredients()}: shaped recipes keep their empty cells. */
    public static List<Ingredient> ingredients(Recipe<?> recipe) {
        return switch (recipe) {
            case ShapedRecipe r -> r.getIngredients().stream().map(o -> o.orElse(EMPTY)).toList();
            case ShapelessRecipe r -> List.copyOf(r.ingredients);
            case SmithingTransformRecipe r -> Stream.of(r.templateIngredient(), Optional.of(r.baseIngredient()), r.additionIngredient())
                    .map(o -> o.orElse(EMPTY)).toList();
            case SmithingTrimRecipe r -> Stream.of(r.templateIngredient(), Optional.of(r.baseIngredient()), r.additionIngredient())
                    .map(o -> o.orElse(EMPTY)).toList();
            case TransmuteRecipe r -> List.of(r.input, r.material);
            case SingleItemRecipe r -> List.of(r.input());
            default -> {
                try {
                    yield recipe.placementInfo().ingredients();
                } catch (RuntimeException e) {
                    yield List.of();
                }
            }
        };
    }

    public static boolean additionTest(SmithingTransformRecipe recipe, ItemStack stack) {
        return recipe.additionIngredient().map(i -> i.test(stack)).orElse(stack.isEmpty());
    }

    /** {@code Ingredient.of(ItemStack...)} of 1.20.1: the stacks' items. */
    public static Ingredient ofStacks(ItemStack... stacks) {
        List<Holder<Item>> items = new ArrayList<>();
        for (ItemStack s : stacks) if (!s.isEmpty()) items.add(s.typeHolder());
        return items.isEmpty() ? EMPTY : Ingredient.of(HolderSet.direct(items));
    }

    /** 1.20.1's {@code item.isValidRepairItem(stack, candidate)}: the repairable component. */
    public static boolean isValidRepairItem(ItemStack stack, ItemStack candidate) {
        net.minecraft.world.item.enchantment.Repairable repairable = stack.get(net.minecraft.core.component.DataComponents.REPAIRABLE);
        return repairable != null && repairable.isValidRepairItem(candidate);
    }

    /** Whether the stack's main-hand modifiers include attack damage (1.20.1's {@code getAttributeModifiers(MAINHAND)}). */
    public static boolean hasAttackDamage(ItemStack stack) {
        net.minecraft.world.item.component.ItemAttributeModifiers modifiers = stack.getOrDefault(
                net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        return modifiers.modifiers().stream().anyMatch(e -> e.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                && e.slot().test(net.minecraft.world.entity.EquipmentSlot.MAINHAND));
    }

    // ---- Ingredients ----

    /**
     * 26.2 has no empty ingredient (it refuses no items and air): this sentinel stands for one. It is never matched against
     * anything real (structure void is not an item players hold); {@link #isEmpty} and {@link #items} know it by identity.
     */
    public static final Ingredient EMPTY = Ingredient.of(Items.STRUCTURE_VOID);

    public static boolean isEmpty(Ingredient ingredient) {
        return ingredient == null || ingredient == EMPTY || ingredient.items().findAny().isEmpty();
    }

    /** An ingredient's items as 1.20.1's {@code getItems()}. */
    public static ItemStack[] items(Ingredient ingredient) {
        if (ingredient == null || ingredient == EMPTY) return new ItemStack[0];
        return ingredient.items().map(h -> new ItemStack(h)).filter(s -> !s.isEmpty()).toArray(ItemStack[]::new);
    }

    public static ItemStack[] items(Optional<Ingredient> ingredient) {
        return ingredient.map(Port::items).orElse(new ItemStack[0]);
    }

    /** An ingredient in JSON, as 1.20.1's {@code toJson()} wrote it ({@code {"item": ...}}, {@code {"tag": ...}} or a list). */
    public static JsonElement toJson(Ingredient ingredient) {
        if (isEmpty(ingredient)) return new JsonArray();
        return Ingredient.CODEC.encodeStart(JsonOps.INSTANCE, ingredient).result().map(Port::legacyIngredient).orElse(new JsonArray());
    }

    private static JsonElement legacyIngredient(JsonElement modern) {
        if (modern.isJsonPrimitive()) {
            String s = modern.getAsString();
            JsonObject o = new JsonObject();
            if (s.startsWith("#")) o.addProperty("tag", s.substring(1));
            else o.addProperty("item", s);
            return o;
        }
        if (modern.isJsonArray()) {
            JsonArray out = new JsonArray();
            for (JsonElement e : modern.getAsJsonArray()) out.add(legacyIngredient(e));
            return out.size() == 1 ? out.get(0) : out;
        }
        return modern;
    }

    /** An ingredient from JSON in 1.20.1's form ({@code {"item"}}, {@code {"tag"}}, a list of those) or 26.2's. */
    public static Ingredient ingredientFromJson(JsonElement json) {
        if (json == null || json.isJsonNull()) throw new JsonParseException("Missing ingredient");
        if (json.isJsonArray()) {
            List<Holder<Item>> items = new ArrayList<>();
            for (JsonElement e : json.getAsJsonArray()) ingredientFromJson(e).items().forEach(items::add);
            return items.isEmpty() ? EMPTY : Ingredient.of(HolderSet.direct(items));
        }
        if (json.isJsonObject()) {
            JsonObject o = json.getAsJsonObject();
            if (o.has("item")) return Ingredient.of(item(GsonHelper.getAsString(o, "item")));
            if (o.has("tag")) return tag(GsonHelper.getAsString(o, "tag"));
            throw new JsonParseException("Expected an item or a tag in " + json);
        }
        String s = json.getAsString();
        return s.startsWith("#") ? tag(s.substring(1)) : Ingredient.of(item(s));
    }

    private static Ingredient tag(String id) {
        return Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(TagKey.create(Registries.ITEM, Identifier.parse(id))));
    }

    private static Item item(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        if (item == Items.AIR && !id.equals("minecraft:air")) throw new JsonParseException("Unknown item '" + id + "'");
        return item;
    }

    /** An item stack from JSON in 1.20.1's form ({@code {"item", "count"}}) or 26.2's ({@code {"id", "count"}}); nbt is ignored. */
    public static ItemStack itemFromJson(JsonObject json) {
        String id = json.has("item") ? GsonHelper.getAsString(json, "item") : GsonHelper.getAsString(json, "id");
        return new ItemStack(item(id), GsonHelper.getAsInt(json, "count", 1));
    }

    public static JsonObject itemToJson(ItemStack stack) {
        JsonObject o = new JsonObject();
        o.add("item", new JsonPrimitive(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
        if (stack.getCount() != 1) o.addProperty("count", stack.getCount());
        return o;
    }

    // ---- Stacks saved in NBT (block entities, workpieces): 26.2 encodes them with the registries ----

    /** The registries stacks are saved and loaded with: the server's while one runs, else the client's (set by the port). */
    public static volatile net.minecraft.core.HolderLookup.Provider registries;

    private static net.minecraft.resources.RegistryOps<net.minecraft.nbt.Tag> ops() {
        net.minecraft.core.HolderLookup.Provider provider = registries;
        if (provider == null) provider = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        return provider.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
    }

    /** 1.20.1's {@code stack.save(new CompoundTag())}: an empty tag for an empty stack. */
    public static net.minecraft.nbt.CompoundTag saveStack(ItemStack stack) {
        if (stack.isEmpty()) return new net.minecraft.nbt.CompoundTag();
        return ItemStack.CODEC.encodeStart(ops(), stack).result()
                .filter(t -> t instanceof net.minecraft.nbt.CompoundTag).map(t -> (net.minecraft.nbt.CompoundTag) t)
                .orElseGet(net.minecraft.nbt.CompoundTag::new);
    }

    /** 1.20.1's {@code ItemStack.of(tag)}: empty for an empty or unreadable tag. */
    public static ItemStack loadStack(net.minecraft.nbt.CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        return ItemStack.CODEC.parse(ops(), tag).result().orElse(ItemStack.EMPTY);
    }

    // ---- Entity persistent data: 1.20.1's getPersistentData(), a persistent Fabric attachment ----

    public static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<net.minecraft.nbt.CompoundTag> PERSISTENT =
            net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(Identifier.fromNamespaceAndPath("immersive_smithing", "persistent"),
                    b -> b.persistent(net.minecraft.nbt.CompoundTag.CODEC).copyOnDeath().initializer(net.minecraft.nbt.CompoundTag::new));

    /** The entity's persistent data, changed in place (saved with the entity). */
    public static net.minecraft.nbt.CompoundTag persistentData(net.minecraft.world.entity.Entity entity) {
        return entity.getAttachedOrCreate(PERSISTENT);
    }

    // ---- Players ----

    /** The running server, while there is one (1.20.1's ServerLifecycleHooks.getCurrentServer()). */
    public static volatile net.minecraft.server.MinecraftServer server;

    /** 1.20.1's {@code ItemHandlerHelper.giveItemToPlayer}: into the inventory, the rest dropped at the player's feet. */
    public static void give(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false);
    }

    /** A fuel's burn time (1.20.1's ForgeHooks.getBurnTime): the running server's, else the client level's fuel values. */
    public static int burnTime(ItemStack stack) {
        net.minecraft.server.MinecraftServer running = server;
        if (running != null) return running.fuelValues().burnDuration(stack);
        net.minecraft.world.level.block.entity.FuelValues client = clientFuel;
        return client == null ? 0 : client.burnDuration(stack);
    }

    /** Set by the client half of the port when it joins a world. */
    public static volatile net.minecraft.world.level.block.entity.FuelValues clientFuel;

    // ---- Text in JSON ----

    public static Component componentFromJson(JsonElement json) {
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json).result().orElse(null);
    }

    public static Component componentFromJson(String json) {
        return componentFromJson(com.google.gson.JsonParser.parseString(json));
    }

    public static String componentToJson(Component component) {
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, component).result().map(JsonElement::toString).orElse("\"\"");
    }

    // ---- Network: 26.2 writes items and text with the registries' stream codecs ----

    public static void writeItem(FriendlyByteBuf buf, ItemStack stack) {
        ItemStack.OPTIONAL_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, stack);
    }

    public static ItemStack readItem(FriendlyByteBuf buf) {
        return ItemStack.OPTIONAL_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
    }

    public static void writeComponent(FriendlyByteBuf buf, Component component) {
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode((RegistryFriendlyByteBuf) buf, component);
    }

    public static Component readComponent(FriendlyByteBuf buf) {
        return ComponentSerialization.TRUSTED_STREAM_CODEC.decode((RegistryFriendlyByteBuf) buf);
    }

    public static void writeIngredient(FriendlyByteBuf buf, Ingredient ingredient) {
        List<Holder<Item>> items = ingredient.items().toList();
        buf.writeVarInt(items.size());
        for (Holder<Item> item : items) buf.writeIdentifier(BuiltInRegistries.ITEM.getKey(item.value()));
    }

    public static Ingredient readIngredient(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Holder<Item>> items = new ArrayList<>(n);
        for (int i = 0; i < n; i++) items.add(BuiltInRegistries.ITEM.wrapAsHolder(BuiltInRegistries.ITEM.getValue(buf.readIdentifier())));
        return items.isEmpty() ? EMPTY : Ingredient.of(HolderSet.direct(items));
    }

    private Port() {}
}
