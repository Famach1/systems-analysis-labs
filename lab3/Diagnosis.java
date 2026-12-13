import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Locale;

/**
 * Лабораторная работа №3. Диагностические модели принятия решений
 * (вероятностная модель на основе усечённого базиса Ледли–Ластеда).
 *
 * Запуск:  java Diagnosis.java [номер варианта] [P(d1) P(d2) P(d3)]
 *   по умолчанию: вариант 3, новые P(dj) = 0.30 0.40 0.30.
 *
 * Шаги (по порядку выполнения работы):
 *   1) диагностическая вероятностная таблица (табл. 2б) — числа наблюдений;
 *   2) совместные P(Si,dj) и безусловные P(Si), P(dj) (табл. 3);
 *   3) условные P(Si/dj) по (1) и P(dj/Si) по (2) (табл. 4а, 4б);
 *   4) промежуточная корректировка: новые P(dj), апостериорные P(dj/Si) по формуле Байеса (3);
 *   5) окончательная корректировка: пересчёт P(Si/dj) по (2) и (1) и проверка модели по (3).
 * Также сохраняется рисунок chart.png с диаграммой P(dj/S2), P(dj/S3) до и после корректировки.
 */
public class Diagnosis {

    /** N для вариантов 1..25 (таблица в порядке выполнения работы). */
    static final int[] N = {50, 100, 150, 200, 250, 300, 120, 180, 230, 280,
            -30, -50, -70, -100, -120, -150, -180, -200, 20, 170,
            -20, -80, 160, 220, -180};

    static final int S = 4, D = 4; // комплексы симптомов S0..S3 и причин d0..d3

    static long gcd(long a, long b) { return b == 0 ? Math.abs(a) : gcd(b, a % b); }

    static String frac(long a, long b) {
        if (a == 0) return "0";
        long g = gcd(a, b);
        a /= g; b /= g;
        return b == 1 ? String.valueOf(a) : a + "/" + b;
    }

