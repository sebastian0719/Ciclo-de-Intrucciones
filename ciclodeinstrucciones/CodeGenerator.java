
package ciclodeinstrucciones;

import java.util.*;

public class CodeGenerator {

    private static final int INICIO_CODIGO = 0x200;
    private static final int INICIO_DATOS = 0x301;

    public final Map<String, Integer> tablaSimbolos =
        new LinkedHashMap<>();

    public final List<String> instruccionesHex =
        new ArrayList<>();

    public final Map<Integer, String> memoria =
        new LinkedHashMap<>();

    private final Map<Integer, Integer> constantes =
        new HashMap<>();

    private final Set<String> inicializadas =
        new HashSet<>();

    private List<Token> tokens;
    private int pos;
    private int siguienteDato;

    private static class Nodo {
        final String tipo;
        final String texto;
        final Nodo izquierdo;
        final Nodo derecho;

        Nodo(String tipo, String texto,
             Nodo izquierdo, Nodo derecho) {
            this.tipo = tipo;
            this.texto = texto;
            this.izquierdo = izquierdo;
            this.derecho = derecho;
        }
    }

    public void generar(String fuente) {
        tablaSimbolos.clear();
        instruccionesHex.clear();
        memoria.clear();
        constantes.clear();
        inicializadas.clear();

        Lexer lexer = new Lexer(fuente);
        tokens = lexer.tokenizar();

        if (!lexer.errores.isEmpty()) {
            throw new IllegalArgumentException(
                lexer.errores.get(0).toString()
            );
        }

        Parser parser = new Parser(tokens);
        parser.parsear();

        if (!parser.errores.isEmpty()) {
            throw new IllegalArgumentException(
                parser.errores.get(0).toString()
            );
        }

        pos = 0;
        siguienteDato = INICIO_DATOS;

        for (int n = 0; n + 1 < tokens.size(); n++) {
            if (tokens.get(n).tipo == Token.Tipo.ID
                    && tokens.get(n + 1).tipo == Token.Tipo.ASIG) {

                String variable = tokens.get(n).lexema;

                if (!tablaSimbolos.containsKey(variable)) {
                    tablaSimbolos.put(variable, reservar());
                }
            }
        }

        while (!es(Token.Tipo.EOF)) {
            sentencia();
        }

        emitirRegistro(0x7001); // HLT

        if (INICIO_CODIGO + instruccionesHex.size()
                > INICIO_DATOS) {
            throw new IllegalArgumentException(
                "El programa supera el espacio reservado "
                + "al codigo (200h-300h)."
            );
        }

        for (int direccion : tablaSimbolos.values()) {
            memoria.putIfAbsent(direccion, "0000");
        }

        for (int n = 0; n < instruccionesHex.size(); n++) {
            memoria.put(
                INICIO_CODIGO + n,
                instruccionesHex.get(n)
            );
        }
    }

    private void sentencia() {
        if (aceptar(Token.Tipo.IF)) {
            compilarIf();
            return;
        }

        if (aceptar(Token.Tipo.WHILE)) {
            compilarWhile();
            return;
        }

        if (aceptar(Token.Tipo.SALIDA)) {
            consumir(Token.Tipo.PAR_ABRE);

            Nodo datoSalida = expresion();

            consumir(Token.Tipo.PAR_CIERRA);
            consumir(Token.Tipo.PUNTO_COMA);

            generarNodo(datoSalida);
            emitirRegistro(0xF400); // OUT
            return;
        }

        String destino =
            consumir(Token.Tipo.ID).lexema;

        if (destino.equals("if")
                || destino.equals("else")) {
            throw new IllegalArgumentException(
                "Nombre de variable reservado: " + destino
            );
        }

        consumir(Token.Tipo.ASIG);

        Nodo expresion = expresion();

        consumir(Token.Tipo.PUNTO_COMA);

        generarNodo(expresion);
        emitirMemoria(3, direccionVariable(destino));

        inicializadas.add(destino);
    }

    private void bloque() {
        consumir(Token.Tipo.LLAVE_ABRE);

        while (!es(Token.Tipo.LLAVE_CIERRA)
                && !es(Token.Tipo.EOF)) {
            sentencia();
        }

        consumir(Token.Tipo.LLAVE_CIERRA);
    }

