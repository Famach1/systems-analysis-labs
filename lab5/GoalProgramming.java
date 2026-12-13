import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

/**
 * Лабораторная работа №5. Многокритериальное принятие решений методом целевого программирования.
 *
 * Модель (1)-(5):  Z = (2500 + d1)x1 + (1500 + d2)x2 -> max,
 *                  x1 + x2 <= 80 + r1,  x1 <= 70 + r2,  x2 <= 45 + r3,  x1, x2 >= 0.
 * Модель (16):     z = P1*d1m + P2*d4p + P3*(w1*d2m + w2*d3m) + P4*d1p -> min,
 *                  x1 + x2 + d1m - d1p = H,          (производственные возможности, цель P1)
 *                  x1 + d2m = S1,  x2 + d3m = S2,    (сбыт, цель P3)
 *                  x1 + x2 + d4m - d4p = H + 10,     (сверхурочные не более 10 ч, цель P2)
 *                  все переменные >= 0;  веса w1 : w2 пропорциональны прибыли с 1 м ткани.
 * Обе задачи решаются симплекс-методом (табличный, правило Бленда против зацикливания).
 *
 * Запуск: java GoalProgramming.java [номер варианта]   (по умолчанию 3)
 * Рисунок: goals.png.
 */
public class GoalProgramming {

    /** Таблица 1: d1, d2, r1, r2, r3 для вариантов 1..25. */
    static final int[][] VARIANTS = {
            {1000, 500, 20, 5, 10}, {0, 2000, 30, 10, 5}, {1000, 5000, 40, 10, 20}, {500, 0, 50, 30, 10},
            {3000, 200, 60, 20, 30}, {500, 3000, 70, 50, 10}, {500, 1000, 80, 40, 40}, {500, 100, 90, 40, 30},
            {1000, 0, 100, 60, 30}, {0, 0, 20, 10, 10}, {0, 1000, 30, 10, 10}, {0, 2000, 40, 15, 25},
            {2000, 2000, 50, 30, 10}, {0, 0, 60, 25, 20}, {3000, 3000, 70, 30, 5}, {500, 0, 80, 35, 20},
            {800, 1000, 80, 40, 5}, {2000, 500, 20, 10, 5}, {5000, 300, 20, 10, 5}, {500, 500, 30, 20, 30},
            {2000, 5000, 40, 5, 20}, {1000, 300, 50, 20, 45}, {0, 500, 60, 35, 30}, {0, 4000, 70, 35, 20},
            {2000, 2000, 80, 20, 20}};

