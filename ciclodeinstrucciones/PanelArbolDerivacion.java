package ciclodeinstrucciones;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

public class PanelArbolDerivacion extends JPanel {

    private static final Color FONDO = new Color(248, 250, 254);
    private static final Color NO_TERM_FONDO = new Color(232, 240, 255);
    private static final Color NO_TERM_BORDE = new Color(37, 99, 235);
    private static final Color TERM_FONDO = new Color(232, 248, 241);
    private static final Color TERM_BORDE = new Color(24, 140, 94);
    private static final Color TITULO = new Color(26, 43, 70);
    private static final Color SECUNDARIO = new Color(90, 105, 128);
    private static final Color LINEA = new Color(180, 194, 214);

    private static final Font FUENTE_NO_TERM = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FUENTE_TIPO = new Font("Segoe UI", Font.PLAIN, 10);
    private static final Font FUENTE_LEXEMA = new Font("Consolas", Font.BOLD, 12);

    private static final int ALTO_NODO = 42;
    private static final int ESPACIO_H = 18;
    private static final int ESPACIO_V = 68;
    private static final int MARGEN = 32;

    private NodoArbol raiz;
    private double zoom = 1.0;
    private int altoTotal = 300;

    public PanelArbolDerivacion() {
        setBackground(FONDO);
    }

    public void setRaiz(NodoArbol raiz) {
        this.raiz = raiz;
        recalcularLayout();
        revalidate();
        repaint();
    }

    public void setZoom(double nuevoZoom) {
        this.zoom = Math.max(0.35, Math.min(2.0, nuevoZoom));
        revalidate();
        repaint();
    }

    public double getZoom() {
        return zoom;
    }

    private void recalcularLayout() {
        if (raiz == null) {
            altoTotal = 300;
            return;
        }

        Canvas c = new Canvas();
        FontMetrics fmNoTerm = c.getFontMetrics(FUENTE_NO_TERM);
        FontMetrics fmTipo = c.getFontMetrics(FUENTE_TIPO);
        FontMetrics fmLex = c.getFontMetrics(FUENTE_LEXEMA);

        calcularAnchos(raiz, fmNoTerm, fmTipo, fmLex);
        asignarPosiciones(raiz, MARGEN, MARGEN);
        altoTotal = MARGEN + calcularAltura(raiz) + MARGEN;
    }

    private void calcularAnchos(
            NodoArbol nodo,
            FontMetrics fmNoTerm,
            FontMetrics fmTipo,
            FontMetrics fmLex) {

        if (nodo.esTerminal) {
            int w1 = fmTipo.stringWidth(nodo.etiqueta);
            int w2 = fmLex.stringWidth(nodo.token.lexema);
            nodo.anchoCaja = Math.max(54, Math.max(w1, w2) + 22);
        } else {
            int w = fmNoTerm.stringWidth(nodo.etiqueta);
            nodo.anchoCaja = Math.max(64, w + 24);
        }

        if (nodo.hijos.isEmpty()) {
            nodo.anchoSubarbol = nodo.anchoCaja;
            return;
        }

        int sumaHijos = 0;
        for (int i = 0; i < nodo.hijos.size(); i++) {
            NodoArbol hijo = nodo.hijos.get(i);
            calcularAnchos(hijo, fmNoTerm, fmTipo, fmLex);
            sumaHijos += hijo.anchoSubarbol;
            if (i > 0) {
                sumaHijos += ESPACIO_H;
            }
        }

        nodo.anchoSubarbol = Math.max(nodo.anchoCaja, sumaHijos);
    }

    private void asignarPosiciones(NodoArbol nodo, int inicioX, int y) {
        nodo.x = inicioX + (nodo.anchoSubarbol - nodo.anchoCaja) / 2;
        nodo.y = y;

        if (nodo.hijos.isEmpty()) {
            return;
        }

        int sumaHijos = 0;
        for (int i = 0; i < nodo.hijos.size(); i++) {
            sumaHijos += nodo.hijos.get(i).anchoSubarbol;
            if (i > 0) {
                sumaHijos += ESPACIO_H;
            }
        }

        int cursorX = inicioX + Math.max(0, (nodo.anchoSubarbol - sumaHijos) / 2);
        int siguienteY = y + ESPACIO_V;

        for (NodoArbol hijo : nodo.hijos) {
            asignarPosiciones(hijo, cursorX, siguienteY);
            cursorX += hijo.anchoSubarbol + ESPACIO_H;
        }
    }

