package com.wildminds.liveengine.anim.core.molang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;

public final class Molang {
   private static final Map<String, Molang.Variable> VARIABLES = new ConcurrentHashMap<>();
   private static final Map<String, Double> CONSTANTS = Map.of("math.pi", Math.PI);

   private Molang() {
   }

   public static Molang.Variable variable(String name) {
      return VARIABLES.computeIfAbsent(normalize(name.toLowerCase(Locale.ROOT)), Molang.Variable::new);
   }

   public static Molang.Value constant(double value) {
      return new Molang.Constant(value);
   }

   public static Molang.Value parse(String source) {
      return compile(parseNode(source));
   }

   public static Molang.Value parseExpression(String source) {
      return compile(parseExpressionNode(source));
   }

   public static Node parseNode(String source) {
      String text = source.trim();

      try {
         return new Node.Num(Double.parseDouble(text));
      } catch (NumberFormatException var3) {
         return parseExpressionNode(text);
      }
   }

   public static Node parseExpressionNode(String source) {
      List<Node> statements = new ArrayList<>();
      List<Boolean> returns = new ArrayList<>();

      for (String split : source.toLowerCase(Locale.ROOT).trim().split(";")) {
         String line = split.trim();
         if (!line.isEmpty()) {
            boolean ret = line.startsWith("return ");
            Molang.Parser parser = new Molang.Parser(ret ? line.substring(7) : line);
            statements.add(parser.statement(!ret));
            returns.add(ret);
         }
      }

      if (statements.isEmpty()) {
         throw new IllegalArgumentException("an empty expression");
      } else if (statements.size() == 1) {
         return statements.get(0);
      } else {
         boolean[] stop = new boolean[statements.size()];

         for (int i = 0; i < stop.length; i++) {
            stop[i] = returns.get(i);
         }

         return new Node.Block(statements.toArray(new Node[0]), stop);
      }
   }

   public static Molang.Value compile(Node node) {
      return compile(node, new HashMap<>());
   }

   private static Molang.Value compile(Node node, Map<String, Molang.Variable> locals) {
      if (node instanceof Node.Num num) {
         return new Molang.Constant(num.value());
      } else if (node instanceof Node.Name name) {
         Molang.Variable local = locals.get(name.name());
         return local != null ? local : variable(name.name());
      } else if (node instanceof Node.Assign assign) {
         Molang.Variable target = assignable(assign.name(), locals);
         Molang.Value value = compile(assign.value(), locals);
         return () -> {
            double v = value.get();
            target.set(v);
            return v;
         };
      } else if (node instanceof Node.Unary unary) {
         Molang.Value v = compile(unary.operand(), locals);
         return unary.op() == 0 ? fold(() -> -v.get(), v) : fold(() -> v.get() == 0.0 ? 1.0 : 0.0, v);
      } else if (node instanceof Node.Binary binary) {
         Molang.Value a = compile(binary.left(), locals);
         Molang.Value b = compile(binary.right(), locals);

         return switch (binary.op()) {
            case 0 -> fold(() -> a.get() == 0.0 && b.get() == 0.0 ? 0.0 : 1.0, a, b);
            case 1 -> fold(() -> a.get() != 0.0 && b.get() != 0.0 ? 1.0 : 0.0, a, b);
            case 2 -> fold(() -> Math.abs(a.get() - b.get()) < 1.0E-5 ? 1.0 : 0.0, a, b);
            case 3 -> fold(() -> Math.abs(a.get() - b.get()) < 1.0E-5 ? 0.0 : 1.0, a, b);
            case 4 -> fold(() -> a.get() <= b.get() ? 1.0 : 0.0, a, b);
            case 5 -> fold(() -> a.get() >= b.get() ? 1.0 : 0.0, a, b);
            case 6 -> fold(() -> a.get() < b.get() ? 1.0 : 0.0, a, b);
            case 7 -> fold(() -> a.get() > b.get() ? 1.0 : 0.0, a, b);
            case 8 -> fold(() -> a.get() + b.get(), a, b);
            case 9 -> fold(() -> a.get() - b.get(), a, b);
            case 10 -> fold(() -> a.get() * b.get(), a, b);
            case 11 -> fold(() -> {
               double d = b.get();
               return a.get() / (d == 0.0 ? 1.0 : d);
            }, a, b);
            case 12 -> fold(() -> a.get() % b.get(), a, b);
            case 13 -> fold(() -> Math.pow(a.get(), b.get()), a, b);
            default -> throw new IllegalArgumentException("no operator " + binary.op());
         };
      } else if (node instanceof Node.Ternary ternary) {
         Molang.Value condition = compile(ternary.condition(), locals);
         Molang.Value yes = compile(ternary.yes(), locals);
         Molang.Value no = compile(ternary.no(), locals);
         return fold(() -> condition.get() != 0.0 ? yes.get() : no.get(), condition, yes, no);
      } else if (node instanceof Node.Call call) {
         Molang.Value[] args = new Molang.Value[call.args().length];

         for (int i = 0; i < args.length; i++) {
            args[i] = compile(call.args()[i], locals);
         }

         return Functions.call(call.name(), args);
      } else {
         Node.Block block = (Node.Block)node;
         Molang.Value[] all = new Molang.Value[block.statements().length];

         for (int i = 0; i < all.length; i++) {
            all[i] = compile(block.statements()[i], locals);
         }

         boolean[] stop = (boolean[])block.returns().clone();
         return () -> {
            double last = 0.0;

            for (int i = 0; i < all.length; i++) {
               last = all[i].get();
               if (stop[i]) {
                  return last;
               }
            }

            return last;
         };
      }
   }

