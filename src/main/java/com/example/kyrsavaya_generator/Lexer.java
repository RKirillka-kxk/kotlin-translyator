package com.example.kyrsavaya_generator;

import java.util.ArrayList;
import java.util.List;

public class Lexer {
    private static final List<String> keywords = new ArrayList<>(Token.SpecialWords); // K
    private static final List<String> symbols  = new ArrayList<>();                   // S
    private static final List<String> literals = new ArrayList<>();                   // L
    private static final List<String> idents   = new ArrayList<>();                   // I

    public Lexer() {
        for (Character ch : Token.SpecialSymbols)
            symbols.add(String.valueOf(ch));
        if (!symbols.contains("..")) symbols.add("..");
        if (!symbols.contains("->")) symbols.add("->");
    }

    public List<String> getKeywords() { return keywords; }
    public static List<String> getSymbols()  { return symbols; }
    public static List<String> getLiterals() { return literals; }
    public static List<String> getIdents()   { return idents; }

    public List<Token> tokenize(String src) {
        List<Token> tokens = new ArrayList<>();
        int pos = 0, n = src.length();
        while (pos < n) {
            char c = src.charAt(pos);

            if (Character.isWhitespace(c)) { pos++; continue; }

            if (pos + 1 < n) {
                char next = src.charAt(pos + 1);
                if (c == '.' && next == '.') { tokens.add(new Token(TokenType.RANGE, "..")); pos += 2; continue; }
                if (c == '-' && next == '>') { tokens.add(new Token(TokenType.ARROW, "->")); pos += 2; continue; }
            }

            if (Character.isDigit(c)) {
                int start = pos;
                while (pos < n && Character.isDigit(src.charAt(pos))) pos++;
                tokens.add(new Token(TokenType.NUMBER, src.substring(start, pos)));
                continue;
            }

            if (Character.isLetter(c) || c == '_') {
                int start = pos;
                while (pos < n) {
                    char k = src.charAt(pos);
                    if (Character.isLetterOrDigit(k) || k == '_') pos++;
                    else break;
                }
                String word = src.substring(start, pos);
                TokenType kw = Token.keywordType(word);
                if (kw == null && word.length() > 8)
                    throw new RuntimeException("Идентификатор \"" + word + "\" длиннее 8 символов в позиции " + start);
                tokens.add(new Token(kw != null ? kw : TokenType.IDENTIFIER, word));
                continue;
            }

            if (c == '\'') {
                int start = pos++;
                while (pos < n) {
                    char ch = src.charAt(pos);
                    if (ch == '\'') break;
                    pos++;
                }
                if (pos >= n) throw new RuntimeException("Незакрытый символьный литерал в позиции " + start);
                if (pos == start + 1) throw new RuntimeException("Пустой символьный литерал в позиции " + start);
                pos++;
                tokens.add(new Token(TokenType.CHAR_LIT, src.substring(start, pos)));
                continue;
            }

            TokenType sym = Token.symbolType(c);
            if (sym != null) { tokens.add(new Token(sym, String.valueOf(c))); pos++; continue; }

            throw new RuntimeException("Неизвестный символ '" + c + "' в позиции " + pos);
        }
        return tokens;
    }

    public static char listCode(Token t) {
        TokenType y = t.Type;
        if (y == TokenType.NUMBER || y == TokenType.CHAR_LIT) return 'L';
        if (y == TokenType.IDENTIFIER)                        return 'I';
        if (y == TokenType.RANGE || y == TokenType.ARROW)     return 'S';
        int ord = y.ordinal();
        if (ord < Token.SpecialWords.size()) return 'K';
        if (ord < Token.SpecialWords.size() + Token.SpecialSymbols.size()) return 'S';
        return '-';
    }

    public outToken locate(Token t) {
        char code = listCode(t);
        int pos;
        switch (code) {
            case 'K' -> pos = keywords.indexOf(t.Value);
            case 'S' -> pos = symbols.indexOf(t.Value);
            case 'L' -> {
                if (!literals.contains(t.Value)) literals.add(t.Value);
                pos = literals.indexOf(t.Value);
            }
            case 'I' -> {
                if (!idents.contains(t.Value)) idents.add(t.Value);
                pos = idents.indexOf(t.Value);
            }
            default -> pos = 0;
        }
        return new outToken(code, pos);
    }
}
