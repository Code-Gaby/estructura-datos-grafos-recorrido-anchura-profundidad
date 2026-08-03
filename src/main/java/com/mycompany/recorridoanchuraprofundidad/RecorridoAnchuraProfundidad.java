package com.mycompany.recorridoanchuraprofundidad;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.swing.*;

public class RecorridoAnchuraProfundidad {

    private final Map<String, List<String>> adj;

    public RecorridoAnchuraProfundidad() {
        this.adj = new HashMap<String, List<String>>();
    }

    public void addVertice(String v) {
        if (!adj.containsKey(v)) adj.put(v, new ArrayList<String>());
    }

    public void addArista(String u, String v) {
        addVertice(u);
        addVertice(v);
        adj.get(u).add(v);
    }

    private List<String> vecinos(String u, boolean ascendente) {
        List<String> list = new ArrayList<String>(adj.getOrDefault(u, Collections.<String>emptyList()));
        list.sort(ascendente ? Comparator.naturalOrder() : Comparator.reverseOrder());
        return list;
    }

    // BFS tradicional (solo lista de nodos)
    public List<String> bfs(String inicio, boolean orderAsc) {
        List<String> resultado = new ArrayList<String>();
        if (!adj.containsKey(inicio)) return resultado;
        Set<String> visitado = new HashSet<String>();
        Queue<String> cola = new LinkedList<String>();
        visitado.add(inicio); cola.add(inicio);
        while (!cola.isEmpty()) {
            String u = cola.poll();
            resultado.add(u);
            for (String v : vecinos(u, orderAsc)) {
                if (!visitado.contains(v)) {
                    visitado.add(v);
                    cola.add(v);
                }
            }
        }
        return resultado;
    }

    // DFS que además registra las aristas (u -> v) que se usan al explorar
    private void dfsRecRegistrar(String u, Set<String> visitado, List<String> nodos,
                                 List<String> aristasUsadas, boolean orderAsc) {
        visitado.add(u);
        nodos.add(u);
        for (String v : vecinos(u, orderAsc)) {
            if (!visitado.contains(v)) {
                aristasUsadas.add(u + " -> " + v); // registrar la arista usada en la recursión
                dfsRecRegistrar(v, visitado, nodos, aristasUsadas, orderAsc);
            }
        }
    }

    /**
     * Devuelve un Map con listas:
     *  - "nodos": lista de nodos en orden de descubrimiento
     *  - "aristasUsadas": lista de aristas usadas (u -> v) en orden de descubrimiento
     *  - "relUsadasPorNodo": lista de strings, UNA LÍNEA POR CADA arista usada en formato "Nodo -> Hijo".
     *    Si un nodo no tiene aristas usadas para descubrir hijos, aparece "Nodo -> [ ]".
     */
    public Map<String, List<String>> dfsConAristas(String inicio, boolean orderAsc) {
        Map<String, List<String>> resultado = new HashMap<String, List<String>>();
        List<String> nodos = new ArrayList<String>();
        List<String> aristasUsadas = new ArrayList<String>();

        if (!adj.containsKey(inicio)) {
            resultado.put("nodos", nodos);
            resultado.put("aristasUsadas", aristasUsadas);
            resultado.put("relUsadasPorNodo", Collections.emptyList());
            return resultado;
        }

        dfsRecRegistrar(inicio, new HashSet<String>(), nodos, aristasUsadas, orderAsc);

        // Mapear aristas usadas por nodo (padre -> list of hijos descubiertos)
        Map<String, List<String>> usadasPorNodo = new LinkedHashMap<String, List<String>>();
        for (String nodo : nodos) {
            usadasPorNodo.put(nodo, new ArrayList<String>());
        }
        for (String ar : aristasUsadas) {
            String[] parts = ar.split(" -> ");
            if (parts.length == 2) {
                String padre = parts[0], hijo = parts[1];
                usadasPorNodo.get(padre).add(hijo);
            }
        }

        // Crear lista formateada: UNA LÍNEA POR CADA arista usada "Nodo -> Hijo"
        List<String> relUsadasPorNodo = new ArrayList<String>();
        for (String nodo : nodos) {
            List<String> hijosUsados = usadasPorNodo.getOrDefault(nodo, Collections.emptyList());
            if (hijosUsados.isEmpty()) {
                relUsadasPorNodo.add(nodo + " -> [ ]");
            } else {
                for (String hijo : hijosUsados) {
                    relUsadasPorNodo.add(nodo + " -> " + hijo);
                }
            }
        }

        resultado.put("nodos", nodos);
        resultado.put("aristasUsadas", aristasUsadas);
        resultado.put("relUsadasPorNodo", relUsadasPorNodo);
        return resultado;
    }

