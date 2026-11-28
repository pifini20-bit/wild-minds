package com.wildminds.liveengine.platform;

import java.lang.StackWalker.Option;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.helpers.NOPLogger;

public final class Logs {
   private static final boolean DEV = present("com.wildminds.liveengine.fauna.debug.FaunaCommand");
   private static final StackWalker WALKER = StackWalker.getInstance(Option.RETAIN_CLASS_REFERENCE);

   private Logs() {
   }

   private static boolean present(String name) {
      try {
         Class.forName(name, false, Logs.class.getClassLoader());
         return true;
      } catch (ClassNotFoundException var2) {
         return false;
      }
   }

   public static boolean dev() {
      return DEV;
   }

   public static Logger get() {
      return (Logger)(DEV ? LoggerFactory.getLogger(WALKER.getCallerClass()) : NOPLogger.NOP_LOGGER);
   }

   public static Logger get(Class<?> owner) {
      return (Logger)(DEV ? LoggerFactory.getLogger(owner) : NOPLogger.NOP_LOGGER);
   }

   public static Logger get(String name) {
      return (Logger)(DEV ? LoggerFactory.getLogger(name) : NOPLogger.NOP_LOGGER);
   }
}