    private boolean esComparacion() {
        switch (tokens.get(pos).tipo) {
            case IGUAL:
            case DIFERENTE:
            case MAYOR:
            case MENOR:
            case MAYOR_IGUAL:
            case MENOR_IGUAL:
                return true;
            default:
                return false;
        }
    }

    private int saltoPendiente() {
        int posicion = instruccionesHex.size();

        emitirMemoria(4, 0);

        return posicion;
    }

    private void resolverSalto(int posicion, int destino) {
        int direccion = INICIO_CODIGO + destino;

        if (direccion > 0xFFF) {
            throw new IllegalArgumentException(
                "Salto fuera de memoria."
            );
        }

        instruccionesHex.set(
            posicion,
            String.format("%04X", 0x4000 | direccion)
        );
    }

    private int saltoA(int destino) {
        int posicion = saltoPendiente();

        resolverSalto(posicion, destino);

        return posicion;
    }

    private void probarSalto(
        int instruccionRegistro,
        int verdadero,
        int falso
    ) {
        emitirRegistro(instruccionRegistro);

        saltoA(falso);
        saltoA(verdadero);
    }

    private void probarDiferencia(
        String comparacion,
        int verdadero,
        int falso
    ) {
        switch (comparacion) {
            case "==":
                probarSalto(0x7004, verdadero, falso);
                return;

            case "!=":
                probarSalto(0x7004, falso, verdadero);
                return;

            case "<":
                probarSalto(0x7008, verdadero, falso);
                return;

            case ">=":
                probarSalto(0x7008, falso, verdadero);
                return;

            case ">": {
                emitirRegistro(0x7008);

                saltoA(instruccionesHex.size() + 2);
                saltoA(falso);

                emitirRegistro(0x7004);

                saltoA(verdadero);
                saltoA(falso);
                return;
            }

            case "<=": {
                emitirRegistro(0x7008);

                saltoA(instruccionesHex.size() + 2);
                saltoA(verdadero);

                emitirRegistro(0x7004);

                saltoA(falso);
                saltoA(verdadero);
                return;
            }

            default:
                throw new IllegalArgumentException(
                    "Comparador invalido: " + comparacion
                );
        }
    }

    private void generarComparacion(
        Nodo izquierda,
        String comp,
        Nodo derecha,
        int verdadero,
        int falso
    ) {
        generarNodo(izquierda);

        int dirIzq = reservar();
        emitirMemoria(3, dirIzq);

        generarNodo(derecha);

        int dirDer = reservar();
        emitirMemoria(3, dirDer);

        if (comp.equals("==") || comp.equals("!=")) {
            emitirRegistro(0x7200);
            emitirRegistro(0x7020);
            emitirMemoria(1, dirIzq);

            probarDiferencia(comp, verdadero, falso);
            return;
        }

        emitirMemoria(2, dirIzq);
        emitirRegistro(0x7008);

        int saltoIzqNoNeg = saltoPendiente();
        int saltoIzqNeg = saltoPendiente();

        int bloqueNeg = instruccionesHex.size();
        resolverSalto(saltoIzqNeg, bloqueNeg);

        emitirMemoria(2, dirDer);
        emitirRegistro(0x7008);

        int saltoNegPos = saltoPendiente();
        int saltoAmbosNeg = saltoPendiente();

        int bloqueNoNeg = instruccionesHex.size();
        resolverSalto(saltoIzqNoNeg, bloqueNoNeg);

        emitirMemoria(2, dirDer);
        emitirRegistro(0x7008);

        int saltoAmbosPos = saltoPendiente();
        int saltoPosNeg = saltoPendiente();

        boolean menorSiIzqNeg =
            comp.equals("<") || comp.equals("<=");

        resolverSalto(
            saltoNegPos,
            menorSiIzqNeg ? verdadero : falso
        );

        resolverSalto(
            saltoPosNeg,
            menorSiIzqNeg ? falso : verdadero
        );

        int mismoSigno = instruccionesHex.size();

        resolverSalto(saltoAmbosNeg, mismoSigno);
        resolverSalto(saltoAmbosPos, mismoSigno);

        emitirRegistro(0x7200);
        emitirRegistro(0x7020);
        emitirMemoria(1, dirIzq);

        probarDiferencia(comp, verdadero, falso);
    }

