package com.wildminds.liveengine.anim.core.molang;

import java.math.BigDecimal;

public sealed interface Node permits Node.Num, Node.Name, Node.Unary, Node.Binary, Node.Ternary, Node.Call, Node.Assign, Node.Block {
   int NEGATE = 0;
   int NOT = 1;
   int OR = 0;
   int AND = 1;
   int EQ = 2;
   int NE = 3;
   int LE = 4;
   int GE = 5;
   int LT = 6;
   int GT = 7;
   int ADD = 8;
   int SUB = 9;
   int MUL = 10;
   int DIV = 11;
   int MOD = 12;
   int POW = 13;

   static String print(Node node) {
      return text(node);
   }

   private static String text(Node node) {
      if (node instanceof Node.Num num) {
         double v = num.value();
         return Double.isFinite(v) ? BigDecimal.valueOf(v).toPlainString() : "0";
      } else if (node instanceof Node.Name name) {
         return name.name();
      } else if (node instanceof Node.Unary unary) {
         return (unary.op() == 0 ? "-(" : "!(") + text(unary.operand()) + ")";
      } else if (node instanceof Node.Binary binary) {
         String op = switch (binary.op()) {
            case 0 -> "||";
            case 1 -> "&&";
            case 2 -> "==";
            case 3 -> "!=";
            case 4 -> "<=";
            case 5 -> ">=";
            case 6 -> "<";
            case 7 -> ">";
            case 8 -> "+";
            case 9 -> "-";
            case 10 -> "*";
            case 11 -> "/";
            case 12 -> "%";
            default -> "^";
         };
         return "(" + text(binary.left()) + ") " + op + " (" + text(binary.right()) + ")";
      } else if (node instanceof Node.Ternary t) {
         return "(" + text(t.condition()) + ") ? (" + text(t.yes()) + ") : (" + text(t.no()) + ")";
      } else if (node instanceof Node.Call call) {
         StringBuilder out = new StringBuilder(call.name()).append('(');

         for (int i = 0; i < call.args().length; i++) {
            out.append(i == 0 ? "" : ", ").append(text(call.args()[i]));
         }

         return out.append(')').toString();
      } else if (node instanceof Node.Assign assign) {
         return assign.name() + " = " + text(assign.value());
      } else {
         Node.Block block = (Node.Block)node;
         StringBuilder out = new StringBuilder();

         for (int i = 0; i < block.statements().length; i++) {
            if (i > 0) {
               out.append("; ");
            }

            if (block.returns()[i]) {
               out.append("return ");
            }

            out.append(text(block.statements()[i]));
         }

         return out.toString();
      }
   }

   public record Assign(String name, Node value) implements Node {
   }

   public record Binary(int op, Node left, Node right) implements Node {
   }

   public record Block(Node[] statements, boolean[] returns) implements Node {
   }

   public record Call(String name, Node[] args) implements Node {
   }

   public record Name(String name) implements Node {
   }

   public record Num(double value) implements Node {
   }

   public record Ternary(Node condition, Node yes, Node no) implements Node {
   }

   public record Unary(int op, Node operand) implements Node {
   }
}
