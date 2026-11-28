package pifini20bit.dominanceambitionbookofdragons.platform.forge;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.PoiTypeTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.PoiTypeTags;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

public class ModPoiTypeTagsProvider extends PoiTypeTagsProvider {
   public ModPoiTypeTagsProvider(PackOutput pOutput, CompletableFuture<Provider> pProvider, String modId, @Nullable ExistingFileHelper existingFileHelper) {
      super(pOutput, pProvider, "dominanceambitionbookofdragons", existingFileHelper);
   }

   protected void addTags(Provider pProvider) {
      this.tag(PoiTypeTags.ACQUIRABLE_JOB_SITE).addOptional(ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "viking_poi"));
   }
}