    private void compilarIf() {
        consumir(Token.Tipo.PAR_ABRE);

        Nodo izquierda = expresion();

        if (!esComparacion()) {
            Token t = tokens.get(pos);

            throw new IllegalArgumentException(
                "Linea " + t.linea
                + ": falta comparador de if."
            );
        }

        String comparador = tokens.get(pos++).lexema;
        Nodo derecha = expresion();

        consumir(Token.Tipo.PAR_CIERRA);

        int puente = saltoPendiente();

        int verdadero = instruccionesHex.size();
        int saltoVerdadero = saltoPendiente();

        int falso = instruccionesHex.size();
        int saltoFalso = saltoPendiente();

        int cuerpoPrueba = instruccionesHex.size();
        resolverSalto(puente, cuerpoPrueba);

        generarComparacion(
            izquierda,
            comparador,
            derecha,
            verdadero,
            falso
        );

        int comienzoThen = instruccionesHex.size();

        resolverSalto(saltoVerdadero, comienzoThen);

        Set<String> antes =
            new HashSet<>(inicializadas);

        bloque();

        Set<String> luegoThen =
            new HashSet<>(inicializadas);

        int saltarElse = saltoPendiente();
        int comienzoElse = instruccionesHex.size();

        resolverSalto(saltoFalso, comienzoElse);

        inicializadas.clear();
        inicializadas.addAll(antes);

        if (aceptar(Token.Tipo.ELSE)) {
            bloque();

            Set<String> luegoElse =
                new HashSet<>(inicializadas);

            luegoThen.retainAll(luegoElse);

            inicializadas.clear();
            inicializadas.addAll(luegoThen);

        } else {
            inicializadas.clear();
            inicializadas.addAll(antes);
        }

        resolverSalto(
            saltarElse,
            instruccionesHex.size()
        );
    }

    private void compilarWhile() {
        consumir(Token.Tipo.PAR_ABRE);

        Nodo izquierda = expresion();

        if (!esComparacion()) {
            Token t = tokens.get(pos);

            throw new IllegalArgumentException(
                "Linea " + t.linea
                + ": falta comparador de while."
            );
        }

        String comparador = tokens.get(pos++).lexema;
        Nodo derecha = expresion();

        consumir(Token.Tipo.PAR_CIERRA);

        int inicioCondicion =
            instruccionesHex.size();

        int puente = saltoPendiente();

        int verdadero = instruccionesHex.size();
        int saltoAlCuerpo = saltoPendiente();

        int falso = instruccionesHex.size();
        int saltoAlFinal = saltoPendiente();

        resolverSalto(
            puente,
            instruccionesHex.size()
        );

        generarComparacion(
            izquierda,
            comparador,
            derecha,
            verdadero,
            falso
        );

        resolverSalto(
            saltoAlCuerpo,
            instruccionesHex.size()
        );

        Set<String> antes =
            new HashSet<>(inicializadas);

        bloque();

        inicializadas.clear();
        inicializadas.addAll(antes);

        saltoA(inicioCondicion);

        resolverSalto(
            saltoAlFinal,
            instruccionesHex.size()
        );
    }

    private int reservar() {
        if (siguienteDato > 0xFFF) {
            throw new IllegalArgumentException(
                "Memoria de datos agotada."
            );
        }

        return siguienteDato++;
    }

    private int constante(int valor) {
        valor &= 0xFFFF;

        Integer direccion = constantes.get(valor);

        if (direccion == null) {
            direccion = reservar();

            constantes.put(valor, direccion);

            memoria.put(
                direccion,
                String.format("%04X", valor)
            );
        }

        return direccion;
    }

    private void emitirMemoria(
        int opcode,
        int direccion
    ) {
        instruccionesHex.add(
            String.format(
                "%04X",
                (opcode << 12) | direccion
            )
        );
    }

    private void emitirIndirecto(
        int opcode,
        int direccion
    ) {
        instruccionesHex.add(
            String.format(
                "%04X",
                0x8000 | (opcode << 12) | direccion
            )
        );
    }

    private void emitirRegistro(int palabra) {
        instruccionesHex.add(
            String.format("%04X", palabra)
        );
    }

    private boolean es(Token.Tipo tipo) {
        return tokens.get(pos).tipo == tipo;
    }

    private boolean aceptar(Token.Tipo tipo) {
        if (!es(tipo)) return false;

        pos++;
        return true;
    }