    // ------------------- DIBUJO -------------------

    // Dibuja flecha con mayor visibilidad (trazo y cabeza)
    private void dibujarFlecha(Graphics2D g, int x1, int y1, int x2, int y2) {
        double dx = x2 - x1, dy = y2 - y1;
        double d = Math.hypot(dx, dy);
        if (d == 0) return;
        double ux = dx / d, uy = dy / d;
        // offset para evitar solapar el centro de nodos (nodos con radio)
        int nodeRadius = 20;
        int sx = (int) Math.round(x1 + ux * nodeRadius);
        int sy = (int) Math.round(y1 + uy * nodeRadius);
        int ex = (int) Math.round(x2 - ux * nodeRadius);
        int ey = (int) Math.round(y2 - uy * nodeRadius);

        // línea principal
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(30, 30, 30));
        g.drawLine(sx, sy, ex, ey);

        // cabeza triangular más grande
        int arrowSize = 12;
        double perpX = -uy;
        double perpY = ux;
        int xLeft = (int) Math.round(ex - ux * arrowSize + perpX * (arrowSize / 2.0));
        int yLeft = (int) Math.round(ey - uy * arrowSize + perpY * (arrowSize / 2.0));
        int xRight = (int) Math.round(ex - ux * arrowSize - perpX * (arrowSize / 2.0));
        int yRight = (int) Math.round(ey - uy * arrowSize - perpY * (arrowSize / 2.0));

