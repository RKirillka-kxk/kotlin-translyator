package com.example.kyrsavaya_generator;

import java.util.Arrays;
import java.util.List;
class Token {
    public TokenType Type;
    public String Value;
    public Token(TokenType type, String value) {
        this.Type = type;
        this.Value = value;
    }
    @Override
    public String toString() {
        return Type + " | " + Value;
    }
    static final List<String> SpecialWords = Arrays.asList("fun", "main", "int", "char", "val", "var",
            "when", "in", "else");

    static final List<Character> SpecialSymbols = Arrays.asList('(', ')', '{', '}', ';', '+', '-',
            '*', '/', '%', '=', ':', ',');

    public static TokenType keywordType(String word) {
        int ind = SpecialWords.indexOf(word);
        return ind >= 0 ? TokenType.values()[ind] : null;
    }
    public static TokenType symbolType(char ch) {
        int ind = SpecialSymbols.indexOf(ch);
        return ind >= 0 ? TokenType.values()[SpecialWords.size() +
                ind] : null;
    }
}