    private Token consumir(Token.Tipo tipo) {
        Token token = tokens.get(pos);

        if (token.tipo != tipo) {
            throw new IllegalArgumentException(
                "Linea " + token.linea
                + ": se esperaba " + tipo
                + " pero se encontro '"
                + token.lexema + "'."
            );
        }

        pos++;
        return token;
    }

    private Nodo unir(
        String operacion,
        Nodo izq,
        Nodo der
    ) {
        return new Nodo(
            operacion,
            "",
            izq,
            der
        );
    }

    private Nodo expresion() {
        return or();
    }

    private Nodo or() {
        Nodo x = xor();

        while (aceptar(Token.Tipo.OR)) {
            x = unir("|", x, xor());
        }

        return x;
    }

    private Nodo xor() {
        Nodo x = and();

        while (aceptar(Token.Tipo.XOR)) {
            x = unir("^", x, and());
        }

        return x;
    }

    private Nodo and() {
        Nodo x = puertas();

        while (aceptar(Token.Tipo.AND)) {
            x = unir("&", x, puertas());
        }

        return x;
    }

    private Nodo puertas() {
        Nodo x = suma();

        while (es(Token.Tipo.NAND)
                || es(Token.Tipo.NOR)
                || es(Token.Tipo.XNOR)) {

            Token.Tipo operador = tokens.get(pos++).tipo;
            Nodo derecha = suma();

            String base;
            switch (operador) {
                case NAND:
                    base = "&";
                    break;
                case NOR:
                    base = "|";
                    break;
                default:
                    base = "^";
                    break;
            }

            Nodo binaria = unir(base, x, derecha);
            x = new Nodo("unario~", "", binaria, null);
        }

        return x;
    }

    private Nodo suma() {
        Nodo x = producto();

        while (es(Token.Tipo.SUMA)
                || es(Token.Tipo.RESTA)) {
            String operacion =
                tokens.get(pos++).lexema;

            x = unir(operacion, x, producto());
        }

        return x;
    }

    private Nodo producto() {
        Nodo x = unario();

        while (es(Token.Tipo.MULT)
                || es(Token.Tipo.DIV)
                || es(Token.Tipo.MOD)) {
            String operacion =
                tokens.get(pos++).lexema;

            x = unir(operacion, x, unario());
        }

        return x;
    }

    private Nodo unario() {
        if (es(Token.Tipo.SUMA)
                || es(Token.Tipo.RESTA)
                || es(Token.Tipo.NOT)) {
            Token.Tipo tipo = tokens.get(pos).tipo;
            pos++;

            String signo;
            switch (tipo) {
                case SUMA:
                    signo = "+";
                    break;
                case RESTA:
                    signo = "-";
                    break;
                default:
                    signo = "~";
                    break;
            }

            return new Nodo(
                "unario" + signo,
                "",
                unario(),
                null
            );
        }

        if (es(Token.Tipo.ENTERO)) {
            return new Nodo(
                "numero",
                tokens.get(pos++).lexema,
                null,
                null
            );
        }

        if (es(Token.Tipo.ID)) {
            String nombre =
                tokens.get(pos++).lexema;

            if (aceptar(Token.Tipo.PAR_ABRE)) {
                Nodo argumento = expresion();

                consumir(Token.Tipo.PAR_CIERRA);

                return new Nodo(
                    "funcion",
                    nombre,
                    argumento,
                    null
                );
            }

            return new Nodo(
                "variable",
                nombre,
                null,
                null
            );
        }

        consumir(Token.Tipo.PAR_ABRE);

        Nodo nodo = expresion();

        consumir(Token.Tipo.PAR_CIERRA);

        return nodo;
    }

    private int direccionVariable(String nombre) {
        Integer direccion =
            tablaSimbolos.get(nombre);

        if (direccion == null) {
            throw new IllegalArgumentException(
                "Variable no declarada: " + nombre
            );
        }

        return direccion;
    }

    private void verificarInicializada(
        String nombre
    ) {
        if (!inicializadas.contains(nombre)) {
            throw new IllegalArgumentException(
                "Variable usada antes de asignar: "
                + nombre
            );
        }
    }

