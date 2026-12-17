package ciclodeinstrucciones;

import javax.swing.tree.DefaultMutableTreeNode;
import java.util.ArrayList;
import java.util.List;

public class NodoArbol {

    public final String etiqueta;
    public final boolean esTerminal;
    public final Token token;
    public final List<NodoArbol> hijos = new ArrayList<>();

    int x;
    int y;
    int anchoCaja;
    int anchoSubarbol;

    public NodoArbol(String etiqueta) {
        this.etiqueta = etiqueta;
        this.esTerminal = false;
        this.token = null;
    }

    public NodoArbol(Token token) {
        this.etiqueta = token.tipo.name();
        this.esTerminal = true;
        this.token = token;
    }

    public void agregarHijo(NodoArbol hijo) {
        if (hijo != null) {
            hijos.add(hijo);
        }
    }

    public NodoArbol compactar() {
        NodoArbol actual = this;
        while (!actual.esTerminal
                && actual.hijos.size() == 1
                && !actual.hijos.get(0).esTerminal) {
            actual = actual.hijos.get(0);
        }

        NodoArbol copia = actual.esTerminal
                ? new NodoArbol(actual.token)
                : new NodoArbol(actual.etiqueta);

        for (NodoArbol hijo : actual.hijos) {
            copia.agregarHijo(hijo.compactar());
        }
        return copia;
    }

    public DefaultMutableTreeNode aTreeNode() {
        String texto = esTerminal
                ? etiqueta + "  →  \"" + token.lexema + "\"  (L:" + token.linea + ")"
                : "<" + etiqueta + ">";

        DefaultMutableTreeNode nodoSwing = new DefaultMutableTreeNode(texto);
        for (NodoArbol hijo : hijos) {
            nodoSwing.add(hijo.aTreeNode());
        }
        return nodoSwing;
    }
}
