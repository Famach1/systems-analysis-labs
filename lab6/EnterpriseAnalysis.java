import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Лабораторная работа №6. Анализ экономической деятельности предприятия (вариант 3).
 *
 * Структура изделий (табл. 1, вариант 3):
 *   изделие 1 = c;  изделие 2 = e;  изделие 3 = 1b + 2c;  изделие 4 = 3e + 2c;  изделие 5 = 1b + 2c + 1a;
 *   исходные комплектующие: a, c, e;  сборочная единица b = 1a + 2e.
 * Оборудование (табл. 2): a — 3 станка по 15 мин/дет., c — 2 станка по 10 мин/дет.,
 *   e — 2 станка по 10 мин/дет.; Kисп = 0.9.
 * Заказ и условия (табл. 3): Q = (150, 100, 60, 20, 30); 1 смена по 8 ч; 5 рабочих дней;
 *   m = (3, 1, 2, 3, 1); брак 1 %, потери по организационным причинам (ПОП) 3 %.
 * Прибыль от дополнительной продукции (примечание к табл. 1), Xk — доп. выпуск изделия k:
 *   П1 = 100 e^(-0.01 m1 X1),  П2 = 100 e^(-0.02 m2 X2),  П3 = 1000 * 10^(-0.01 m3 X3),
 *   П4 = 170 m4 X4,  П5 = 1000 m5 X5.
 * Оптимальный план находится полным перебором целых X1..X5 (задача нелинейная, целочисленная),
 * дополнительно — непрерывное решение линейной части (X4, X5).
 *
 * Запуск: java EnterpriseAnalysis.java
 * Рисунки: structure.png (структурная схема), blackbox.png (модель «чёрного ящика»).
 */
public class EnterpriseAnalysis {

    static final String[] COMP = {"a", "c", "e"};
    /** Расход исходных комплектующих (a, c, e) на одно изделие 1..5 — после раскрытия b = 1a + 2e. */
    static final int[][] NEED = {
            {0, 1, 0},   // изделие 1 = c
            {0, 0, 1},   // изделие 2 = e
            {1, 2, 2},   // изделие 3 = 1b + 2c = 1a + 2e + 2c
            {0, 2, 3},   // изделие 4 = 3e + 2c
            {2, 2, 2}};  // изделие 5 = 1b + 2c + 1a = 2a + 2e + 2c
    static final String[] STRUCT = {"c", "e", "1b, 2c", "3e, 2c", "1b, 2c, 1a"};
    static final int[] Q = {150, 100, 60, 20, 30};
    static final int[] MACHINES = {3, 2, 2};
    static final int[] MINUTES = {15, 10, 10};
    static final double KISP = 0.9;
    static final int SHIFTS = 1, HOURS = 8, DAYS = 5;
    static final double[] M = {3, 1, 2, 3, 1};
    static final double DEFECT = 0.01, LOSS = 0.03;

    static double profit(int k, double x) {
        switch (k) {
            case 0: return 100 * Math.exp(-0.01 * M[0] * x);
            case 1: return 100 * Math.exp(-0.02 * M[1] * x);
            case 2: return 1000 * Math.pow(10, -0.01 * M[2] * x);
            case 3: return 170 * M[3] * x;
            default: return 1000 * M[4] * x;
        }
    }

