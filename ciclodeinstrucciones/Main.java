package ciclodeinstrucciones;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.text.*;
import javax.swing.tree.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.*;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.util.List;
import java.util.regex.*;

public class Main extends JFrame {

    private static final Color FONDO = new Color(238, 242, 247);
    private static final Color BLANCO = Color.WHITE;
    private static final Color AZUL = new Color(37, 99, 235);
    private static final Color AZUL_HOVER = new Color(29, 78, 216);
    private static final Color AZUL_PRESS = new Color(30, 64, 175);
    private static final Color AZUL_CLARO = new Color(219, 234, 254);
    private static final Color AZUL_SUAVE = new Color(239, 246, 255);
    private static final Color TITULO = new Color(15, 23, 42);
    private static final Color TEXTO = new Color(51, 65, 85);
    private static final Color SECUNDARIO = new Color(100, 116, 139);
    private static final Color BORDE = new Color(226, 232, 240);
    private static final Color BORDE_FUERTE = new Color(203, 213, 225);
    private static final Color ROJO = new Color(220, 38, 38);
    private static final Color ROJO_SUAVE = new Color(254, 242, 242);
    private static final Color VERDE = new Color(5, 150, 105);
    private static final Color CEBRA = new Color(248, 250, 252);
    private static final Color GHOST = new Color(255, 255, 255, 30);

    private static final Font FUENTE =
            new Font("Segoe UI", Font.PLAIN, 13);

    private static final Font MONO =
            new Font("Consolas", Font.PLAIN, 13);

    private static final int[] ANCHOS = {
        34, 34, 34, 46, 34, 22, 40, 34, 34, 34,
        38, 38, 26, 26, 26, 28, 28, 28, 30, 30
    };

    private JTextPane editor;
    private JTextArea lineas;
    private JTextArea detalle;
    private JTextArea detalleError;

    private JTable tablaCiclo;
    private JTable tablaMemoria;
    private JTable tablaSimbolos;
    private JTable tablaSalidas;
    private JTable tablaTokens;
    private JTable tablaErrores;

    private DefaultTableModel modeloCiclo;
    private DefaultTableModel modeloMemoria;
    private DefaultTableModel modeloSimbolos;
    private DefaultTableModel modeloSalidas;
    private DefaultTableModel modeloTokens;
    private DefaultTableModel modeloErrores;

    private JDialog dialogoTokens;
    private JDialog dialogoErrores;
    private JDialog dialogoArbol;

    private PanelArbolDerivacion panelArbol;
    private JTree jTreeArbol;
    private JCheckBox checkCompactarArbol;
    private NodoArbol raizArbolActual;

    private JLabel estado;
    private JLabel estadisticas;
    private JLabel resumenSalida;



    private final List<CPU.Paso> pasos = new ArrayList<>();
    private final List<Object> resaltadosError = new ArrayList<>();

    // Paridad (0/1) por fila de la tabla del ciclo para alternar
    // el color cebra por instrucción, ignorando los divisores.
    private int[] paridadFila = new int[0];

    private boolean pintando = false;

    public Main() {

        super("ALOOK | Compilador y simulador de instrucciones");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1530, 850);
        setMinimumSize(new Dimension(1070, 640));
        setLocationRelativeTo(null);

        getContentPane().setBackground(FONDO);
        setLayout(new BorderLayout());

        crearVentanas();
        crearCabecera();
        crearContenido();
        crearPie();

