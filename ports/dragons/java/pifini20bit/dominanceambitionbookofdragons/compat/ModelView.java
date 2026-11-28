package pifini20bit.dominanceambitionbookofdragons.compat;

import pifini20bit.dominanceambitionbookofdragons.compat.v20.ModelViewImpl;

public final class ModelView {
   private ModelView() {
   }

   public static void pushIdentity() {
      ModelViewImpl.pushIdentity();
   }

   public static void pop() {
      ModelViewImpl.pop();
   }
}