    private void generarNodo(Nodo nodo) {
        switch (nodo.tipo) {
            case "numero": {
                long valor;

                try {
                    valor = Long.parseLong(nodo.texto);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(
                        "Numero invalido: "
                        + nodo.texto
                    );
                }

                if (valor < 0 || valor > 65535) {
                    throw new IllegalArgumentException(
                        "Constante fuera de 16 bits: "
                        + nodo.texto
                    );
                }

                emitirMemoria(
                    2,
                    constante((int) valor)
                );

                return;
            }

            case "variable":
                if (!tablaSimbolos.containsKey(nodo.texto)) {
                    throw new IllegalArgumentException(
                        "Variable no declarada: "
                        + nodo.texto
                    );
                }

                verificarInicializada(nodo.texto);

                emitirMemoria(
                    2,
                    direccionVariable(nodo.texto)
                );
                return;

            case "unario+":
                generarNodo(nodo.izquierdo);
                return;

            case "unario-":
                generarNodo(nodo.izquierdo);

                emitirRegistro(0x7200); // CMA
                emitirRegistro(0x7020); // INC
                return;

            case "unario~":
                generarNodo(nodo.izquierdo);

                emitirRegistro(0x7200); // CMA
                return;

            case "funcion":
                generarFuncion(nodo);
                return;

            case "+":
            case "-":
            case "&":
            case "|":
            case "^":
            case "*":
            case "/":
            case "%":
                generarBinario(nodo);
                return;

            default:
                throw new IllegalArgumentException(
                    "Expresion no admitida: "
                    + nodo.tipo
                );
        }
    }

    private void generarFuncion(Nodo nodo) {
        switch (nodo.texto) {

            case "direccion":
                if (!"variable".equals(
                    nodo.izquierdo.tipo
                )) {
                    throw new IllegalArgumentException(
                        "direccion() recibe una variable: direccion(a)."
                    );
                }

                emitirMemoria(
                    2,
                    constante(
                        direccionVariable(
                            nodo.izquierdo.texto
                        )
                    )
                );
                return;

            case "indirecto": {
                generarNodo(nodo.izquierdo);

                int puntero = reservar();

                emitirMemoria(3, puntero);
                emitirIndirecto(2, puntero);

                return;
            }

            case "rotarDerecha":
                generarNodo(nodo.izquierdo);

                emitirRegistro(0x7400); // CLE
                emitirRegistro(0x7080); // CIR
                return;

            case "rotarIzquierda":
                generarNodo(nodo.izquierdo);

                emitirRegistro(0x7400); // CLE
                emitirRegistro(0x7040); // CIL
                return;

            default:
                throw new IllegalArgumentException(
                    "Funcion desconocida: "
                    + nodo.texto
                );
        }
    }

    private void generarBinario(Nodo nodo) {
        generarNodo(nodo.izquierdo);

        int izquierda = reservar();

        emitirMemoria(3, izquierda);

        if ((nodo.tipo.equals("/")
                || nodo.tipo.equals("%"))
                && nodo.derecho.tipo.equals("numero")
                && Long.parseLong(nodo.derecho.texto) == 0) {
            throw new IllegalArgumentException(
                "Division entre cero en expresion constante."
            );
        }

        generarNodo(nodo.derecho);

        int derecha = reservar();

        emitirMemoria(3, derecha);

        switch (nodo.tipo) {

            case "*":
                generarMultiplicacion(
                    izquierda,
                    derecha
                );
                return;

            case "/":
            case "%":
                generarDivision(
                    izquierda,
                    derecha,
                    nodo.tipo.equals("%")
                );
                return;

            case "+":
                emitirMemoria(1, izquierda);
                return;

            case "-":
                emitirRegistro(0x7200);
                emitirRegistro(0x7020);
                emitirMemoria(1, izquierda);
                return;

            case "&":
                emitirMemoria(0, izquierda);
                return;

            case "|": {
                emitirRegistro(0x7200);

                int temp = reservar();

                emitirMemoria(3, temp);
                emitirMemoria(2, izquierda);
                emitirRegistro(0x7200);
                emitirMemoria(0, temp);
                emitirRegistro(0x7200);
                return;
            }

            case "^": {
                emitirMemoria(0, izquierda);
                emitirRegistro(0x7200);

                int mascara = reservar();

                emitirMemoria(3, mascara);
                emitirMemoria(2, derecha);
                emitirRegistro(0x7200);

                int temp = reservar();

                emitirMemoria(3, temp);
                emitirMemoria(2, izquierda);
                emitirRegistro(0x7200);
                emitirMemoria(0, temp);
                emitirRegistro(0x7200);
                emitirMemoria(0, mascara);
                return;
            }

            default:
                throw new IllegalArgumentException(
                    "Operador no soportado: "
                    + nodo.tipo
                );
        }
    }