    static void printMatrix(String title, double[][] m, double[] rowExtra, String rowExtraName,
                            double[] colExtra, String colExtraName) {
        System.out.println(title);
        System.out.printf("%-8s", "dj\\Si");
        for (int i = 0; i < S; i++) System.out.printf("%10s", "S" + i);
        if (rowExtra != null) System.out.printf("%10s", rowExtraName);
        System.out.println();
        for (int j = 0; j < D; j++) {
            System.out.printf("%-8s", "d" + j);
            for (int i = 0; i < S; i++) System.out.printf("%10.4f", m[j][i]);
            if (rowExtra != null) System.out.printf("%10.4f", rowExtra[j]);
            System.out.println();
        }
        if (colExtra != null) {
            System.out.printf("%-8s", colExtraName);
            for (int i = 0; i < S; i++) System.out.printf("%10.4f", colExtra[i]);
            System.out.println();
        }
        System.out.println();
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        int variant = args.length > 0 ? Integer.parseInt(args[0]) : 3;
        int n = N[variant - 1];
        double[] newPd = {0, 0.30, 0.40, 0.30};
        if (args.length >= 4) for (int j = 1; j <= 3; j++) newPd[j] = Double.parseDouble(args[j]);
        System.out.println("Вариант " + variant + ", n = " + n);
        System.out.println();

        // ---- Шаг 1. Табл. 2б: число наблюдений cnt[dj][Si] по табл. 2а
        long[][] cnt = new long[D][S];
        cnt[1][1] = 600 + n; cnt[1][2] = 300 - n; cnt[1][3] = 300 + n;
        cnt[2][2] = 300 - n; cnt[2][3] = 300 + n;
        cnt[3][2] = 400 - n; cnt[3][3] = 200 + n;
        long[] rowSum = new long[D], colSum = new long[S];
        long total = 0;
        for (int j = 0; j < D; j++) for (int i = 0; i < S; i++) {
            rowSum[j] += cnt[j][i]; colSum[i] += cnt[j][i]; total += cnt[j][i];
        }
        System.out.println("Шаг 1. Диагностическая вероятностная таблица (число случаев)");
        System.out.printf("%-8s%8s%8s%8s%8s%8s%n", "dj\\Si", "S0", "S1", "S2", "S3", "Сумма");
        for (int j = 0; j < D; j++) {
            System.out.printf("%-8s", "d" + j);
            for (int i = 0; i < S; i++) System.out.printf("%8d", cnt[j][i]);
            System.out.printf("%8d%n", rowSum[j]);
        }
        System.out.printf("%-8s", "Сумма");
        for (int i = 0; i < S; i++) System.out.printf("%8d", colSum[i]);
        System.out.printf("%8d%n%n", total);

        // ---- Шаг 2. Совместные и безусловные вероятности
        double[][] joint = new double[D][S];
        double[] pd = new double[D], ps = new double[S];
        System.out.println("Шаг 2. Совместные P(Si,dj) и безусловные вероятности (дроби)");
        for (int j = 0; j < D; j++) {
            StringBuilder sb = new StringBuilder(String.format("%-8s", "d" + j));
            for (int i = 0; i < S; i++) {
                joint[j][i] = (double) cnt[j][i] / total;
                sb.append(String.format("%10s", frac(cnt[j][i], total)));
            }
            pd[j] = (double) rowSum[j] / total;
            sb.append(String.format("%10s", frac(rowSum[j], total)));
            System.out.println(sb);
        }
        StringBuilder sbp = new StringBuilder(String.format("%-8s", "P(Si)"));
        for (int i = 0; i < S; i++) { ps[i] = (double) colSum[i] / total; sbp.append(String.format("%10s", frac(colSum[i], total))); }
        System.out.println(sbp);
        System.out.println();
        printMatrix("Шаг 2. Те же вероятности, десятичные", joint, pd, "P(dj)", ps, "P(Si)");

        // ---- Шаг 3. Условные вероятности
        double[][] sGd = new double[D][S], dGs = new double[D][S];
        System.out.println("Шаг 3. P(Si/dj) = P(Si,dj)/P(dj)  (дроби)");
        for (int j = 0; j < D; j++) {
            StringBuilder sb = new StringBuilder(String.format("%-8s", "d" + j));
            for (int i = 0; i < S; i++) {
                sGd[j][i] = pd[j] == 0 ? 0 : joint[j][i] / pd[j];
                sb.append(String.format("%10s", rowSum[j] == 0 ? "0" : frac(cnt[j][i], rowSum[j])));
            }
            System.out.println(sb);
        }
        System.out.println();
        System.out.println("Шаг 3. P(dj/Si) = P(Si,dj)/P(Si)  (дроби)");
        for (int j = 0; j < D; j++) {
            StringBuilder sb = new StringBuilder(String.format("%-8s", "d" + j));
            for (int i = 0; i < S; i++) {
                dGs[j][i] = ps[i] == 0 ? 0 : joint[j][i] / ps[i];
                sb.append(String.format("%10s", colSum[i] == 0 ? "0" : frac(cnt[j][i], colSum[i])));
            }
            System.out.println(sb);
        }
        System.out.println();
        printMatrix("Шаг 3. P(Si/dj), десятичные", sGd, null, null, null, null);
        printMatrix("Шаг 3. P(dj/Si), десятичные", dGs, null, null, null, null);

        // ---- Шаг 4. Промежуточная корректировка по Байесу
        double[][] post1 = bayes(newPd, sGd);
        System.out.printf("Шаг 4. Новые P(dj): d1=%.2f d2=%.2f d3=%.2f%n", newPd[1], newPd[2], newPd[3]);
        printMatrix("Апостериорные P(dj/Si) по формуле (3)", post1, null, null, marginalS(newPd, sGd), "P'(Si)");

        // ---- Шаг 5. Окончательная корректировка
        // (2): P'(Si,dj) = P'(dj/Si) * P(Si), P(Si) — наблюдаемые частоты симптомов;
        // (1): P'(Si/dj) = P'(Si,dj) / P'(dj), P'(dj) = сумма по строке.
        double[][] joint2 = new double[D][S];
        double[] pd2 = new double[D];
        for (int j = 0; j < D; j++) for (int i = 0; i < S; i++) {
            joint2[j][i] = post1[j][i] * ps[i];
            pd2[j] += joint2[j][i];
        }
        double[][] sGd2 = new double[D][S];
        for (int j = 0; j < D; j++) for (int i = 0; i < S; i++)
            sGd2[j][i] = pd2[j] == 0 ? 0 : joint2[j][i] / pd2[j];
        printMatrix("Шаг 5. Совместные P'(Si,dj) = P'(dj/Si)*P(Si)", joint2, pd2, "P'(dj)", ps, "P(Si)");
        printMatrix("Шаг 5. Скорректированные P'(Si/dj) = P'(Si,dj)/P'(dj)", sGd2, null, null, null, null);
        // Проверка согласованности скорректированной модели {P'(dj), P'(Si/dj)}:
        // формула (3) должна вернуть апостериорные P(dj/Si) шага 4, а маргиналы — наблюдаемые P(Si).
        double[][] post2 = bayes(pd2, sGd2);
        printMatrix("Шаг 5. Проверка: P(dj/Si) по (3) для скорректированной модели", post2, null, null,
                marginalS(pd2, sGd2), "P(Si)");
        double err = 0;
        for (int j = 0; j < D; j++) for (int i = 0; i < S; i++) err = Math.max(err, Math.abs(post2[j][i] - post1[j][i]));
        System.out.printf("Максимальное расхождение с шагом 4: %.2e%n%n", err);

        drawChart(dGs, post1, new File("chart.png"));
        System.out.println("Рисунок сохранён: chart.png");
    }

