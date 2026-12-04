package com.wildminds.liveengine.compat;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;

/**
 * 1.20's SimpleContainer with its listeners: 26.2 dropped addListener/removeListener and the
 * net.minecraft.world.ContainerListener interface, so setChanged() tells nobody. This puts them back.
 */
public class ListenedContainer extends SimpleContainer {
   private List<ListenedContainer.Listener> listeners;

   public ListenedContainer(int size) {
      super(size);
   }

   public void addListener(ListenedContainer.Listener listener) {
      if (this.listeners == null) {
         this.listeners = new ArrayList<>();
      }

      this.listeners.add(listener);
   }

   public void removeListener(ListenedContainer.Listener listener) {
      if (this.listeners != null) {
         this.listeners.remove(listener);
      }
   }

   @Override
   public void setChanged() {
      if (this.listeners != null) {
         for (ListenedContainer.Listener listener : this.listeners) {
            listener.containerChanged(this);
         }
      }
   }

   @FunctionalInterface
   public interface Listener {
      void containerChanged(Container container);
   }
}