    private void generarMultiplicacion(
        int multiplicando,
        int multiplicador
    ) {
        int resultado = reservar();
        int uno = constante(1);

        emitirRegistro(0x7800); // CLA
        emitirMemoria(3, resultado);

        int inicio = instruccionesHex.size();

        emitirMemoria(2, multiplicador);
        emitirMemoria(0, uno);
        emitirRegistro(0x7004); // SZA

        int saltarSumar = saltoPendiente();
        int saltarNoSumar = saltoPendiente();

        resolverSalto(
            saltarSumar,
            instruccionesHex.size()
        );

        emitirMemoria(2, resultado);
        emitirMemoria(1, multiplicando);
        emitirMemoria(3, resultado);

        resolverSalto(
            saltarNoSumar,
            instruccionesHex.size()
        );

        emitirMemoria(2, multiplicando);
        emitirRegistro(0x7400); // CLE
        emitirRegistro(0x7040); // CIL
        emitirMemoria(3, multiplicando);

        emitirMemoria(2, multiplicador);
        emitirRegistro(0x7400); // CLE
        emitirRegistro(0x7080); // CIR
        emitirMemoria(3, multiplicador);

        emitirMemoria(2, multiplicador);
        emitirRegistro(0x7004); // SZA

        saltoA(inicio);

        emitirMemoria(2, resultado);
    }

    private void generarDivision(
        int dividendo,
        int divisor,
        boolean modulo
    ) {
        int resto = reservar();
        int temporal = reservar();
        int contador = reservar();

        int menosDieciseis =
            constante(0xFFF0);

        emitirMemoria(2, divisor);
        emitirRegistro(0x7004); // SZA

        int saltoContinuar = saltoPendiente();

        emitirRegistro(0x7001); // HLT

        resolverSalto(
            saltoContinuar,
            instruccionesHex.size()
        );

        emitirRegistro(0x7800); // CLA
        emitirMemoria(3, resto);
        emitirMemoria(2, menosDieciseis);
        emitirMemoria(3, contador);

        int inicio = instruccionesHex.size();

        emitirMemoria(2, dividendo);
        emitirRegistro(0x7400); // CLE
        emitirRegistro(0x7040); // CIL
        emitirMemoria(3, dividendo);

        emitirMemoria(2, resto);
        emitirRegistro(0x7040); // CIL
        emitirMemoria(3, resto);

        emitirRegistro(0x7002); // SZE

        int saltoAlto = saltoPendiente();
        int saltoNormal = saltoPendiente();

        resolverSalto(
            saltoNormal,
            instruccionesHex.size()
        );

        emitirMemoria(2, divisor);
        emitirRegistro(0x7200); // CMA
        emitirRegistro(0x7020); // INC
        emitirMemoria(1, resto);
        emitirMemoria(3, temporal);

        emitirRegistro(0x7002); // SZE

        int saltoRestar = saltoPendiente();
        int saltoNoRestar = saltoPendiente();

        resolverSalto(
            saltoAlto,
            instruccionesHex.size()
        );

        emitirMemoria(2, divisor);
        emitirRegistro(0x7200);
        emitirRegistro(0x7020);
        emitirMemoria(1, resto);
        emitirMemoria(3, temporal);

        int saltoRestarAlto = saltoPendiente();

        int restar = instruccionesHex.size();

        resolverSalto(saltoRestar, restar);
        resolverSalto(saltoRestarAlto, restar);

        emitirMemoria(2, temporal);
        emitirMemoria(3, resto);
        emitirMemoria(2, dividendo);
        emitirRegistro(0x7020); // INC
        emitirMemoria(3, dividendo);

        resolverSalto(
            saltoNoRestar,
            instruccionesHex.size()
        );

        emitirMemoria(6, contador); // ISZ

        saltoA(inicio);

        emitirMemoria(
            2,
            modulo ? resto : dividendo
        );
    }
}
