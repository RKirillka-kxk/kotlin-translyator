package com.example.kyrsavaya_generator;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.text.Font;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MainController {

    @FXML private Button btnLoad, btnSaveFile, btnLexer, btnSyntax, btnGenerate, btnSave;
    @FXML private Label fileLabel;
    @FXML private TextArea sourceArea;
    @FXML private TableView<TokenRow> tokensTable;
    @FXML private TableColumn<TokenRow, String> colWord, colType, colPos;
    @FXML private TextArea syntaxArea, semanticArea, genArea;

    private Path currentFile;
    private Lexer lexer;
    private List<Token> tokens = new ArrayList<>();
    private List<outToken> outTokens = new ArrayList<>();
    private Semantics sem;
    private boolean syntaxAndSemanticsOk = false;
    private String bytecode;

    public static class TokenRow {
        public final String word, type, pos;
        public TokenRow(String w, String t, String p) { word = w; type = t; pos = p; }
    }

    @FXML
    private void initialize() {
        Font mono = Font.font("Monospaced", 13);
        sourceArea.setFont(mono);

        colWord.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().word));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().type));
        colPos .setCellValueFactory(c -> new SimpleStringProperty(c.getValue().pos));

        btnLoad.setOnAction(e -> onLoad());
        btnSaveFile.setOnAction(e -> onSaveFile());
        btnLexer.setOnAction(e -> onLexer());
        btnSyntax.setOnAction(e -> onSyntax());
        btnGenerate.setOnAction(e -> onGenerate());
        btnSave.setOnAction(e -> onSaveGen());
    }

    private void resetPipeline() {
        tokens.clear();
        outTokens.clear();
        syntaxAndSemanticsOk = false;
        bytecode = null;

        tokensTable.getItems().clear();
        syntaxArea.clear();
        semanticArea.clear();
        genArea.clear();

        btnLexer.setDisable(false);
        btnSyntax.setDisable(true);
        btnGenerate.setDisable(true);
        btnSave.setDisable(true);
    }

    // ---------- ОТКРЫТЬ ФАЙЛ ----------
    private void onLoad() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Выберите файл программы");
        fc.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Текстовые файлы", "*.txt", "*.kt", "*.kts", "*.*"));
        File f = fc.showOpenDialog(btnLoad.getScene().getWindow());
        if (f == null) return;

        currentFile = f.toPath();
        fileLabel.setText(currentFile.getFileName().toString());

        try {
            sourceArea.setText(Files.readString(currentFile, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            sourceArea.setText("// Ошибка чтения файла: " + ex.getMessage());
        }

        resetPipeline();
        btnSaveFile.setDisable(false);
        btnLexer.setDisable(false);
    }

    // ---------- СОХРАНИТЬ ФАЙЛ ----------
    private void onSaveFile() {
        if (currentFile == null) return;
        try {
            Files.writeString(currentFile, sourceArea.getText(), StandardCharsets.UTF_8);
            resetPipeline();
            genArea.setText("Файл сохранён: " + currentFile.toAbsolutePath()
                    + "\nЗапустите анализ заново: Лексер → Синтаксис → Генерация.");
        } catch (IOException ex) {
            genArea.setText("Ошибка сохранения файла: " + ex.getMessage());
        }
    }

    // ---------- ЛЕКСЕР ----------
    private void onLexer() {
        String src = sourceArea.getText();
        if (src == null || src.isBlank()) {
            tokensTable.getItems().clear();
            return;
        }
        try {
            lexer = new Lexer();
            tokens = new ArrayList<>();
            outTokens = new ArrayList<>();

            String[] lines = src.split("\\R", -1);
            for (String line : lines) {
                List<Token> lineTokens = lexer.tokenize(line);
                for (Token t : lineTokens) lexer.locate(t);
                tokens.addAll(lineTokens);
            }

            tokensTable.getItems().clear();
            for (Token t : tokens) {
                tokensTable.getItems().add(new TokenRow(
                        t.Value, String.valueOf(t.Type), lexer.locate(t).toString()));
            }

            for (Token t : tokens) outTokens.add(lexer.locate(t));

            syntaxArea.clear();
            semanticArea.clear();
            genArea.clear();
            syntaxAndSemanticsOk = false;
            btnSyntax.setDisable(false);
            btnGenerate.setDisable(true);
            btnSave.setDisable(true);
        } catch (Exception ex) {
            syntaxArea.setText("Ошибка лексического анализа:\n" + ex.getMessage());
            btnSyntax.setDisable(true);
            btnGenerate.setDisable(true);
        }
    }

    // ---------- СИНТАКСИС + СЕМАНТИКА ----------
    private void onSyntax() {
        if (tokens.isEmpty()) return;

        sem = new Semantics();
        SIntakAnaliseLL ll = new SIntakAnaliseLL(tokens, sem);
        int code = ll.start();

        StringBuilder syn = new StringBuilder();
        syn.append("LL-парсер: ").append(describeLL(code)).append("\n");
        if (code == -1) syn.append("Синтаксис корректен.\n");
        syntaxArea.setText(syn.toString());

        StringBuilder semText = new StringBuilder();
        if (!sem.errors.isEmpty()) {
            semText.append("Семантические ошибки (").append(sem.errors.size()).append("):\n");
            for (String e : sem.errors) semText.append("  • ").append(e).append("\n");
        } else {
            semText.append("Семантических ошибок нет.\n");
        }
        semText.append("\nТаблица символов:\n");
        semText.append(String.format("  %-10s %-5s %-4s %-12s%n",
                "имя", "тип", "вид", "инициализирована"));
        for (Semantics.Perem v : sem.perems) {
            semText.append(String.format("  %-10s %-5s %-4s %-12s%n",
                    v.name,
                    v.type == null ? "—" : v.type,
                    v.isConst ? "val" : "var",
                    v.initialized ? "да" : "нет"));
        }
        semanticArea.setText(semText.toString());

        syntaxAndSemanticsOk = (code == -1) && sem.errors.isEmpty();
        btnGenerate.setDisable(!syntaxAndSemanticsOk);
        if (syntaxAndSemanticsOk) {
            genArea.setText("Синтаксис и семантика без ошибок. Можно запускать генерацию.\n");
        } else {
            genArea.setText("Генерация заблокирована: есть ошибки.\n");
            btnSave.setDisable(true);
        }
    }

    // ---------- ГЕНЕРАЦИЯ ----------
    private void onGenerate() {
        if (!syntaxAndSemanticsOk) return;
        try {
            ArrayList<outToken> ot = new ArrayList<>(outTokens);
            Generator gen = new Generator(ot);
            bytecode = gen.generator();
            genArea.setText(bytecode);
            btnSave.setDisable(false);
        } catch (Exception ex) {
            genArea.setText("Ошибка генерации:\n" + ex.getMessage());
            btnSave.setDisable(true);
        }
    }

    // ---------- СОХРАНИТЬ gen.kot ----------
    private void onSaveGen() {
        if (bytecode == null) return;
        try {
            Path out = Path.of("gen.kot");
            Files.writeString(out, bytecode, StandardCharsets.UTF_8);
            genArea.appendText("\n\n// Сохранено в " + out.toAbsolutePath());
        } catch (IOException ex) {
            genArea.appendText("\n\n// Ошибка сохранения: " + ex.getMessage());
        }
    }

    // ---------- расшифровка кодов LL ----------
    private static String describeLL(int code) {
        switch (code) {
            case -1:  return "успех (-1)";
            case 100: return "лишние лексемы после '}'";
            case 1:  return "ожидалось 'fun'";
            case 2:  return "ожидалось 'main'";
            case 3:  return "ожидалась '(' после 'main'";
            case 4:  return "ожидалась ')' после 'main('";
            case 5:  return "ожидалась '{'";
            case 6:  return "ожидалась '}' в конце программы";
            case 7:  return "ожидалось начало оператора: val, var, when, id";
            case 8:  return "ожидалось 'val' или 'var'";
            case 9:  return "ожидался идентификатор";
            case 10: return "ожидался идентификатор после ','";
            case 11: return "ожидался идентификатор после ','";
            case 12: return "ожидался 'int' или 'char'";
            case 13: return "ожидался '=' в объявлении";
            case 14: return "ожидалось выражение (id, lit, '(')";
            case 15: return "ожидалась ')' после выражения";
            case 16: return "ожидалось 'when'";
            case 17: return "ожидалась '(' после 'when'";
            case 18: return "ожидался идентификатор в 'when ('";
            case 19: return "ожидалась ')' в 'when ( id'";
            case 20: return "ожидалась '{' в 'when ( id )'";
            case 21: return "ожидалась '}' после выбора";
            case 22: return "ожидалось 'lit' или 'in' в списке ветвей";
            case 23: return "ожидался '->' в ветви";
            case 24: return "ожидался 'lit' после 'in'";
            case 25: return "ожидался '..' в диапазоне";
            case 26: return "ожидался 'lit' после '..'";
            case 27: return "ожидалось 'lit' или 'in' в условии";
            case 28: return "ожидалась '}' после выражения в ветви";
            case 29: return "ожидалось 'else'";
            case 30: return "ожидался '->' после 'else'";
            case 31: return "ожидалось 'when' (when2)";
            case 32: return "ожидалась '(' после 'when' (when2)";
            case 33: return "ожидался идентификатор в 'when (' (when2)";
            case 34: return "ожидалась ')' в 'when ( id' (when2)";
            case 35: return "ожидалась '{' в 'when ( id )' (when2)";
            case 36: return "ожидалась '}' после when2";
            case 37: return "ожидалось 'lit' или 'in' в списке ветвей2";
            case 38: return "ожидался '->' в ветви2";
            case 39: return "ожидалась '}' после операторов в ветви2";
            case 40: return "ожидалось 'else' в альтернативе2";
            case 41: return "ожидался '->' после 'else'";
            default:  return "ошибка LL, код " + code;
        }
    }
}