package com.example.kyrsavaya_generator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Generator {
    private ArrayList<outToken> outToken;
    private List<String> keywords = new ArrayList<>(Token.SpecialWords);
    private List<String> symbols;
    private List<String> literals;
    private List<String> idents;
    private int possition;
    private StringBuilder outS = new StringBuilder();
    private List<String> slotNames = new ArrayList<>();
    private int labelCounter = 0;

    public Generator(ArrayList<outToken> outToken) {
        this.outToken = outToken;
        this.symbols = Lexer.getSymbols();
        this.literals = Lexer.getLiterals();
        this.idents = Lexer.getIdents();
    }

    private String value(outToken t) {
        switch (t.ListCode) {
            case 'K': return keywords.get(t.Position);
            case 'S': return symbols.get(t.Position);
            case 'L': return literals.get(t.Position);
            case 'I': return idents.get(t.Position);
            default:  return null;
        }
    }

    private outToken current() {
        return possition < outToken.size() ? outToken.get(possition) : null;
    }

    private boolean isSPecS(String s) {
        return current() != null && current().ListCode == 'S' && value(current()).equals(s);
    }

    private boolean isKeyW(String s) {
        return current() != null && current().ListCode == 'K' && value(current()).equals(s);
    }

    private boolean sdvig(String s) {
        if (isSPecS(s)) { possition++; return true; }
        return false;
    }

    private int slot(String name) {
        int i = slotNames.indexOf(name);
        if (i < 0) { slotNames.add(name); i = slotNames.size() - 1; }
        return i;
    }

    private String newLabel() {
        return "L" + (labelCounter++);
    }

    private void emit(String s) {
        outS.append("    ").append(s).append("\n");
    }

    private void mark(String s) {
        outS.append(s).append(":\n");
    }

    public String generator() {
        outS.append("public static main([Ljava/lang/String;)V\n");
        while (current() != null && !isSPecS("{")) possition++;
        sdvig("{");
        list_oper();
        sdvig("}");
        emit("return");
        return outS.toString();
    }

    private void list_oper() {
        while (current() != null && !isSPecS("}")) {
            if (isKeyW("val") || isKeyW("var")) {
                mark(newLabel());
                obyavl();
            } else if (isKeyW("when")) {
                mark(newLabel());
                when2(false);
            } else if (current().ListCode == 'I') {
                mark(newLabel());
                prisv();
            } else {
                possition++;
            }
        }
    }

    private void obyavl() {
        possition++;

        List<String> names = new ArrayList<>();
        if (current() != null && current().ListCode == 'I') {
            names.add(value(current()));
            possition++;
        }
        while (sdvig(",")) {
            if (current() != null && current().ListCode == 'I') {
                names.add(value(current()));
                possition++;
            }
        }
        if (sdvig(":")) {
            if (current() != null) possition++;
        }

        boolean hasInit = sdvig("=");
        if (hasInit) znachenie();
        else emit("iconst_0");

        if (names.size() > 1) {
            int tmp = slotNames.size();
            slotNames.add("__tmp" + tmp);
            emit("istore " + tmp);

            for (String name : names) {
                emit("iload " + tmp);
                emit("istore " + slot(name));
            }
        } else if (names.size() == 1) {
            emit("istore " + slot(names.get(0)));
        }
    }

    private void prisv() {
        String name = value(current());
        possition++;
        sdvig("=");
        if (isKeyW("when")) when2(true);
        else znachenie();
        emit("istore " + slot(name));
    }

    private void znachenie() {
        if (isKeyW("when")) when2(true);
        else vyrazh();
    }

    private void vyrazh() {
        slag();
        while (current() != null && current().ListCode == 'S') {
            String op = value(current());
            if (op.equals("+") || op.equals("-")) {
                possition++;
                slag();
                emit(op.equals("+") ? "iadd" : "isub");
            } else break;
        }
    }

    private void slag() {
        mnozh();
        while (current() != null && current().ListCode == 'S') {
            String op = value(current());
            if (op.equals("*") || op.equals("/") || op.equals("%")) {
                possition++;
                mnozh();
                if (op.equals("*")) emit("imul");
                else if (op.equals("/")) emit("idiv");
                else emit("irem");
            } else break;
        }
    }

    private void mnozh() {
        if (current() == null) return;
        if (sdvig("(")) {
            vyrazh();
            sdvig(")");
            return;
        }
        if (current().ListCode == 'L') {
            String lit = value(current());
            possition++;
            emitLiteral(lit);
            return;
        }
        if (current().ListCode == 'I') {
            String name = value(current());
            possition++;
            emit("iload " + slot(name));
            return;
        }
        possition++;
    }

    private void emitLiteral(String lit) {
        if (lit.startsWith("'") && lit.endsWith("'") && lit.length() >= 3) {
            emit("bipush " + (int) lit.charAt(1));
            return;
        }
        try {
            int v = Integer.parseInt(lit);
            if (v >= -1 && v <= 5) emit("iconst_" + (v == -1 ? "m1" : v));
            else if (v >= -128 && v <= 127) emit("bipush " + v);
            else if (v >= -32768 && v <= 32767) emit("sipush " + v);
            else emit("ldc " + v);
        } catch (NumberFormatException e) {
            emit("ldc " + lit);
        }
    }


    private void when2(boolean isVyrazh) {
        possition++; // when
        sdvig("(");
        String sel = value(current());
        possition++;
        emit("iload " + slot(sel));
        sdvig(")");
        sdvig("{");

        Map<Integer, String> cases = new LinkedHashMap<>();
        String defaultLabel = null;
        List<String> branchLabels = new ArrayList<>();
        List<String> branchBodies = new ArrayList<>();

        while (current() != null && !isSPecS("}")) {
            List<Integer> keys = new ArrayList<>();
            int rangeLo = 0, rangeHi = -1;
            boolean isRange = false;
            boolean isElse = false;

            if (isKeyW("in")) {
                possition++;
                isRange = true;
                rangeLo = parseLit(current()); possition++;
                sdvig("..");
                rangeHi = parseLit(current()); possition++;
            } else if (isKeyW("else")) {
                possition++;
                isElse = true;
            } else {
                if (current() != null && current().ListCode == 'L') {
                    keys.add(parseLit(current())); possition++;
                }
                while (sdvig(",")) {
                    if (current() != null && current().ListCode == 'L') {
                        keys.add(parseLit(current())); possition++;
                    }
                }
            }

            sdvig("->");
            String bodyLabel = newLabel();
            if (isElse) defaultLabel = bodyLabel;
            else if (isRange) {
                for (int k = rangeLo; k <= rangeHi; k++) cases.put(k, bodyLabel);
            } else {
                for (int k : keys) cases.put(k, bodyLabel);
            }

            StringBuilder saveOut = new StringBuilder(outS);
            if (isSPecS("{")) {
                sdvig("{");
                if (isVyrazh) vyrazh(); else list_oper();
                sdvig("}");
            } else if (!isVyrazh && isKeyW("when")) {
                when2(false);
            } else {
                if (isVyrazh) vyrazh();
                else prisv();
            }
            String bodyText = outS.substring(saveOut.length());
            outS = saveOut;

            branchLabels.add(bodyLabel);
            branchBodies.add(bodyText);
        }

        outS.append("    tableswitch\n");
        int lo = minKey(cases), hi = maxKey(cases);
        for (int k = lo; k <= hi; k++) {
            String lbl = cases.getOrDefault(k, defaultLabel);
            outS.append("      ").append(k).append(": ").append(lbl).append("\n");
        }
        outS.append("      default: ").append(defaultLabel).append("\n");

        String endLabel = newLabel();
        for (int i = 0; i < branchLabels.size(); i++) {
            mark(branchLabels.get(i));
            outS.append(branchBodies.get(i));
            emit("goto " + endLabel);
        }
        mark(endLabel);
        sdvig("}");
    }

    private int parseLit(outToken t) {
        if (t == null) return 0;
        String s = value(t);
        if (s.startsWith("'")) return s.charAt(1);
        try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
    }

    private int minKey(Map<Integer, String> cases) {
        int m = Integer.MAX_VALUE;
        for (int k : cases.keySet()) if (k < m) m = k;
        return m;
    }

    private int maxKey(Map<Integer, String> cases) {
        int m = Integer.MIN_VALUE;
        for (int k : cases.keySet()) if (k > m) m = k;
        return m;
    }
}