import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

/**
 * Лабораторная работа №4. Взаимозамены и компромиссы.
 *
 * Задача 1: R(x) = (-4 + a)x^2 + (24 + b)x + c,  C(x) = (2 + d)x + (12 + e),
 *           P(x) = R(x) - C(x) -> max (экстремум и маргинальный анализ MR = MC).
 * Задача 2: Z = (0.2x1 + a1) + (0.3x2 + a2) -> max,
 *           (x1 + b1) + (2x2 + b2) <= 100 + b3   (ресурс R1 — рабочее время),
 *           (x1 + d1) + (x2 + d2)  <= 80 + d3    (ресурс R2 — ёмкость печи),
 *           x1, x2 >= 0. Решение графическим методом (перебор вершин ОДР),
 *           теневые цены — маргинальным методом и решением модифицированных задач.
 *
 * Запуск: java Tradeoffs.java [номер варианта]   (по умолчанию 3)
 * Рисунки: task1.png (доход, затраты, прибыль), task2.png (область допустимых решений).
 */
public class Tradeoffs {

    /** Таблица 1 методических указаний: a b c d e a1 a2 b1 b2 b3 d1 d2 d3. */
    static final double[][] VARIANTS = {
            {1, 2, 0, 1, 0, 0.1, 0.1, 0, 1, 10, 0, 1, 10},
            {0, -5, 3, 0, 1, 0, 0.1, 1, 0, 5, 1, 0, 20},
            {2, 5, 5, 1, 0, 0.1, 0, 0, 1, 20, 0, 1, 30},
            {1, 3, 0, 0, 1, 0.1, 0.1, 1, 0, -5, 1, 0, -10},
            {0, -3, 3, 2, 1, 0, 0, 0, 1, -10, 0, 1, -20},
            {2, 10, 5, 1, 2, 0.1, 0, 1, 0, 0, 1, 0, -30},
            {1, 0, 0, -1, 0, 0, 0.1, 0, 0, 10, 0, 1, 10},
            {0, 2, 3, -1, 2, 0.2, 0.2, 1, 0, -10, 1, 0, 20},
            {2, -2, 5, -1, 1, 0.2, 0, 0, 1, 20, 0, 1, 30},
            {1, -5, 0, 0, -1, 0, 0.2, 1, 0, -20, 1, 0, 40},
            {0, -3, 3, 2, -2, -0.1, 0, 0, 1, 10, 0, 1, 50},
            {2, -4, 5, 5, 1, 0, -0.1, 1, 1, 0, 1, 0, -10},
            {1, -6, 0, 3, 0, -0.1, -0.1, 0, 1, 20, 0, 1, 0},
            {0, 6, 3, 2, -1, 0, 0.1, 1, 0, 15, 1, 0, 10},
            {2, 3, 5, 4, 4, 0.3, 0, 1, 1, 10, 0, 1, 20},
            {1, -3, 0, 3, 2, 0, 0.3, 1, 0, -10, 1, 0, 30},
            {0, 7, 3, 2, 3, 0.1, 0.3, 0, 1, -20, 0, 1, 10},
            {2, 5, 5, 0, 5, 0.1, 0.2, 0, 0, 10, 1, 0, 20},
            {1, -9, 0, 5, 5, 0.1, -0.1, 1, 1, 30, 0, 1, 30},
            {0, 4, 3, 3, 2, 0, 0.1, 0, 0, 40, 1, 0, 10},
            {2, 6, 5, 1, -3, 0.3, -0.1, 1, 0, -30, 0, 1, 20},
            {1, -6, 5, 3, -5, 0.2, 0.1, 0, 1, -20, 1, 0, 50},
            {0, 3, 3, 0, 3, 0.1, 0.2, 1, 2, 30, 0, 1, 30},
            {2, 2, 0, 2, 5, 0.3, -0.1, 2, 1, 10, 1, 0, -10},
            {1, 1, 3, 1, 4, 0.1, 0.1, 2, 2, 20, 0, 1, 20}};

    // ---------------------------------------------------------------- задача 1
    static double qa, qb, qc, ca, cb; // R = qa x^2 + qb x + qc, C = ca x + cb

    static double R(double x) { return qa * x * x + qb * x + qc; }
    static double C(double x) { return ca * x + cb; }
    static double P(double x) { return R(x) - C(x); }