    static double[][] bayes(double[] prior, double[][] lik) {
        double[][] post = new double[D][S];
        for (int i = 0; i < S; i++) {
            double den = 0;
            for (int j = 0; j < D; j++) den += prior[j] * lik[j][i];
            for (int j = 0; j < D; j++) post[j][i] = den == 0 ? 0 : prior[j] * lik[j][i] / den;
        }
        return post;
    }

    static double[] marginalS(double[] prior, double[][] lik) {
        double[] m = new double[S];
        for (int i = 0; i < S; i++) for (int j = 0; j < D; j++) m[i] += prior[j] * lik[j][i];
        return m;
    }

    /** Сгруппированная диаграмма P(dj/S2) и P(dj/S3): исходные, после шага 4, после шага 5. */
    static void drawChart(double[][] p0, double[][] p1, File file) throws Exception {
        int W = 900, H = 440;
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);
        Color[] col = {new Color(150, 150, 150), new Color(200, 60, 50)};
        String[] leg = {"P(dj/Si) по наблюдениям (табл. 4б)", "P(dj/Si) после корректировки (формула 3)"};
        int left = 60, top = 50, bottom = H - 70, chartH = bottom - top;
        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(225, 225, 225));
        for (int k = 0; k <= 5; k++) {
            int y = bottom - k * chartH / 5;
            g.setColor(new Color(225, 225, 225));
            g.drawLine(left, y, W - 20, y);
            g.setColor(Color.DARK_GRAY);
            g.drawString(String.format("%.1f", k * 0.2), left - 35, y + 5);
        }
        int[] syms = {2, 3};
        int groupW = 110, barW = 38, panelGap = 60;
        int x = left + 30;
        for (int s : syms) {
            for (int j = 1; j <= 3; j++) {
                double[] vals = {p0[j][s], p1[j][s]};
                for (int k = 0; k < 2; k++) {
                    int h = (int) Math.round(vals[k] * chartH);
                    g.setColor(col[k]);
                    g.fillRect(x + k * barW, bottom - h, barW - 4, h);
                    g.setColor(Color.BLACK);
                    g.setFont(new Font("Arial", Font.PLAIN, 11));
                    String v = String.format("%.2f", vals[k]);
                    g.drawString(v, x + k * barW + (barW - 4 - g.getFontMetrics().stringWidth(v)) / 2, bottom - h - 4);
                }
                g.setFont(new Font("Arial", Font.BOLD, 14));
                g.setColor(Color.BLACK);
                String lbl = "d" + j;
                g.drawString(lbl, x + (2 * barW - g.getFontMetrics().stringWidth(lbl)) / 2, bottom + 18);
                x += groupW;
            }
            g.setFont(new Font("Arial", Font.BOLD, 15));
            String t = "Комплекс симптомов S" + s;
            int cx = x - 3 * groupW + (3 * groupW - 30) / 2;
            g.drawString(t, cx - g.getFontMetrics().stringWidth(t) / 2, bottom + 42);
            x += panelGap;
        }
        g.setColor(Color.BLACK);
        g.drawLine(left, bottom, W - 20, bottom);
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        int lx = left + 10;
        for (int k = 0; k < 2; k++) {
            g.setColor(col[k]);
            g.fillRect(lx, 18, 14, 14);
            g.setColor(Color.BLACK);
            g.drawString(leg[k], lx + 20, 30);
            lx += g.getFontMetrics().stringWidth(leg[k]) + 50;
        }
        g.dispose();
        ImageIO.write(img, "png", file);
    }
}