    static String f(double v) {
        if (Math.abs(v) < 1e-9) v = 0;
        return String.format(Locale.US, "%.2f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public static void main(String[] args) throws Exception {
        double k = 1 + DEFECT + LOSS; // = Kб + Kо − 1
        System.out.println("Вариант 3");
        System.out.println("Изделия через исходные комплектующие (b = 1a + 2e):");
        for (int p = 0; p < 5; p++)
            System.out.printf("  изделие %d = %-11s -> a:%d c:%d e:%d%n", p + 1, STRUCT[p], NEED[p][0], NEED[p][1], NEED[p][2]);

        // потребность на заказ
        int[] base = new int[3];
        for (int c = 0; c < 3; c++) for (int p = 0; p < 5; p++) base[c] += NEED[p][c] * Q[p];
        double[] cap = new double[3];
        System.out.println();
        System.out.printf("Коэффициент потерь Kб + Kо − 1 = %s%n", f(k));
        System.out.println("Комп. | на заказ | с потерями | станки | мин/дет | производительность | загрузка");
        for (int c = 0; c < 3; c++) {
            cap[c] = MACHINES[c] * (60.0 / MINUTES[c]) * HOURS * SHIFTS * DAYS * KISP;
            System.out.printf(Locale.US, "  %s   | %8d | %10.2f | %6d | %7d | %18.1f | %6.1f%%%n", COMP[c], base[c], base[c] * k,
                    MACHINES[c], MINUTES[c], cap[c], 100 * base[c] * k / cap[c]);
        }
        System.out.println();
        double[] free = new double[3];
        for (int c = 0; c < 3; c++) {
            free[c] = cap[c] / k - base[c];
            System.out.printf("Резерв по %s (в деталях без учёта потерь): %s%n", COMP[c], f(free[c]));
        }
        System.out.println();

        // верхние границы доп. выпуска каждого изделия
        int[] ub = new int[5];
        for (int p = 0; p < 5; p++) {
            double m = Double.MAX_VALUE;
            for (int c = 0; c < 3; c++) if (NEED[p][c] > 0) m = Math.min(m, free[c] / NEED[p][c]);
            ub[p] = (int) Math.floor(m + 1e-9);
            System.out.printf("Изделие %d: максимум доп. выпуска %d шт.%n", p + 1, ub[p]);
        }
        System.out.println();

        // полный перебор
        double best = -1;
        int[] bx = new int[5];
        long checked = 0;
        int[] x = new int[5];
        for (x[0] = 0; x[0] <= ub[0]; x[0]++)
            for (x[1] = 0; x[1] <= ub[1]; x[1]++)
                for (x[2] = 0; x[2] <= ub[2]; x[2]++)
                    for (x[3] = 0; x[3] <= ub[3]; x[3]++)
                        for (x[4] = 0; x[4] <= ub[4]; x[4]++) {
                            boolean ok = true;
                            for (int c = 0; c < 3 && ok; c++) {
                                double use = base[c];
                                for (int p = 0; p < 5; p++) use += NEED[p][c] * x[p];
                                if (use * k > cap[c] + 1e-9) ok = false;
                            }
                            if (!ok) continue;
                            checked++;
                            double z = 0;
                            for (int p = 0; p < 5; p++) z += profit(p, x[p]);
                            if (z > best + 1e-9) { best = z; bx = x.clone(); }
                        }
        System.out.println("Допустимых целочисленных планов проверено: " + checked);
        System.out.printf("Оптимальный план: X = (%d, %d, %d, %d, %d)%n", bx[0], bx[1], bx[2], bx[3], bx[4]);
        double extra = 0;
        for (int p = 0; p < 5; p++) {
            System.out.printf("  П%d = %s%n", p + 1, f(profit(p, bx[p])));
            if (p >= 3) extra += profit(p, bx[p]);
        }
        System.out.printf("Z = %s (в т.ч. прибыль от доп. изделий 4 и 5: %s)%n", f(best), f(extra));
        System.out.println("Загрузка оборудования при оптимальном плане:");
        for (int c = 0; c < 3; c++) {
            double use = base[c];
            for (int p = 0; p < 5; p++) use += NEED[p][c] * bx[p];
            System.out.printf(Locale.US, "  %s: %.2f из %.1f (%.1f%%)%n", COMP[c], use * k, cap[c], 100 * use * k / cap[c]);
        }
        System.out.println();

        // непрерывная линейная часть: max 510 X4 + 1000 X5 при ограничениях по c и e
        double c4 = 170 * M[3], c5 = 1000 * M[4];
        System.out.printf("Непрерывное решение (X1 = X2 = X3 = 0): max %s X4 + %s X5%n", f(c4), f(c5));
        System.out.printf("  a: 2X5 <= %s;  c: 2X4 + 2X5 <= %s;  e: 3X4 + 2X5 <= %s%n", f(free[0]), f(free[1]), f(free[2]));
        double[][] verts = vertices(new double[][]{{0, 2, free[0]}, {2, 2, free[1]}, {3, 2, free[2]}});
        double bz = -1; double[] bv = null;
        for (double[] v : verts) {
            double z = c4 * v[0] + c5 * v[1];
            System.out.printf("  вершина (X4 = %s; X5 = %s): %s%n", f(v[0]), f(v[1]), f(z));
            if (z > bz) { bz = z; bv = v; }
        }
        System.out.printf("  оптимум: X4 = %s, X5 = %s, прибыль %s%n", f(bv[0]), f(bv[1]), f(bz));
        System.out.printf("  теневая цена детали c (на заказ): %s за деталь; станко-часа группы c: %s%n",
                f(c5 / 2), f(c5 / 2 / k * (60.0 / MINUTES[1]) * KISP));
        System.out.println();

        // чувствительность: добавление станка c
        System.out.println("Анализ: план при дополнительном станке для детали c:");
        double[] cap2 = cap.clone();
        cap2[1] = (MACHINES[1] + 1) * (60.0 / MINUTES[1]) * HOURS * SHIFTS * DAYS * KISP;
        double fc = cap2[1] / k - base[1], fe = free[2], fa = free[0];
        double[][] v2 = vertices(new double[][]{{0, 2, fa}, {2, 2, fc}, {3, 2, fe}});
        double bz2 = -1; double[] bv2 = null;
        for (double[] v : v2) { double z = c4 * v[0] + c5 * v[1]; if (z > bz2) { bz2 = z; bv2 = v; } }
        System.out.printf("  резерв c = %s, оптимум X4 = %s, X5 = %s, прибыль %s (узкое место — e)%n",
                f(fc), f(bv2[0]), f(bv2[1]), f(bz2));
        System.out.println("Анализ: план при работе в 2 смены:");
        double[] free2 = new double[3];
        for (int c = 0; c < 3; c++) free2[c] = cap[c] * 2 / k - base[c];
        double[][] v3 = vertices(new double[][]{{0, 2, free2[0]}, {2, 2, free2[1]}, {3, 2, free2[2]}});
        double bz3 = -1; double[] bv3 = null;
        for (double[] v : v3) { double z = c4 * v[0] + c5 * v[1]; if (z > bz3) { bz3 = z; bv3 = v; } }
        System.out.printf("  резервы a/c/e = %s/%s/%s, оптимум X4 = %s, X5 = %s, прибыль %s%n",
                f(free2[0]), f(free2[1]), f(free2[2]), f(bv3[0]), f(bv3[1]), f(bz3));

        drawStructure(new File("structure.png"));
        drawBlackBox(new File("blackbox.png"));
        System.out.println();
        System.out.println("Рисунки сохранены: structure.png, blackbox.png");
    }

    /** Вершины многоугольника {X4, X5 >= 0, g1*X4 + g2*X5 <= h}. */
    static double[][] vertices(double[][] cons) {
        java.util.List<double[]> all = new ArrayList<>(Arrays.asList(cons));
        all.add(new double[]{-1, 0, 0});
        all.add(new double[]{0, -1, 0});
        java.util.List<double[]> res = new ArrayList<>();
        for (int i = 0; i < all.size(); i++)
            for (int j = i + 1; j < all.size(); j++) {
                double[] p = all.get(i), q = all.get(j);
                double det = p[0] * q[1] - p[1] * q[0];
                if (Math.abs(det) < 1e-12) continue;
                double x = (p[2] * q[1] - p[1] * q[2]) / det, y = (p[0] * q[2] - p[2] * q[0]) / det;
                boolean ok = true;
                for (double[] r : all) if (r[0] * x + r[1] * y > r[2] + 1e-9) ok = false;
                if (ok && res.stream().noneMatch(v -> Math.abs(v[0] - x) < 1e-9 && Math.abs(v[1] - y) < 1e-9))
                    res.add(new double[]{x, y});
            }
        return res.toArray(new double[0][]);
    }

    // ------------------------------------------------------------------ рисунки
    static Graphics2D canvas(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    static void box(Graphics2D g, double cx, double cy, double w, double h, String text, Color fill) {
        RoundRectangle2D r = new RoundRectangle2D.Double(cx - w / 2, cy - h / 2, w, h, 14, 14);
        g.setColor(fill); g.fill(r);
        g.setColor(Color.BLACK); g.setStroke(new BasicStroke(2f)); g.draw(r);
        FontMetrics fm = g.getFontMetrics();
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++)
            g.drawString(lines[i], (float) (cx - fm.stringWidth(lines[i]) / 2.0),
                    (float) (cy + fm.getAscent() / 2.0 - 3 + (i - (lines.length - 1) / 2.0) * (fm.getHeight())));
    }

    static void arrow(Graphics2D g, double x1, double y1, double x2, double y2, String label, Color col) {
        g.setColor(col);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
        double a = Math.atan2(y2 - y1, x2 - x1);
        Path2D h = new Path2D.Double();
        h.moveTo(x2, y2);
        h.lineTo(x2 - 11 * Math.cos(a - 0.35), y2 - 11 * Math.sin(a - 0.35));
        h.lineTo(x2 - 11 * Math.cos(a + 0.35), y2 - 11 * Math.sin(a + 0.35));
        h.closePath();
        g.fill(h);
        if (label != null) {
            double t = 0.3;
            double lx = x1 + (x2 - x1) * t, ly = y1 + (y2 - y1) * t;
            g.setFont(new Font("Arial", Font.BOLD, 13));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Color.WHITE);
            g.fillRect((int) lx - fm.stringWidth(label) / 2 - 2, (int) ly - 11, fm.stringWidth(label) + 4, 15);
            g.setColor(col.darker());
            g.drawString(label, (float) lx - fm.stringWidth(label) / 2f, (float) ly + 1);
        }
    }

