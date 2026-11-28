package pifini20bit.dominanceambitionbookofdragons.platform.forge;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import com.wildminds.port.forge.common.data.ExistingFileHelper;
import com.wildminds.port.forge.data.event.GatherDataEvent;
import com.wildminds.port.forge.eventbus.api.SubscribeEvent;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber;
import com.wildminds.port.forge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "dominanceambitionbookofdragons",
   bus = Bus.MOD
)
public class DataGenerators {
   @SubscribeEvent
   public static void gatherData(GatherDataEvent event) {
      DataGenerator generator = event.getGenerator();
      PackOutput packOutput = generator.getPackOutput();
      ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
      CompletableFuture<Provider> lookupProvider = event.getLookupProvider();
      generator.addProvider(event.includeServer(), new ModPoiTypeTagsProvider(packOutput, lookupProvider, "dominanceambitionbookofdragons", existingFileHelper));
   }
}
