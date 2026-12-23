package com.example.kyrsavaya_generator;

import java.util.*;

public class Semantics {

    public static class Perem {
        final String name;
        String type;            // "int" | "char"
        final boolean isConst;
        boolean initialized;

        Perem(String name, boolean isConst) { this.name = name; this.isConst = isConst; }
    }

    public final List<Perem> perems = new ArrayList<>();
    public final Stack<String> types = new Stack<>();
    public final List<String> errors = new ArrayList<>();

    private final List<Perem> tekyshListPerem = new ArrayList<>();
    private String tekyshTypeList;

    private Perem tekysh;

    private String whenType, vetType, rezType;



    private Perem find(String n) {
        for (Perem v : perems) if (v.name.equals(n)) return v;
        return null;
    }

    //Проверяем есть ли такая переменная и не является ли она константой
    public void d1(String name) {
        Perem v = find(name);
        if (v == null)      errors.add("переменная '" + name + "' не объявлена");
        else if (v.isConst) errors.add("константе val '" + name + "' присваивать нельзя");
        tekysh = v;
    }

    // Сверяем типи значения и переменной
    public void d2() {
        String t = types.pop();
        if (tekysh != null) {
            if (!tekysh.type.equals(t))
                errors.add("присваивание '" + tekysh.name + "': тип " + t
                        + " не совпадает с " + tekysh.type);
            else
                tekysh.initialized = true;
        }
        tekysh = null;
    }

    //Проверка объявлена уже или нет , если нет, то заполняем в список переменных и текущий лист
    public void d3(String name, boolean isConst) {
        if (find(name) != null) { errors.add("повторное объявление '" + name + "'"); return; }
        Perem v = new Perem(name, isConst);
        tekyshListPerem.add(v);
        perems.add(v);
    }

    // Заполняем в текущем листе переменных их тип
    public void d4(String type) {
        tekyshTypeList = type;
        for (Perem p : tekyshListPerem) p.type = type;
    }

    // Проставляем в переменные тип из текущего листа и потом чистим его и тип
    public void d5() {
        types.pop();
        for (Perem v : tekyshListPerem) v.initialized = true;
        tekyshListPerem.clear();
        tekyshTypeList = null;
    }
    //Сверяем тип из стека с текущим типом листа,если пусто то заполняем
    public void d6() {
        String t = types.peek();
        if (tekyshTypeList != null) {
            if (!t.equals(tekyshTypeList))
                errors.add("тип значения " + t + " не совпадает с " + tekyshTypeList);
        } else {
            for (Perem p : tekyshListPerem) p.type = t;
        }
    }

    // Заполняем стек типов если она объявленна и инициализированна
    public void d7(String name) {
        Perem p = find(name);
        if (p == null)           errors.add("переменная '" + name + "' не объявлена");
        else if (!p.initialized) errors.add("'" + name + "' использована до инициализации");
        types.push(p != null && p.type != null ? p.type : "int");
    }

    public void d8(String type) {
        types.push(type);
    }

    //Проверка двух значений на int
    public void d9(String op) {
        String b = types.pop(), a = types.pop();
        if (a.equals("char") || b.equals("char"))
            errors.add("арифметика над char не поддерживается");
        types.push("int");
    }

    //Прооверка объявленна ли переменная  и берем ее тип если нет то int
    public void d10(String name) {
        Perem p = find(name);
        if (p == null) { errors.add("селектор '" + name + "' не объявлен");
            whenType = "int"; }
        else whenType = p.type;
        vetType = null;
    }

    //совпадает ли тип с типоп when
    public void d11(String litType) {
        if (!litType.equals(whenType))
            errors.add("тип условия " + litType + " не совпадает с типом селектора " + whenType);
    }

    //пПроверка диапазона when
    public void d12(String loType, String hiType, Object lo, Object hi) {
        if (!loType.equals(hiType)) {
            errors.add("границы диапазона разных типов");
            return;
        }
        if (!loType.equals(whenType))
            errors.add("тип границ " + loType + " не совпадает с типом селектора " + whenType);
        if (((Comparable<Object>) lo).compareTo(hi) > 0)
            errors.add("левая граница диапазона больше правой");
    }

    // проверка на совподение типов результатов веток
    public void d13() {
        String t = types.pop();
        if (vetType == null) vetType = t;
        else if (!vetType.equals(t))
            errors.add("типы ветвей when не совпадают: " + vetType + " и " + t);
    }

    // резульат else не совпадает с типом веток
    public void d14() {
        String t = types.pop();
        if (vetType != null && !vetType.equals(t))
            errors.add("тип else (" + t + ") не совпадает с типом ветвей (" + vetType + ")");
        rezType = t;
    }

    // when как оператор тип не нужен
    public void d14Stmt() {
        vetType = null;
        rezType = null;
    }

    // тип результат тоже не дает
    public void d15() {
        whenType = null;
        vetType = null;
        rezType = null;
    }

    // D16 — when-выражение: итоговый тип в стек
    public void d16() {
        types.push(rezType != null ? rezType : "int");
        d15();
    }
}