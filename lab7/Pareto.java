import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

/**
 * Лабораторная работа №7. Построение паретооптимальных решений (компромиссы Парето).
 *
 * Исходные данные — табл. 1 методических указаний (5 вариантов, 3 критерия).
 * Подзадача 1: f1, f2, f3 -> max.  Подзадача 2: f1 -> max, f2 -> min, f3 -> min.
 * Решение x~ доминирует x*, если оно не хуже по всем критериям (с учётом направления)
 * и строго лучше хотя бы по одному; паретооптимальны недоминируемые решения.
 *
 * Дополнительно:
 *  - матрицы доминирования для обеих подзадач;
 *  - множества Парето для всех 8 комбинаций направлений критериев;
 *  - выбор единственного решения на множестве Парето по общему критерию F(x):
 *    аддитивная свёртка нормированных критериев, максиминный критерий и близость к идеальной точке.
 *
 * Запуск: java Pareto.java     Рисунки: task1.png, task2.png.
 */
public class Pareto {

    static final int[][] F = {{5, 2, 3}, {8, 9, 1}, {3, 2, 3}, {4, 7, 9}, {6, 5, 10}};
    static final int N = F.length, K = 3;

    /** dir[k] = +1 — максимизация, −1 — минимизация. */
    static boolean dominates(int a, int b, int[] dir) {
        boolean strict = false;
        for (int k = 0; k < K; k++) {
            int da = dir[k] * F[a][k], db = dir[k] * F[b][k];
            if (da < db) return false;
            if (da > db) strict = true;
        }
        return strict;
    }

    static List<Integer> pareto(int[] dir) {
        List<Integer> res = new ArrayList<>();
        for (int i = 0; i < N; i++) {
            boolean dom = false;
            for (int j = 0; j < N; j++) if (j != i && dominates(j, i, dir)) { dom = true; break; }
            if (!dom) res.add(i);
        }
        return res;
    }

