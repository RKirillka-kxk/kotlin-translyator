package com.example.kyrsavaya_generator;

public class outToken {
    public char ListCode;
    public int Position;
    public outToken(char listCode, int position) {
        this.ListCode = listCode;
        this.Position = position;
    }
    @Override
    public String toString() {
        return ListCode + "-" + Position;
    }
}