    // ------------------------------------------------------------------ симплекс-метод
    /**
     * Минимизация c·x при A x = b, x >= 0, b >= 0, с заданным начальным допустимым базисом.
     * Возвращает значения переменных; протокол итераций пишется в log.
     */
    static double[] simplexMin(double[][] A, double[] b, double[] c, int[] basis, String[] names, StringBuilder log) {
        int m = A.length, n = c.length;
        double[][] T = new double[m][n + 1];
        for (int i = 0; i < m; i++) { System.arraycopy(A[i], 0, T[i], 0, n); T[i][n] = b[i]; }
        int[] B = basis.clone();
        for (int it = 1; it < 100; it++) {
            // оценки Δj = cB·A_j − c_j (для минимизации вводим столбец с Δj > 0)
            double[] delta = new double[n];
            double z = 0;
            for (int i = 0; i < m; i++) z += c[B[i]] * T[i][n];
            for (int j = 0; j < n; j++) {
                double s = 0;
                for (int i = 0; i < m; i++) s += c[B[i]] * T[i][j];
                delta[j] = s - c[j];
            }
            int enter = -1;
            for (int j = 0; j < n; j++) if (delta[j] > 1e-9) { enter = j; break; } // правило Бленда
            StringBuilder bs = new StringBuilder();
            for (int i = 0; i < m; i++) bs.append(i > 0 ? ", " : "").append(names[B[i]]).append(" = ").append(fmt(T[i][n]));
            log.append(String.format("  Итерация %d: базис {%s}; z = %s", it, bs, fmt(z)));
            if (enter < 0) { log.append(" — все оценки Δj <= 0, план оптимален\n"); break; }
            int leave = -1;
            double best = Double.MAX_VALUE;
            for (int i = 0; i < m; i++)
                if (T[i][enter] > 1e-9) {
                    double r = T[i][n] / T[i][enter];
                    if (r < best - 1e-9 || (Math.abs(r - best) <= 1e-9 && B[i] < B[leave])) { best = r; leave = i; }
                }
            if (leave < 0) throw new IllegalStateException("целевая функция не ограничена");
            log.append(String.format(" — вводим %s (Δ = %s), выводим %s%n", names[enter], fmt(delta[enter]), names[B[leave]]));
            double pv = T[leave][enter];
            for (int j = 0; j <= n; j++) T[leave][j] /= pv;
            for (int i = 0; i < m; i++)
                if (i != leave && Math.abs(T[i][enter]) > 1e-12) {
                    double k = T[i][enter];
                    for (int j = 0; j <= n; j++) T[i][j] -= k * T[leave][j];
                }
            B[leave] = enter;
        }
        double[] x = new double[n];
        for (int i = 0; i < m; i++) x[B[i]] = T[i][n];
        return x;
    }

