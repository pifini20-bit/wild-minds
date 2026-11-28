package com.wildminds.liveengine.anim.core.molang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Expression {
   private static final Pattern QUERY = Pattern.compile("\\bquery\\.([a-zA-Z_][a-zA-Z0-9_]*)");
   private static final Pattern SHORT_PREFIX = Pattern.compile("\\bq\\.");
   private final String source;
   private final Molang.Value value;
   private final List<String> queries;
   private final String error;

   private Expression(String source, Molang.Value value, List<String> queries, String error) {
      this.source = source;
      this.value = value;
      this.queries = queries;
      this.error = error;
   }

   public static Expression parse(String source) {
      if (source != null && !source.isBlank()) {
         String normalised = SHORT_PREFIX.matcher(source).replaceAll("query.").toLowerCase(Locale.ROOT);
         List<String> queries = new ArrayList<>();
         Matcher m = QUERY.matcher(normalised);

         while (m.find()) {
            queries.add(m.group(1));
         }

         try {
            Molang.Value value = Molang.parseExpression(normalised);
            return new Expression(source, value, List.copyOf(queries), null);
         } catch (RuntimeException var6) {
            String why = var6.getMessage() == null ? var6.getClass().getSimpleName() : var6.getMessage();
            return new Expression(source, null, List.copyOf(queries), "could not parse (" + why + ")");
         }
      } else {
         return new Expression(source, null, List.of(), null);
      }
   }

   public boolean present() {
      return this.source != null && !this.source.isBlank();
   }

   public boolean valid() {
      return this.value != null;
   }

   public String error() {
      return this.error;
   }

   public String source() {
      return this.source;
   }

   public List<String> queries() {
      return this.queries;
   }

   public double eval() {
      return this.eval(0.0);
   }

   public double eval(double fallback) {
      if (this.value == null) {
         return fallback;
      } else {
         try {
            return this.value.get();
         } catch (RuntimeException var4) {
            return fallback;
         }
      }
   }
}
