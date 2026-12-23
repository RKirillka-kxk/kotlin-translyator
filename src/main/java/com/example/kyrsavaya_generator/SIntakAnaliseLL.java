package com.example.kyrsavaya_generator;

import java.util.List;

public class SIntakAnaliseLL {
    public List<Token> tokens;
    int position = 0;
    private final Semantics sem;   // семантика

    public SIntakAnaliseLL(List<Token> listTokens, Semantics sem) {
        this.tokens = listTokens;
        this.sem = sem;
    }

    private TokenType cur() {
        return position < tokens.size() ? tokens.get(position).Type : null;
    }

    private boolean accept(TokenType t) {
        if (cur() == t) { position++; return true; }
        return false;
    }

    public int start() {
        int r = programm();
        if (r != -1) return r;
        if (position != tokens.size()) return 100;
        return -1;
    }

    // <прог> ::= fun main ( ) { <спис_опер> }
    public int programm() {
        if (!accept(TokenType.FUN))    return 1;
        if (!accept(TokenType.MAIN))   return 2;
        if (!accept(TokenType.LPAR))   return 3;
        if (!accept(TokenType.RPAR))   return 4;
        if (!accept(TokenType.BEGIN))  return 5;
        int r = listOper();
        if (r != -1) return r;
        if (!accept(TokenType.END))    return 6;
        return -1;
    }

    // <спис_опер> ::= <опер> | <спис_опер> <опер>
    private int listOper() {
        TokenType t = cur();
        if (t == TokenType.END || t == null) return -1;
        if (t == TokenType.VAL || t == TokenType.VAR
                || t == TokenType.WHEN || t == TokenType.IDENTIFIER) {
            int r = oper();
            if (r != -1) return r;
            return listOper();
        }
        return 7;
    }

    // <опер> ::= <объявление> | <выбор2> D15 | <присв>
    private int oper() {
        TokenType t = cur();
        if (t == TokenType.VAL || t == TokenType.VAR) return obyavlenie();
        if (t == TokenType.WHEN) {
            int r = vybor2();
            if (r != -1) return r;
            sem.d15();
            return -1;
        }
        return prisv();
    }

    // <присв> ::= id D1 = <значение> D2
    private int prisv() {
        if (cur() != TokenType.IDENTIFIER) return 9;
        sem.d1(tokens.get(position).Value);
        position++;
        if (!accept(TokenType.EQUAL))      return 10;
        int r = znachenie();
        if (r != -1) return r;
        sem.d2();
        return -1;
    }

    // <объявление> ::= <директива> <спис_перем> D3 : <тип> D4 = <значение> D6 D5
    //                | <директива> <спис_перем> D3 = <значение> D6 D5
    private int obyavlenie() {
        int r = diretiva();   if (r != -1) return r;
        boolean isVal = tokens.get(position - 1).Type == TokenType.VAL;
        r = listPerem(isVal);  if (r != -1) return r;
        if (accept(TokenType.COLON)) {
            r = tip();
            if (r != -1) return r;
        }
        if (!accept(TokenType.EQUAL)) return 13;
        r = znachenie();
        if (r != -1) return r;
        sem.d6();
        sem.d5();
        return -1;
    }

    // <директива> ::= val | var
    private int diretiva() {
        if (accept(TokenType.VAL) || accept(TokenType.VAR)) return -1;
        return 8;
    }

    // <спис_перем> ::= id D3 | <спис_перем> , id D3
    private int listPerem(boolean isVal) {
        if (cur() != TokenType.IDENTIFIER) return 10;
        sem.d3(tokens.get(position).Value, isVal);
        position++;
        return spisokW(isVal);
    }

    private int spisokW(boolean isVal) {
        if (accept(TokenType.COMMA)) {
            if (cur() != TokenType.IDENTIFIER) return 11;
            sem.d3(tokens.get(position).Value, isVal);
            position++;
            return spisokW(isVal);
        }
        return -1;                         // ε: СЛЕД(W) = : =
    }

    // <тип> ::= int D4 | char D4
    private int tip() {
        if (accept(TokenType.INT))  { sem.d4("int");  return -1; }
        if (accept(TokenType.CHAR)) { sem.d4("char"); return -1; }
        return 12;
    }

    // <значение> ::= <выраж> D6 | <выбор> D6
    private int znachenie() {
        if (cur() == TokenType.WHEN) return vybor();
        return vyrazhenie();
    }

    // <выраж> ::= <слаг> | <выраж> <прост_опер> D9 <слаг>
    private int vyrazhenie() {
        int r = slag();
        if (r != -1) return r;
        return spisokY();
    }

    // <прост_опер> ::= + | -
    private int spisokY() {
        TokenType t = cur();
        if (t == TokenType.PLUS || t == TokenType.MINUS) {
            position++;
            int r = slag();
            if (r != -1) return r;
            sem.d9(t == TokenType.PLUS ? "+" : "-");
            return spisokY();
        }
        return -1;
    }

    // <слаг> ::= <множ> | <слаг> <слож_опер> D9 <множ>
    private int slag() {
        int r = mnozh();
        if (r != -1) return r;
        return spisokZ();
    }

    // <слож_опер> ::= * | / | %
    private int spisokZ() {
        TokenType t = cur();
        if (t == TokenType.MUL || t == TokenType.DIV || t == TokenType.MOD) {
            position++;
            int r = mnozh();
            if (r != -1) return r;
            sem.d9(t == TokenType.MUL ? "*" : t == TokenType.DIV ? "/" : "%");
            return spisokZ();
        }
        return -1;
    }

