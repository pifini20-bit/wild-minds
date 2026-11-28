package com.wildminds.liveengine.fauna.know;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.HeardSound;
import com.wildminds.liveengine.fauna.api.SensedItem;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.identity.Temper;

public interface FacultyContext {
   AnimalHandle handle();

   Temper temper();

   long now();

   SpeciesProfile species();

   List<HeardSound> mysteries();

   <T extends Record> List<T> stimuli(Class<T> var1);

   List<SensedItem> items();

   default boolean refusesFood(UUID courter) {
      return false;
   }

   Collection<Representation> known();

   Vec3 estimate(Representation var1);

   double reach();

   float space();

   <T extends Faculty> Optional<T> faculty(Class<T> var1);
}
