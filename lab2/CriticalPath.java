import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Лабораторная работа №2. Анализ комплекса взаимосвязанных работ
 * (метод критического пути).
 *
 * Сетевой график (работы на дугах, события в вершинах):
 *   A: 1 -> 2,  C: 2 -> 4,  B: 1 -> 3,  D: 3 -> 4 (фиктивная, d = 0),
 *   E: 4 -> 5,  F: 3 -> 5.
 * Работа C выполняется после A; E — после B и C; F — после B.
 *
 * Запуск:  java CriticalPath.java [номер варианта]   (по умолчанию 3)
 * Программа печатает таблицы ES/EF/LS/LF/TF для трёх режимов и
 * сохраняет рисунки сетевого графика graph_max.png, graph_norm.png, graph_min.png.
 */
public class CriticalPath {

    /** Таблица 3 методических указаний: t1..t5, d1, d2 для вариантов 1..25. */
    static final int[][] VARIANTS = {
            {0, 1, 2, 3, 4, 0, 500}, {4, 3, 2, 1, 0, 0, -500}, {2, 3, 4, 1, 0, 100, 200},
            {5, 0, 3, 1, 2, 300, 200}, {4, 3, 0, -3, 0, -100, 500}, {2, -1, 10, 0, 5, 200, 800},
            {7, 4, 1, 9, 0, 300, -300}, {3, 0, 0, 4, -1, 200, 300}, {0, 9, 3, 7, 1, -200, -300},
            {2, 3, -2, 1, 3, -100, 100}, {0, 1, 5, 7, 3, -200, 200}, {-2, -2, 0, -2, 0, 200, -200},
            {2, 2, 3, 10, 2, -100, 1000}, {5, 6, 1, -2, 5, 500, 1000}, {3, 0, 7, 0, 7, 700, 500},
            {0, 6, -1, 0, 15, 500, 700}, {-1, 11, 3, 1, 0, 1000, 500}, {9, 6, 0, 0, 6, 1000, -500},
            {5, 7, 2, 0, 3, 500, -1000}, {0, 1, 3, 8, 1, 300, 200}, {4, -1, 0, 7, 0, -200, -300},
            {0, 1, 5, -3, 4, 1000, -100}, {10, 7, 8, 0, -5, -100, 1000}, {0, 3, 5, 6, 0, -100, -500},
            {15, 10, 0, 5, 5, 500, 0}};

    /** Таблица 1 методических указаний: базовые длительности (недели) и затраты (у.е.)
     *  для режимов: наибольшая продолжительность, нормальная, наименьшая. */
    static final String[] WORKS = {"A", "B", "C", "D", "E", "F"};
    static final int[][] BASE_T = { // [работа][режим]
            {4, 4, 4}, {10, 9, 8}, {3, 3, 3}, {0, 0, 0}, {8, 7, 6}, {6, 5, 4}};
    static final int[][] BASE_C = {
            {300, 300, 300}, {1000, 1200, 1400}, {200, 200, 200}, {0, 0, 0}, {600, 700, 800}, {500, 550, 600}};
    static final String[] MODE_NAME = {
            "наибольшая продолжительность, наименьшие затраты",
            "нормальная продолжительность и затраты",
            "наименьшая продолжительность, наибольшие затраты"};
    static final String[] MODE_FILE = {"graph_max.png", "graph_norm.png", "graph_min.png"};

    /** Структура сети: начальное и конечное событие каждой работы. */
    static final int[] FROM = {1, 1, 2, 3, 4, 3};
    static final int[] TO = {2, 3, 4, 4, 5, 5};
    static final int EVENTS = 5;

    record Result(int[] d, int[] es, int[] ef, int[] ls, int[] lf, int[] tf, int length, int cost,
                  java.util.List<String> criticalPaths) {}

    static Result compute(int[] d, int cost) {
        int n = WORKS.length;
        // Этап 1: прямой проход (слева направо) — ранние сроки событий.
        int[] early = new int[EVENTS + 1];
        for (int ev = 2; ev <= EVENTS; ev++)
            for (int w = 0; w < n; w++)
                if (TO[w] == ev) early[ev] = Math.max(early[ev], early[FROM[w]] + d[w]);
        int length = early[EVENTS];
        // Этап 2: обратный проход (справа налево) — поздние сроки событий.
        int[] late = new int[EVENTS + 1];
        Arrays.fill(late, Integer.MAX_VALUE);
        late[EVENTS] = length;
        for (int ev = EVENTS - 1; ev >= 1; ev--)
            for (int w = 0; w < n; w++)
                if (FROM[w] == ev) late[ev] = Math.min(late[ev], late[TO[w]] - d[w]);
        // Этап 3: параметры работ.
        int[] es = new int[n], ef = new int[n], ls = new int[n], lf = new int[n], tf = new int[n];
        for (int w = 0; w < n; w++) {
            es[w] = early[FROM[w]];
            ef[w] = es[w] + d[w];
            lf[w] = late[TO[w]];
            ls[w] = lf[w] - d[w];
            tf[w] = lf[w] - ef[w];
        }
        // Все полные пути сети и выбор критических (TF = 0 у всех работ пути).
        java.util.List<String> crit = new ArrayList<>();
        collectPaths(1, "", 0, d, tf, length, crit);
        return new Result(d, es, ef, ls, lf, tf, length, cost, crit);
    }