    // <множ> ::= id D7 | lit D8 | ( <выраж> )
    private int mnozh() {
        if (cur() == TokenType.IDENTIFIER) {
            sem.d7(tokens.get(position).Value);
            position++;
            return -1;
        }
        if (accept(TokenType.NUMBER)) {
            sem.d8("int");
            return -1;
        }
        if (accept(TokenType.CHAR_LIT)) {
            sem.d8("char");
            return -1;
        }
        if (accept(TokenType.LPAR)) {
            int r = vyrazhenie();
            if (r != -1) return r;
            if (!accept(TokenType.RPAR)) return 15;
            return -1;
        }
        return 14;
    }

    // <выбор> ::= when ( id ) D10 { <спис_ветвь> , <альт> } D16
    private int vybor() {
        if (!accept(TokenType.WHEN))       return 16;
        if (!accept(TokenType.LPAR))       return 17;
        if (cur() != TokenType.IDENTIFIER) return 18;
        sem.d10(tokens.get(position).Value);
        position++;
        if (!accept(TokenType.RPAR))       return 19;
        if (!accept(TokenType.BEGIN))      return 20;
        int r = listVetv();
        if (r != -1) return r;
        accept(TokenType.COMMA);
        r = alt();
        if (r != -1) return r;
        if (!accept(TokenType.END))        return 21;
        sem.d16();
        return -1;
    }

    // <спис_ветвь> ::= <ветвь> | <спис_ветвь> <ветвь>
    private int listVetv() {
        TokenType t = cur();
        if (t == TokenType.ELSE || t == TokenType.END || t == null) return -1;
        if (t == TokenType.NUMBER || t == TokenType.IN) {
            int r = vetv();
            if (r != -1) return r;
            return listVetv();
        }
        return 22;
    }

    // <ветвь> ::= <спис_усл> → <зн_ветви> D13
    private int vetv() {
        int r = uslovie();
        if (r != -1) return r;
        if (!accept(TokenType.ARROW)) return 23;
        r = znVetvi();
        if (r != -1) return r;
        sem.d13();
        return -1;
    }

    // <спис_усл> ::= <эл_усл> | <спис_усл> , <эл_усл>
    private int uslovie() {
        int r = elUsl();
        if (r != -1) return r;
        return spisokV();
    }

    private int spisokV() {
        if (accept(TokenType.COMMA)) {
            int r = elUsl();
            if (r != -1) return r;
            return spisokV();
        }
        return -1;                         // ε: СЛЕД(V) = ->
    }

    // <эл_усл> ::= lit D11 | in lit .. lit D12
    private int elUsl() {
        if (cur() == TokenType.NUMBER) {
            sem.d11("int");
            position++;
            return -1;
        }
        if (accept(TokenType.IN)) {
            if (cur() != TokenType.NUMBER) return 24;
            Object lo = literalValue(tokens.get(position));
            position++;
            if (!accept(TokenType.RANGE))  return 25;
            if (cur() != TokenType.NUMBER) return 26;
            Object hi = literalValue(tokens.get(position));
            position++;
            sem.d12("int", "int", lo, hi);
            return -1;
        }
        return 27;
    }

    private int znVetvi() {
        if (accept(TokenType.BEGIN)) {
            int r = vyrazhenie();
            if (r != -1) return r;
            if (!accept(TokenType.END)) return 28;
            return -1;
        }
        return vyrazhenie();
    }

    // <альт> ::= else → <зн_ветви> D14
    private int alt() {
        if (!accept(TokenType.ELSE))   return 29;
        if (!accept(TokenType.ARROW))  return 30;
        int r = znVetvi();
        if (r != -1) return r;
        sem.d14();
        return -1;
    }

    // <выбор2> ::= when ( id ) D10 { <спис_ветвь2> , <альт2> }
    private int vybor2() {
        if (!accept(TokenType.WHEN))       return 31;
        if (!accept(TokenType.LPAR))       return 32;
        if (cur() != TokenType.IDENTIFIER) return 33;
        sem.d10(tokens.get(position).Value);
        position++;
        if (!accept(TokenType.RPAR))       return 34;
        if (!accept(TokenType.BEGIN))      return 35;
        int r = listVetv2();
        if (r != -1) return r;
        accept(TokenType.COMMA);
        r = alt2();
        if (r != -1) return r;
        if (!accept(TokenType.END))        return 36;
        return -1;
    }

    // <спис_ветвь2> ::= <ветвь2> | <спис_ветвь2> <ветвь2>
    private int listVetv2() {
        TokenType t = cur();
        if (t == TokenType.ELSE || t == TokenType.END || t == null) return -1;
        if (t == TokenType.NUMBER || t == TokenType.IN) {
            int r = vetv2();
            if (r != -1) return r;
            return listVetv2();
        }
        return 37;
    }

    // <ветвь2> ::= <спис_усл> → <зн_ветви2>
    private int vetv2() {
        int r = uslovie();
        if (r != -1) return r;
        if (!accept(TokenType.ARROW)) return 38;
        return znVetvi2();
    }

    // <зн_ветви2> ::= { <спис_опер> } | <опер>
    private int znVetvi2() {
        if (accept(TokenType.BEGIN)) {
            int r = listOper();
            if (r != -1) return r;
            if (!accept(TokenType.END)) return 39;
            return -1;
        }
        return oper();
    }

    // <альт2> ::= else → <зн_ветви2> D14
    private int alt2() {
        if (!accept(TokenType.ELSE))   return 40;
        if (!accept(TokenType.ARROW))  return 41;
        int r = znVetvi2();
        if (r != -1) return r;
        sem.d14Stmt();
        return -1;
    }

    // служебное: значение литерала для D12 (сравнение границ)
    private Object literalValue(Token tok) {
        return tok.Type == TokenType.NUMBER
                ? (Object) Integer.parseInt(tok.Value)
                : (Object) tok.Value.charAt(1);
    }
}