   private static Molang.Variable assignable(String name, Map<String, Molang.Variable> locals) {
      Molang.Variable local = locals.get(name);
      if (local != null) {
         return local;
      } else if (!name.startsWith("temp.") && VARIABLES.containsKey(name)) {
         return VARIABLES.get(name);
      } else {
         Molang.Variable made = new Molang.Variable(name);
         locals.put(name, made);
         return made;
      }
   }

   static String normalize(String name) {
      if (name.length() > 2 && name.charAt(1) == '.') {
         switch (name.charAt(0)) {
            case 'c':
               return "context." + name.substring(2);
            case 'q':
               return "query." + name.substring(2);
            case 't':
               return "temp." + name.substring(2);
            case 'v':
               return "variable." + name.substring(2);
         }
      }

      return name;
   }

   static Molang.Value fold(Molang.Value value, Molang.Value... parts) {
      for (Molang.Value part : parts) {
         if (!part.constant()) {
            return value;
         }
      }

      return new Molang.Constant(value.get());
   }

   private record Constant(double value) implements Molang.Value {
      @Override
      public double get() {
         return this.value;
      }

      @Override
      public boolean constant() {
         return true;
      }
   }

   private static final class Parser {
      private final String text;
      private int at;

      Parser(String text) {
         this.text = text;
      }

      Node statement(boolean mayAssign) {
         if (mayAssign) {
            int mark = this.at;
            String name = this.peekName();
            if (name != null) {
               this.skipSpace();
               if (this.at < this.text.length()
                  && this.text.charAt(this.at) == '='
                  && (this.at + 1 >= this.text.length() || this.text.charAt(this.at + 1) != '=')) {
                  this.at++;
                  String target = Molang.normalize(name);
                  Node value = this.expression();
                  this.end();
                  return new Node.Assign(target, value);
               }
            }

            this.at = mark;
         }

         Node value = this.expression();
         this.end();
         return value;
      }

      private void end() {
         this.skipSpace();
         if (this.at < this.text.length()) {
            throw this.error("unexpected '" + this.text.charAt(this.at) + "'");
         }
      }

      private Node expression() {
         Node condition = this.or();
         if (this.eat("?")) {
            Node yes = this.expression();
            this.expect(":");
            Node no = this.expression();
            return new Node.Ternary(condition, yes, no);
         } else {
            return condition;
         }
      }

      private Node or() {
         Node left = this.and();

         while (this.eat("||")) {
            left = new Node.Binary(0, left, this.and());
         }

         return left;
      }

      private Node and() {
         Node left = this.equality();

         while (this.eat("&&")) {
            left = new Node.Binary(1, left, this.equality());
         }

         return left;
      }

      private Node equality() {
         Node left = this.comparison();

         while (true) {
            while (!this.eat("==")) {
               if (!this.eat("!=")) {
                  return left;
               }

               left = new Node.Binary(3, left, this.comparison());
            }

            left = new Node.Binary(2, left, this.comparison());
         }
      }

      private Node comparison() {
         Node left = this.additive();

         while (true) {
            while (!this.eat("<=")) {
               if (this.eat(">=")) {
                  left = new Node.Binary(5, left, this.additive());
               } else if (this.eat("<")) {
                  left = new Node.Binary(6, left, this.additive());
               } else {
                  if (!this.eat(">")) {
                     return left;
                  }

                  left = new Node.Binary(7, left, this.additive());
               }
            }

            left = new Node.Binary(4, left, this.additive());
         }
      }