    static String fmt(double v) {
        if (Math.abs(v) < 1e-9) v = 0;
        return String.format(Locale.US, "%.4f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public static void main(String[] args) throws Exception {
        int variant = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int[] p = VARIANTS[variant - 1];
        int d1 = p[0], d2 = p[1], r1 = p[2], r2 = p[3], r3 = p[4];
        double c1 = 2500 + d1, c2 = 1500 + d2;             // прибыль на 1 тыс. м
        double H = 80 + r1, S1 = 70 + r2, S2 = 45 + r3;  // часы, сбыт (тыс. м)
        System.out.printf("Вариант %d: d1=%d d2=%d r1=%d r2=%d r3=%d%n%n", variant, d1, d2, r1, r2, r3);

        // ---- модель (1)-(5): max Z <=> min (-Z), слабые переменные s1, s2, s3
        System.out.println("МОДЕЛЬ ЛИНЕЙНОГО ПРОГРАММИРОВАНИЯ (1)-(5)");
        System.out.printf("Z = %sx1 + %sx2 -> max;  x1 + x2 <= %s;  x1 <= %s;  x2 <= %s%n",
                fmt(c1), fmt(c2), fmt(H), fmt(S1), fmt(S2));
        String[] n1 = {"x1", "x2", "s1", "s2", "s3"};
        double[][] A1 = {{1, 1, 1, 0, 0}, {1, 0, 0, 1, 0}, {0, 1, 0, 0, 1}};
        StringBuilder log1 = new StringBuilder();
        double[] x = simplexMin(A1, new double[]{H, S1, S2}, new double[]{-c1, -c2, 0, 0, 0}, new int[]{2, 3, 4}, n1, log1);
        System.out.print(log1);
        double Zlp = c1 * x[0] + c2 * x[1];
        System.out.printf("Оптимум: x1 = %s, x2 = %s, Z = %s у.е.%n%n", fmt(x[0]), fmt(x[1]), fmt(Zlp));

        // ---- модель (16)
        long g = gcd((long) c1, (long) c2);
        double w1 = c1 / g, w2 = c2 / g;
        System.out.println("МОДЕЛЬ ЦЕЛЕВОГО ПРОГРАММИРОВАНИЯ (16)");
        System.out.printf("z = P1*d1- + P2*d4+ + P3*(%s*d2- + %s*d3-) + P4*d1+ -> min%n", fmt(w1), fmt(w2));
        System.out.printf("x1 + x2 + d1- - d1+ = %s;  x1 + d2- = %s;  x2 + d3- = %s;  x1 + x2 + d4- - d4+ = %s%n%n",
                fmt(H), fmt(S1), fmt(S2), fmt(H + 10));
        String[] n2 = {"x1", "x2", "d1-", "d1+", "d2-", "d3-", "d4-", "d4+"};
        double[][] A2 = {
                {1, 1, 1, -1, 0, 0, 0, 0},
                {1, 0, 0, 0, 1, 0, 0, 0},
                {0, 1, 0, 0, 0, 1, 0, 0},
                {1, 1, 0, 0, 0, 0, 1, -1}};
        double[] b2 = {H, S1, S2, H + 10};
        double[][] PS = {{1000, 100, 10.0 / 4, 1}, {1000000, 10000, 100.0 / 4, 1}};
        double[][] sols = new double[2][];
        for (int k = 0; k < 2; k++) {
            double P1 = PS[k][0], P2 = PS[k][1], P3 = PS[k][2], P4 = PS[k][3];
            double[] c = {0, 0, P1, P4, P3 * w1, P3 * w2, 0, P2};
            System.out.printf("Решение %d: P1 = %s, P2 = %s, P3 = %s, P4 = %s%n", k + 1, fmt(P1), fmt(P2), fmt(P3), fmt(P4));
            StringBuilder log = new StringBuilder();
            double[] y = simplexMin(A2, b2, c, new int[]{2, 4, 5, 6}, n2, log);
            System.out.print(log);
            double z = 0;
            for (int j = 0; j < c.length; j++) z += c[j] * y[j];
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < n2.length; j++) sb.append(n2[j]).append(" = ").append(fmt(y[j])).append(j < n2.length - 1 ? ", " : "");
            System.out.println("  " + sb);
            System.out.printf("  z = %s;  прибыль = %s у.е.;  часов работы = %s (сверхурочных %s)%n%n",
                    fmt(z), fmt(c1 * y[0] + c2 * y[1]), fmt(y[0] + y[1]), fmt(y[3]));
            sols[k] = y;
        }

        // ---- экономический анализ: прибыль при разной длительности сверхурочных работ
        System.out.println("Прибыль в зависимости от числа сверхурочных часов (сбыт выполняется в порядке выгодности):");
        System.out.println("  сверхур., ч    x1      x2     прибыль");
        for (int ot = 0; ot <= 30; ot += 5) {
            double cap = H + ot;
            double[] best = c2 >= c1 ? new double[]{0, Math.min(S2, cap)} : new double[]{Math.min(S1, cap), 0};
            if (c2 >= c1) best[0] = Math.min(S1, cap - best[1]); else best[1] = Math.min(S2, cap - best[0]);
            System.out.printf(Locale.US, "  %8d   %7.1f %7.1f %11.0f%n", ot, best[0], best[1], c1 * best[0] + c2 * best[1]);
        }
        draw(H, S1, S2, x, sols[0], new File("goals.png"));
        System.out.println();
        System.out.println("Рисунок сохранён: goals.png");
    }

    static long gcd(long a, long b) { return b == 0 ? a : gcd(b, a % b); }

