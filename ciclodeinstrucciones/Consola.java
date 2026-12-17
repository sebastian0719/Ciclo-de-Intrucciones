package ciclodeinstrucciones;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Consola {

    public static void main(String[] args) throws Exception {

        if (args.length == 0) {
            System.out.println(
                "ALOOK - Compilador y simulador (consola)\n" +
                "Uso:\n" +
                "  Consola <archivo.al>                 Compila y simula\n" +
                "  Consola <archivo.al> --instrucciones  Muestra codigo maquina\n" +
                "  Consola -e \"codigo\"                  Codigo en linea"
            );
            System.exit(1);
        }

        String fuente;
        boolean mostrarInstrucciones = false;

        if (args[0].equals("-e")) {
            if (args.length < 2) {
                System.err.println("Error: falta el codigo despues de -e");
                System.exit(1);
            }
            fuente = args[1];
            if (args.length > 2 && args[2].equals("--instrucciones")) {
                mostrarInstrucciones = true;
            }
        } else {
            fuente = Files.readString(Path.of(args[0]));
            if (args.length > 1 && args[1].equals("--instrucciones")) {
                mostrarInstrucciones = true;
            }
        }

        int codigoSalida = compilarYSimular(fuente, mostrarInstrucciones);
        System.exit(codigoSalida);
    }

    /** Ejecuta todo el pipeline y devuelve 0 si tuvo exito. */
    public static int compilarYSimular(String fuente,
                                       boolean mostrarInstrucciones) {

        System.out.println("=== ALOOK | Compilacion y simulacion ===\n");

        Lexer lexer = new Lexer(fuente);
        List<Token> tokens = lexer.tokenizar();

        System.out.println("Tokens: " + tokens.stream()
                .filter(t -> t.tipo != Token.Tipo.EOF)
                .count());

        if (!lexer.errores.isEmpty()) {
            for (ErrorCompilacion e : lexer.errores) {
                System.out.println("  " + e);
            }
            System.out.println("\nERROR: fallo el analisis lexico.");
            return 1;
        }

        Parser parser = new Parser(tokens);
        parser.parsear();

        if (!parser.errores.isEmpty()) {
            for (ErrorCompilacion e : parser.errores) {
                System.out.println("  " + e);
            }
            System.out.println("\nERROR: fallo el analisis sintactico.");
            return 1;
        }

        System.out.println("Analisis lexico y sintactico: OK");

        CodeGenerator generador;
        try {
            generador = new CodeGenerator();
            generador.generar(fuente);
        } catch (IllegalArgumentException ex) {
            System.out.println("ERROR de generacion: " + ex.getMessage());
            return 1;
        }

        System.out.println("Instrucciones generadas: "
                + generador.instruccionesHex.size());

        if (mostrarInstrucciones) {
            System.out.println("\n--- Codigo maquina (0x200 en adelante) ---");
            for (int n = 0; n < generador.instruccionesHex.size(); n++) {
                System.out.printf("  %03X: %s%n",
                        0x200 + n, generador.instruccionesHex.get(n));
            }
        }

        CPU cpu = new CPU(generador.memoria);
        List<CPU.Paso> pasos;
        try {
            pasos = cpu.ejecutar(10000);
        } catch (IllegalStateException ex) {
            System.out.println("ERROR de simulacion: " + ex.getMessage());
            return 1;
        }

        List<String> problemas = cpu.auditarSenales();
        if (!problemas.isEmpty()) {
            System.out.println("ERROR: senales inconsistentes: "
                    + problemas.get(0));
            return 1;
        }

        int numero = 0;
        System.out.println("\n--- Salidas (OUT / F400) ---");
        for (CPU.Paso paso : pasos) {
            if (paso.operacion != null
                    && paso.operacion.startsWith("OUT:")) {
                numero++;
                String hex = paso.celdas[10];
                System.out.printf("  Salida #%d: %s (decimal %d)%n",
                        numero, hex, Integer.parseInt(hex, 16));
            }
        }
        if (numero == 0) {
            System.out.println("  (sin salidas)");
        }

        System.out.println("\n--- Memoria modificada durante la ejecucion ---");
        Map<Integer, String> memoria =
                new TreeMap<>(cpu.obtenerMemoria());
        int mostradas = 0;
        for (Map.Entry<Integer, String> e : memoria.entrySet()) {
            if (e.getKey() >= 0x200) {
                System.out.printf("  %03X: %s%n", e.getKey(), e.getValue());
                mostradas++;
                if (mostradas >= 40) {
                    System.out.println("  ... (resto omitido)");
                    break;
                }
            }
        }

        int micro = 0;
        for (CPU.Paso paso : pasos) {
            if (!paso.ciclo.isEmpty()) {
                micro++;
            }
        }

        System.out.println("\nResumen: " + generador.instruccionesHex.size()
                + " instrucciones, " + micro + " microoperaciones, "
                + numero + " salidas.");
        System.out.println("COMPILACION Y SIMULACION COMPLETADAS");
        return 0;
    }
}