      private Node additive() {
         Node left = this.multiplicative();

         while (true) {
            while (!this.eat("+")) {
               if (!this.peekMinus()) {
                  return left;
               }

               this.at++;
               left = new Node.Binary(9, left, this.multiplicative());
            }

            left = new Node.Binary(8, left, this.multiplicative());
         }
      }

      private Node multiplicative() {
         Node left = this.power();

         while (true) {
            while (!this.eat("*")) {
               if (this.eat("/")) {
                  left = new Node.Binary(11, left, this.power());
               } else {
                  if (!this.eat("%")) {
                     return left;
                  }

                  left = new Node.Binary(12, left, this.power());
               }
            }

            left = new Node.Binary(10, left, this.power());
         }
      }

      private Node power() {
         Node left = this.unary();

         while (this.eat("^")) {
            left = new Node.Binary(13, left, this.unary());
         }

         return left;
      }

      private Node unary() {
         if (this.eat("-")) {
            return new Node.Unary(0, this.unary());
         } else {
            return (Node)(this.eat("!") ? new Node.Unary(1, this.unary()) : this.primary());
         }
      }

      private Node primary() {
         this.skipSpace();
         if (this.at >= this.text.length()) {
            throw this.error("an expression ends early");
         } else {
            char c = this.text.charAt(this.at);
            if (c == '(') {
               this.at++;
               Node inner = this.expression();
               this.expect(")");
               return inner;
            } else if (!Character.isDigit(c) && c != '.') {
               String name = this.peekName();
               if (name == null) {
                  throw this.error("unexpected '" + c + "'");
               } else {
                  this.skipSpace();
                  if (this.at < this.text.length() && this.text.charAt(this.at) == '(') {
                     this.at++;
                     List<Node> args = new ArrayList<>();
                     this.skipSpace();
                     if (!this.eat(")")) {
                        do {
                           args.add(this.expression());
                        } while (this.eat(","));

                        this.expect(")");
                     }

                     Functions.check(name, args.size());
                     return new Node.Call(name, args.toArray(new Node[0]));
                  } else {
                     Double constant = Molang.CONSTANTS.get(name);
                     return (Node)(constant != null ? new Node.Num(constant) : new Node.Name(Molang.normalize(name)));
                  }
               }
            } else {
               return this.number();
            }
         }
      }

      private Node number() {
         int start = this.at;

         while (this.at < this.text.length() && (Character.isDigit(this.text.charAt(this.at)) || this.text.charAt(this.at) == '.')) {
            this.at++;
         }

         try {
            return new Node.Num(Double.parseDouble(this.text.substring(start, this.at)));
         } catch (NumberFormatException var3) {
            throw this.error("a bad number");
         }
      }

      private String peekName() {
         this.skipSpace();

         int start;
         for (start = this.at; this.at < this.text.length(); this.at++) {
            char c = this.text.charAt(this.at);
            if (!Character.isLetterOrDigit(c) && c != '_' && (c != '.' || this.at <= start)) {
               break;
            }
         }

         if (this.at != start && !Character.isDigit(this.text.charAt(start))) {
            return this.text.substring(start, this.at);
         } else {
            this.at = start;
            return null;
         }
      }

      private boolean peekMinus() {
         this.skipSpace();
         return this.at < this.text.length() && this.text.charAt(this.at) == '-';
      }

      private boolean eat(String token) {
         this.skipSpace();
         if (!this.text.startsWith(token, this.at)) {
            return false;
         } else if (token.length() == 1 && this.at + 1 < this.text.length() && this.text.charAt(this.at + 1) == '=' && "<>!=".indexOf(token.charAt(0)) >= 0) {
            return false;
         } else {
            this.at = this.at + token.length();
            return true;
         }
      }

      private void expect(String token) {
         if (!this.eat(token)) {
            throw this.error("expected '" + token + "'");
         }
      }

      private void skipSpace() {
         while (this.at < this.text.length() && Character.isWhitespace(this.text.charAt(this.at))) {
            this.at++;
         }
      }

      IllegalArgumentException error(String what) {
         return new IllegalArgumentException(what + " at " + this.at + " in '" + this.text + "'");
      }
   }

   public interface Value {
      double get();

      default boolean constant() {
         return false;
      }
   }

   public static final class Variable implements Molang.Value {
      private final String name;
      private volatile DoubleSupplier source;
      private volatile double value;

      Variable(String name) {
         this.name = name;
      }

      public String name() {
         return this.name;
      }

      public void set(DoubleSupplier source) {
         this.source = source;
      }

      public void set(double value) {
         this.source = null;
         this.value = value;
      }

      @Override
      public double get() {
         DoubleSupplier s = this.source;
         return s != null ? s.getAsDouble() : this.value;
      }
   }
}
