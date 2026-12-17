
package ciclodeinstrucciones;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CPU {

    public static class Paso {
        public final String ciclo;
        public final String operacion;
        public final String[] celdas;

        Paso(String ciclo, String operacion, String[] celdas) {
            this.ciclo = ciclo;
            this.operacion = operacion;
            this.celdas = celdas;
        }
    }

    private final Map<Integer, Integer> memoria = new LinkedHashMap<>();
    private final List<Paso> pasos = new ArrayList<>();

    private int pc, ar, ir, dr, ac, e, i, deco;
    private int outr, fgo = 1;
    private boolean outrCargado;
    private boolean irCargado, drCargado, acCargado, decodificado, detenido;

    public CPU(Map<Integer, String> datos) {
        this(datos, 0x200);
    }

    public CPU(Map<Integer, String> datos, int inicio) {
        if (inicio < 0 || inicio > 0xFFF) {
            throw new IllegalArgumentException("Direccion inicial fuera de 12 bits");
        }
        pc = inicio;
        for (Map.Entry<Integer, String> entrada : datos.entrySet()) {
            int direccion = entrada.getKey();
            if (direccion < 0 || direccion > 0xFFF) {
                throw new IllegalArgumentException("Direccion invalida: " + direccion);
            }
            int valor;
            try {
                valor = Integer.parseInt(entrada.getValue(), 16);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Palabra hexadecimal invalida en " + hex3(direccion));
            }
            if (valor < 0 || valor > 0xFFFF) {
                throw new IllegalArgumentException("Palabra fuera de 16 bits en " + hex3(direccion));
            }
            memoria.put(direccion, valor);
        }
    }

    private static String hex3(int valor) {
        return String.format("%03X", valor & 0xFFF);
    }

    private static String hex4(int valor) {
        return String.format("%04X", valor & 0xFFFF);
    }

    private int leer(int direccion) {
        return memoria.getOrDefault(direccion & 0xFFF, 0);
    }

    private void escribir(int direccion, int valor) {
        memoria.put(direccion & 0xFFF, valor & 0xFFFF);
    }

    public Map<Integer, String> obtenerMemoria() {
        Map<Integer, String> resultado = new LinkedHashMap<>();
        memoria.forEach((direccion, valor) -> resultado.put(direccion, hex4(valor)));
        return resultado;
    }

    public List<Paso> ejecutar(int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("El limite debe ser positivo");
        }
        for (int n = 0; n < limite && !detenido; n++) {
            ejecutarInstruccion();
            String[] separador = new String[20];
            Arrays.fill(separador, "");
            pasos.add(new Paso("", "", separador));
        }
        if (!detenido) {
            throw new IllegalStateException("Limite de instrucciones alcanzado; posible ciclo infinito");
        }
        return pasos;
    }

    // Para ejemplos de arquitectura: el estado inicial de E
    public void configurarEInicial(int valor) {
        if (!pasos.isEmpty()) throw new IllegalStateException("La simulacion ya inicio");
        if (valor != 0 && valor != 1) throw new IllegalArgumentException("E debe ser 0 o 1");
        e = valor;
    }

    public int obtenerAC() { return ac & 0xFFFF; }
    public int obtenerE() { return e; }
    public int obtenerOUTR() { return outr & 0xFF; }
    public int obtenerFGO() { return fgo; }
    public int obtenerPC() { return pc & 0xFFF; }

  
    public List<String> auditarSenales() {
        List<String> problemas = new ArrayList<>();
        for (int n = 0; n < pasos.size(); n++) {
            Paso paso = pasos.get(n);
            String[] c = paso.celdas;
            if (paso.ciclo.isEmpty()) continue;
            String bus = c[12] + c[13] + c[14];
            String w = c[15], r = c[16];
            String contexto = "Fila " + (n + 1) + " (" + paso.ciclo + "): ";
            if (!bus.isEmpty() && !bus.matches("[01]{3}")) {
                problemas.add(contexto + "seleccion de bus incompleta");
            }
            if ("0".equals(w) && "0".equals(r)) {
                problemas.add(contexto + "lectura y escritura simultaneas");
            }
            if ("0".equals(r) && !"111".equals(bus)) {
                problemas.add(contexto + "lectura sin seleccionar M[AR] (111)");
            }
            if ("0".equals(w) && !("100".equals(bus) || "010".equals(bus)
                    || "011".equals(bus))) {
                problemas.add(contexto + "escritura sin fuente de bus AC/PC/DR");
            }
            if ("T0".equals(paso.ciclo) && !"010".equals(bus)) {
                problemas.add(contexto + "T0 debe seleccionar PC (010)");
            }
            if ("T1".equals(paso.ciclo) && !"111".equals(bus)) {
                problemas.add(contexto + "T1 debe seleccionar memoria (111)");
            }
            if ("T2".equals(paso.ciclo) && !"101".equals(bus)) {
                problemas.add(contexto + "T2 debe seleccionar IR (101)");
            }
        }
        return problemas;
    }

    // Ejecuta un numero limitado de instrucciones sin exigir HLT.
 
    public List<Paso> ejecutarPrimeras(int cantidad) {
        if (cantidad <= 0) throw new IllegalArgumentException("Cantidad invalida");
        if (!pasos.isEmpty()) throw new IllegalStateException("La simulacion ya inicio");
        for (int n = 0; n < cantidad && !detenido; n++) {
            ejecutarInstruccion();
            String[] separador = new String[20];
            Arrays.fill(separador, "");
            pasos.add(new Paso("", "", separador));
        }
        return pasos;
    }

    // 001=AR, 010=PC, 011=DR, 100=AC, 101=IR, 110=TR, 111=M[AR].
    // W' y R': señales activas en cero. 1=acceso desactivado.

    private void fila(String tiempo, String operacion, String bus,
                      String w, String r, String ld, String inr, String clr) {
        String[] c = new String[20];
        Arrays.fill(c, "");
        c[0] = tiempo;
        c[1] = hex3(pc);
        c[2] = hex3(ar);
        if (memoria.containsKey(ar & 0xFFF)) {
            c[3] = hex4(leer(ar));
        }
        if (irCargado) {
            c[4] = hex4(ir);
        }
        if (decodificado) {
            c[5] = String.valueOf(i);
            c[6] = String.format("%3s", Integer.toBinaryString(deco)).replace(' ', '0');
        }
        if (drCargado) c[7] = hex4(dr);
        if (acCargado) c[8] = hex4(ac);
        // TR e INPR siguen pendientes. OUTR se refleja tras OUT.
        if (outrCargado) c[10] = String.format("%02X", outr & 0xFF);
        if (bus != null && bus.length() == 3) {
            c[12] = String.valueOf(bus.charAt(0));
            c[13] = String.valueOf(bus.charAt(1));
            c[14] = String.valueOf(bus.charAt(2));
        }
        c[15] = w;
        c[16] = r;
        c[17] = ld;
        c[18] = inr;
        c[19] = clr;
        pasos.add(new Paso(tiempo, operacion, c));
    }

    private void t3DirectoVacio() {
        String[] c = new String[20];
        Arrays.fill(c, "");
        c[0] = "T3";
        pasos.add(new Paso("T3", "NADA: direccionamiento directo", c));
    }

    
    // Se dejan S2/S1/S0 vacios. Tampoco realizan acceso a memoria (W'=R'=1).
    private void alu(String descripcion, String ld, String inr, String clr) {
        fila("T3", descripcion, "", "1", "1", ld, inr,
             clr.isEmpty() ? "SC" : clr + ", SC");
    }

    private void ejecutarInstruccion() {
        decodificado = false;

        // T0: AR <- PC
        ar = pc;
        fila("T0", "AR <- PC", "010", "1", "1", "AR", "", "");

        // T1: IR <- M[AR], PC <- PC+1
        ir = leer(ar);
        irCargado = true;
        pc = (pc + 1) & 0xFFF;
        fila("T1", "IR <- M[AR], PC <- PC+1", "111", "1", "0", "IR", "PC", "");

        // T2: AR <- IR(0-11); I <- IR(15); decodificar IR(12-14)
        i = (ir >>> 15) & 1;
        deco = (ir >>> 12) & 7;
        ar = ir & 0xFFF;
        decodificado = true;
        fila("T2", "AR <- IR(0-11), decodificar", "101", "1", "1", "AR", "", "");

        if (deco == 7) {
            if (i == 0) {
                ejecutarRegistro();
            } else {
                ejecutarEntradaSalida();
            }
            return;
        }

        // T3: solo las instrucciones de memoria con I=1 consultan la direccion efectiva.
        if (i == 1) {
            ar = leer(ar) & 0xFFF;
            fila("T3", "AR <- M[AR](0-11)", "111", "1", "0", "AR", "", "");
        } else {
            t3DirectoVacio();
        }

        switch (deco) {
            case 0: // AND
                dr = leer(ar);
                drCargado = true;
                fila("T4", "DR <- M[AR]", "111", "1", "0", "DR", "", "");
                ac = ac & dr;
                acCargado = true;
                fila("T5", "AC <- AC AND DR; SC <- 0", "", "1", "1", "AC", "", "SC");
                break;

            case 1: // ADD
                dr = leer(ar);
                drCargado = true;
                fila("T4", "DR <- M[AR]", "111", "1", "0", "DR", "", "");
                int suma = ac + dr;
                e = (suma >>> 16) & 1;
                ac = suma & 0xFFFF;
                acCargado = true;
                fila("T5", "AC <- AC+DR, E <- acarreo; SC <- 0", "", "1", "1", "AC, E", "", "SC");
                break;

            case 2: // LDA
                dr = leer(ar);
                drCargado = true;
                fila("T4", "DR <- M[AR]", "111", "1", "0", "DR", "", "");
                ac = dr;
                acCargado = true;
                fila("T5", "AC <- DR; SC <- 0", "011", "1", "1", "AC", "", "SC");
                break;

            case 3: // STA
                escribir(ar, ac);
                fila("T4", "M[AR] <- AC; SC <- 0", "100", "0", "1", "M<AR>", "", "SC");
                break;

            case 4: // BUN
                pc = ar;
                fila("T4", "PC <- AR; SC <- 0", "001", "1", "1", "PC", "", "SC");
                break;

            case 5: // BSA (T4 contiene dos microoperaciones simultaneas)
                int retorno = pc;
                escribir(ar, retorno);
                ar = (ar + 1) & 0xFFF;
         
                fila("T4", "M[" + hex3((ar - 1) & 0xFFF)
                     + "] <- PC; AR <- AR+1", "010", "0", "1", "M[AR ant.]", "AR", "");
                pc = ar;
                fila("T5", "PC <- AR; SC <- 0", "001", "1", "1", "PC", "", "SC");
                break;

            case 6: // ISZ
                dr = leer(ar);
                drCargado = true;
                fila("T4", "DR <- M[AR]", "111", "1", "0", "DR", "", "");
                dr = (dr + 1) & 0xFFFF;
                fila("T5", "DR <- DR+1", "", "1", "1", "", "DR", "");
                escribir(ar, dr);
                if (dr == 0) pc = (pc + 1) & 0xFFF;
                fila("T6", "M[AR] <- DR; si DR=0, PC <- PC+1; SC <- 0",
                     "011", "0", "1", "M<AR>", dr == 0 ? "PC" : "", "SC");
                break;

            default:
                throw new IllegalStateException("Opcode invalido: " + deco);
        }
    }

    // OUT (F400): OUTR <- AC(0-7), FGO <- 0; SC <- 0
    // No usa el bus comun, ni escribe/lee memoria.
    private void ejecutarEntradaSalida() {
        switch (ir) {
            case 0xF400:
                outr = ac & 0xFF;
                outrCargado = true;
                fgo = 0;
                fila("T3", "OUT: OUTR <- AC(0-7), FGO <- 0; SC <- 0",
                     "", "1", "1", "OUTR", "", "SC");
                break;
            default:
                throw new IllegalStateException(
                    "Instruccion de entrada/salida pendiente: " + hex4(ir));
        }
    }

    private void ejecutarRegistro() {
        // Registros: todas terminan en T3, con SC <- 0 implicito.
        switch (ir) {
            case 0x7800: // CLA
                ac = 0;
                acCargado = true;
                alu("CLA: AC <- 0", "", "", "AC");
                break;
            case 0x7400: // CLE
                e = 0;
                alu("CLE: E <- 0", "", "", "E");
                break;
            case 0x7200: // CMA
                ac = (~ac) & 0xFFFF;
                acCargado = true;
                alu("CMA: AC <- complemento AC", "AC", "", "");
                break;
            case 0x7100: // CME
                e ^= 1;
                alu("CME: E <- complemento E", "E", "", "");
                break;
            case 0x7080: { // CIR
                int nuevoE = ac & 1;
                ac = ((e << 15) | (ac >>> 1)) & 0xFFFF;
                e = nuevoE;
                acCargado = true;
                alu("CIR: rotar AC y E a la derecha", "AC, E", "", "");
                break;
            }
            case 0x7040: { // CIL
                int nuevoE = (ac >>> 15) & 1;
                ac = ((ac << 1) | e) & 0xFFFF;
                e = nuevoE;
                acCargado = true;
                alu("CIL: rotar AC y E a la izquierda", "AC, E", "", "");
                break;
            }
            case 0x7020: // INC
                ac = (ac + 1) & 0xFFFF;
                acCargado = true;
                alu("INC: AC <- AC+1", "", "AC", "");
                break;
            case 0x7010: { // SPA
                boolean saltar = (ac & 0x8000) == 0;
                if (saltar) pc = (pc + 1) & 0xFFF;
                alu("SPA: si AC(15)=0, PC <- PC+1", "", saltar ? "PC" : "", "");
                break;
            }
            case 0x7008: { // SNA
                boolean saltar = (ac & 0x8000) != 0;
                if (saltar) pc = (pc + 1) & 0xFFF;
                alu("SNA: si AC(15)=1, PC <- PC+1", "", saltar ? "PC" : "", "");
                break;
            }
            case 0x7004: { // SZA
                boolean saltar = ac == 0;
                if (saltar) pc = (pc + 1) & 0xFFF;
                alu("SZA: si AC=0, PC <- PC+1", "", saltar ? "PC" : "", "");
                break;
            }
            case 0x7002: { // SZE
                boolean saltar = e == 0;
                if (saltar) pc = (pc + 1) & 0xFFF;
                alu("SZE: si E=0, PC <- PC+1", "", saltar ? "PC" : "", "");
                break;
            }
            case 0x7001: // HLT
                detenido = true;
                // HLT ejecuta S <- 0: no es una limpieza de AC/PC.
                fila("T3", "HLT: S <- 0", "", "1", "1", "", "", "S");
                break;
            default:
                throw new IllegalStateException(
                    "Instruccion de registro no implementada: " + hex4(ir));
        }
    }
}