    static void collectPaths(int ev, String path, int len, int[] d, int[] tf, int length, java.util.List<String> out) {
        if (ev == EVENTS) {
            boolean critical = len == length;
            for (char c : path.toCharArray()) if (tf[indexOf(String.valueOf(c))] != 0) critical = false;
            if (critical) out.add(path);
            return;
        }
        for (int w = 0; w < WORKS.length; w++)
            if (FROM[w] == ev) collectPaths(TO[w], path + WORKS[w], len + d[w], d, tf, length, out);
    }

    static int indexOf(String name) {
        return Arrays.asList(WORKS).indexOf(name);
    }

    public static void main(String[] args) throws Exception {
        int variant = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int[] p = VARIANTS[variant - 1];
        System.out.printf("Вариант %d: t1=%d t2=%d t3=%d t4=%d t5=%d d1=%d d2=%d%n%n",
                variant, p[0], p[1], p[2], p[3], p[4], p[5], p[6]);
        int[] tAdd = {p[0], p[1], p[2], 0, p[3], p[4]};
        int[] cAdd = {p[5], p[6], 0, 0, 0, 0};

        for (int m = 0; m < 3; m++) {
            int[] d = new int[WORKS.length];
            int cost = 0;
            for (int w = 0; w < WORKS.length; w++) {
                d[w] = BASE_T[w][m] + tAdd[w];
                cost += BASE_C[w][m] + cAdd[w];
            }
            Result r = compute(d, cost);
            System.out.println("Режим " + (m + 1) + ": " + MODE_NAME[m]);
            System.out.println("Работа |  d | ES | EF | LS | LF | TF");
            for (int w = 0; w < WORKS.length; w++)
                System.out.printf("  %s    | %2d | %2d | %2d | %2d | %2d | %2d%s%n", WORKS[w], d[w],
                        r.es[w], r.ef[w], r.ls[w], r.lf[w], r.tf[w], r.tf[w] == 0 ? " *" : "");
            System.out.println("Длина критического пути: " + r.length + " нед.");
            System.out.println("Критический путь (пути): " + String.join(", ", r.criticalPaths));
            System.out.println("Прямые затраты: " + r.cost + " у.е.");
            System.out.println();
            draw(r, MODE_NAME[m], new File(MODE_FILE[m]));
        }
    }

    // ---------------------------------------------------------------- рисунок сети
    static final double[][] POS = {null, {70, 200}, {300, 80}, {300, 320}, {530, 200}, {760, 200}};

    static void draw(Result r, String title, File file) throws Exception {
        int W = 840, H = 370;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);
        Set<String> critWorks = new HashSet<>();
        for (String path : r.criticalPaths) for (char c : path.toCharArray()) critWorks.add(String.valueOf(c));
        double R = 26;
        for (int w = 0; w < WORKS.length; w++) {
            double[] a = POS[FROM[w]], b = POS[TO[w]];
            double dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy);
            double ux = dx / len, uy = dy / len;
            double x1 = a[0] + ux * R, y1 = a[1] + uy * R, x2 = b[0] - ux * R, y2 = b[1] - uy * R;
            boolean crit = critWorks.contains(WORKS[w]);
            boolean dummy = r.d[w] == 0 && WORKS[w].equals("D");
            g.setColor(crit ? new Color(200, 30, 30) : Color.BLACK);
            float[] dash = {8f, 6f};
            g.setStroke(dummy ? new BasicStroke(crit ? 3f : 2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f)
                    : new BasicStroke(crit ? 3f : 2f));
            g.draw(new Line2D.Double(x1, y1, x2, y2));
            Path2D head = new Path2D.Double();
            head.moveTo(x2, y2);
            head.lineTo(x2 - ux * 14 - uy * 6, y2 - uy * 14 + ux * 6);
            head.lineTo(x2 - ux * 14 + uy * 6, y2 - uy * 14 - ux * 6);
            head.closePath();
            g.fill(head);
            String label = WORKS[w] + " (" + r.d[w] + ")";
            g.setFont(new Font("Arial", Font.BOLD, 18));
            FontMetrics fm = g.getFontMetrics();
            double mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
            double ox = -uy * 16, oy = ux * 16; // смещение подписи перпендикулярно дуге
            if (oy > 0 || (Math.abs(oy) < 1e-9 && ox > 0)) { ox = -ox; oy = -oy; }
            if (WORKS[w].equals("F")) { ox = -ox; oy = -oy + 10; } // подпись F — под дугой
            g.drawString(label, (float) (mx + ox - fm.stringWidth(label) / 2.0), (float) (my + oy + 6));
        }
        for (int ev = 1; ev <= EVENTS; ev++) {
            double[] c = POS[ev];
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(c[0] - R, c[1] - R, 2 * R, 2 * R));
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(c[0] - R, c[1] - R, 2 * R, 2 * R));
            g.setFont(new Font("Arial", Font.BOLD, 20));
            String s = String.valueOf(ev);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(s, (float) (c[0] - fm.stringWidth(s) / 2.0), (float) (c[1] + 7));
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }
}