    // ---------------------------------------------------------------- задача 2
    /** Ограничения вида g1*x1 + g2*x2 <= h. */
    record Constraint(double g1, double g2, double h) {}
    record Solution(double x1, double x2, double z, List<double[]> vertices) {}

    static double c1 = 0.2, c2 = 0.3, c0;

    static Solution solveLP(List<Constraint> cons) {
        List<Constraint> all = new ArrayList<>(cons);
        all.add(new Constraint(-1, 0, 0)); // x1 >= 0
        all.add(new Constraint(0, -1, 0)); // x2 >= 0
        List<double[]> vertices = new ArrayList<>();
        for (int i = 0; i < all.size(); i++)
            for (int j = i + 1; j < all.size(); j++) {
                Constraint p = all.get(i), q = all.get(j);
                double det = p.g1 * q.g2 - p.g2 * q.g1;
                if (Math.abs(det) < 1e-12) continue;
                double x1 = (p.h * q.g2 - p.g2 * q.h) / det;
                double x2 = (p.g1 * q.h - p.h * q.g1) / det;
                boolean ok = true;
                for (Constraint r : all) if (r.g1 * x1 + r.g2 * x2 > r.h + 1e-9) { ok = false; break; }
                if (ok && vertices.stream().noneMatch(v -> Math.abs(v[0] - x1) < 1e-9 && Math.abs(v[1] - x2) < 1e-9))
                    vertices.add(new double[]{x1, x2});
            }
        double[] best = null;
        double bestZ = -Double.MAX_VALUE;
        for (double[] v : vertices) {
            double z = c1 * v[0] + c2 * v[1] + c0;
            if (z > bestZ + 1e-12) { bestZ = z; best = v; }
        }
        return new Solution(best[0], best[1], bestZ, vertices);
    }

    static String f(double v) { if (Math.abs(v) < 1e-12) v = 0; return String.format(Locale.US, "%.4f", v).replaceAll("0+$", "").replaceAll("\\.$", ""); }

