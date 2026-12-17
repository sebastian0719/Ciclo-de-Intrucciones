
package ciclodeinstrucciones;

public class ErrorCompilacion {

    public String tipo;
    public int linea, columna;
    public String descripcion;

    public ErrorCompilacion(
        String tipo,
        int linea,
        int columna,
        String descripcion
    ) {
        this.tipo = tipo;
        this.linea = linea;
        this.columna = columna;
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return String.format(
            "[%s] Línea %d, Col %d: %s",
            tipo, linea, columna, descripcion
        );
    }
}