        Polygon arrow = new Polygon();
        arrow.addPoint(ex, ey);
        arrow.addPoint(xLeft, yLeft);
        arrow.addPoint(xRight, yRight);
        g.fill(arrow);
    }

    // Dibujo interno con layout circular, devuelve BufferedImage
    private BufferedImage dibujarGrafoInterno(int width, int height) {
        List<String> nodos = new ArrayList<String>(adj.keySet());
        Collections.sort(nodos);
        int n = nodos.size();
        int radius = Math.min(width, height) / 3;
        int centerX = width / 2, centerY = height / 2;
        Map<String, Point> pos = new HashMap<String, Point>();
        for (int i = 0; i < n; i++) {
            double ang = 2 * Math.PI * i / n - Math.PI / 2.0;
            pos.put(nodos.get(i), new Point(centerX + (int) (radius * Math.cos(ang)),
                                            centerY + (int) (radius * Math.sin(ang))));
        }

        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // fondo
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);

        // aristas (dibujar flechas)
        for (Map.Entry<String, List<String>> e : adj.entrySet()) {
            Point a = pos.get(e.getKey());
            if (a == null) continue;
            for (String v : e.getValue()) {
                Point b = pos.get(v);
                if (b == null) continue;
                dibujarFlecha(g, a.x, a.y, b.x, b.y);
            }
        }

        // nodos encima
        int diam = 40;
        for (String v : nodos) {
            Point p = pos.get(v);
            // relleno
            g.setColor(new Color(91, 155, 213));
            g.fillOval(p.x - diam / 2, p.y - diam / 2, diam, diam);
            // borde
            g.setColor(Color.DARK_GRAY);
            g.setStroke(new BasicStroke(2f));
            g.drawOval(p.x - diam / 2, p.y - diam / 2, diam, diam);
            // etiqueta
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(v);
            int th = fm.getAscent();
            g.drawString(v, p.x - tw / 2, p.y + th / 4);
        }

        g.dispose();
        return img;
    }

    // ------------------- VENTANA: grafo a la izquierda, recorridos a la derecha -------------------

    public void mostrarGrafoYRecorridos(String inicio) {
        // Generar datos de recorridos
        List<String> bfsI = bfs(inicio, true);
        List<String> bfsD = bfs(inicio, false);
        Map<String, List<String>> dfsI = dfsConAristas(inicio, true);
        Map<String, List<String>> dfsD = dfsConAristas(inicio, false);

        // Imagen del grafo (izquierda)
        BufferedImage img = dibujarGrafoInterno(900, 700);
        JLabel lblImg = new JLabel(new ImageIcon(img));
        JScrollPane imgScroll = new JScrollPane(lblImg);
        imgScroll.setPreferredSize(new Dimension(920, 720));

        // Panel derecho: recorridos
        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.setPreferredSize(new Dimension(380, 720));

        // BFS (mostramos solo listas de nodos)
        JTextArea bfsArea = new JTextArea();
        bfsArea.setEditable(false);
        bfsArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        bfsArea.setText("Recorrido por Anchura:\n\n" +
                        "Izq.: " + bfsI + "\n" +
                        "Der.: " + bfsD + "\n");
        bfsArea.setBackground(Color.WHITE);
        bfsArea.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        right.add(bfsArea);
        right.add(Box.createVerticalStrut(10));

        // DFS Izquierda: nodos + relaciones usadas (una por línea), si no hay hijos mostrar Nodo -> [ ]
        JTextArea dfsIzqArea = new JTextArea();
        dfsIzqArea.setEditable(false);
        dfsIzqArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        List<String> nodosIzq = dfsI.getOrDefault("nodos", Collections.emptyList());
        List<String> relUsadasIzq = dfsI.getOrDefault("relUsadasPorNodo", Collections.emptyList());
        StringBuilder sbIzq = new StringBuilder();
        sbIzq.append("Recorrido por Profundidad (Izq.):\n\n");
        sbIzq.append("Vertices: " + nodosIzq + "\n\n");
        sbIzq.append("Lista de los vertices con sus conexiones:\n");
        for (String s : relUsadasIzq) sbIzq.append(s + "\n");
        dfsIzqArea.setText(sbIzq.toString());
        dfsIzqArea.setBackground(Color.WHITE);
        dfsIzqArea.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        right.add(dfsIzqArea);
        right.add(Box.createVerticalStrut(10));

        // DFS Derecha: nodos + relaciones usadas (una por línea)
        JTextArea dfsDerArea = new JTextArea();
        dfsDerArea.setEditable(false);
        dfsDerArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        List<String> nodosDer = dfsD.getOrDefault("nodos", Collections.emptyList());
        List<String> relUsadasDer = dfsD.getOrDefault("relUsadasPorNodo", Collections.emptyList());
        StringBuilder sbDer = new StringBuilder();
        sbDer.append("Recorrido por Profundidad (Der.):\n\n");
        sbDer.append("Vertices: " + nodosDer + "\n\n");
        sbDer.append("Lista de los vertices con sus conexiones:\n");
        for (String s : relUsadasDer) sbDer.append(s + "\n");
        dfsDerArea.setText(sbDer.toString());
        dfsDerArea.setBackground(Color.WHITE);
        dfsDerArea.setBorder(BorderFactory.createEmptyBorder(8,8,8,8));
        right.add(dfsDerArea);

        // Contenedor principal: izquierda (img) + derecha (recorridos)
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, imgScroll, right);
        split.setDividerLocation(940);
        split.setOneTouchExpandable(true);

        JFrame frame = new JFrame("Recorridos de un Grafo Dirigido (Anchura y Profundidad)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().add(split);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ------------------- MAIN -------------------

    public static void main(String[] args) {
        RecorridoAnchuraProfundidad g = new RecorridoAnchuraProfundidad();
        // relaciones dadas
        g.addArista("A","B");
        g.addArista("A","D");
        g.addArista("B","C");
        g.addArista("B","D");
        g.addArista("B","E");
        g.addArista("C","E");
        g.addArista("D","E");

        // Ejecutar GUI
        SwingUtilities.invokeLater(() -> g.mostrarGrafoYRecorridos("A"));
    }
}