    public static void main(String[] args) throws Exception {
        int variant = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        double[] p = VARIANTS[variant - 1];
        double a = p[0], b = p[1], c = p[2], d = p[3], e = p[4];
        double a1 = p[5], a2 = p[6], b1 = p[7], b2 = p[8], b3 = p[9], d1 = p[10], d2 = p[11], d3 = p[12];
        System.out.println("Вариант " + variant + ": a=" + f(a) + " b=" + f(b) + " c=" + f(c) + " d=" + f(d) + " e=" + f(e)
                + "; a1=" + f(a1) + " a2=" + f(a2) + " b1=" + f(b1) + " b2=" + f(b2) + " b3=" + f(b3)
                + " d1=" + f(d1) + " d2=" + f(d2) + " d3=" + f(d3));
        System.out.println();

        // ---- Задача 1
        qa = -4 + a; qb = 24 + b; qc = c; ca = 2 + d; cb = 12 + e;
        System.out.println("ЗАДАЧА 1");
        System.out.printf("R(x) = %sx^2 + %sx + %s,  C(x) = %sx + %s%n", f(qa), f(qb), f(qc), f(ca), f(cb));
        System.out.printf("P(x) = %sx^2 + %sx %s %s%n", f(qa), f(qb - ca), qc - cb < 0 ? "-" : "+", f(Math.abs(qc - cb)));
        double xs = -(qb - ca) / (2 * qa);
        System.out.printf("Экстремум: P'(x) = %sx + %s = 0  ->  x* = %s,  P''(x) = %s%n",
                f(2 * qa), f(qb - ca), f(xs), f(2 * qa));
        System.out.printf("P(x*) = %s,  R(x*) = %s,  C(x*) = %s%n", f(P(xs)), f(R(xs)), f(C(xs)));
        double xm = (ca - qb) / (2 * qa);
        System.out.printf("Маргинальный анализ: MR = %sx + %s, MC = %s; MR = MC -> x = %s, P = %s%n",
                f(2 * qa), f(qb), f(ca), f(xm), f(P(xm)));
        double A = qa, B = qb - ca, Cc = qc - cb, disc = B * B - 4 * A * Cc;
        double xr1 = Double.NaN, xr2 = Double.NaN;
        if (disc >= 0) {
            xr1 = (-B + Math.sqrt(disc)) / (2 * A);
            xr2 = (-B - Math.sqrt(disc)) / (2 * A);
            System.out.printf("Точки безубыточности P(x) = 0: x = %s и x = %s%n", f(Math.min(xr1, xr2)), f(Math.max(xr1, xr2)));
        }
        double xR = -qb / (2 * qa);
        System.out.printf("Максимум дохода: x = %s, R = %s (прибыль при этом %s)%n", f(xR), f(R(xR)), f(P(xR)));
        System.out.println("Таблица значений:");
        System.out.println("   x      R(x)      C(x)      P(x)      MR      MC");
        for (int x = 0; x <= 14; x++)
            System.out.printf(Locale.US, "%4d %9.2f %9.2f %9.2f %7.2f %7.2f%n", x, R(x), C(x), P(x), 2 * qa * x + qb, ca);
        System.out.println();
        drawTask1(xs, Math.min(xr1, xr2), Math.max(xr1, xr2), new File("task1.png"));

        // ---- Задача 2
        c0 = a1 + a2;
        double R1 = 100 + b3 - b1 - b2, R2 = 80 + d3 - d1 - d2;
        System.out.println("ЗАДАЧА 2");
        System.out.printf("Z = 0.2x1 + 0.3x2 + %s -> max;  x1 + 2x2 <= %s (R1);  x1 + x2 <= %s (R2);  x1, x2 >= 0%n",
                f(c0), f(R1), f(R2));
        Solution s = solveLP(List.of(new Constraint(1, 2, R1), new Constraint(1, 1, R2)));
        System.out.println("Вершины ОДР и значения Z:");
        for (double[] v : s.vertices)
            System.out.printf("  (%s; %s)  Z = %s%n", f(v[0]), f(v[1]), f(c1 * v[0] + c2 * v[1] + c0));
        System.out.printf("Оптимум: x1* = %s, x2* = %s, Z* = %s%n%n", f(s.x1), f(s.x2), f(s.z));

        // Маргинальный метод: на оптимуме оба ограничения активны:
        // x1 + 2x2 = R1, x1 + x2 = R2  ->  x2 = R1 - R2, x1 = 2R2 - R1,
        // Z = 0.2(2R2 - R1) + 0.3(R1 - R2) + c0 = 0.1 R1 + 0.1 R2 + c0.
        double kR1 = -c1 + c2, kR2 = 2 * c1 - c2;
        System.out.printf("Z(R1, R2) = %s*R1 + %s*R2 + %s  ->  dZ/dR1 = %s, dZ/dR2 = %s%n",
                f(kR1), f(kR2), f(c0), f(kR1), f(kR2));
        System.out.printf("Область действия: x1 = 2R2 - R1 >= 0, x2 = R1 - R2 >= 0  ->  %s <= R1 <= %s, %s <= R2 <= %s%n",
                f(R2), f(2 * R2), f(R1 / 2), f(R1));
        Solution s1 = solveLP(List.of(new Constraint(1, 2, R1 + 1), new Constraint(1, 1, R2)));
        Solution s2 = solveLP(List.of(new Constraint(1, 2, R1), new Constraint(1, 1, R2 + 1)));
        System.out.printf("R1 + 1 = %s: x* = (%s; %s), Z = %s, теневая цена R1 = %s%n",
                f(R1 + 1), f(s1.x1), f(s1.x2), f(s1.z), f(s1.z - s.z));
        System.out.printf("R2 + 1 = %s: x* = (%s; %s), Z = %s, теневая цена R2 = %s%n",
                f(R2 + 1), f(s2.x1), f(s2.x2), f(s2.z), f(s2.z - s.z));
        System.out.printf("Максимальный прирост Z в пределах области действия: по R1 %s (до R1 = %s), по R2 %s (до R2 = %s)%n",
                f(kR1 * (2 * R2 - R1)), f(2 * R2), f(kR2 * (R1 - R2)), f(R1));
        System.out.println();
        System.out.println("Зависимость Z от увеличения ресурса (прирост ΔR):");
        System.out.println("   ΔR    Z(R1+ΔR)   Z(R2+ΔR)");
        for (int dR : new int[]{0, 1, 5, 10, 20, 50, 99, 120})
            System.out.printf(Locale.US, "%5d %10.2f %10.2f%n", dR,
                    solveLP(List.of(new Constraint(1, 2, R1 + dR), new Constraint(1, 1, R2))).z,
                    solveLP(List.of(new Constraint(1, 2, R1), new Constraint(1, 1, R2 + dR))).z);
        drawTask2(R1, R2, s, new File("task2.png"));
        System.out.println();
        System.out.println("Рисунки сохранены: task1.png, task2.png");
    }

