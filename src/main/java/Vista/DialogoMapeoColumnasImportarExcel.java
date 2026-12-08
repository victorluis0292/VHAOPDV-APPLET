package Vista;

import Estilos.Estilos;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DialogoMapeoColumnasImportarExcel extends JDialog {

    // Sin estas columnas la importación no tiene sentido (el importador omite filas sin categoría/proveedor)
    private static final String[] CAMPOS_OBLIGATORIOS = {"Código", "Descripción", "Categoría", "Proveedor"};
    private static final String OPCION_NO_USAR = "-- No usar --";

    private static final Color AZUL = new Color(0, 102, 204);
    private static final Color ROJO = new Color(220, 53, 69);
    private static final Color VERDE = new Color(40, 167, 69);
    private static final Color AMBAR = new Color(200, 120, 0);
    private static final Color GRIS_TEXTO = new Color(110, 110, 110);
    private static final Color FONDO = new Color(245, 247, 250);

    private static final Border BORDE_NORMAL =
            BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true);
    private static final Border BORDE_ERROR =
            BorderFactory.createLineBorder(ROJO, 2, true);

    private final List<String> encabezados;
    private final Map<String, JComboBox<String>> combosPorCampo = new LinkedHashMap<>();
    private final JButton btnImportar = new JButton("Importar");
    private final JButton btnCancelar = new JButton("Cancelar");
    private final JLabel lblEstado = new JLabel(" ");
    private Map<String, Integer> resultado = null;

    public DialogoMapeoColumnasImportarExcel(Window parent, List<String> encabezadosExcel) {

        super(parent, "Configurar importación", ModalityType.APPLICATION_MODAL);

        this.encabezados = encabezadosExcel;

        setLayout(new BorderLayout());
        getContentPane().setBackground(FONDO);

        add(crearEncabezado(), BorderLayout.NORTH);
        add(crearFormulario(), BorderLayout.CENTER);
        add(crearPie(), BorderLayout.SOUTH);

        // Atajos: Enter = Importar (si está habilitado), Esc = Cancelar
        getRootPane().setDefaultButton(btnImportar);
        getRootPane().registerKeyboardAction(e -> cancelar(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        btnCancelar.addActionListener(e -> cancelar());
        btnImportar.addActionListener(e -> {
            resultado = construirMapeo();
            dispose();
        });

        validar();

        pack();
        setSize(Math.max(getWidth(), 520), getHeight());
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    // ============================================================
    // CONSTRUCCIÓN DE LA VENTANA
    // ============================================================

    private JPanel crearEncabezado() {

        JLabel titulo = new JLabel("Configurar importación");
        titulo.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titulo.setForeground(AZUL);

        JLabel ayuda = new JLabel("<html>Elige qué columna de tu Excel corresponde a cada campo.<br>"
                + "Los campos con <font color='#dc3545'>*</font> son obligatorios.</html>");
        ayuda.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        ayuda.setForeground(GRIS_TEXTO);

        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(220, 224, 230)),
                BorderFactory.createEmptyBorder(14, 25, 12, 25)));
        panel.add(titulo, BorderLayout.NORTH);
        panel.add(ayuda, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearFormulario() {

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 25, 6, 25));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] opciones = construirOpciones();
        Set<String> usados = new HashSet<>();

        int fila = 0;

        for (String campo : Utilidades.ImportadorExcel.CAMPOS) {

            String textoLabel = esObligatorio(campo)
                    ? "<html>" + campo + " <font color='#dc3545'>*</font>:</html>"
                    : campo + ":";

            JLabel label = new JLabel(textoLabel);
            label.setFont(new Font("Segoe UI", Font.BOLD, 13));
            label.setForeground(new Color(70, 70, 70));

            JComboBox<String> combo = new JComboBox<>(opciones);
            estilizarCombo(combo);

            String sugerida = buscarCoincidencia(campo, usados);
            combo.setSelectedItem(sugerida);
            if (!OPCION_NO_USAR.equals(sugerida)) usados.add(sugerida);

            combo.addActionListener(e -> validar());

            gbc.gridx = 0;
            gbc.gridy = fila;
            gbc.weightx = 0;
            panel.add(label, gbc);

            gbc.gridx = 1;
            gbc.weightx = 1.0;
            panel.add(combo, gbc);

            combosPorCampo.put(campo, combo);
            fila++;
        }

        return panel;
    }

    private JPanel crearPie() {

        lblEstado.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblEstado.setBorder(BorderFactory.createEmptyBorder(0, 30, 0, 30));

        Estilos.estiloBotonAzul(btnImportar);
        Estilos.estiloBotonAzul(btnCancelar);
        btnImportar.setPreferredSize(new Dimension(110, 34));
        btnCancelar.setPreferredSize(new Dimension(110, 34));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.setBorder(BorderFactory.createEmptyBorder(0, 25, 0, 17));
        botones.add(btnImportar);
        botones.add(btnCancelar);

        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        pie.setBorder(BorderFactory.createEmptyBorder(6, 0, 14, 0));
        pie.add(lblEstado, BorderLayout.NORTH);
        pie.add(botones, BorderLayout.CENTER);
        return pie;
    }

    private void estilizarCombo(JComboBox<String> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        combo.setBackground(Color.WHITE);
        combo.setPreferredSize(new Dimension(280, 34));
        combo.setBorder(BORDE_NORMAL);
        combo.setCursor(new Cursor(Cursor.HAND_CURSOR));

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

                boolean noUsar = OPCION_NO_USAR.equals(value);
                setForeground(noUsar ? GRIS_TEXTO : Color.BLACK);
                setBackground(isSelected ? new Color(220, 235, 250) : Color.WHITE);
                setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
                return this;
            }
        });
    }

    // ============================================================
    // VALIDACIÓN EN VIVO
    // ============================================================

    private void validar() {

        // Cuántos campos eligieron cada columna
        Map<String, Integer> conteo = new HashMap<>();
        for (JComboBox<String> combo : combosPorCampo.values()) {
            String sel = (String) combo.getSelectedItem();
            if (sel != null && !OPCION_NO_USAR.equals(sel)) {
                conteo.merge(sel, 1, Integer::sum);
            }
        }

        boolean hayRepetidas = false;
        List<String> faltan = new ArrayList<>();

        for (Map.Entry<String, JComboBox<String>> e : combosPorCampo.entrySet()) {

            String campo = e.getKey();
            JComboBox<String> combo = e.getValue();
            String sel = (String) combo.getSelectedItem();
            boolean sinColumna = sel == null || OPCION_NO_USAR.equals(sel);

            boolean repetida = !sinColumna && conteo.get(sel) > 1;
            boolean faltaObligatorio = sinColumna && esObligatorio(campo);

            if (repetida) hayRepetidas = true;
            if (faltaObligatorio) faltan.add(campo);

            combo.setBorder((repetida || faltaObligatorio) ? BORDE_ERROR : BORDE_NORMAL);
        }

        if (hayRepetidas) {
            lblEstado.setForeground(ROJO);
            lblEstado.setText("⚠ Hay una misma columna asignada a más de un campo.");
            btnImportar.setEnabled(false);
        } else if (!faltan.isEmpty()) {
            lblEstado.setForeground(AMBAR);
            lblEstado.setText("Falta asignar: " + String.join(", ", faltan));
            btnImportar.setEnabled(false);
        } else {
            lblEstado.setForeground(VERDE);
            lblEstado.setText("✔ Todo listo para importar.");
            btnImportar.setEnabled(true);
        }
    }

    private boolean esObligatorio(String campo) {
        String clave = clave(campo);
        for (String obligatorio : CAMPOS_OBLIGATORIOS) {
            if (clave(obligatorio).equals(clave)) return true;
        }
        return false;
    }

    // ============================================================
    // RESULTADO
    // ============================================================

    private void cancelar() {
        resultado = null;
        dispose();
    }

    private Map<String, Integer> construirMapeo() {

        Map<String, Integer> mapeo = new LinkedHashMap<>();

        for (Map.Entry<String, JComboBox<String>> entrada : combosPorCampo.entrySet()) {

            String seleccion = (String) entrada.getValue().getSelectedItem();

            if (seleccion == null || seleccion.equals(OPCION_NO_USAR)) {
                mapeo.put(entrada.getKey(), -1);
            } else {
                mapeo.put(entrada.getKey(), encabezados.indexOf(seleccion));
            }
        }

        return mapeo;
    }

    private String[] construirOpciones() {

        String[] opciones = new String[encabezados.size() + 1];
        opciones[0] = OPCION_NO_USAR;

        for (int i = 0; i < encabezados.size(); i++) {
            opciones[i + 1] = encabezados.get(i);
        }

        return opciones;
    }

    // ============================================================
    // AUTODETECCIÓN DE COLUMNAS
    // ============================================================

    /** Busca primero el nombre exacto y luego sinónimos; no repite columnas ya elegidas. */
    private String buscarCoincidencia(String campo, Set<String> usados) {

        List<String> candidatos = new ArrayList<>();
        String clave = clave(campo);
        candidatos.add(clave);
        candidatos.addAll(sinonimos(clave));

        for (String candidato : candidatos) {
            for (String encabezado : encabezados) {
                if (encabezado == null || usados.contains(encabezado)) continue;
                if (clave(encabezado).equals(candidato)) return encabezado;
            }
        }

        return OPCION_NO_USAR;
    }

    private List<String> sinonimos(String clave) {
        switch (clave) {
            case "CODIGO":
                return Arrays.asList("CODIGOBARRAS", "CODIGODEBARRAS", "SKU", "BARCODE", "CLAVE");
            case "DESCRIPCION":
                return Arrays.asList("NOMBRE", "PRODUCTO", "ARTICULO", "DETALLE");
            case "CATEGORIA":
                return Arrays.asList("FAMILIA", "DEPARTAMENTO", "LINEA", "GRUPO");
            case "PROVEEDOR":
                return Arrays.asList("PROVEEDORES", "DISTRIBUIDOR");
            case "STOCK":
                return Arrays.asList("EXISTENCIA", "EXISTENCIAS", "CANTIDAD", "INVENTARIO");
            case "PRECIOVENTA":
                return Arrays.asList("PRECIO", "PVENTA", "PRECIOPUBLICO", "VENTA");
            case "PRECIOCOMPRA":
                return Arrays.asList("COSTO", "PCOMPRA", "COMPRA", "PRECIOCOSTO");
            default:
                return Collections.emptyList();
        }
    }

    /** Sin acentos, mayúsculas y solo letras/números: "Precio Venta" y "PRECIO_VENTA" dan lo mismo. */
    private String clave(String texto) {

        if (texto == null) return "";

        String sinAcentos = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        return sinAcentos.toUpperCase().replaceAll("[^A-Z0-9]", "");
    }

    // ============================================================
    // API PÚBLICA (igual que antes)
    // ============================================================

    public static Map<String, Integer> mostrar(Window parent, List<String> encabezadosExcel) {

        DialogoMapeoColumnasImportarExcel dialogo = new DialogoMapeoColumnasImportarExcel(parent, encabezadosExcel);
        dialogo.setVisible(true);

        return dialogo.resultado;
    }
}