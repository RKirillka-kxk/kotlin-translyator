package com.example.kyrsavaya_generator;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class SintakAnaliseLR {

    List<outToken> outTokens;
    int index;
    Deque<Integer> states  = new ArrayDeque<>(200);
    Deque<outToken> razbor = new ArrayDeque<>(200);

    public SintakAnaliseLR(List<outToken> outTokens) { this.outTokens = outTokens; }

    void sdvig() { razbor.push(outTokens.get(index++)); }
    void perehod(int n) { states.push(n); }
    void privedenie(int amount, outToken token) {
        for (int i = 0; i < amount; i++) { states.pop(); razbor.pop(); }
        razbor.push(token);
    }

    private outToken peek() { return razbor.isEmpty() ? null : razbor.peek(); }
    private outToken next() { return index < outTokens.size() ? outTokens.get(index) : null; }

    private boolean isNext(char c, int p) {
        outToken t = next();
        return t != null && t.ListCode == c && t.Position == p;
    }
    private boolean isNextId()  { outToken t = next(); return t != null && t.ListCode == 'I'; }
    private boolean isNextLit() { outToken t = next(); return t != null && t.ListCode == 'L'; }
    private boolean isNextNum() { outToken t = next(); return t != null &&
            (t.ListCode=='I' || t.ListCode=='L' || (t.ListCode=='S' && t.Position==0)); }
    private boolean isTopR(int p) { outToken t = peek(); return t != null && t.ListCode=='R' && t.Position==p; }

    int parse() {
        states.push(10);   // начальное состояние
        while (true) {
            int st = states.peek();
            switch (st) {

                // ===== 10: fun main ( ) { <спис_опер> ; <директива> → 7 =====
                case 10:
                    if (isTopR(5)) { perehod(7); break; }
                    return -1;

                // ===== 11: when → ( → 20 =====
                case 11:
                    if (isNext('S',0)) { sdvig(); perehod(20); break; }
                    return -1;

                // ===== 12: var id → Прив(-1) к <директива> =====
                case 12:
                    if (isNextId()) { privedenie(1, new outToken('R',5)); perehod(10); break; }
                    return -1;

                // ===== 13: val id → Прив(-1) к <директива> =====
                case 13:
                    if (isNextId()) { privedenie(1, new outToken('R',5)); perehod(10); break; }
                    return -1;

                // ===== 14: id = → 21 =====
                case 14:
                    if (isNext('S',7)) { sdvig(); perehod(21); break; }
                    return -1;

                // ===== 15: <объявление> → Прив(-1) к <опер> =====
                case 15:
                    if (isTopR(4)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8||t.Position==20))) {
                            privedenie(1, new outToken('R',2)); perehod(6); break;
                        }
                    }
                    return -1;

                // ===== 16: <директива> id → Прив(-1) к <спис_перем> =====
                case 16:
                    if (peek()!=null && peek().ListCode=='I' &&
                            (isNext('S',7)||isNext('S',6)||isNext('S',8))) {
                        privedenie(1, new outToken('R',6)); perehod(17); break;
                    }
                    return -1;

                // ===== 17: <директива> <спис_перем> • ( = : , ) =====
                case 17:
                    if (isNext('S',7)) { sdvig(); perehod(24); break; }
                    if (isNext('S',6)) { sdvig(); perehod(23); break; }
                    if (isNext('S',8)) { sdvig(); perehod(22); break; }
                    return -1;

                // ===== 18: <спис_опер> } # → Конец =====
                case 18:
                    if (next()==null && isTopR(1)) { return 0; }
                    return -1;

                // ===== 19: <спис_опер> <опер> → Прив(-2) к <спис_опер> =====
                case 19:
                    if (isTopR(2)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8||t.Position==20))) {
                            privedenie(2, new outToken('R',1)); perehod(18); break;
                        }
                    }
                    return -1;

                // ===== 20: when ( → id → 25 =====
                case 20:
                    if (isNextId()) { sdvig(); perehod(25); break; }
                    return -1;

                // ===== 21: id = • (значение) =====
                case 21:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isNext('K',6)) { sdvig(); perehod(34); break; }
                    if (isTopR(9))     { perehod(26); break; }
                    if (isTopR(8))     { perehod(27); break; }
                    if (isTopR(10))    { perehod(28); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    if (isTopR(12))    { perehod(29); break; }
                    return -1;

                // ===== 22: <спис_перем> , → id → 35 =====
                case 22:
                    if (isNextId()) { sdvig(); perehod(35); break; }
                    return -1;

                // ===== 23: <спис_перем> : → int/char → 36/37 ; <тип> → 38 =====
                case 23:
                    if (isNext('K',10)) { sdvig(); perehod(36); break; }
                    if (isNext('K',11)) { sdvig(); perehod(37); break; }
                    if (isTopR(7))      { perehod(38); break; }
                    return -1;

                // ===== 24: <спис_перем> = • (значение) =====
                case 24:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isNext('K',6)) { sdvig(); perehod(34); break; }
                    if (isTopR(9))     { perehod(26); break; }
                    if (isTopR(8))     { perehod(39); break; }
                    if (isTopR(10))    { perehod(28); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    if (isTopR(12))    { perehod(29); break; }
                    return -1;

                // ===== 25: when ( id → ) → 40 =====
                case 25:
                    if (isNext('S',1)) { sdvig(); perehod(40); break; }
                    return -1;

                // ===== 26: <выраж> • (конфликт: +, - или приведение) =====
                case 26:
                    if (isNext('S',10)) { sdvig(); perehod(42); break; }  // +
                    if (isNext('S',11)) { sdvig(); perehod(43); break; }  // -
                    if (isTopR(9)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(1, new outToken('R',8)); perehod(27); break;
                        }
                    }
                    if (isTopR(10)) { perehod(41); break; }
                    return -1;

                // ===== 27: <значение> → Прив(-3) к <присв> =====
                // lookahead: }, id, ,, val, var, when, lit, in
                case 27:
                    if (isTopR(8)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(3, new outToken('R',3)); perehod(6); break;
                        }
                    }
                    return -1;

                // ===== 28: <слаг> • (конфликт: * / % или приведение) =====
                case 28:
                    if (isNext('S',12)) { sdvig(); perehod(44); break; }  // *
                    if (isNext('S',13)) { sdvig(); perehod(45); break; }  // /
                    if (isNext('S',14)) { sdvig(); perehod(46); break; }  // %
                    if (isTopR(10)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==1||t.Position==3||t.Position==8||t.Position==10||t.Position==11))) {
                            privedenie(1, new outToken('R',9)); perehod(26); break;
                        }
                    }
                    if (isTopR(11)) { perehod(47); break; }
                    return -1;

                // ===== 29: <выбор> → Прив(-1) к <значение> =====
                case 29:
                    if (isTopR(12)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(1, new outToken('R',8)); perehod(27); break;
                        }
                    }
                    return -1;

                // ===== 30: id → Прив(-1) к <множ> =====
                // lookahead: ), }, id, ,, val, var, when, lit, in, +, -, *, /, %
                case 30:
                    if (peek()!=null && peek().ListCode=='I') {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==1||t.Position==3||t.Position==8||
                                        t.Position==10||t.Position==11||t.Position==12||t.Position==13||t.Position==14))) {
                            privedenie(1, new outToken('R',11)); perehod(32); break;
                        }
                    }
                    return -1;

                // ===== 31: lit → Прив(-1) к <множ> =====
                case 31:
                    if (peek()!=null && peek().ListCode=='L') {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==1||t.Position==3||t.Position==8||
                                        t.Position==10||t.Position==11||t.Position==12||t.Position==13||t.Position==14))) {
                            privedenie(1, new outToken('R',11)); perehod(32); break;
                        }
                    }
                    return -1;

                // ===== 32: <множ> → Прив(-1) к <слаг> =====
                case 32:
                    if (isTopR(11)) { privedenie(1, new outToken('R',10)); perehod(28); break; }
                    return -1;

                // ===== 33: ( • выражение =====
                case 33:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isTopR(9))     { perehod(48); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    if (isTopR(10))    { perehod(28); break; }
                    return -1;

                // ===== 34: when • ( → 49 =====
                case 34:
                    if (isNext('S',0)) { sdvig(); perehod(49); break; }
                    return -1;

                // ===== 35: <спис_перем> , id → Прив(-3) к <спис_перем> =====
                case 35:
                    if (peek()!=null && peek().ListCode=='I' &&
                            (isNext('S',7)||isNext('S',6)||isNext('S',8))) {
                        privedenie(3, new outToken('R',6)); perehod(17); break;
                    }
                    return -1;

                // ===== 36: : int → Прив(-1) к <тип> =====
                case 36:
                    if (isNext('S',7)) {
                        privedenie(1, new outToken('R',7)); perehod(38); break;
                    }
                    return -1;

                // ===== 37: : char → Прив(-1) к <тип> =====
                case 37:
                    if (isNext('S',7)) {
                        privedenie(1, new outToken('R',7)); perehod(38); break;
                    }
                    return -1;

                // ===== 38: <тип> = → 50 =====
                case 38:
                    if (isNext('S',7)) { sdvig(); perehod(50); break; }
                    return -1;

                // ===== 39: <значение> → Прив(-4) к <объявление> =====
                case 39:
                    if (isTopR(8)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(4, new outToken('R',4)); perehod(15); break;
                        }
                    }
                    return -1;

                // ===== 40: when ( id ) • { → 51 =====
                case 40:
                    if (isNext('S',2)) { sdvig(); perehod(51); break; }
                    return -1;

                // ===== 41: <прост_опер> • (значение) =====
                case 41:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    if (isTopR(10))    { perehod(52); break; }
                    return -1;

                // ===== 42: + → Прив(-1) к <прост_опер> =====
                case 42:
                    if (isNextNum()) {
                        privedenie(1, new outToken('R',24)); perehod(41); break;
                    }
                    return -1;

                // ===== 43: - → Прив(-1) к <прост_опер> =====
                case 43:
                    if (isNextNum()) {
                        privedenie(1, new outToken('R',24)); perehod(41); break;
                    }
                    return -1;

                // ===== 44: * → Прив(-1) к <слож_опер> =====
                case 44:
                    if (isNextNum()) {
                        privedenie(1, new outToken('R',25)); perehod(47); break;
                    }
                    return -1;

                // ===== 45: / → Прив(-1) к <слож_опер> =====
                case 45:
                    if (isNextNum()) {
                        privedenie(1, new outToken('R',25)); perehod(47); break;
                    }
                    return -1;

                // ===== 46: % → Прив(-1) к <слож_опер> =====
                case 46:
                    if (isNextNum()) {
                        privedenie(1, new outToken('R',25)); perehod(47); break;
                    }
                    return -1;

                // ===== 47: <прост_опер> <слаг> <слож_опер> • множ → 53 =====
                case 47:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isTopR(11))    { perehod(53); break; }
                    return -1;

                // ===== 48: ( <выраж> • ( ) или + / -) =====
                case 48:
                    if (isNext('S',1))  { sdvig(); perehod(54); break; }
                    if (isNext('S',10)) { sdvig(); perehod(42); break; }
                    if (isNext('S',11)) { sdvig(); perehod(43); break; }
                    if (isTopR(24))     { perehod(41); break; }
                    return -1;

                // ===== 49: when ( • id → 55 =====
                case 49:
                    if (isNextId()) { sdvig(); perehod(55); break; }
                    return -1;

                // ===== 50: <тип> = • (значение) =====
                case 50:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isNext('K',6)) { sdvig(); perehod(34); break; }
                    if (isTopR(9))     { perehod(26); break; }
                    if (isTopR(10))    { perehod(28); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    if (isTopR(12))    { perehod(29); break; }
                    return -1;

                // ===== 51: when ( id ) { • (начало ветвей2) =====
                case 51:
                    if (isNextLit())    { sdvig(); perehod(58); break; }
                    if (isNext('K',8))  { sdvig(); perehod(60); break; }
                    if (isTopR(15))     { perehod(61); break; }
                    if (isTopR(16))     { perehod(57); break; }
                    if (isTopR(21))     { perehod(62); break; }
                    if (isTopR(20))     { perehod(59); break; }
                    return -1;

                // ===== 52: <выраж> <прост_опер> <слаг> • =====
                case 52:
                    if (isTopR(11)) { perehod(47); break; }
                    if (isTopR(10)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==1||t.Position==3||t.Position==8||t.Position==10||t.Position==11))) {
                            privedenie(3, new outToken('R',9)); perehod(26); break;
                        }
                    }
                    return -1;

                // ===== 53: <слож_опер> <множ> → Прив(-3) к <слаг> =====
                case 53:
                    if (isTopR(11)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==1||t.Position==3||t.Position==8||t.Position==10||t.Position==11))) {
                            privedenie(3, new outToken('R',10)); perehod(28); break;
                        }
                    }
                    return -1;

                // ===== 54: ( <выраж> ) → Прив(-3) к <множ> =====
                case 54:
                    if (peek()!=null && peek().ListCode=='S' && peek().Position==1) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==1||t.Position==3||t.Position==8||
                                        t.Position==10||t.Position==11||t.Position==12||t.Position==13||t.Position==14))) {
                            privedenie(3, new outToken('R',11)); perehod(32); break;
                        }
                    }
                    return -1;

                // ===== 55: when ( id • ) → 63 =====
                case 55:
                    if (isNext('S',1)) { sdvig(); perehod(63); break; }
                    return -1;

                // ===== 56: <тип> = <значение> → Прив(-6) к <объявление> =====
                case 56:
                    if (isTopR(8)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(6, new outToken('R',4)); perehod(15); break;
                        }
                    }
                    return -1;

                // ===== 57: <эл_усл> → Прив(-1) к <спис_усл> =====
                case 57:
                    if (isTopR(16)) {
                        outToken t = next();
                        if (t == null || (t.ListCode=='S' && (t.Position==8||t.Position==9))) {
                            privedenie(1, new outToken('R',15)); perehod(61); break;
                        }
                    }
                    return -1;

                // ===== 58: lit → Прив(-1) к <эл_усл> =====
                case 58:
                    if (peek()!=null && peek().ListCode=='L') {
                        outToken t = next();
                        if (t == null || (t.ListCode=='S' && (t.Position==8||t.Position==9))) {
                            privedenie(1, new outToken('R',16)); perehod(57); break;
                        }
                    }
                    return -1;

                // ===== 59: <спис_ветвь2> • ( , lit in <ветвь2> ) =====
                case 59:
                    if (isNext('S',8)) { sdvig(); perehod(64); break; }
                    if (isNextLit())   { sdvig(); perehod(58); break; }
                    if (isNext('K',8)) { sdvig(); perehod(60); break; }
                    if (isTopR(21))    { perehod(65); break; }
                    if (isTopR(15))    { perehod(61); break; }
                    if (isTopR(16))    { perehod(57); break; }
                    return -1;

                // ===== 60: in • lit → 66 =====
                case 60:
                    if (isNextLit()) { sdvig(); perehod(66); break; }
                    return -1;

                // ===== 61: <спис_усл> • ( , → ) =====
                case 61:
                    if (isNext('S',8)) { sdvig(); perehod(68); break; }
                    if (isNext('S',9)) { sdvig(); perehod(67); break; }
                    return -1;

                // ===== 62: <ветвь2> → Прив(-1) к <спис_ветвь2> =====
                case 62:
                    if (isTopR(21)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(1, new outToken('R',20)); perehod(59); break;
                        }
                    }
                    return -1;

                // ===== 63: id = when ( id ) • { → 69 =====
                case 63:
                    if (isNext('S',2)) { sdvig(); perehod(69); break; }
                    return -1;

                // ===== 64: <спис_ветвь2> , • (else или новая ветвь) =====
                case 64:
                    if (isNext('K',7)) { sdvig(); perehod(71); break; }
                    if (isTopR(22))    { perehod(70); break; }
                    return -1;

                // ===== 65: <спис_ветвь2> <ветвь2> → Прив(-2) к <спис_ветвь2> =====
                case 65:
                    if (isTopR(21)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(2, new outToken('R',20)); perehod(59); break;
                        }
                    }
                    return -1;

                // ===== 66: in lit • .. → 72 =====
                case 66:
                    if (isNext('S',5)) { sdvig(); perehod(72); break; }
                    return -1;

                // ===== 67: <спис_усл> → • ( { или оператор ) =====
                case 67:
                    if (isNext('S',2)) { sdvig(); perehod(75); break; }
                    if (isNextId())    { sdvig(); perehod(14); break; }
                    if (isNext('K',4)) { sdvig(); perehod(13); break; }
                    if (isNext('K',5)) { sdvig(); perehod(12); break; }
                    if (isNext('K',6)) { sdvig(); perehod(11); break; }
                    if (isTopR(23))    { perehod(73); break; }
                    if (isTopR(2))     { perehod(74); break; }
                    if (isTopR(3))     { perehod(6); break; }
                    if (isTopR(4))     { perehod(15); break; }
                    if (isTopR(19))    { perehod(9); break; }
                    if (isTopR(5))     { perehod(7); break; }
                    return -1;

                // ===== 68: <спис_усл> , • (lit или in) =====
                case 68:
                    if (isNextLit())   { sdvig(); perehod(58); break; }
                    if (isNext('K',8)) { sdvig(); perehod(60); break; }
                    if (isTopR(16))    { perehod(76); break; }
                    return -1;

                // ===== 69: id = when ( id ) { • (ветви) =====
                case 69:
                    if (isNextLit())   { sdvig(); perehod(58); break; }
                    if (isNext('K',8)) { sdvig(); perehod(60); break; }
                    if (isTopR(13))    { perehod(77); break; }
                    if (isTopR(14))    { perehod(79); break; }
                    if (isTopR(15))    { perehod(78); break; }
                    if (isTopR(16))    { perehod(57); break; }
                    return -1;

                // ===== 70: <спис_ветвь2> , <альт2> • } → 80 =====
                case 70:
                    if (isNext('S',3)) { sdvig(); perehod(80); break; }
                    return -1;

                // ===== 71: <спис_ветвь2> , else • → 81 =====
                case 71:
                    if (isNext('S',9)) { sdvig(); perehod(81); break; }
                    return -1;

                // ===== 72: in lit .. • lit → 82 =====
                case 72:
                    if (isNextLit()) { sdvig(); perehod(82); break; }
                    return -1;

                // ===== 73: <зн_ветви2> → Прив(-3) к <ветвь2> =====
                case 73:
                    if (isTopR(23)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(3, new outToken('R',21)); perehod(62); break;
                        }
                    }
                    return -1;

                // ===== 74: <опер> → Прив(-1) к <зн_ветви2> =====
                case 74:
                    if (isTopR(2)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(1, new outToken('R',23)); perehod(73); break;
                        }
                    }
                    return -1;

                // ===== 75: <спис_усл> → { • (спис_опер) =====
                case 75:
                    if (isNextId())    { sdvig(); perehod(14); break; }   // id
                    if (isNext('K',4)) { sdvig(); perehod(13); break; }   // val
                    if (isNext('K',5)) { sdvig(); perehod(12); break; }   // var
                    if (isNext('K',6)) { sdvig(); perehod(11); break; }   // when
                    if (isTopR(1))     { perehod(83); break; }            // <спис_опер>
                    if (isTopR(2))     { perehod(8);  break; }            // <опер>
                    if (isTopR(3))     { perehod(6);  break; }            // <присв>
                    if (isTopR(4))     { perehod(15); break; }            // <объявление>
                    if (isTopR(19))    { perehod(9);  break; }            // <выбор2>
                    if (isTopR(5))     { perehod(7);  break; }            // <директива>
                    return -1;

                // ===== 76: <спис_усл> , <эл_усл> → Прив(-3) к <спис_усл> =====
                case 76:
                    if (isTopR(16)) {
                        outToken t = next();
                        if (t == null || (t.ListCode=='S' && (t.Position==8||t.Position==9))) {
                            privedenie(3, new outToken('R',15)); perehod(61); break;
                        }
                    }
                    return -1;

                // ===== 77: id = when ( id ) { <спис_ветвь> • ( , else, lit, in ) =====
                case 77:
                    if (isNext('S',8)) { sdvig(); perehod(84); break; }   // ,
                    if (isNext('K',7)) { sdvig(); perehod(89); break; }   // else
                    if (isNextLit())   { sdvig(); perehod(58); break; }
                    if (isNext('K',8)) { sdvig(); perehod(60); break; }
                    if (isTopR(14))    { perehod(85); break; }            // <ветвь>
                    if (isTopR(15))    { perehod(78); break; }            // <спис_усл>
                    if (isTopR(16))    { perehod(57); break; }            // <эл_усл>
                    return -1;

                // ===== 78: <спис_усл> • ( , → ) =====
                case 78:
                    if (isNext('S',8)) { sdvig(); perehod(68); break; }   // ,
                    if (isNext('S',9)) { sdvig(); perehod(86); break; }   // →
                    return -1;

                // ===== 79: <ветвь> → Прив(-1) к <спис_ветвь> =====
                case 79:
                    if (isTopR(14)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(1, new outToken('R',13)); perehod(77); break;
                        }
                    }
                    return -1;

                // ===== 80: <спис_ветвь2> , <альт2> } → Прив(-9) к <выбор2> =====
                case 80:
                    if (isTopR(22)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(9, new outToken('R',19)); perehod(9); break;
                        }
                    }
                    return -1;

                // ===== 81: <спис_ветвь2> , else → • ( { или оператор ) =====
                case 81:
                    if (isNext('S',2)) { sdvig(); perehod(75); break; }   // {
                    if (isNextId())    { sdvig(); perehod(14); break; }
                    if (isNext('K',4)) { sdvig(); perehod(13); break; }
                    if (isNext('K',5)) { sdvig(); perehod(12); break; }
                    if (isNext('K',6)) { sdvig(); perehod(11); break; }
                    if (isTopR(23))    { perehod(87); break; }            // <зн_ветви2>
                    if (isTopR(2))     { perehod(74); break; }            // <опер>
                    if (isTopR(3))     { perehod(6);  break; }
                    if (isTopR(4))     { perehod(15); break; }
                    if (isTopR(19))    { perehod(9);  break; }
                    if (isTopR(5))     { perehod(7);  break; }
                    return -1;

                // ===== 82: in lit .. lit → Прив(-4) к <эл_усл> =====
                case 82:
                    if (peek()!=null && peek().ListCode=='L') {
                        outToken t = next();
                        if (t == null || (t.ListCode=='S' && (t.Position==8||t.Position==9))) {
                            privedenie(4, new outToken('R',16)); perehod(57); break;
                        }
                    }
                    return -1;

                // ===== 83: <спис_усл> → { <спис_опер> • ( } или новый опер ) =====
                case 83:
                    if (isNext('S',3)) { sdvig(); perehod(88); break; }   // }
                    if (isNextId())    { sdvig(); perehod(14); break; }
                    if (isNext('K',4)) { sdvig(); perehod(13); break; }
                    if (isNext('K',5)) { sdvig(); perehod(12); break; }
                    if (isNext('K',6)) { sdvig(); perehod(11); break; }
                    if (isTopR(2))     { perehod(19); break; }            // <опер>
                    if (isTopR(3))     { perehod(6);  break; }
                    if (isTopR(4))     { perehod(15); break; }
                    if (isTopR(19))    { perehod(9);  break; }
                    if (isTopR(5))     { perehod(7);  break; }
                    return -1;

                // ===== 84: id = when ( id ) { <спис_ветвь> , • ( else или новая ветвь ) =====
                case 84:
                    if (isNext('K',7)) { sdvig(); perehod(89); break; }   // else
                    if (isTopR(17))    { perehod(90); break; }            // <альт>
                    return -1;

                // ===== 85: <спис_ветвь> <ветвь> → Прив(-2) к <спис_ветвь> =====
                case 85:
                    if (isTopR(14)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(2, new outToken('R',13)); perehod(77); break;
                        }
                    }
                    return -1;

                // ===== 86: <спис_усл> → • ( { или выражение ) =====
                case 86:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }   // (
                    if (isNext('S',2)) { sdvig(); perehod(93); break; }   // {
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isTopR(9))     { perehod(91); break; }            // <выраж>
                    if (isTopR(18))    { perehod(92); break; }            // <зн_ветви>
                    if (isTopR(10))    { perehod(28); break; }            // <слаг>
                    if (isTopR(11))    { perehod(32); break; }            // <множ>
                    return -1;

                // ===== 87: <спис_ветвь2> , else → <зн_ветви2> • } → Прив(-3) к <альт2> =====
                case 87:
                    if (isTopR(23) && isNext('S',3)) {
                        privedenie(3, new outToken('R',22)); perehod(70); break;
                    }
                    return -1;

                // ===== 88: <спис_усл> → { <спис_опер> } → Прив(-3) к <зн_ветви2> =====
                case 88:
                    if (peek()!=null && peek().ListCode=='S' && peek().Position==3) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(3, new outToken('R',23)); perehod(73); break;
                        }
                    }
                    return -1;

                // ===== 89: id = when ( id ) { <спис_ветвь> else • → 94 =====
                case 89:
                    if (isNext('S',9)) { sdvig(); perehod(94); break; }
                    return -1;

                // ===== 90: id = when ( id ) { <спис_ветвь> , <альт> • } → 95 =====
                case 90:
                    if (isNext('S',3)) { sdvig(); perehod(95); break; }
                    return -1;

                // ===== 91: <спис_усл> → <выраж> • ( + , - , приведение ) =====
                case 91:
                    if (isNext('S',10)) { sdvig(); perehod(42); break; }  // +
                    if (isNext('S',11)) { sdvig(); perehod(43); break; }  // -
                    if (isTopR(24))     { perehod(41); break; }           // <прост_опер>
                    if (isTopR(9)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(1, new outToken('R',18)); perehod(92); break;
                        }
                    }
                    return -1;

                // ===== 92: <зн_ветви> → Прив(-3) к <ветвь> =====
                case 92:
                    if (isTopR(18)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(3, new outToken('R',14)); perehod(79); break;
                        }
                    }
                    return -1;

                // ===== 93: <спис_усл> → { • ( выражение внутри { } ) =====
                case 93:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isTopR(9))     { perehod(96); break; }            // <выраж>
                    if (isTopR(10))    { perehod(28); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    return -1;

                // ===== 94: id = when ( id ) { <спис_ветвь> else → • ( значение ) =====
                case 94:
                    if (isNext('S',0)) { sdvig(); perehod(33); break; }   // (
                    if (isNext('S',2)) { sdvig(); perehod(93); break; }   // {
                    if (isNextId())    { sdvig(); perehod(30); break; }
                    if (isNextLit())   { sdvig(); perehod(31); break; }
                    if (isTopR(9))     { perehod(91); break; }
                    if (isTopR(18))    { perehod(97); break; }            // <зн_ветви>
                    if (isTopR(10))    { perehod(28); break; }
                    if (isTopR(11))    { perehod(32); break; }
                    return -1;

                // ===== 95: id = when ( id ) { <спис_ветвь> , <альт> } → Прив(-9) к <выбор> =====
                case 95:
                    if (isTopR(17)) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='I' || t.ListCode=='L' ||
                                (t.ListCode=='K' && (t.Position==4||t.Position==5||t.Position==6||t.Position==8)) ||
                                (t.ListCode=='S' && (t.Position==3||t.Position==8))) {
                            privedenie(9, new outToken('R',12)); perehod(29); break;
                        }
                    }
                    return -1;

                // ===== 96: <спис_усл> → { <выраж> • ( } , + , - ) =====
                case 96:
                    if (isNext('S',3))  { sdvig(); perehod(98); break; }  // }
                    if (isNext('S',10)) { sdvig(); perehod(42); break; }  // +
                    if (isNext('S',11)) { sdvig(); perehod(43); break; }  // -
                    if (isTopR(24))     { perehod(41); break; }           // <прост_опер>
                    return -1;

                // ===== 97: <спис_ветвь> else → <зн_ветви> • } → Прив(-3) к <альт> =====
                case 97:
                    if (isTopR(18) && isNext('S',3)) {
                        privedenie(3, new outToken('R',17)); perehod(90); break;
                    }
                    return -1;

                // ===== 98: <спис_усл> → { <выраж> } → Прив(-3) к <зн_ветви> =====
                case 98:
                    if (peek()!=null && peek().ListCode=='S' && peek().Position==3) {
                        outToken t = next();
                        if (t == null ||
                                t.ListCode=='L' ||
                                (t.ListCode=='K' && t.Position==8) ||
                                (t.ListCode=='S' && t.Position==8)) {
                            privedenie(3, new outToken('R',18)); perehod(92); break;
                        }
                    }
                    return -1;

                default:
                    return -1;
            }
        }
    }
}