    // ---------------------------------------------------------------- рисунки
    static Graphics2D canvas(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    static void axes(Graphics2D g, int L, int T, int Wp, int Hp, double xmin, double xmax, double ymin, double ymax,
                     double xstep, double ystep, String xl, String yl) {
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        for (double x = Math.ceil(xmin / xstep) * xstep; x <= xmax + 1e-9; x += xstep) {
            int px = L + (int) Math.round((x - xmin) / (xmax - xmin) * Wp);
            g.setColor(new Color(230, 230, 230)); g.drawLine(px, T, px, T + Hp);
            g.setColor(Color.DARK_GRAY);
            String s = f(x); g.drawString(s, px - g.getFontMetrics().stringWidth(s) / 2, T + Hp + 18);
        }
        for (double y = Math.ceil(ymin / ystep) * ystep; y <= ymax + 1e-9; y += ystep) {
            int py = T + Hp - (int) Math.round((y - ymin) / (ymax - ymin) * Hp);
            g.setColor(new Color(230, 230, 230)); g.drawLine(L, py, L + Wp, py);
            g.setColor(Color.DARK_GRAY);
            String s = f(y); g.drawString(s, L - 8 - g.getFontMetrics().stringWidth(s), py + 5);
        }
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.5f));
        int y0 = T + Hp - (int) Math.round((0 - ymin) / (ymax - ymin) * Hp);
        g.drawLine(L, y0, L + Wp, y0);
        g.drawLine(L, T, L, T + Hp);
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString(xl, L + Wp - g.getFontMetrics().stringWidth(xl), T + Hp + 38);
        g.drawString(yl, L - 40, T - 10);
    }

    static void drawTask1(double xs, double xb1, double xb2, File file) throws Exception {
        int W = 900, H = 520, L = 80, T = 40, Wp = 780, Hp = 420;
        double xmin = 0, xmax = 14, ymin = -20, ymax = 120;
        BufferedImage img = new BufferedImage(W, H + 30, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas(img);
        axes(g, L, T, Wp, Hp, xmin, xmax, ymin, ymax, 1, 20, "x", "у.е.");
        java.util.function.DoubleUnaryOperator[] fn = {Tradeoffs::R, Tradeoffs::C, Tradeoffs::P};
        Color[] col = {new Color(40, 100, 190), new Color(200, 60, 50), new Color(30, 140, 60)};
        String[] name = {"доход R(x)", "затраты C(x)", "прибыль P(x) = R(x) − C(x)"};
        for (int k = 0; k < 3; k++) {
            Path2D path = new Path2D.Double();
            for (int i = 0; i <= 400; i++) {
                double x = xmin + (xmax - xmin) * i / 400.0, y = fn[k].applyAsDouble(x);
                double px = L + (x - xmin) / (xmax - xmin) * Wp, py = T + Hp - (y - ymin) / (ymax - ymin) * Hp;
                if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
            }
            g.setColor(col[k]);
            g.setStroke(new BasicStroke(3f));
            g.draw(path);
        }
        // оптимум
        double px = L + (xs - xmin) / (xmax - xmin) * Wp;
        double pyP = T + Hp - (P(xs) - ymin) / (ymax - ymin) * Hp, pyR = T + Hp - (R(xs) - ymin) / (ymax - ymin) * Hp,
                pyC = T + Hp - (C(xs) - ymin) / (ymax - ymin) * Hp, py0 = T + Hp - (0 - ymin) / (ymax - ymin) * Hp;
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{6f, 5f}, 0f));
        g.draw(new Line2D.Double(px, py0, px, pyR));
        g.setStroke(new BasicStroke(1.5f));
        for (double py : new double[]{pyP, pyR, pyC}) g.fill(new Ellipse2D.Double(px - 5, py - 5, 10, 10));
        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.drawString("x* = " + f(xs) + ", P* = " + f(P(xs)), (float) px + 12, (float) pyP + 55);
        for (double xb : new double[]{xb1, xb2}) {
            double bx = L + (xb - xmin) / (xmax - xmin) * Wp;
            g.setColor(new Color(30, 140, 60));
            g.draw(new Ellipse2D.Double(bx - 5, py0 - 5, 10, 10));
        }
        // легенда
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        int lx = L + 20;
        for (int k = 0; k < 3; k++) {
            g.setColor(col[k]);
            g.fillRect(lx, H + 4, 24, 5);
            g.setColor(Color.BLACK);
            g.drawString(name[k], lx + 30, H + 12);
            lx += g.getFontMetrics().stringWidth(name[k]) + 70;
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }

    static void drawTask2(double R1, double R2, Solution s, File file) throws Exception {
        int W = 900, H = 560, L = 80, T = 40, Wp = 780, Hp = 460;
        double xmin = 0, xmax = 130, ymin = 0, ymax = 70;
        BufferedImage img = new BufferedImage(W, H + 30, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = canvas(img);
        java.util.function.BiFunction<Double, Double, Point2D> M = (x, y) ->
                new Point2D.Double(L + (x - xmin) / (xmax - xmin) * Wp, T + Hp - (y - ymin) / (ymax - ymin) * Hp);
        // ОДР
        List<double[]> vs = new ArrayList<>(s.vertices);
        double cx = vs.stream().mapToDouble(v -> v[0]).average().orElse(0), cy = vs.stream().mapToDouble(v -> v[1]).average().orElse(0);
        vs.sort(Comparator.comparingDouble(v -> Math.atan2(v[1] - cy, v[0] - cx)));
        Path2D poly = new Path2D.Double();
        for (int i = 0; i < vs.size(); i++) {
            Point2D q = M.apply(vs.get(i)[0], vs.get(i)[1]);
            if (i == 0) poly.moveTo(q.getX(), q.getY()); else poly.lineTo(q.getX(), q.getY());
        }
        poly.closePath();
        g.setColor(new Color(200, 225, 250));
        g.fill(poly);
        axes(g, L, T, Wp, Hp, xmin, xmax, ymin, ymax, 10, 10, "x1", "x2");
        // прямые ограничений
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(new Color(40, 100, 190));
        Point2D a1 = M.apply(0.0, R1 / 2), a2 = M.apply(Math.min(R1, xmax), (R1 - Math.min(R1, xmax)) / 2);
        g.draw(new Line2D.Double(a1, a2));
        g.setColor(new Color(200, 60, 50));
        Point2D b1 = M.apply(0.0, Math.min(R2, ymax)), b2 = M.apply(R2, 0.0);
        g.draw(new Line2D.Double(M.apply(R2 - Math.min(R2, ymax), Math.min(R2, ymax)), b2));
        // линия уровня Z = Z*
        g.setColor(new Color(30, 140, 60));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 6f}, 0f));
        double zz = s.z - c0;
        g.draw(new Line2D.Double(M.apply(0.0, zz / c2), M.apply(Math.min(zz / c1, xmax), (zz - c1 * Math.min(zz / c1, xmax)) / c2)));
        // вершины
        g.setStroke(new BasicStroke(1.5f));
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        for (double[] v : s.vertices) {
            Point2D q = M.apply(v[0], v[1]);
            boolean opt = Math.abs(v[0] - s.x1) < 1e-9 && Math.abs(v[1] - s.x2) < 1e-9;
            g.setColor(opt ? Color.BLACK : Color.DARK_GRAY);
            g.fill(new Ellipse2D.Double(q.getX() - (opt ? 6 : 4), q.getY() - (opt ? 6 : 4), opt ? 12 : 8, opt ? 12 : 8));
            String t = "(" + f(v[0]) + "; " + f(v[1]) + ")";
            if (opt) { g.setFont(new Font("Arial", Font.BOLD, 14)); t = "x* = " + t + ", Z* = " + f(s.z); }
            double tx = q.getX() + 8, ty = q.getY() - 8;
            if (v[1] == 0 && v[0] > 0) { tx = q.getX() - 75; ty = q.getY() - 10; }
            g.drawString(t, (float) tx, (float) ty);
            g.setFont(new Font("Arial", Font.PLAIN, 13));
        }
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        String[] name = {"x1 + 2x2 = " + f(R1) + " (R1)", "x1 + x2 = " + f(R2) + " (R2)", "Z = " + f(s.z) + " (линия уровня)"};
        Color[] col = {new Color(40, 100, 190), new Color(200, 60, 50), new Color(30, 140, 60)};
        int lx = L + 20;
        for (int k = 0; k < 3; k++) {
            g.setColor(col[k]);
            g.fillRect(lx, H + 4, 24, 5);
            g.setColor(Color.BLACK);
            g.drawString(name[k], lx + 30, H + 12);
            lx += g.getFontMetrics().stringWidth(name[k]) + 70;
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }
}
