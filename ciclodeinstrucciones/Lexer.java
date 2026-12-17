
package ciclodeinstrucciones;

import java.util.ArrayList;
import java.util.List;

public class Lexer {
    private final String fuente;
    private int pos = 0, linea = 1, columna = 1;

    public final List<ErrorCompilacion> errores = new ArrayList<>();

    public Lexer(String fuente) {
        this.fuente = fuente;
    }

    private void avanzar() {
        if (fuente.charAt(pos++) == '\n') {
            linea++;
            columna = 1;
        } else {
            columna++;
        }
    }

    public List<Token> tokenizar() {
        List<Token> salida = new ArrayList<>();

        while (pos < fuente.length()) {
            char c = fuente.charAt(pos);

            if (Character.isWhitespace(c)) {
                avanzar();
                continue;
            }

            if (c == '/' && pos + 1 < fuente.length()
                    && fuente.charAt(pos + 1) == '/') {
                while (pos < fuente.length()
                        && fuente.charAt(pos) != '\n') {
                    avanzar();
                }
                continue;
            }

            int lin = linea, col = columna;

            if (Character.isLetter(c) || c == '_') {
                StringBuilder s = new StringBuilder();

                while (pos < fuente.length()
                        && (Character.isLetterOrDigit(fuente.charAt(pos))
                        || fuente.charAt(pos) == '_')) {
                    s.append(fuente.charAt(pos));
                    avanzar();
                }

                String id = s.toString();

                Token.Tipo t = tipoPalabraClave(id);

                salida.add(new Token(t, id, lin, col));
                continue;
            }

            if (Character.isDigit(c)) {
                StringBuilder s = new StringBuilder();

                while (pos < fuente.length()
                        && Character.isDigit(fuente.charAt(pos))) {
                    s.append(fuente.charAt(pos));
                    avanzar();
                }

                salida.add(new Token(
                    Token.Tipo.ENTERO,
                    s.toString(),
                    lin,
                    col
                ));
                continue;
            }

            Token.Tipo t;

            if (pos + 1 < fuente.length()) {
                String dos = fuente.substring(pos, pos + 2);

                switch (dos) {
                    case "==": t = Token.Tipo.IGUAL; break;
                    case "!=": t = Token.Tipo.DIFERENTE; break;
                    case ">=": t = Token.Tipo.MAYOR_IGUAL; break;
                    case "<=": t = Token.Tipo.MENOR_IGUAL; break;
                    default: t = null;
                }

                if (t != null) {
                    avanzar();
                    avanzar();
                    salida.add(new Token(t, dos, lin, col));
                    continue;
                }
            }

            switch (c) {
                case '=': t = Token.Tipo.ASIG; break;
                case '+': t = Token.Tipo.SUMA; break;
                case '-': t = Token.Tipo.RESTA; break;
                case '*': t = Token.Tipo.MULT; break;
                case '/': t = Token.Tipo.DIV; break;
                case '%': t = Token.Tipo.MOD; break;
                case '&': t = Token.Tipo.AND; break;
                case '|': t = Token.Tipo.OR; break;
                case '^': t = Token.Tipo.XOR; break;
                case '~': t = Token.Tipo.NOT; break;
                case ';': t = Token.Tipo.PUNTO_COMA; break;
                case '(': t = Token.Tipo.PAR_ABRE; break;
                case ')': t = Token.Tipo.PAR_CIERRA; break;
                case '{': t = Token.Tipo.LLAVE_ABRE; break;
                case '}': t = Token.Tipo.LLAVE_CIERRA; break;
                case '>': t = Token.Tipo.MAYOR; break;
                case '<': t = Token.Tipo.MENOR; break;

                default:
                    errores.add(new ErrorCompilacion(
                        "LEXICO",
                        lin,
                        col,
                        "Caracter ilegal: '" + c + "'"
                    ));
                    avanzar();
                    continue;
            }

            avanzar();

            salida.add(new Token(
                t,
                Character.toString(c),
                lin,
                col
            ));
        }

        salida.add(new Token(
            Token.Tipo.EOF,
            "EOF",
            linea,
            columna
        ));

        return salida;
    }

    /**
     * Reconoce palabras reservadas. Las puertas logicas tambien se
     * aceptan como palabras (AND, OR, XOR, NOT, NAND, NOR, XNOR),
     * sin distinguir mayusculas de minusculas, ademas de los
     * operadores simbolicos & | ^ ~.
     */
    private Token.Tipo tipoPalabraClave(String id) {
        if (id.equals("if")) return Token.Tipo.IF;
        if (id.equals("else")) return Token.Tipo.ELSE;
        if (id.equals("while")) return Token.Tipo.WHILE;
        if (id.equals("salida")) return Token.Tipo.SALIDA;

        if (id.equalsIgnoreCase("AND")) return Token.Tipo.AND;
        if (id.equalsIgnoreCase("OR")) return Token.Tipo.OR;
        if (id.equalsIgnoreCase("XOR")) return Token.Tipo.XOR;
        if (id.equalsIgnoreCase("NOT")) return Token.Tipo.NOT;
        if (id.equalsIgnoreCase("NAND")) return Token.Tipo.NAND;
        if (id.equalsIgnoreCase("NOR")) return Token.Tipo.NOR;
        if (id.equalsIgnoreCase("XNOR")) return Token.Tipo.XNOR;

        return Token.Tipo.ID;
    }
}