    static void drawStructure(File file) throws Exception {
        int W = 1000, H = 560;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas(img);
        double yComp = 90, yAsm = 250, yProd = 420;
        double[] xc = {230, 500, 770};
        Color[] cc = {new Color(40, 100, 190), new Color(200, 60, 50), new Color(30, 140, 60)};
        double xb = 360;
        double[] xp = {110, 300, 500, 700, 890};
        // стрелки комплектующих -> b
        arrow(g, xc[0], yComp + 25, xb - 20, yAsm - 25, "1", cc[0]);
        arrow(g, xc[2], yComp + 25, xb + 30, yAsm - 25, "2", cc[2]);
        // стрелки -> изделия
        int[][] direct = {{-1, 1, -1}, {-1, -1, 1}, {-1, 2, -1}, {-1, 2, 3}, {1, 2, -1}}; // a, c, e напрямую
        int[] fromB = {0, 0, 1, 0, 1};
        for (int p = 0; p < 5; p++) {
            for (int c = 0; c < 3; c++)
                if (direct[p][c] > 0)
                    arrow(g, xc[c], yComp + 25, xp[p] + (c - 1) * 14, yProd - 30, String.valueOf(direct[p][c]), cc[c]);
            if (fromB[p] > 0) arrow(g, xb, yAsm + 25, xp[p] - 18, yProd - 30, "1", Color.DARK_GRAY);
        }
        g.setFont(new Font("Arial", Font.BOLD, 18));
        for (int c = 0; c < 3; c++) box(g, xc[c], yComp, 90, 50, COMP[c], new Color(225, 235, 250));
        box(g, xb, yAsm, 90, 50, "b", new Color(250, 238, 215));
        g.setFont(new Font("Arial", Font.BOLD, 15));
        for (int p = 0; p < 5; p++) box(g, xp[p], yProd, 150, 60, "Изделие " + (p + 1) + "\n(" + STRUCT[p] + ")", new Color(225, 245, 228));
        // выходы
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        for (int p = 0; p < 5; p++) {
            arrow(g, xp[p], yProd + 30, xp[p], yProd + 80, null, Color.BLACK);
            g.setColor(Color.BLACK);
            String s = "Q" + (p + 1) + " = " + Q[p] + ", X" + (p + 1);
            g.drawString(s, (float) xp[p] - g.getFontMetrics().stringWidth(s) / 2f, (float) yProd + 98);
        }
        g.setFont(new Font("Arial", Font.ITALIC, 14));
        g.setColor(Color.DARK_GRAY);
        g.drawString("Уровень 1: исходные комплектующие (станки: a — 3×15 мин, c — 2×10 мин, e — 2×10 мин)", 20, 30);
        g.drawString("Уровень 2: сборочная единица b = 1a + 2e", 20, yAsm + 5 > 0 ? (float) yAsm - 50 : 0);
        g.drawString("Уровень 3: изделия (выход системы)", 20, (float) yProd - 60);
        g.dispose();
        ImageIO.write(img, "png", file);
    }

    static void drawBlackBox(File file) throws Exception {
        int W = 900, H = 300;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas(img);
        g.setFont(new Font("Arial", Font.BOLD, 18));
        box(g, 450, 150, 260, 150, "Предприятие\n(подразделения a, c, e, b,\nсборка изделий 1–5)", new Color(235, 235, 235));
        g.setFont(new Font("Arial", Font.PLAIN, 15));
        String[] in = {"Заказы Q1…Q5", "Ресурсы: станки, смены, Kисп", "Брак 1 %, ПОП 3 %"};
        String[] out = {"Готовая продукция U1…U5", "Доп. продукция X1…X5", "Прибыль Z"};
        for (int i = 0; i < 3; i++) {
            double y = 95 + i * 55;
            arrow(g, 250, y, 318, y, null, Color.BLACK);
            g.setColor(Color.BLACK);
            g.drawString(in[i], 240 - g.getFontMetrics().stringWidth(in[i]), (float) y + 5);
            arrow(g, 582, y, 650, y, null, Color.BLACK);
            g.setColor(Color.BLACK);
            g.drawString(out[i], 660, (float) y + 5);
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }
}