    // ------------------------------------------------------------------ рисунок
    static void draw(double H, double S1, double S2, double[] lp, double[] gp, File file) throws Exception {
        int W = 900, Hh = 600, L = 80, T = 40, Wp = 760, Hp = 480;
        double xmax = 140, ymax = 90;
        BufferedImage img = new BufferedImage(W, Hh + 30, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, Hh + 30);
        java.util.function.BiFunction<Double, Double, Point2D> M = (a, b) ->
                new Point2D.Double(L + a / xmax * Wp, T + Hp - b / ymax * Hp);
        // ОДР задачи ЛП
        Path2D poly = new Path2D.Double();
        double[][] pts = {{0, 0}, {S1, 0}, {S1, Math.min(S2, H - S1)}, {H - S2, S2}, {0, S2}};
        for (int i = 0; i < pts.length; i++) {
            Point2D q = M.apply(pts[i][0], pts[i][1]);
            if (i == 0) poly.moveTo(q.getX(), q.getY()); else poly.lineTo(q.getX(), q.getY());
        }
        poly.closePath();
        g.setColor(new Color(205, 228, 250));
        g.fill(poly);
        // сетка и оси
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        for (int v = 0; v <= xmax; v += 10) {
            Point2D q = M.apply((double) v, 0.0);
            g.setColor(new Color(225, 225, 225)); g.draw(new Line2D.Double(q.getX(), T, q.getX(), T + Hp));
            g.setColor(Color.DARK_GRAY); g.drawString(String.valueOf(v), (float) q.getX() - 8, T + Hp + 18);
        }
        for (int v = 10; v <= ymax; v += 10) {
            Point2D q = M.apply(0.0, (double) v);
            g.setColor(new Color(225, 225, 225)); g.draw(new Line2D.Double(L, q.getY(), L + Wp, q.getY()));
            g.setColor(Color.DARK_GRAY); g.drawString(String.valueOf(v), L - 28, (float) q.getY() + 5);
        }
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(L, T + Hp, L + Wp, T + Hp);
        g.drawLine(L, T, L, T + Hp);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("x1, тыс. м", L + Wp - 70, T + Hp + 38);
        g.drawString("x2, тыс. м", L - 30, T - 12);
        // линии целей
        Object[][] lines = {
                {new double[]{0, H, H, 0}, new Color(40, 100, 190), "x1 + x2 = " + fmt(H) + " (P1)", false},
                {new double[]{H + 10 - ymax, ymax, H + 10, 0}, new Color(130, 60, 170), "x1 + x2 = " + fmt(H + 10) + " (P2)", true},
                {new double[]{S1, 0, S1, ymax}, new Color(200, 60, 50), "x1 = " + fmt(S1) + " (P3)", true},
                {new double[]{0, S2, xmax, S2}, new Color(220, 120, 30), "x2 = " + fmt(S2) + " (P3)", true}};
        g.setClip(L, T, Wp, Hp);
        for (Object[] ln : lines) {
            double[] c = (double[]) ln[0];
            g.setColor((Color) ln[1]);
            g.setStroke((Boolean) ln[3]
                    ? new BasicStroke(2.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{9f, 6f}, 0f)
                    : new BasicStroke(2.5f));
            g.draw(new Line2D.Double(M.apply(c[0], c[1]), M.apply(c[2], c[3])));
        }
        g.setClip(null);
        // точки решений
        g.setStroke(new BasicStroke(1.5f));
        Point2D a = M.apply(lp[0], lp[1]), b = M.apply(gp[0], gp[1]);
        g.setColor(new Color(40, 100, 190));
        g.fill(new Ellipse2D.Double(a.getX() - 7, a.getY() - 7, 14, 14));
        g.setColor(new Color(30, 140, 60));
        g.fill(new Rectangle2D.Double(b.getX() - 7, b.getY() - 7, 14, 14));
        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("ЛП: (" + fmt(lp[0]) + "; " + fmt(lp[1]) + ")", (float) a.getX() - 150, (float) a.getY() - 12);
        g.drawString("ЦП: (" + fmt(gp[0]) + "; " + fmt(gp[1]) + ")", (float) b.getX() + 12, (float) b.getY() - 12);
        // легенда
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        int lx = L, ly = Hh + 10;
        for (Object[] ln : lines) {
            String s = (String) ln[2];
            g.setColor((Color) ln[1]);
            g.fillRect(lx, ly - 7, 24, 5);
            g.setColor(Color.BLACK);
            g.drawString(s, lx + 30, ly);
            lx += g.getFontMetrics().stringWidth(s) + 55;
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }
}