    private int calcularAltura(NodoArbol nodo) {
        if (nodo.hijos.isEmpty()) {
            return ALTO_NODO;
        }
        int max = 0;
        for (NodoArbol hijo : nodo.hijos) {
            max = Math.max(max, calcularAltura(hijo));
        }
        return ESPACIO_V + max;
    }

    @Override
    public Dimension getPreferredSize() {
        if (raiz == null) {
            return new Dimension(700, 380);
        }
        int w = (int) Math.ceil((raiz.anchoSubarbol + MARGEN * 2) * zoom);
        int h = (int) Math.ceil(altoTotal * zoom);
        return new Dimension(Math.max(700, w), Math.max(380, h));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );

        if (raiz == null) {
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            g2.setColor(SECUNDARIO);
            g2.drawString(
                    "Compila un programa para generar su árbol de derivación.",
                    32,
                    48
            );
            g2.dispose();
            return;
        }

        g2.scale(zoom, zoom);
        dibujarAristas(g2, raiz);
        dibujarNodos(g2, raiz);
        g2.dispose();
    }

    private void dibujarAristas(Graphics2D g2, NodoArbol nodo) {
        int px = nodo.x + nodo.anchoCaja / 2;
        int py = nodo.y + ALTO_NODO;

        g2.setStroke(new BasicStroke(1.5f));
        g2.setColor(LINEA);

        for (NodoArbol hijo : nodo.hijos) {
            int cx = hijo.x + hijo.anchoCaja / 2;
            int cy = hijo.y;
            g2.drawLine(px, py, cx, cy);
            dibujarAristas(g2, hijo);
        }
    }

    private void dibujarNodos(Graphics2D g2, NodoArbol nodo) {
        RoundRectangle2D caja = new RoundRectangle2D.Double(
                nodo.x, nodo.y, nodo.anchoCaja, ALTO_NODO, 10, 10
        );

        if (nodo.esTerminal) {
            g2.setColor(TERM_FONDO);
            g2.fill(caja);
            g2.setStroke(new BasicStroke(1.4f));
            g2.setColor(TERM_BORDE);
            g2.draw(caja);

            g2.setFont(FUENTE_TIPO);
            g2.setColor(SECUNDARIO);
            FontMetrics fmTipo = g2.getFontMetrics();
            int tx = nodo.x + (nodo.anchoCaja - fmTipo.stringWidth(nodo.etiqueta)) / 2;
            g2.drawString(nodo.etiqueta, tx, nodo.y + 15);

            g2.setFont(FUENTE_LEXEMA);
            g2.setColor(TITULO);
            FontMetrics fmLex = g2.getFontMetrics();
            int lx = nodo.x + (nodo.anchoCaja - fmLex.stringWidth(nodo.token.lexema)) / 2;
            g2.drawString(nodo.token.lexema, lx, nodo.y + 32);
        } else {
            g2.setColor(NO_TERM_FONDO);
            g2.fill(caja);
            g2.setStroke(new BasicStroke(1.5f));
            g2.setColor(NO_TERM_BORDE);
            g2.draw(caja);

            g2.setFont(FUENTE_NO_TERM);
            g2.setColor(TITULO);
            FontMetrics fm = g2.getFontMetrics();
            int tx = nodo.x + (nodo.anchoCaja - fm.stringWidth(nodo.etiqueta)) / 2;
            int ty = nodo.y + (ALTO_NODO + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(nodo.etiqueta, tx, ty);
        }

        for (NodoArbol hijo : nodo.hijos) {
            dibujarNodos(g2, hijo);
        }
    }
}
