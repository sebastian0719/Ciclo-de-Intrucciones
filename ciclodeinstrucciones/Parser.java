package ciclodeinstrucciones;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Parser {

    private static final NodoArbol ERROR_RECUPERADO = new NodoArbol("Error");

    private final List<Token> tokens;
    private int pos;

    public final List<ErrorCompilacion> errores = new ArrayList<>();

    private static final List<String> PALABRAS_CONOCIDAS = Arrays.asList(
        "if",
        "else",
        "while",
        "salida",
        "direccion",
        "indirecto",
        "rotarDerecha",
        "rotarIzquierda"
    );

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    private Token actual() {
        return tokens.get(Math.min(pos, tokens.size() - 1));
    }

    private Token anterior() {
        return tokens.get(Math.max(0, Math.min(pos - 1, tokens.size() - 1)));
    }

    private Token siguiente() {
        return tokens.get(Math.min(pos + 1, tokens.size() - 1));
    }

    private boolean es(Token.Tipo tipo) {
        return actual().tipo == tipo;
    }

    private boolean aceptar(Token.Tipo tipo) {
        if (!es(tipo)) {
            return false;
        }
        pos++;
        return true;
    }

    private boolean exigir(Token.Tipo tipo, String mensaje) {
        if (aceptar(tipo)) {
            return true;
        }

        Token token = actual();
        errores.add(new ErrorCompilacion(
            "SINTACTICO",
            token.linea,
            token.columna,
            mensaje
        ));
        return false;
    }

    private boolean exigirTerminal(NodoArbol padre, Token.Tipo tipo, String mensaje) {
        if (!exigir(tipo, mensaje)) {
            return false;
        }
        padre.agregarHijo(new NodoArbol(anterior()));
        return true;
    }

    private static int distanciaEdicion(String a, String b) {
        a = a.toLowerCase(java.util.Locale.ROOT);
        b = b.toLowerCase(java.util.Locale.ROOT);

        int[] anterior = new int[b.length() + 1];
        int[] actual = new int[b.length() + 1];

        for (int j = 0; j <= b.length(); j++) {
            anterior[j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            actual[0] = i;

            for (int j = 1; j <= b.length(); j++) {
                int costo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                actual[j] = Math.min(
                    Math.min(actual[j - 1] + 1, anterior[j] + 1),
                    anterior[j - 1] + costo
                );
            }

            int[] auxiliar = anterior;
            anterior = actual;
            actual = auxiliar;
        }

        return anterior[b.length()];
    }

    private static String sugerencia(String lexema, boolean funcionEnExpresion) {
        String mejor = null;
        int menor = Integer.MAX_VALUE;

        for (String palabra : PALABRAS_CONOCIDAS) {
            if (funcionEnExpresion && (
                    palabra.equals("if") ||
                    palabra.equals("else") ||
                    palabra.equals("while") ||
                    palabra.equals("salida"))) {
                continue;
            }

            int distancia = distanciaEdicion(lexema, palabra);
            int maximo = palabra.length() >= 5 ? 2 : 1;

            if (distancia > 0 && distancia <= maximo && distancia < menor) {
                menor = distancia;
                mejor = palabra;
            }
        }

        return mejor;
    }

    private boolean errorPorPosibleNombreMalEscrito(boolean funcionEnExpresion) {
        Token token = actual();

        if (token.tipo != Token.Tipo.ID || siguiente().tipo != Token.Tipo.PAR_ABRE) {
            return false;
        }

        String candidato = sugerencia(token.lexema, funcionEnExpresion);
        if (candidato == null) {
            return false;
        }

        errores.add(new ErrorCompilacion(
            "SINTACTICO",
            token.linea,
            token.columna,
            "Palabra no reconocida: '" + token.lexema
            + "'. ¿Quisiste escribir '" + candidato + "'?"
        ));

        return true;
    }

    private void descartarSentenciaSugerida() {
        pos++;
        int parentesis = 0;

        while (!es(Token.Tipo.EOF)) {
            if (es(Token.Tipo.PAR_ABRE)) {
                parentesis++;
            } else if (es(Token.Tipo.PAR_CIERRA)) {
                parentesis--;
                if (parentesis == 0) {
                    pos++;
                    break;
                }
            }
            pos++;
        }

        if (aceptar(Token.Tipo.LLAVE_ABRE)) {
            int llaves = 1;
            while (!es(Token.Tipo.EOF) && llaves > 0) {
                if (es(Token.Tipo.LLAVE_ABRE)) {
                    llaves++;
                }
                if (es(Token.Tipo.LLAVE_CIERRA)) {
                    llaves--;
                }
                pos++;
            }

            if (aceptar(Token.Tipo.ELSE) && aceptar(Token.Tipo.LLAVE_ABRE)) {
                llaves = 1;
                while (!es(Token.Tipo.EOF) && llaves > 0) {
                    if (es(Token.Tipo.LLAVE_ABRE)) {
                        llaves++;
                    }
                    if (es(Token.Tipo.LLAVE_CIERRA)) {
                        llaves--;
                    }
                    pos++;
                }
            }
        } else {
            aceptar(Token.Tipo.PUNTO_COMA);
        }
    }

    public NodoArbol parsear() {
        NodoArbol raiz = new NodoArbol("Programa");

        while (!es(Token.Tipo.EOF)) {
            int antes = pos;
            NodoArbol nodoSentencia = sentencia();

            if (nodoSentencia == null) {
                recuperar();                    // MODO PÁNICO
            } else if (nodoSentencia != ERROR_RECUPERADO) {
                raiz.agregarHijo(nodoSentencia);
            }

            if (antes == pos && !es(Token.Tipo.EOF)) {
                pos++;
            }
        }

        return raiz;
    }

    private NodoArbol sentencia() {

        if (aceptar(Token.Tipo.IF)) {
            NodoArbol nodo = new NodoArbol("SentenciaIf");
            nodo.agregarHijo(new NodoArbol(anterior()));

            if (!exigirTerminal(nodo, Token.Tipo.PAR_ABRE, "Se esperaba '(' despues de if.")) {
                return null;
            }

            NodoArbol cond = condicion();
            if (cond == null) {
                return null;
            }
            nodo.agregarHijo(cond);

            if (!exigirTerminal(nodo, Token.Tipo.PAR_CIERRA, "Falta ')' en if.")) {
                return null;
            }

            NodoArbol bloqueThen = bloque();
            if (bloqueThen == null) {
                return null;
            }
            nodo.agregarHijo(bloqueThen);

            if (aceptar(Token.Tipo.ELSE)) {
                nodo.agregarHijo(new NodoArbol(anterior()));
                NodoArbol bloqueElse = bloque();
                if (bloqueElse == null) {
                    return null;
                }
                nodo.agregarHijo(bloqueElse);
            }

            return nodo;
        }

        if (aceptar(Token.Tipo.WHILE)) {
            NodoArbol nodo = new NodoArbol("SentenciaWhile");
            nodo.agregarHijo(new NodoArbol(anterior()));

            if (!exigirTerminal(nodo, Token.Tipo.PAR_ABRE, "Se esperaba '(' despues de while.")) {
                return null;
            }

            NodoArbol cond = condicion();
            if (cond == null) {
                return null;
            }
            nodo.agregarHijo(cond);

            if (!exigirTerminal(nodo, Token.Tipo.PAR_CIERRA, "Falta ')' en while.")) {
                return null;
            }

            NodoArbol cuerpo = bloque();
            if (cuerpo == null) {
                return null;
            }
            nodo.agregarHijo(cuerpo);

            return nodo;
        }

        if (aceptar(Token.Tipo.SALIDA)) {
            NodoArbol nodo = new NodoArbol("SentenciaSalida");
            nodo.agregarHijo(new NodoArbol(anterior()));

            if (!exigirTerminal(nodo, Token.Tipo.PAR_ABRE, "Se esperaba '(' despues de salida.")) {
                return null;
            }

            NodoArbol expr = expresion();
            if (expr == null) {
                return null;
            }
            nodo.agregarHijo(expr);

            if (!exigirTerminal(nodo, Token.Tipo.PAR_CIERRA, "Falta ')' en salida.")) {
                return null;
            }

            if (!exigirTerminal(nodo, Token.Tipo.PUNTO_COMA, "Falta ';' despues de salida(...).")) {
                return null;
            }

            return nodo;
        }

        if (errorPorPosibleNombreMalEscrito(false)) {
            descartarSentenciaSugerida();
            return ERROR_RECUPERADO;
        }

        NodoArbol nodo = new NodoArbol("Asignacion");

        if (!exigirTerminal(nodo, Token.Tipo.ID, "Se esperaba una variable o if.")) {
            return null;
        }

        if (!exigirTerminal(nodo, Token.Tipo.ASIG, "Se esperaba '='.")) {
            return null;
        }

        NodoArbol expr = expresion();
        if (expr == null) {
            return null;
        }
        nodo.agregarHijo(expr);

        if (!exigirTerminal(nodo, Token.Tipo.PUNTO_COMA, "Falta ';'.")) {
            return null;
        }

        return nodo;
    }

    private NodoArbol bloque() {
        NodoArbol nodo = new NodoArbol("Bloque");

        if (!exigirTerminal(nodo, Token.Tipo.LLAVE_ABRE, "Se esperaba '{'.")) {
            return null;
        }

        while (!es(Token.Tipo.LLAVE_CIERRA) && !es(Token.Tipo.EOF)) {
            int antes = pos;
            NodoArbol nodoSentencia = sentencia();

            if (nodoSentencia == null) {
                recuperar();
            } else if (nodoSentencia != ERROR_RECUPERADO) {
                nodo.agregarHijo(nodoSentencia);
            }

            if (antes == pos && !es(Token.Tipo.EOF)) {
                pos++;
            }
        }

        if (!exigirTerminal(nodo, Token.Tipo.LLAVE_CIERRA, "Falta '}' del bloque.")) {
            return null;
        }

        return nodo;
    }

    private NodoArbol comparador() {
        switch (actual().tipo) {
            case IGUAL:
            case DIFERENTE:
            case MAYOR:
            case MENOR:
            case MAYOR_IGUAL:
            case MENOR_IGUAL: {
                NodoArbol nodo = new NodoArbol("Comparador");
                nodo.agregarHijo(new NodoArbol(actual()));
                pos++;
                return nodo;
            }
            default: {
                Token token = actual();
                errores.add(new ErrorCompilacion(
                    "SINTACTICO",
                    token.linea,
                    token.columna,
                    "Se esperaba comparacion: ==, !=, >, <, >= o <=."
                ));
                return null;
            }
        }
    }

    private NodoArbol condicion() {
        NodoArbol nodo = new NodoArbol("Condicion");

        NodoArbol izq = expresion();
        if (izq == null) {
            return null;
        }
        nodo.agregarHijo(izq);

        NodoArbol comp = comparador();
        if (comp == null) {
            return null;
        }
        nodo.agregarHijo(comp);

        NodoArbol der = expresion();
        if (der == null) {
            return null;
        }
        nodo.agregarHijo(der);

        return nodo;
    }

    private NodoArbol expresion() {
        NodoArbol hijo = or();
        if (hijo == null) {
            return null;
        }
        NodoArbol nodo = new NodoArbol("Expresion");
        nodo.agregarHijo(hijo);
        return nodo;
    }

    private NodoArbol or() {
        NodoArbol primero = xor();
        if (primero == null) {
            return null;
        }

        NodoArbol nodo = new NodoArbol("Or");
        nodo.agregarHijo(primero);

        while (aceptar(Token.Tipo.OR)) {
            nodo.agregarHijo(new NodoArbol(anterior()));
            NodoArbol siguienteXor = xor();
            if (siguienteXor == null) {
                return null;
            }
            nodo.agregarHijo(siguienteXor);
        }

        return nodo;
    }

    private NodoArbol xor() {
        NodoArbol primero = and();
        if (primero == null) {
            return null;
        }

        NodoArbol nodo = new NodoArbol("Xor");
        nodo.agregarHijo(primero);

        while (aceptar(Token.Tipo.XOR)) {
            nodo.agregarHijo(new NodoArbol(anterior()));
            NodoArbol siguienteAnd = and();
            if (siguienteAnd == null) {
                return null;
            }
            nodo.agregarHijo(siguienteAnd);
        }

        return nodo;
    }

    private NodoArbol and() {
        NodoArbol primero = puertas();
        if (primero == null) {
            return null;
        }

        NodoArbol nodo = new NodoArbol("And");
        nodo.agregarHijo(primero);

        while (aceptar(Token.Tipo.AND)) {
            nodo.agregarHijo(new NodoArbol(anterior()));
            NodoArbol siguienteSuma = puertas();
            if (siguienteSuma == null) {
                return null;
            }
            nodo.agregarHijo(siguienteSuma);
        }

        return nodo;
    }

    private boolean esPuerta() {
        Token.Tipo tipo = actual().tipo;
        return tipo == Token.Tipo.NAND
            || tipo == Token.Tipo.NOR
            || tipo == Token.Tipo.XNOR;
    }

    private NodoArbol puertas() {
        NodoArbol primero = suma();
        if (primero == null) {
            return null;
        }

        if (!esPuerta()) {
            return primero;
        }

        NodoArbol nodo = new NodoArbol("Puerta");
        nodo.agregarHijo(primero);

        while (esPuerta()) {
            Token operador = actual();
            pos++;
            nodo.agregarHijo(new NodoArbol(operador));

            NodoArbol siguienteSuma = suma();
            if (siguienteSuma == null) {
                return null;
            }
            nodo.agregarHijo(siguienteSuma);
        }

        return nodo;
    }

    private NodoArbol suma() {
        NodoArbol primero = producto();
        if (primero == null) {
            return null;
        }

        NodoArbol nodo = new NodoArbol("Suma");
        nodo.agregarHijo(primero);

        while (es(Token.Tipo.SUMA) || es(Token.Tipo.RESTA)) {
            nodo.agregarHijo(new NodoArbol(actual()));
            pos++;
            NodoArbol siguienteProd = producto();
            if (siguienteProd == null) {
                return null;
            }
            nodo.agregarHijo(siguienteProd);
        }

        return nodo;
    }

    private NodoArbol producto() {
        NodoArbol primero = unario();
        if (primero == null) {
            return null;
        }

        NodoArbol nodo = new NodoArbol("Producto");
        nodo.agregarHijo(primero);

        while (es(Token.Tipo.MULT) || es(Token.Tipo.DIV) || es(Token.Tipo.MOD)) {
            nodo.agregarHijo(new NodoArbol(actual()));
            pos++;
            NodoArbol siguienteUnario = unario();
            if (siguienteUnario == null) {
                return null;
            }
            nodo.agregarHijo(siguienteUnario);
        }

        return nodo;
    }

    private NodoArbol unario() {
        if (aceptar(Token.Tipo.SUMA)
                || aceptar(Token.Tipo.RESTA)
                || aceptar(Token.Tipo.NOT)) {
            NodoArbol nodo = new NodoArbol("Unario");
            nodo.agregarHijo(new NodoArbol(anterior()));
            NodoArbol sub = unario();
            if (sub == null) {
                return null;
            }
            nodo.agregarHijo(sub);
            return nodo;
        }

        if (aceptar(Token.Tipo.ENTERO)) {
            NodoArbol nodo = new NodoArbol("Unario");
            nodo.agregarHijo(new NodoArbol(anterior()));
            return nodo;
        }

        if (errorPorPosibleNombreMalEscrito(true)) {
            return null;
        }

        if (aceptar(Token.Tipo.ID)) {
            NodoArbol nodo = new NodoArbol("Unario");
            nodo.agregarHijo(new NodoArbol(anterior()));

            if (aceptar(Token.Tipo.PAR_ABRE)) {
                nodo.agregarHijo(new NodoArbol(anterior()));
                NodoArbol arg = expresion();
                if (arg == null) {
                    return null;
                }
                nodo.agregarHijo(arg);

                if (!exigirTerminal(nodo, Token.Tipo.PAR_CIERRA, "Falta ')' de funcion.")) {
                    return null;
                }
            }

            return nodo;
        }

        if (aceptar(Token.Tipo.PAR_ABRE)) {
            NodoArbol nodo = new NodoArbol("Unario");
            nodo.agregarHijo(new NodoArbol(anterior()));

            NodoArbol expr = expresion();
            if (expr == null) {
                return null;
            }
            nodo.agregarHijo(expr);

            if (!exigirTerminal(nodo, Token.Tipo.PAR_CIERRA, "Falta ')' de expresion.")) {
                return null;
            }

            return nodo;
        }

        Token token = actual();
        errores.add(new ErrorCompilacion(
            "SINTACTICO",
            token.linea,
            token.columna,
            "Se esperaba numero, variable o expresion."
        ));

        return null;
    }

    private void recuperar() {
        while (!es(Token.Tipo.EOF)
                && !es(Token.Tipo.PUNTO_COMA)
                && !es(Token.Tipo.LLAVE_CIERRA)) {
            pos++;
        }
        aceptar(Token.Tipo.PUNTO_COMA);
    }
}
