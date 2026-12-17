
package ciclodeinstrucciones;

public class Token {

    public enum Tipo {
        ID, ENTERO, ASIG, SUMA, RESTA,
        MULT, DIV, MOD,
        AND, OR, XOR, NOT,
        NAND, NOR, XNOR,
        PUNTO_COMA, PAR_ABRE, PAR_CIERRA,
        LLAVE_ABRE, LLAVE_CIERRA,
        IF, ELSE, WHILE, SALIDA,
        IGUAL, DIFERENTE, MAYOR, MENOR,
        MAYOR_IGUAL, MENOR_IGUAL,
        EOF, ERROR
    }

    public Tipo tipo;
    public String lexema;
    public int linea, columna;

    public Token(Tipo tipo, String lexema, int linea, int columna) {
        this.tipo = tipo;
        this.lexema = lexema;
        this.linea = linea;
        this.columna = columna;
    }

    @Override
    public String toString() {
        return String.format("<%s, '%s', L:%d, C:%d>",
            tipo, lexema, linea, columna);
    }
}