    static String dirStr(int[] dir) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < K; k++) sb.append(k > 0 ? ", " : "").append("f").append(k + 1).append(dir[k] > 0 ? "->max" : "->min");
        return sb.toString();
    }

    static String rows(List<Integer> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) sb.append(i > 0 ? ", " : "").append(l.get(i) + 1);
        return sb.toString();
    }

    static void solve(int task, int[] dir) throws Exception {
        System.out.println("ПОДЗАДАЧА " + task + ": " + dirStr(dir));
        System.out.println("Матрица доминирования (строка i доминирует столбец j -> 'D'):");
        System.out.print("      ");
        for (int j = 0; j < N; j++) System.out.print("  " + (j + 1));
        System.out.println();
        for (int i = 0; i < N; i++) {
            System.out.print("  " + (i + 1) + "   ");
            for (int j = 0; j < N; j++) System.out.print("  " + (i == j ? "-" : dominates(i, j, dir) ? "D" : "."));
            System.out.println();
        }
        for (int i = 0; i < N; i++) {
            List<Integer> by = new ArrayList<>();
            for (int j = 0; j < N; j++) if (j != i && dominates(j, i, dir)) by.add(j);
            System.out.printf("  строка %d %s%n", i + 1, by.isEmpty() ? "не доминируется — паретооптимальна" : "доминируется строками " + rows(by));
        }
        List<Integer> p = pareto(dir);
        System.out.println("Множество Парето: строки " + rows(p));

        // нормировка критериев к [0;1] с учётом направления (1 — лучшее значение)
        double[][] u = new double[N][K];
        for (int k = 0; k < K; k++) {
            int mn = Integer.MAX_VALUE, mx = Integer.MIN_VALUE;
            for (int[] r : F) { mn = Math.min(mn, r[k]); mx = Math.max(mx, r[k]); }
            for (int i = 0; i < N; i++) {
                double v = (F[i][k] - mn) / (double) (mx - mn);
                u[i][k] = dir[k] > 0 ? v : 1 - v;
            }
        }
        System.out.println("Общий критерий на множестве Парето (нормированные критерии u):");
        System.out.println("  строка    u1     u2     u3   F_add  F_min  dist_ideal");
        int bAdd = -1, bMin = -1, bDist = -1;
        double vAdd = -1, vMin = -1, vDist = 1e9;
        for (int i : p) {
            double add = (u[i][0] + u[i][1] + u[i][2]) / 3;
            double min = Math.min(u[i][0], Math.min(u[i][1], u[i][2]));
            double dist = Math.sqrt(Math.pow(1 - u[i][0], 2) + Math.pow(1 - u[i][1], 2) + Math.pow(1 - u[i][2], 2));
            System.out.printf(Locale.US, "  %4d   %6.3f %6.3f %6.3f %6.3f %6.3f %8.3f%n", i + 1, u[i][0], u[i][1], u[i][2], add, min, dist);
            if (add > vAdd + 1e-12) { vAdd = add; bAdd = i; }
            if (min > vMin + 1e-12) { vMin = min; bMin = i; }
            if (dist < vDist - 1e-12) { vDist = dist; bDist = i; }
        }
        System.out.printf("  max F_add -> строка %d; max F_min -> строка %d; min dist -> строка %d%n%n", bAdd + 1, bMin + 1, bDist + 1);
        draw(dir, p, "task" + task + ".png", task);
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Исходные данные (табл. 1):");
        System.out.println("  N   f1  f2  f3");
        for (int i = 0; i < N; i++) System.out.printf("  %d   %2d  %2d  %2d%n", i + 1, F[i][0], F[i][1], F[i][2]);
        System.out.println();
        solve(1, new int[]{1, 1, 1});
        solve(2, new int[]{1, -1, -1});

        System.out.println("Множества Парето для всех комбинаций направлений:");
        for (int m = 0; m < 8; m++) {
            int[] dir = {(m & 4) == 0 ? 1 : -1, (m & 2) == 0 ? 1 : -1, (m & 1) == 0 ? 1 : -1};
            System.out.printf("  %-28s : строки %s%n", dirStr(dir), rows(pareto(dir)));
        }
        System.out.println();
        System.out.println("Рисунки сохранены: task1.png, task2.png");
    }

    // ------------------------------------------------------------------ рисунок: три проекции
    static void draw(int[] dir, List<Integer> p, String file, int task) throws Exception {
        int W = 1200, H = 430, pw = 340, ph = 300, top = 50;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);
        int[][] pairs = {{0, 1}, {0, 2}, {1, 2}};
        for (int q = 0; q < 3; q++) {
            int a = pairs[q][0], b = pairs[q][1];
            int L = 60 + q * 390;
            // оси 0..10
            g.setStroke(new BasicStroke(1f));
            g.setFont(new Font("Arial", Font.PLAIN, 12));
            for (int v = 0; v <= 10; v += 2) {
                int x = L + v * pw / 10, y = top + ph - v * ph / 10;
                g.setColor(new Color(230, 230, 230));
                g.drawLine(x, top, x, top + ph);
                g.drawLine(L, y, L + pw, y);
                g.setColor(Color.DARK_GRAY);
                g.drawString(String.valueOf(v), x - 4, top + ph + 16);
                g.drawString(String.valueOf(v), L - 18, y + 4);
            }
            g.setColor(Color.BLACK);
            g.setStroke(new BasicStroke(1.5f));
            g.drawLine(L, top + ph, L + pw, top + ph);
            g.drawLine(L, top, L, top + ph);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            String xl = "f" + (a + 1) + (dir[a] > 0 ? " → max" : " → min");
            String yl = "f" + (b + 1) + (dir[b] > 0 ? " → max" : " → min");
            g.drawString(xl, L + pw - g.getFontMetrics().stringWidth(xl), top + ph + 36);
            g.drawString(yl, L - 10, top - 12);
            // точки
            for (int i = 0; i < N; i++) {
                double x = L + F[i][a] * pw / 10.0, y = top + ph - F[i][b] * ph / 10.0;
                boolean in = p.contains(i);
                g.setColor(in ? new Color(200, 50, 40) : new Color(120, 120, 120));
                if (in) g.fill(new Ellipse2D.Double(x - 7, y - 7, 14, 14));
                else { g.setStroke(new BasicStroke(2f)); g.draw(new Ellipse2D.Double(x - 6, y - 6, 12, 12)); }
                g.setColor(Color.BLACK);
                g.setFont(new Font("Arial", Font.BOLD, 14));
                String lab = "";
                for (int j = 0; j < N; j++) if (F[j][a] == F[i][a] && F[j][b] == F[i][b]) lab += (lab.isEmpty() ? "" : ", ") + (j + 1);
                g.drawString(lab, (float) x + 8, (float) y - 6);
            }
        }
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(200, 50, 40));
        g.fill(new Ellipse2D.Double(60, H - 30, 12, 12));
        g.setColor(Color.BLACK);
        g.drawString("паретооптимальные решения", 80, H - 19);
        g.setColor(new Color(120, 120, 120));
        g.draw(new Ellipse2D.Double(330, H - 30, 12, 12));
        g.setColor(Color.BLACK);
        g.drawString("доминируемые решения", 350, H - 19);
        g.dispose();
        ImageIO.write(img, "png", new File(file));
    }
}