        actualizarEstado("Listo para compilar", SECUNDARIO);
    }

    private void crearCabecera() {

        JPanel barra = new JPanel(
            new BorderLayout(16, 0)
        ) {

            @Override
            protected void paintComponent(
                Graphics g
            ) {

                Graphics2D g2 =
                    (Graphics2D) g.create();

                g2.setPaint(new GradientPaint(
                    0,
                    0,
                    new Color(29, 78, 216),
                    0,
                    getHeight(),
                    new Color(37, 99, 235)
                ));

                g2.fillRect(
                    0,
                    0,
                    getWidth(),
                    getHeight()
                );

                g2.dispose();
            }
        };

        barra.setOpaque(false);

        barra.setBorder(
            new EmptyBorder(12, 19, 12, 19)
        );

        JPanel marca = new JPanel(new BorderLayout(11, 0));
        marca.setOpaque(false);

        marca.add(
            logo(),
            BorderLayout.WEST
        );

        JPanel titulos =
            new JPanel(new GridLayout(2, 1, 0, 1));

        titulos.setOpaque(false);

        titulos.add(
            etiqueta("ALOOK", 22, Font.BOLD, BLANCO)
        );

        titulos.add(
            etiqueta(
                "Compilador y simulador de instrucciones",
                11,
                Font.PLAIN,
                new Color(191, 219, 254)
            )
        );

        marca.add(titulos, BorderLayout.CENTER);

        barra.add(marca, BorderLayout.WEST);

        JPanel acciones = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 3)
        );

        acciones.setOpaque(false);

        JButton compilar = boton(
            "Compilar y Simular",
            BLANCO,
            AZUL
        );

        JButton limpiar = boton(
            "Limpiar Todo",
            new Color(248, 113, 113, 46),
            new Color(255, 226, 226)
        );

        JButton errores = boton(
            "Ver Errores",
            GHOST,
            BLANCO
        );

        JButton tokens = boton(
            "Ver Tokens",
            GHOST,
            BLANCO
        );

        JButton arbol = boton(
            "Ver Árbol",
            GHOST,
            BLANCO
        );

        compilar.addActionListener(e -> compilar());
        limpiar.addActionListener(e -> limpiarTodo());
        errores.addActionListener(e -> abrirErrores());

        tokens.addActionListener(
            e -> dialogoTokens.setVisible(true)
        );

        arbol.addActionListener(e -> {
            dialogoArbol.setVisible(true);
            dialogoArbol.toFront();
        });

        acciones.add(compilar);
        acciones.add(limpiar);
        acciones.add(errores);
        acciones.add(tokens);
        acciones.add(arbol);

        barra.add(acciones, BorderLayout.EAST);

        add(barra, BorderLayout.NORTH);
    }

    private void crearContenido() {

        JPanel espacio = new JPanel(new BorderLayout());

        espacio.setOpaque(false);
        espacio.setBorder(
            new EmptyBorder(13, 13, 9, 13)
        );

        JPanel editorPanel = tarjeta(
            "CÓDIGO FUENTE", ""
        );

        editor = new JTextPane();

        // Permite que las líneas largas se mantengan
        // en un solo renglón, conservando JTextPane.
        editor.setEditorKit(new EditorSinAjuste());

        editor.setFont(
            new Font("Consolas", Font.PLAIN, 15)
        );

        editor.setForeground(TITULO);
        editor.setBackground(BLANCO);
        editor.setSelectionColor(AZUL_CLARO);
        editor.setSelectedTextColor(TEXTO);

        editor.setEditable(true);
        editor.setEnabled(true);

        editor.setBorder(
            new EmptyBorder(11, 10, 11, 10)
        );

        editor.setCaretColor(AZUL);
        editor.setSelectionColor(AZUL_CLARO);

        lineas = new JTextArea("1");

        lineas.setEditable(false);
        lineas.setFont(editor.getFont());
        lineas.setBackground(AZUL_SUAVE);

        lineas.setBorder(
            new MatteBorder(0, 0, 0, 1, BORDE)
        );
        lineas.setForeground(SECUNDARIO);

        lineas.setBorder(
            new EmptyBorder(11, 7, 11, 9)
        );

        JScrollPane scrollEditor = new JScrollPane(editor);

        scrollFino(scrollEditor);

        scrollEditor.setBorder(
            BorderFactory.createEmptyBorder()
        );

        scrollEditor.setRowHeaderView(lineas);

        scrollEditor.setHorizontalScrollBarPolicy(
            JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        scrollEditor.setVerticalScrollBarPolicy(
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        scrollEditor.getHorizontalScrollBar()
            .setUnitIncrement(18);

        scrollEditor.getVerticalScrollBar()
            .setUnitIncrement(18);

        editorPanel.add(
            scrollEditor,
            BorderLayout.CENTER
        );

        editorPanel.setMinimumSize(
            new Dimension(195, 200)
        );

        editor.getDocument().addDocumentListener(
            new DocumentListener() {

                @Override
                public void insertUpdate(DocumentEvent e) {
                    cambioEditor();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    cambioEditor();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                }
            }
        );

        JPanel cicloPanel = tarjeta(
            "CICLO DE INSTRUCCIONES",
            "Microoperaciones y señales de control"
        );

        String[] encabezados = {
            "SC", "PC", "AR", "M<AR>", "IR",
            "I", "DECO", "DR", "AC", "TR",
            "OUTR", "INPR", "S2", "S1", "S0",
            "W'", "R'", "LD", "INR", "CLR"
        };

        modeloCiclo = modelo(encabezados);

        tablaCiclo = nuevaTabla(modeloCiclo);

        // Fuente más pequeña para que las 20 columnas
        // del ciclo quepan en el panel central.
        tablaCiclo.setFont(
            new Font("Consolas", Font.PLAIN, 11)
        );

        tablaCiclo.setAutoResizeMode(
            JTable.AUTO_RESIZE_ALL_COLUMNS
        );

        for (int n = 0; n < ANCHOS.length; n++) {

            tablaCiclo.getColumnModel()
                .getColumn(n)
                .setPreferredWidth(ANCHOS[n]);

        
            tablaCiclo.getColumnModel()
                .getColumn(n)
                .setMinWidth(30);
        }

        tablaCiclo.setTableHeader(
            new EncabezadoCiclo(tablaCiclo)
        );

        tablaCiclo.setDefaultRenderer(
            Object.class,
            new RenderCiclo()
        );

        tablaCiclo.getSelectionModel()
            .addListSelectionListener(this::seleccionarPaso);

        JScrollPane scrollCiclo = new JScrollPane(tablaCiclo);

        scrollFino(scrollCiclo);

        scrollCiclo.setBorder(
            BorderFactory.createEmptyBorder()
        );

        scrollCiclo.getHorizontalScrollBar()
            .setUnitIncrement(18);

        scrollCiclo.getVerticalScrollBar()
            .setUnitIncrement(18);

        detalle = new JTextArea(
            "Selecciona una microoperación para conocer qué hace."
        );

        detalle.setFont(FUENTE);
        detalle.setForeground(TITULO);
        detalle.setEditable(false);

        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);

        detalle.setBorder(
            new EmptyBorder(12, 13, 12, 13)
        );

        detalle.setBackground(CEBRA);

        JScrollPane scrollDetalle = new JScrollPane(detalle);

        scrollFino(scrollDetalle);

        scrollDetalle.setBorder(
            new LineBorder(BORDE)
        );

        scrollDetalle.setPreferredSize(
            new Dimension(0, 105)
        );

        JPanel contenidoCiclo = new JPanel(
            new BorderLayout(0, 9)
        );

        contenidoCiclo.setBackground(BLANCO);

        contenidoCiclo.add(
            scrollCiclo,
            BorderLayout.CENTER
        );

        contenidoCiclo.add(
            scrollDetalle,
            BorderLayout.SOUTH
        );

        cicloPanel.add(
            contenidoCiclo,
            BorderLayout.CENTER
        );

        cicloPanel.setMinimumSize(
            new Dimension(640, 200)
        );

        JPanel lateral = tarjeta(
            "RESULTADOS",
            "Datos generados por la simulación"
        );

        modeloMemoria = modelo(
            "Dirección", "Valor"
        );

        modeloSimbolos = modelo(
            "Variable", "Dir.", "HEX", "Decimal"
        );

        modeloSalidas = modelo(
            "#", "IR", "HEX", "Decimal"
        );

        tablaMemoria = nuevaTabla(modeloMemoria);
        tablaSimbolos = nuevaTabla(modeloSimbolos);
        tablaSalidas = nuevaTabla(modeloSalidas);

        tablaSimbolos.setAutoResizeMode(
            JTable.AUTO_RESIZE_OFF
        );

        tablaSimbolos.getColumnModel()
            .getColumn(0).setPreferredWidth(145);

        tablaSimbolos.getColumnModel()
            .getColumn(1).setPreferredWidth(51);

        tablaSimbolos.getColumnModel()
            .getColumn(2).setPreferredWidth(57);

        tablaSimbolos.getColumnModel()
            .getColumn(3).setPreferredWidth(70);

        Pestanas pestanas = new Pestanas();

        pestanas.agregar(
            "Memoria", panelTabla(tablaMemoria)
        );

        pestanas.agregar(
            "Símbolos", panelTabla(tablaSimbolos)
        );

        pestanas.agregar(
            "Salidas", panelTabla(tablaSalidas)
        );

        lateral.add(pestanas, BorderLayout.CENTER);

        resumenSalida = etiqueta(
            "Última salida: —  |  OUT: 0",
            12,
            Font.BOLD,
            SECUNDARIO
        );

        resumenSalida.setBorder(
            new EmptyBorder(10, 5, 2, 5)
        );

        lateral.add(
            resumenSalida,
            BorderLayout.SOUTH
        );

        lateral.setMinimumSize(
            new Dimension(170, 200)
        );

        JSplitPane zonaDerecha = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            cicloPanel,
            lateral
        );

        zonaDerecha.setBorder(null);
        zonaDerecha.setContinuousLayout(true);
        zonaDerecha.setResizeWeight(0.5);
        zonaDerecha.setDividerSize(8);

        JSplitPane principal = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            editorPanel,
            zonaDerecha
        );

        principal.setBorder(null);
        principal.setContinuousLayout(true);
        principal.setResizeWeight(0.0);
        principal.setDividerSize(8);

        espacio.add(principal, BorderLayout.CENTER);

        add(espacio, BorderLayout.CENTER);

        SwingUtilities.invokeLater(() -> {

    
            principal.setDividerLocation(380);

            zonaDerecha.setDividerLocation(
                Math.max(
                    430,
                    zonaDerecha.getWidth() - 340
                )
            );

            editor.requestFocusInWindow();
        });
    }

    private static class EditorSinAjuste extends StyledEditorKit {

        private final ViewFactory fabrica = new ViewFactory() {

            @Override
            public View create(Element elem) {

                String clase = elem.getName();

                if (AbstractDocument.ContentElementName.equals(clase)) {
                    return new LabelView(elem);
                }

                if (AbstractDocument.ParagraphElementName.equals(clase)) {

                    return new ParagraphView(elem) {

                        @Override
                        public float getMinimumSpan(int eje) {

                            if (eje == View.X_AXIS) {
                                return getPreferredSpan(eje);
                            }

                            return super.getMinimumSpan(eje);
                        }
                    };
                }

                if (AbstractDocument.SectionElementName.equals(clase)) {
                    return new BoxView(elem, View.Y_AXIS);
                }

                if (StyleConstants.ComponentElementName.equals(clase)) {
                    return new ComponentView(elem);
                }

                if (StyleConstants.IconElementName.equals(clase)) {
                    return new IconView(elem);
                }

                return new LabelView(elem);
            }
        };

        @Override
        public ViewFactory getViewFactory() {
            return fabrica;
        }
    }

    private void crearPie() {

        JPanel pie = new JPanel(
            new BorderLayout(10, 0)
        );

        pie.setBackground(BLANCO);

        pie.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, BORDE),
            new EmptyBorder(9, 18, 9, 18)
        ));

        estado = etiqueta(
            "Listo",
            12,
            Font.BOLD,
            SECUNDARIO
        );

        estadisticas = etiqueta(
            "Instrucciones: 0    |    Microoperaciones: 0    |    Errores: 0",
            12,
            Font.PLAIN,
            SECUNDARIO
        );

        pie.add(estado, BorderLayout.WEST);
        pie.add(estadisticas, BorderLayout.EAST);

        add(pie, BorderLayout.SOUTH);
    }

    private JPanel tarjeta(
        String titulo,
        String subtitulo
    ) {

        Tarjeta p = new Tarjeta(
            new BorderLayout(0, 11)
        );

        p.setBorder(new EmptyBorder(15, 15, 15, 15));

        JPanel izq = new JPanel(
            new BorderLayout(10, 0)
        );

        izq.setOpaque(false);

        izq.add(
            barraAcento(),
            BorderLayout.WEST
        );

        JPanel cab = new JPanel(
            new GridLayout(
                subtitulo.isEmpty() ? 1 : 2,
                1,
                0,
                2
            )
        );

        cab.setOpaque(false);

        cab.add(
            etiqueta(
                titulo,
                12,
                Font.BOLD,
                TITULO
            )
        );

        if (!subtitulo.isEmpty()) {

            cab.add(
                etiqueta(
                    subtitulo,
                    11,
                    Font.PLAIN,
                    SECUNDARIO
                )
            );
        }

        izq.add(cab, BorderLayout.CENTER);

        p.add(izq, BorderLayout.NORTH);

        return p;
    }

    private JPanel barraAcento() {

        JPanel barra = new JPanel() {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 =
                    (Graphics2D) g.create();

                g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setColor(AZUL);

                g2.fillRoundRect(
                    0, 1,
                    4, getHeight() - 2,
                    4, 4
                );

                g2.dispose();
            }
        };

        barra.setOpaque(false);

        barra.setPreferredSize(
            new Dimension(4, 16)
        );

        return barra;
    }

    private JPanel logo() {

        JPanel tile = new JPanel() {

            @Override
            protected void paintComponent(Graphics g) {

                Graphics2D g2 =
                    (Graphics2D) g.create();

                g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
                );

                g2.setColor(AZUL);

                g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1, getHeight() - 1,
                    10, 10
                );

                g2.setColor(Color.WHITE);

                g2.setFont(
                    new Font(
                        "Segoe UI",
                        Font.BOLD,
                        17
                    )
                );

                FontMetrics fm = g2.getFontMetrics();

                String texto = "A";

                g2.drawString(
                    texto,
                    (getWidth() - fm.stringWidth(texto)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2
                );

                g2.dispose();
            }
        };

        tile.setOpaque(false);

        tile.setPreferredSize(
            new Dimension(34, 34)
        );

        return tile;
    }

    private static JLabel etiqueta(
        String texto,
        int tamaño,
        int estilo,
        Color color
    ) {

        JLabel l = new JLabel(texto);

        l.setFont(
            new Font("Segoe UI", estilo, tamaño)
        );

        l.setForeground(color);

        return l;
    }

    private static JButton boton(
        String texto,
        Color fondo,
        Color frente
    ) {

        return new BotonFlat(
            texto,
            fondo,
            frente
        );
    }


    private static class BotonFlat extends JButton {

        private final Color base;

        private boolean hovered;

        private boolean presionado;

        BotonFlat(
            String texto,
            Color fondo,
            Color frente
        ) {

            super(texto);

            this.base = fondo;

            setForeground(frente);

            setFont(
                new Font(
                    "Segoe UI",
                    Font.BOLD,
                    12
                )
            );

            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);

            setCursor(
                Cursor.getPredefinedCursor(
                    Cursor.HAND_CURSOR
                )
            );

            addMouseListener(
                new MouseAdapter() {

                    @Override
                    public void mouseEntered(
                        MouseEvent e
                    ) {

                        hovered = true;

                        repaint();
                    }

                    @Override
                    public void mouseExited(
                        MouseEvent e
                    ) {

                        hovered = false;
                        presionado = false;

                        repaint();
                    }

                    @Override
                    public void mousePressed(
                        MouseEvent e
                    ) {

                        presionado = true;

                        repaint();
                    }

                    @Override
                    public void mouseReleased(
                        MouseEvent e
                    ) {

                        presionado = false;

                        repaint();
                    }
                }
            );
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 =
                (Graphics2D) g.create();

            g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            int w = getWidth() - 1;
            int h = getHeight() - 1;

            Color relleno;

            if (presionado) {

                relleno = oscurecer(base, 0.78f);

            } else if (hovered) {

                relleno = oscurecer(base, 0.88f);

            } else {

                relleno = base;
            }

            g2.setColor(relleno);

            g2.fillRoundRect(0, 0, w, h, 12, 12);

            float lum = luminancia(base);

            if (base.getAlpha() == 255
                && lum > 0.62f
                && lum < 0.97f) {

                g2.setColor(BORDE_FUERTE);

                g2.setStroke(new BasicStroke(1f));

                g2.drawRoundRect(0, 0, w, h, 12, 12);
            }

            // Anillo de acento al pasar el mouse o al
            // presionar: hace visible el cambio de color.
            if (hovered || presionado) {

                g2.setColor(
                    luminancia(base) > 0.62f
                        ? AZUL
                        : Color.WHITE
                );

                g2.setStroke(
                    new BasicStroke(
                        presionado ? 2f : 1.5f
                    )
                );

                g2.drawRoundRect(
                    1, 1, w - 2, h - 2, 12, 12
                );
            }

            g2.dispose();

            super.paintComponent(g);
        }

        private static Color oscurecer(
            Color c,
            float factor
        ) {

            return new Color(

                clamp(Math.round(
                    c.getRed() * factor
                )),

                clamp(Math.round(
                    c.getGreen() * factor
                )),

                clamp(Math.round(
                    c.getBlue() * factor
                )),

                c.getAlpha()
            );
        }

        private static float luminancia(Color c) {

            return (

                0.299f * c.getRed() +
                0.587f * c.getGreen() +
                0.114f * c.getBlue()

            ) / 255f;
        }

        private static int clamp(int v) {

            return Math.max(
                0,
                Math.min(255, v)
            );
        }
    }

    private static class Tarjeta extends JPanel {

        Tarjeta(LayoutManager disposicion) {

            super(disposicion);

            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 =
                (Graphics2D) g.create();

            g2.setColor(BLANCO);

            g2.fillRoundRect(
                0, 0,
                getWidth() - 1, getHeight() - 1,
                14, 14
            );

            g2.setColor(BORDE);

            g2.setStroke(new BasicStroke(1f));

            g2.drawRoundRect(
                0, 0,
                getWidth() - 1, getHeight() - 1,
                14, 14
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    private static DefaultTableModel modelo(
        String... columnas
    ) {

        return new DefaultTableModel(columnas, 0) {

            @Override
            public boolean isCellEditable(int f, int c) {
                return false;
            }
        };
    }

    private static class EncabezadoCiclo
            extends JTableHeader {

        private static final int ALTO_BANDA = 26;

        private static final Color FONDO_CAB =
                new Color(241, 245, 249);

        EncabezadoCiclo(JTable t) {

            super(t.getColumnModel());

            setFont(
                new Font("Segoe UI", Font.BOLD, 11)
            );

            setBackground(FONDO_CAB);

            setOpaque(true);

            setBorder(
                BorderFactory.createMatteBorder(
                    0, 0, 1, 0,
                    BORDE_FUERTE
                )
            );

            setReorderingAllowed(false);
        }

        @Override
        public Dimension getPreferredSize() {

            return new Dimension(
                0,
                38 + ALTO_BANDA
            );
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 =
                    (Graphics2D) g.create();

            g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
            );

            int w = getWidth();
            int h = getHeight();

            g2.setColor(FONDO_CAB);
            g2.fillRect(0, 0, w, h);

            TableColumnModel mod = getColumnModel();

            g2.setFont(
                new Font("Segoe UI", Font.BOLD, 11)
            );

            g2.setColor(new Color(71, 85, 105));

            FontMetrics fmNom = g2.getFontMetrics();

            int x = 0;

            for (int i = 0; i < mod.getColumnCount(); i++) {

                int ancho = mod.getColumn(i).getWidth();

                String nom = String.valueOf(
                    mod.getColumn(i).getHeaderValue()
                );

                int tx = x
                        + (ancho - fmNom.stringWidth(nom))
                        / 2;

               
                g2.setClip(
                    x, ALTO_BANDA, ancho, h - ALTO_BANDA
                );

                g2.drawString(nom, tx, h - 13);

                g2.setClip(null);

                x += ancho;
            }

            g2.setColor(BORDE);
            g2.drawLine(0, ALTO_BANDA, w, ALTO_BANDA);

            g2.setColor(BORDE);

            int[] bordes = new int[
                mod.getColumnCount() + 1
            ];

            for (int c = 0; c < mod.getColumnCount(); c++) {
                bordes[c + 1] = bordes[c]
                        + mod.getColumn(c).getWidth();
            }

            for (int i = 0; i < mod.getColumnCount(); i++) {

                int xIni = bordes[i];
                int xFin = bordes[i + 1];

                if (i > 0) {
                    g2.drawLine(
                        xIni, 3,
                        xIni, ALTO_BANDA - 3
                    );
                }

                String nom = String.valueOf(
                    mod.getColumn(i).getHeaderValue()
                );

                Font fuente = new Font(
                    "Segoe UI", Font.BOLD, 10
                );

                FontMetrics fmGrp = g2.getFontMetrics(fuente);

                // ENVIA abarca S2, S1 y S0 (celda combinada)
                if (nom.equals("S2")
                    && i + 2 < mod.getColumnCount()
                    && "S1".equals(String.valueOf(
                        mod.getColumn(i + 1)
                            .getHeaderValue()
                    ))
                    && "S0".equals(String.valueOf(
                        mod.getColumn(i + 2)
                            .getHeaderValue()
                    ))) {

                    int x0 = bordes[i];
                    int x1 = bordes[i + 3];

                    g2.setFont(fuente);
                    g2.setColor(SECUNDARIO);

                    g2.drawString(
                        "ENVIA",
                        x0 + (x1 - x0
                            - fmGrp.stringWidth("ENVIA"))
                            / 2,
                        (ALTO_BANDA
                            + fmGrp.getAscent()) / 2
                    );

                    i += 2;

                    continue;
                }

                String num = anotacion(nom);

                if (
                    num != null
                    && fmGrp.stringWidth(num)
                        <= xFin - xIni - 4
                ) {
                    g2.setFont(fuente);
                    g2.setColor(SECUNDARIO);

                    int tx = xIni
                            + (xFin - xIni
                                - fmGrp.stringWidth(num))
                            / 2;

                    int ty = (ALTO_BANDA
                            + fmGrp.getAscent()) / 2;

                    g2.drawString(num, tx, ty);
                }
            }

            g2.dispose();
        }

        private static String anotacion(String nom) {

            switch (nom) {
                case "PC":    return "2";
                case "AR":    return "1";
                case "M<AR>": return "7";
                case "IR":    return "5";
                case "DR":    return "3";
                case "AC":    return "4";
                case "TR":    return "6";
                default:      return null;
            }
        }
    }

    private static JTable nuevaTabla(
        DefaultTableModel m
    ) {

        JTable t = new JTable(m);

        t.setFont(MONO);
        t.setForeground(TITULO);
        t.setBackground(BLANCO);
        t.setRowHeight(27);

        t.setGridColor(
            new Color(238, 242, 247)
        );

        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(false);

        t.setSelectionBackground(AZUL_CLARO);
        t.setSelectionForeground(TITULO);

        t.setSelectionMode(
            ListSelectionModel.SINGLE_SELECTION
        );

        t.getTableHeader().setFont(
            new Font("Segoe UI", Font.BOLD, 11)
        );

        t.getTableHeader().setBackground(
            new Color(241, 245, 249)
        );

        t.getTableHeader().setForeground(
            new Color(71, 85, 105)
        );

        t.getTableHeader().setBorder(
            BorderFactory.createMatteBorder(
                0, 0, 1, 0,
                BORDE_FUERTE
            )
        );

        t.getTableHeader().setReorderingAllowed(false);
        t.setFillsViewportHeight(true);

        t.setDefaultRenderer(
            Object.class,
            new RenderAlterno()
        );

        return t;
    }

    private static JScrollPane panelTabla(
        JTable tabla
    ) {

        JScrollPane p = new JScrollPane(tabla);

        scrollFino(p);

        p.setBorder(
            BorderFactory.createEmptyBorder()
        );

        p.getVerticalScrollBar().setUnitIncrement(18);

        return p;
    }

    private static class RenderAlterno
        extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
            JTable t,
            Object valor,
            boolean seleccionado,
            boolean foco,
            int fila,
            int col
        ) {

            super.getTableCellRendererComponent(
                t,
                valor,
                seleccionado,
                foco,
                fila,
                col
            );

            setBorder(
                new EmptyBorder(0, 7, 0, 7)
            );

            setHorizontalAlignment(
                col == 0 ? LEFT : CENTER
            );

            setBackground(
                seleccionado
                    ? AZUL_CLARO
                    : (fila % 2 == 0 ? BLANCO : CEBRA)
            );

            setForeground(TITULO);

            return this;
        }
    }

    private class RenderCiclo
        extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(
            JTable t,
            Object valor,
            boolean seleccionado,
            boolean foco,
            int fila,
            int col
        ) {

            super.getTableCellRendererComponent(
                t,
                valor,
                seleccionado,
                foco,
                fila,
                col
            );

            setHorizontalAlignment(CENTER);

            setBorder(
                new EmptyBorder(0, 2, 0, 2)
            );

            if (esSeparador(fila)) {

                setBackground(BLANCO);
                setForeground(BLANCO);

            } else {

                boolean cebra = fila < paridadFila.length
                    && paridadFila[fila] == 1;

                setBackground(
                    seleccionado
                        ? AZUL_CLARO
                        : (cebra ? CEBRA : BLANCO)
                );

                setForeground(TITULO);
            }

            return this;
        }
    }

    private boolean esSeparador(int fila) {

        if (
            fila < 0 ||
            fila >= modeloCiclo.getRowCount()
        ) {
            return false;
        }

        for (
            int c = 0;
            c < modeloCiclo.getColumnCount();
            c++
        ) {

            Object v = modeloCiclo.getValueAt(fila, c);

            if (
                v != null &&
                !v.toString().isEmpty()
            ) {
                return false;
            }
        }

        return true;
    }

    private void crearVentanas() {

        modeloErrores = modelo(
            "Línea", "Tipo", "Descripción"
        );

        modeloTokens = modelo(
            "Token", "Lexema", "Línea", "Columna"
        );

        tablaErrores = nuevaTabla(modeloErrores);
        tablaTokens = nuevaTabla(modeloTokens);

        tablaErrores.setAutoResizeMode(
            JTable.AUTO_RESIZE_OFF
        );

        tablaErrores.getColumnModel()
            .getColumn(0).setPreferredWidth(80);

        tablaErrores.getColumnModel()
            .getColumn(1).setPreferredWidth(235);

        tablaErrores.getColumnModel()
            .getColumn(2).setPreferredWidth(1000);

        dialogoErrores = crearDialogoErrores();

        dialogoTokens = crearDialogo(
            "Tokens reconocidos",
            tablaTokens
        );

        dialogoArbol = crearDialogoArbol();
    }

    private JDialog crearDialogoArbol() {

        JDialog d = new JDialog(
            this,
            "Árbol de Derivación",
            false
        );

        d.setSize(1080, 640);
        d.setMinimumSize(new Dimension(680, 420));
        d.setLocationRelativeTo(this);

        JPanel contenedor = new JPanel(
            new BorderLayout(0, 10)
        );

        contenedor.setBackground(BLANCO);
        contenedor.setBorder(
            new EmptyBorder(12, 14, 14, 14)
        );

        JPanel controles = new JPanel(
            new BorderLayout()
        );

        controles.setOpaque(false);

        JLabel leyenda = etiqueta(
            "Azul: No terminal (regla gramatical)   |   Verde: Terminal (token)",
            12,
            Font.PLAIN,
            SECUNDARIO
        );

        JPanel botonesZoom = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 6, 0)
        );

        botonesZoom.setOpaque(false);

        checkCompactarArbol = new JCheckBox(
            "Compactar derivaciones unitarias"
        );

        checkCompactarArbol.setFont(
            new Font("Segoe UI", Font.PLAIN, 12)
        );

        checkCompactarArbol.setBackground(BLANCO);
        checkCompactarArbol.setForeground(TITULO);
        checkCompactarArbol.setFocusPainted(false);

        checkCompactarArbol.addActionListener(
            e -> refrescarVistaArbol()
        );

        JButton zoomMenos = boton(" - ", FONDO, TITULO);
        JButton zoomReset = boton("100%", FONDO, TITULO);
        JButton zoomMas = boton(" + ", FONDO, TITULO);

        zoomMenos.addActionListener(
            e -> panelArbol.setZoom(panelArbol.getZoom() - 0.15)
        );

        zoomReset.addActionListener(
            e -> panelArbol.setZoom(1.0)
        );

        zoomMas.addActionListener(
            e -> panelArbol.setZoom(panelArbol.getZoom() + 0.15)
        );

        botonesZoom.add(checkCompactarArbol);
        botonesZoom.add(zoomMenos);
        botonesZoom.add(zoomReset);
        botonesZoom.add(zoomMas);

        controles.add(leyenda, BorderLayout.WEST);
        controles.add(botonesZoom, BorderLayout.EAST);

        panelArbol = new PanelArbolDerivacion();

        JScrollPane scrollGrafico = new JScrollPane(
            panelArbol
        );

        scrollFino(scrollGrafico);

        scrollGrafico.setBorder(new LineBorder(BORDE));
        scrollGrafico.getHorizontalScrollBar().setUnitIncrement(20);
        scrollGrafico.getVerticalScrollBar().setUnitIncrement(20);

        jTreeArbol = new JTree(
            new DefaultMutableTreeNode("Sin compilar")
        );

        jTreeArbol.setFont(MONO);
        jTreeArbol.setRowHeight(24);

        JScrollPane scrollTree = new JScrollPane(
            jTreeArbol
        );

        scrollFino(scrollTree);

        scrollTree.setBorder(new LineBorder(BORDE));

        Pestanas vistas = new Pestanas();

        vistas.agregar("Vista Gráfica", scrollGrafico);
        vistas.agregar("Vista Jerárquica", scrollTree);

        contenedor.add(controles, BorderLayout.NORTH);
        contenedor.add(vistas, BorderLayout.CENTER);
        d.setContentPane(contenedor);

        return d;
    }

    private void actualizarArbol(NodoArbol raiz) {
        this.raizArbolActual = raiz;
        refrescarVistaArbol();
    }

    private void refrescarVistaArbol() {

        if (panelArbol == null || jTreeArbol == null) {
            return;
        }

        if (raizArbolActual == null) {
            panelArbol.setRaiz(null);
            jTreeArbol.setModel(
                new DefaultTreeModel(
                    new DefaultMutableTreeNode("Sin compilar")
                )
            );
            return;
        }

        NodoArbol mostrar =
            (checkCompactarArbol != null && checkCompactarArbol.isSelected())
                ? raizArbolActual.compactar()
                : raizArbolActual;

        panelArbol.setRaiz(mostrar);
        jTreeArbol.setModel(
            new DefaultTreeModel(mostrar.aTreeNode())
        );

        for (int i = 0; i < jTreeArbol.getRowCount(); i++) {
            jTreeArbol.expandRow(i);
        }
    }

    private JDialog crearDialogoErrores() {

        JDialog d = new JDialog(
            this,
            "Errores de compilación",
            false
        );

        d.setSize(950, 480);
        d.setMinimumSize(new Dimension(590, 330));
        d.setLocationRelativeTo(this);

        JPanel panel = new JPanel(
            new BorderLayout(0, 12)
        );

        panel.setBackground(BLANCO);

        panel.setBorder(
            new EmptyBorder(14, 14, 14, 14)
        );

        JScrollPane scrollTabla = new JScrollPane(
            tablaErrores
        );

        scrollFino(scrollTabla);

        scrollTabla.setHorizontalScrollBarPolicy(
            JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS
        );

        scrollTabla.setVerticalScrollBarPolicy(
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED
        );

        scrollTabla.getHorizontalScrollBar()
            .setUnitIncrement(25);

        scrollTabla.getViewport()
            .setBackground(BLANCO);

        panel.add(scrollTabla, BorderLayout.CENTER);

        detalleError = new JTextArea(
            "Selecciona un error para leer su descripción completa."
        );

        detalleError.setEditable(false);
        detalleError.setLineWrap(true);
        detalleError.setWrapStyleWord(true);

        detalleError.setFont(FUENTE);
        detalleError.setForeground(TITULO);
        detalleError.setBackground(CEBRA);

        detalleError.setBorder(
            new EmptyBorder(10, 12, 10, 12)
        );

        JScrollPane scrollDetalle = new JScrollPane(
            detalleError
        );

        scrollFino(scrollDetalle);

        scrollDetalle.setBorder(
            BorderFactory.createTitledBorder(
                "Descripción completa"
            )
        );

        scrollDetalle.setPreferredSize(
            new Dimension(0, 115)
        );

        panel.add(
            scrollDetalle,
            BorderLayout.SOUTH
        );

        tablaErrores.getSelectionModel()
            .addListSelectionListener(ev -> {

                if (ev.getValueIsAdjusting()) {
                    return;
                }

                int vista = tablaErrores.getSelectedRow();

                if (vista < 0) {

                    detalleError.setText(
                        "Selecciona un error para leer su descripción completa."
                    );

                    return;
                }

                int fila = tablaErrores
                    .convertRowIndexToModel(vista);

                Object linea = modeloErrores.getValueAt(
                    fila, 0
                );

                Object tipo = modeloErrores.getValueAt(
                    fila, 1
                );

                Object descripcion = modeloErrores.getValueAt(
                    fila, 2
                );

                detalleError.setText(
                    "Línea: " + linea
                    + "   |   Tipo: " + tipo
                    + "\n\n"
                    + (
                        descripcion == null
                            ? ""
                            : descripcion
                    )
                );

                detalleError.setCaretPosition(0);
            });

        d.setContentPane(panel);

        return d;
    }

    private void abrirErrores() {

        if (modeloErrores.getRowCount() > 0) {

            tablaErrores.setRowSelectionInterval(
                0, 0
            );
        }

        dialogoErrores.setVisible(true);
        dialogoErrores.toFront();
    }

    private JDialog crearDialogo(
        String titulo,
        JTable tabla
    ) {

        JDialog d = new JDialog(
            this,
            titulo,
            false
        );

        d.setSize(660, 365);
        d.setLocationRelativeTo(this);

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BLANCO);

        p.setBorder(
            new EmptyBorder(14, 14, 14, 14)
        );

        JScrollPane scrollDialogo = new JScrollPane(tabla);

        scrollFino(scrollDialogo);

        p.add(
            scrollDialogo,
            BorderLayout.CENTER
        );

        d.add(p);

        return d;
    }

    private void cambioEditor() {

        if (pintando) {
            return;
        }

        actualizarLineas();
        borrarErroresVisuales();

        actualizarEstado(
            "Código modificado · pendiente de compilar",
            SECUNDARIO
        );

        SwingUtilities.invokeLater(
            this::resaltarSintaxis
        );
    }

    private void actualizarLineas() {

        if (editor == null || lineas == null) {
            return;
        }

        int numero = editor.getDocument()
            .getDefaultRootElement()
            .getElementCount();

        StringBuilder s = new StringBuilder();

        for (int n = 1; n <= numero; n++) {
            s.append(n).append('\n');
        }

        lineas.setText(s.toString());
    }

    private void resaltarSintaxis() {

        if (editor == null || pintando) {
            return;
        }

        pintando = true;

        try {

            StyledDocument doc =
                editor.getStyledDocument();

            String texto = doc.getText(
                0,
                doc.getLength()
            );

            SimpleAttributeSet normal =
                new SimpleAttributeSet();

            StyleConstants.setForeground(
                normal,
                TITULO
            );

            StyleConstants.setBold(
                normal,
                false
            );

            doc.setCharacterAttributes(
                0,
                texto.length(),
                normal,
                true
            );

            // PALABRAS RESERVADAS

            colorear(
                doc,
                texto,
                "\\b(if|else|while)\\b",
                new Color(111, 64, 181),
                true
            );

            // FUNCIONES ESPECIALES

            colorear(
                doc,
                texto,
                "\\b(salida|direccion|indirecto|rotarDerecha|rotarIzquierda)\\b",
                new Color(1, 119, 151),
                true
            );

            // PALABRAS LOGICAS (AND, OR, XOR, NOT, NAND, NOR, XNOR)

            colorear(
                doc,
                texto,
                "(?i)\\b(and|or|xor|not|nand|nor|xnor)\\b",
                new Color(1, 119, 151),
                true
            );

            // NÚMEROS ENTEROS

            colorear(
                doc,
                texto,
                "\\b[0-9]+\\b",
                new Color(190, 105, 19),
                false
            );

            // COMENTARIOS

            colorear(
                doc,
                texto,
                "//[^\\n]*",
                new Color(120, 145, 129),
                false
            );

        } catch (BadLocationException ex) {

 
        } finally {

            pintando = false;
        }
    }

    private void colorear(
        StyledDocument doc,
        String texto,
        String regex,
        Color color,
        boolean negrita
    ) {

        Matcher m = Pattern.compile(regex)
            .matcher(texto);

        SimpleAttributeSet attrs =
            new SimpleAttributeSet();

        StyleConstants.setForeground(
            attrs, color
        );

        StyleConstants.setBold(
            attrs, negrita
        );

        while (m.find()) {

            doc.setCharacterAttributes(
                m.start(),
                m.end() - m.start(),
                attrs,
                false
            );
        }
    }

    private void borrarErroresVisuales() {

        if (editor == null) {
            return;
        }

        for (Object tag : resaltadosError) {

            editor.getHighlighter()
                .removeHighlight(tag);
        }

        resaltadosError.clear();
    }

    private void marcarError(int linea) {

        if (linea <= 0) {
            return;
        }

        Element raiz = editor.getDocument()
            .getDefaultRootElement();

        if (linea > raiz.getElementCount()) {
            return;
        }

        Element elemento = raiz.getElement(
            linea - 1
        );

        try {

            Object tag = editor.getHighlighter()
                .addHighlight(
                    elemento.getStartOffset(),
                    Math.min(
                        editor.getDocument().getLength(),
                        elemento.getEndOffset()
                    ),
                    new DefaultHighlighter.DefaultHighlightPainter(
                        new Color(255, 223, 226)
                    )
                );

            resaltadosError.add(tag);

        } catch (BadLocationException ex) {
        }
    }

    private void seleccionarPaso(
        ListSelectionEvent e
    ) {

        if (e.getValueIsAdjusting()) {
            return;
        }

        int filaVista = tablaCiclo.getSelectedRow();

        if (filaVista < 0) {

            detalle.setText(
                "Selecciona una microoperación para conocer qué hace."
            );

            return;
        }

        int fila = tablaCiclo.convertRowIndexToModel(
            filaVista
        );

        if (
            fila >= pasos.size() ||
            esSeparador(fila)
        ) {

            detalle.setText(
                "Selecciona una microoperación para conocer qué hace."
            );

            return;
        }

        CPU.Paso p = pasos.get(fila);

        detalle.setText(
            p.ciclo
            + "  ·  "
            + p.operacion
            + "\n\n"
            + explicar(p.operacion)
        );

        detalle.setCaretPosition(0);
    }

    private String explicar(String op) {

        if (op.startsWith("AR <- PC")) {
            return "Búsqueda: AR recibe la dirección de la siguiente instrucción desde PC.";
        }

        if (op.startsWith("IR <- M[AR]")) {
            return "Búsqueda: IR recibe la palabra de memoria y PC avanza a la siguiente dirección.";
        }

        if (op.startsWith("AR <- IR")) {
            return "Decodificación: se separan el código de operación, el bit I y el campo de dirección.";
        }

        if (op.startsWith("AR <- M[AR]")) {
            return "Direccionamiento indirecto: AR recibe la dirección efectiva del operando.";
        }

        if (op.startsWith("DR <- M[AR]")) {
            return "Lectura: el dato de memoria se carga en el registro DR.";
        }

        if (op.startsWith("AC <- DR")) {
            return "Ejecución de LDA: el acumulador recibe DR.";
        }

        if (op.startsWith("M[AR] <- AC")) {
            return "Ejecución de STA: se guarda el contenido de AC en memoria.";
        }

        if (
            op.startsWith("M[") &&
            op.contains("AR <- AR+1")
        ) {
            return "BSA guarda la dirección de retorno en la posición anterior de AR y después incrementa AR.";
        }

        if (op.startsWith("M[AR] <- DR")) {
            return "ISZ guarda el valor incrementado y salta una instrucción si el resultado es cero.";
        }

        if (op.startsWith("PC <- AR")) {
            return "BUN cambia PC a la dirección destino.";
        }

        if (op.startsWith("OUT:")) {
            return "Salida: los 8 bits inferiores de AC se transfieren al registro OUTR.";
        }

        if (op.startsWith("HLT:")) {
            return "Fin: la CPU detiene la ejecución.";
        }

        if (
            op.startsWith("CIR:") ||
            op.startsWith("CIL:")
        ) {
            return "Rotación: desplaza AC junto con el bit E.";
        }

        if (
            op.startsWith("SPA:") ||
            op.startsWith("SNA:") ||
            op.startsWith("SZA:") ||
            op.startsWith("SZE:")
        ) {
            return "Salto condicional: PC se incrementa si se cumple la condición.";
        }

        if (op.startsWith("NADA")) {
            return "Este pulso no requiere una microoperación adicional.";
        }

        return "Esta fila muestra la operación realizada por la CPU y sus señales de control.";
    }

    private void actualizarEstado(
        String texto,
        Color color
    ) {

        if (estado != null) {

            estado.setText(
                "●  " + texto
            );

            estado.setForeground(color);
        }
    }

    private void limpiarResultados() {

        pasos.clear();

        if (modeloCiclo != null) {
            modeloCiclo.setRowCount(0);
        }

        if (modeloMemoria != null) {
            modeloMemoria.setRowCount(0);
        }

        if (modeloSimbolos != null) {
            modeloSimbolos.setRowCount(0);
        }

        if (modeloSalidas != null) {
            modeloSalidas.setRowCount(0);
        }

        if (modeloErrores != null) {
            modeloErrores.setRowCount(0);
        }

        if (modeloTokens != null) {
            modeloTokens.setRowCount(0);
        }

        if (detalleError != null) {

            detalleError.setText(
                "Selecciona un error para leer su descripción completa."
            );
        }

        if (resumenSalida != null) {

            resumenSalida.setText(
                "Última salida: —  |  OUT: 0"
            );
        }

        if (estadisticas != null) {

            estadisticas.setText(
                "Instrucciones: 0    |    Microoperaciones: 0    |    Errores: 0"
            );
        }

        if (detalle != null) {

            detalle.setText(
                "Selecciona una microoperación para conocer qué hace."
            );
        }

        actualizarArbol(null);
        borrarErroresVisuales();
    }

    private void limpiarTodo() {

        editor.setText("");

        limpiarResultados();

        actualizarEstado(
            "Listo para compilar",
            SECUNDARIO
        );

        editor.requestFocusInWindow();
    }

    private void mostrarErrores(
        List<ErrorCompilacion> errores
    ) {

        for (ErrorCompilacion err : errores) {

            modeloErrores.addRow(
                new Object[]{
                    err.linea,
                    err.tipo,
                    err.descripcion
                }
            );

            marcarError(err.linea);
        }

        estadisticas.setText(
            "Errores: " + errores.size()
        );

        actualizarEstado(
            "La compilación contiene errores",
            ROJO
        );

        abrirErrores();
    }

    private void compilar() {

        limpiarResultados();

        String fuente = editor.getText();

        if (fuente.trim().isEmpty()) {

            actualizarEstado(
                "Escribe código antes de compilar",
                ROJO
            );

            return;
        }

        Lexer lexer = new Lexer(fuente);

        List<Token> tokens = lexer.tokenizar();

        for (Token token : tokens) {

            if (token.tipo != Token.Tipo.EOF) {

                modeloTokens.addRow(
                    new Object[]{
                        token.tipo,
                        token.lexema,
                        token.linea,
                        token.columna
                    }
                );
            }
        }

        Parser parser = new Parser(tokens);
        NodoArbol raizArbol = parser.parsear();
        actualizarArbol(raizArbol);

        List<ErrorCompilacion> errores =
            new ArrayList<>();

        errores.addAll(lexer.errores);
        errores.addAll(parser.errores);

        if (!errores.isEmpty()) {

            mostrarErrores(errores);

            return;
        }

        try {

            CodeGenerator generador =
                new CodeGenerator();

            generador.generar(fuente);

            CPU cpu = new CPU(
                generador.memoria
            );

            List<CPU.Paso> resultado =
                cpu.ejecutar(10000);

            List<String> problemas =
                cpu.auditarSenales();

            if (!problemas.isEmpty()) {

                throw new IllegalStateException(
                    "Señales inconsistentes: "
                    + problemas.get(0)
                );
            }

            pasos.addAll(resultado);

            int micro = 0;

            for (CPU.Paso paso : resultado) {

                Object[] fila = new Object[20];

                for (int n = 0; n < 20; n++) {

                    fila[n] = n < paso.celdas.length
                        ? paso.celdas[n]
                        : "";
                }

                modeloCiclo.addRow(fila);

                if (!paso.ciclo.isEmpty()) {
                    micro++;
                }
            }

            // Divisores finos entre instrucciones y cebra por
            // instrucción: los divisores se dibujan delgados y
            // no rompen el alternado de color de las filas.
            int filasCiclo = modeloCiclo.getRowCount();
            paridadFila = new int[filasCiclo];
            int par = 0;

            for (int i = 0; i < filasCiclo; i++) {

                boolean divisor = esSeparador(i);

                paridadFila[i] = divisor ? -1 : par % 2;

                if (!divisor) {
                    par++;
                }

                tablaCiclo.setRowHeight(
                    i,
                    divisor ? 10 : 27
                );
            }

            Map<Integer, String> mem =
                new TreeMap<>(
                    cpu.obtenerMemoria()
                );

            for (
                Map.Entry<Integer, String> e :
                mem.entrySet()
            ) {

                modeloMemoria.addRow(
                    new Object[]{
                        String.format(
                            "%03X",
                            e.getKey()
                        ),
                        e.getValue()
                    }
                );
            }

            for (
                Map.Entry<String, Integer> s :
                generador.tablaSimbolos.entrySet()
            ) {

                int dir = s.getValue();

                String valor = mem.getOrDefault(
                    dir,
                    "0000"
                );

                modeloSimbolos.addRow(
                    new Object[]{
                        s.getKey(),
                        String.format("%03X", dir),
                        valor,
                        Integer.parseInt(valor, 16)
                    }
                );
            }

            int salidas = 0;
            String ultima = "—";

            for (CPU.Paso paso : resultado) {

                if (
                    paso.operacion != null &&
                    paso.operacion.startsWith("OUT:")
                ) {

                    String valor = paso.celdas[10];

                    if (
                        valor == null ||
                        valor.isEmpty()
                    ) {

                        throw new IllegalStateException(
                            "OUT sin valor en OUTR"
                        );
                    }

                    salidas++;

                    modeloSalidas.addRow(
                        new Object[]{
                            salidas,
                            "F400",
                            valor,
                            Integer.parseInt(
                                valor, 16
                            )
                        }
                    );

                    ultima = valor;
                }
            }

            resumenSalida.setText(
                "Última salida: "
                + ultima
                + "  |  OUT: "
                + salidas
            );

            estadisticas.setText(
                "Instrucciones: "
                + generador.instruccionesHex.size()
                + "    |    Microoperaciones: "
                + micro
                + "    |    Errores: 0"
            );

            actualizarEstado(
                "Compilación y simulación completadas",
                VERDE
            );

        } catch (
            IllegalArgumentException |
            IllegalStateException ex
        ) {

            modeloErrores.addRow(
                new Object[]{
                    "—",
                    "GENERACIÓN / SIMULACIÓN",
                    ex.getMessage()
                }
            );

            estadisticas.setText(
                "Errores: 1"
            );

            actualizarEstado(
                "Error durante la simulación",
                ROJO
            );

            abrirErrores();
        }
    }

    public static void main(String[] args) {

        try {

            UIManager.setLookAndFeel(
                UIManager.getSystemLookAndFeelClassName()
            );

        } catch (Exception ignorado) {
        }

        SwingUtilities.invokeLater(
            () -> new Main().setVisible(true)
        );
    }


    private static void scrollFino(JScrollPane scroll) {

        JScrollBar vertical =
            scroll.getVerticalScrollBar();

        JScrollBar horizontal =
            scroll.getHorizontalScrollBar();

        vertical.setUI(new ScrollbarFinaUI());

        horizontal.setUI(new ScrollbarFinaUI());

        pulgarActivo(vertical);

        pulgarActivo(horizontal);
    }

    private static void pulgarActivo(JScrollBar barra) {

        barra.addMouseListener(
            new MouseAdapter() {

                @Override
                public void mousePressed(
                    MouseEvent e
                ) {

                    if (barra.getUI()
                        instanceof ScrollbarFinaUI) {

                        ((ScrollbarFinaUI) barra.getUI())
                            .setActivo(true);
                    }

                    barra.repaint();
                }

                @Override
                public void mouseReleased(
                    MouseEvent e
                ) {

                    if (barra.getUI()
                        instanceof ScrollbarFinaUI) {

                        ((ScrollbarFinaUI) barra.getUI())
                            .setActivo(false);
                    }

                    barra.repaint();
                }
            }
        );
    }

 
    private static class ScrollbarFinaUI
        extends BasicScrollBarUI {

        private static final Color PISTA =
            new Color(233, 238, 244);

        private static final Color PULGAR =
            new Color(184, 197, 213);

        private static final Color PULGAR_ACTIVO =
            new Color(141, 158, 179);

        private boolean activo;

        void setActivo(boolean valor) {

            activo = valor;
        }

        @Override
        protected JButton createDecreaseButton(
            int tipo
        ) {

            return botonOculto();
        }

        @Override
        protected JButton createIncreaseButton(
            int tipo
        ) {

            return botonOculto();
        }

        private JButton botonOculto() {

            JButton b = new JButton();

            b.setPreferredSize(
                new Dimension(0, 0)
            );

            return b;
        }

        @Override
        protected Dimension getMinimumThumbSize() {

            return new Dimension(0, 28);
        }

        @Override
        public Dimension getPreferredSize(
            JComponent c
        ) {

            return ((JScrollBar) c).getOrientation()
                == JScrollBar.VERTICAL
                ? new Dimension(12, 60)
                : new Dimension(60, 12);
        }

        @Override
        protected void paintTrack(
            Graphics g,
            JComponent c,
            Rectangle r
        ) {

            g.setColor(PISTA);

            g.fillRect(
                r.x, r.y,
                r.width, r.height
            );
        }

        @Override
        protected void paintThumb(
            Graphics g,
            JComponent c,
            Rectangle r
        ) {

            Graphics2D g2 =
                (Graphics2D) g.create();

            g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            g2.setColor(
                activo
                    ? PULGAR_ACTIVO
                    : PULGAR
            );

            int arco = Math.min(
                r.width,
                r.height
            );

            g2.fillRoundRect(
                r.x, r.y,
                r.width, r.height,
                arco, arco
            );

            g2.dispose();
        }
    }


    private static class Pestanas extends JPanel {

        private final CardLayout cartas =
            new CardLayout();

        private final JPanel contenido =
            new JPanel(cartas);

        private final JPanel barra;

        private final List<BotonPestana> botones =
            new ArrayList<>();

        private int activo = -1;

        Pestanas() {

            setLayout(new BorderLayout(0, 10));

            setOpaque(false);

            contenido.setOpaque(false);

            barra = new JPanel() {

                @Override
                protected void paintComponent(
                    Graphics g
                ) {

                    Graphics2D g2 =
                        (Graphics2D) g.create();

                    g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON
                    );

                    g2.setColor(
                        new Color(226, 232, 240)
                    );

                    g2.fillRoundRect(
                        0, 0,
                        getWidth() - 1,
                        getHeight() - 1,
                        12, 12
                    );

                    if (activo >= 0
                        && activo < botones.size()) {

                        Rectangle r =
                            botones.get(activo)
                                .getBounds();

                        g2.setColor(Color.WHITE);

                        g2.fillRoundRect(
                            r.x, r.y,
                            r.width, r.height,
                            10, 10
                        );
                    }

                    g2.dispose();
                }
            };

            barra.setOpaque(false);

            barra.setLayout(
                new FlowLayout(FlowLayout.LEFT, 3, 4)
            );

            barra.setPreferredSize(
                new Dimension(0, 34)
            );

            add(barra, BorderLayout.NORTH);

            add(contenido, BorderLayout.CENTER);
        }

        void agregar(String nombre, JComponent panel) {

            BotonPestana boton =
                new BotonPestana(nombre);

            final int indice = botones.size();

            boton.addActionListener(
                e -> seleccionar(indice)
            );

            botones.add(boton);

            barra.add(boton);

            ajustar();

            barra.revalidate();

            contenido.add(
                panel,
                String.valueOf(
                    contenido.getComponentCount()
                )
            );

            if (activo < 0) {

                seleccionar(0);
            }
        }

        private void seleccionar(int indice) {

            if (indice == activo) {

                return;
            }

            activo = indice;

            for (int k = 0; k < botones.size(); k++) {

                BotonPestana boton =
                    botones.get(k);

                boolean es = k == indice;

                boton.setFont(new Font(
                    "Segoe UI",
                    es ? Font.BOLD : Font.PLAIN,
                    12
                ));

                boton.setForeground(
                    es ? AZUL : SECUNDARIO
                );

                boton.repaint();
            }

            ajustar();

            cartas.show(
                contenido,
                String.valueOf(indice)
            );

            barra.repaint();
        }

        /** Ajusta el ancho de cada boton a su texto. */
        private void ajustar() {

            for (BotonPestana boton : botones) {

                FontMetrics fm =
                    boton.getFontMetrics(
                        boton.getFont()
                    );

                int ancho =
                    fm.stringWidth(boton.getText())
                        + 20;

                boton.setPreferredSize(
                    new Dimension(ancho, 26)
                );
            }
        }
    }

    /** Boton de pestana dentro de Pestanas. */
    private static class BotonPestana
        extends JButton {

        private boolean hovered;

        private boolean presionado;

        BotonPestana(String texto) {

            super(texto);

            setContentAreaFilled(false);

            setBorderPainted(false);

            setFocusPainted(false);

            setOpaque(false);

            setFont(new Font(
                "Segoe UI",
                Font.PLAIN,
                12
            ));

            setBorder(new EmptyBorder(
                5, 10, 5, 10
            ));

            setCursor(Cursor.getPredefinedCursor(
                Cursor.HAND_CURSOR
            ));

            addMouseListener(
                new MouseAdapter() {

                    @Override
                    public void mouseEntered(
                        MouseEvent e
                    ) {

                        hovered = true;

                        repaint();
                    }

                    @Override
                    public void mouseExited(
                        MouseEvent e
                    ) {

                        hovered = false;
                        presionado = false;

                        repaint();
                    }

                    @Override
                    public void mousePressed(
                        MouseEvent e
                    ) {

                        presionado = true;

                        repaint();
                    }

                    @Override
                    public void mouseReleased(
                        MouseEvent e
                    ) {

                        presionado = false;

                        repaint();
                    }
                }
            );
        }

        @Override
        protected void paintComponent(
            Graphics g
        ) {

            Graphics2D g2 =
                (Graphics2D) g.create();

            g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            if (hovered || presionado) {

                if (presionado) {

                    g2.setColor(
                        new Color(191, 219, 254)
                    );

                } else {

                    g2.setColor(
                        new Color(219, 234, 254)
                    );
                }

                g2.fillRoundRect(
                    0, 0,
                    getWidth() - 1,
                    getHeight() - 1,
                    10, 10
                );
            }

            g2.dispose();

            super.paintComponent(g);
        }
    }
}
