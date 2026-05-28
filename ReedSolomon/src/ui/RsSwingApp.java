package ui;

import gf.Gf5Pow7Element;
import gf.Gf5Pow7Field;
import gf.PolyGf5;
import rs.RsEncoder;
import rs.RsEuclideanDecoder;
import rs.RsEuclideanDecoder.BezoutMatrix;
import rs.RsEuclideanDecoder.DecodeResult;
import rs.RsEuclideanDecoder.EuStep;
import rs.RsPoly;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Простое окно: задать неприводимый f(z) степени 7, посмотреть GF(5^7), g(X) и c(X) = g(X)·i(X).
 */
public class RsSwingApp extends JFrame {

    /** Информационное слово i(X) по умолчанию: 4 символа GF(5^7) (коэффициенты при X^0, X^1, …). */
    private static final String DEFAULT_MESSAGE_WORD =
                    "1 0 0 0 0 0 0\n"
                    + "2 0 0 0 0 0 0\n"
                    + "0 3 0 0 0 0 0\n"
                    + "0 0 4 0 0 0 0\n";

    private final JTextField modulusField;
    private final JTextField j0Field;
    private final JTextField tField;
    private final JTextArea messageArea;
    private final JTextArea noisyArea;
    private final JTextArea outArea;

    public RsSwingApp() {
        super("Рид–Соломон над GF(5^7) — кодер");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel();
        top.setLayout(new GridBagLayout());
        top.setBorder(new EmptyBorder(10, 10, 0, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        c.gridy = 0;
        top.add(new JLabel("f(z) = c0+c1*z+...+c7*z^7 (8 коэфф., c7=1):"), c);
        c.gridy++;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        modulusField = new JTextField(coeffsToString(Gf5Pow7Field.defaultModulus()), 52);
        top.add(modulusField, c);
        c.gridy++;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        top.add(new JLabel("Кнопка «стандартный f» подставляет примитивный z^7+z^2+2."), c);

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row.add(new JLabel("j0 ="));
        j0Field = new JTextField("1", 4);
        row.add(j0Field);
        row.add(new JLabel("t ="));
        tField = new JTextField("11", 4);
        row.add(tField);
        JButton stdBtn = new JButton("Стандартный f(z)");
        stdBtn.addActionListener(this::onStandardModulus);
        row.add(stdBtn);
        c.gridy++;
        c.fill = GridBagConstraints.HORIZONTAL;
        top.add(row, c);

        c.gridy++;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 0.22;
        c.anchor = GridBagConstraints.CENTER;
        JPanel pair = new JPanel(new GridLayout(1, 2, 10, 0));

        JPanel leftCol = new JPanel(new BorderLayout(4, 4));
        leftCol.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "i(X) — кодируемое слово",
                TitledBorder.LEFT,
                TitledBorder.TOP));
        JLabel leftHint = new JLabel("<html>Строка = символ GF(5<sup>7</sup>): 7 чисел 0…4</html>");
        leftCol.add(leftHint, BorderLayout.NORTH);
        messageArea = new JTextArea(DEFAULT_MESSAGE_WORD, 7, 30);
        messageArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane msgScroll = new JScrollPane(messageArea);
        msgScroll.setPreferredSize(new Dimension(320, 130));
        leftCol.add(msgScroll, BorderLayout.CENTER);
        JButton randInfo = new JButton("Случайный i(X)");
        randInfo.addActionListener(this::onRandomMessageWord);
        leftCol.add(randInfo, BorderLayout.SOUTH);

        JPanel rightCol = new JPanel(new BorderLayout(4, 4));
        rightCol.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Помехи к c(X)",
                TitledBorder.LEFT,
                TitledBorder.TOP));
        JLabel rightHint = new JLabel("<html>v(X)=c(X)+e(X); не более <b>t</b> ненулевых символов ошибки.<br>"
                + "«Случайные помехи»: 0…t позиций. Заполняется при «Выполнить».</html>");
        rightCol.add(rightHint, BorderLayout.NORTH);
        noisyArea = new JTextArea("", 7, 30);
        noisyArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane noisyScroll = new JScrollPane(noisyArea);
        noisyScroll.setPreferredSize(new Dimension(320, 130));
        rightCol.add(noisyScroll, BorderLayout.CENTER);
        JPanel noiseBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        JButton randNoise = new JButton("Случайные помехи");
        randNoise.addActionListener(this::onRandomNoise);
        noiseBtns.add(randNoise);
        JButton resetNoise = new JButton("Сброс");
        resetNoise.addActionListener(this::onResetNoise);
        noiseBtns.add(resetNoise);
        rightCol.add(noiseBtns, BorderLayout.SOUTH);

        pair.add(leftCol);
        pair.add(rightCol);
        top.add(pair, c);

        add(top, BorderLayout.NORTH);

        outArea = new JTextArea(28, 72);
        outArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        outArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(outArea);
        scroll.setPreferredSize(new Dimension(900, 540));
        add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton go = new JButton("Выполнить вычисления");
        go.addActionListener(this::onCompute);
        bottom.add(go);
        add(bottom, BorderLayout.SOUTH);

        setMinimumSize(new Dimension(880, 560));
        pack();
        setSize(Math.max(getWidth(), 960), Math.max(getHeight(), 580));
        setLocationRelativeTo(null);
    }

    private void onStandardModulus(ActionEvent e) {
        modulusField.setText(coeffsToString(Gf5Pow7Field.defaultModulus()));
    }

    private void onRandomMessageWord(ActionEvent e) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        int k = rnd.nextInt(2, 9);
        StringBuilder sb = new StringBuilder();
        sb.append("# Случайное i(X), ").append(k).append(" символов\n");
        for (int line = 0; line < k; line++) {
            for (int j = 0; j < 7; j++) {
                if (j > 0) {
                    sb.append(' ');
                }
                sb.append(rnd.nextInt(0, 5));
            }
            sb.append('\n');
        }
        messageArea.setText(sb.toString());
    }

    private void onRandomNoise(ActionEvent e) {
        try {
            PolyGf5 mod = parseModulus(modulusField.getText());
            int j0 = Integer.parseInt(j0Field.getText().trim());
            int t = Integer.parseInt(tField.getText().trim());
            if (j0 < 0 || t <= 0) {
                throw new IllegalArgumentException("Нужно j0 ≥ 0 и t > 0");
            }
            Gf5Pow7Field field = new Gf5Pow7Field(mod);
            Gf5Pow7Element alpha = field.primitiveAlpha();
            RsEncoder enc = new RsEncoder(field, alpha, j0, t);
            List<Gf5Pow7Element> info = parseMessageWord(messageArea.getText());
            int n = info.size() + 2 * t;
            RsPoly cPoly = enc.encodeMultiply(info);
            List<Gf5Pow7Element> rList = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                rList.add(cPoly.get(i));
            }
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            int errCap = Math.min(t, n);
            int nu = rnd.nextInt(0, 2 * errCap + 1); //кол-во ошибок + 1
            Set<Integer> pos = new HashSet<>();
            while (pos.size() < nu) {
                pos.add(rnd.nextInt(n));
            }
            for (int p : pos) {
                rList.set(p, field.add(rList.get(p), randomNonzeroElement(field, rnd)));
            }
            noisyArea.setText(formatWord(rList));
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onResetNoise(ActionEvent e) {
        noisyArea.setText("");
    }

    private static Gf5Pow7Element randomNonzeroElement(Gf5Pow7Field field, ThreadLocalRandom rnd) {
        for (;;) {
            int[] v = new int[7];
            for (int i = 0; i < 7; i++) {
                v[i] = rnd.nextInt(0, 5);
            }
            Gf5Pow7Element el = new Gf5Pow7Element(v);
            if (!field.isZero(el)) {
                return el;
            }
        }
    }

    private static String formatWord(List<Gf5Pow7Element> w) {
        StringBuilder sb = new StringBuilder();
        for (Gf5Pow7Element z : w) {
            for (int j = 0; j < 7; j++) {
                if (j > 0) {
                    sb.append(' ');
                }
                sb.append(z.getCoeff(j));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /** Число позиций i, где r[i] ≠ c[i] (вес Хэмминга вектора ошибки в символах). */
    private static int countErrorPositions(Gf5Pow7Field field, RsPoly c, List<Gf5Pow7Element> r) {
        int w = 0;
        for (int i = 0; i < r.size(); i++) {
            Gf5Pow7Element ei = field.sub(r.get(i), c.get(i));
            if (!field.isZero(ei)) {
                w++;
            }
        }
        return w;
    }

    private static String coeffsToString(PolyGf5 p) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= 7; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(p.get(i));
        }
        return sb.toString();
    }

    private void onCompute(ActionEvent e) {
        try {
            PolyGf5 mod = parseModulus(modulusField.getText());
            int j0 = Integer.parseInt(j0Field.getText().trim());
            int t = Integer.parseInt(tField.getText().trim());
            if (j0 < 0) {
                throw new IllegalArgumentException("j0 должно быть >= 0");
            }

            Gf5Pow7Field field = new Gf5Pow7Field(mod);
            Gf5Pow7Element alpha = field.primitiveAlpha();
            long ord = field.order(alpha);
            long qm1 = field.orderGroup();

            RsEncoder enc = new RsEncoder(field, alpha, j0, t);
            RsPoly gx = enc.generatorPoly();

            StringBuilder sb = new StringBuilder();
            sb.append("GF(5^7) = GF(5)[z] / (f(z))\n");
            sb.append("f(z) = ").append(mod.toString()).append("\n");
            sb.append("|GF| = 5^7 = ").append(qm1 + 1).append(", мультипликативная группа порядка q−1 = ").append(qm1).append("\n");
            sb.append("α — класс z mod f(z). Порядок α: ").append(ord);
            if (ord == qm1) {
                sb.append(" (примитивный элемент — корни g(X) — последовательные степени α).\n");
            } else {
                sb.append(" (не примитивный; для «классического» RS лучше сменить f(z) на примитивный.)\n");
            }
            sb.append("Параметры RS: j0 = ").append(j0).append(", t = ").append(t);
            sb.append(", число проверочных символов 2t = ").append(2 * t).append("\n");
            sb.append("deg g(X) = ").append(gx.degree()).append("\n");
            sb.append("Коэффициенты g(X) по X — элементы GF(5^7); в скобках [a0,…,a6] — те же коэффициенты, что у базиса (1, z, z^2, …, z^6) над GF(5), mod f(z).\n\n");
            sb.append("g(X) без перемножения (произведение сомножителей):\n");
            sb.append("g(X) = ").append(enc.generatorAsProductString()).append("\n\n");
            sb.append("g(X) после перемножения:\n");
            sb.append("g(X) = ").append(gx.toPrettyString()).append("\n");

            List<Gf5Pow7Element> info = parseMessageWord(messageArea.getText());
            int k = info.size();
            int n = k + 2 * t;
            RsPoly iPoly = new RsPoly(field, info, false);
            RsPoly cPoly = enc.encodeMultiply(info);
            sb.append("\n--- Кодовое слово c(X) = g(X)·i(X) ---\n");
            sb.append("k = ").append(k).append(" информационных символов, 2t = ").append(2 * t);
            sb.append(", длина блока n = k + 2t = ").append(n).append("\n");
            sb.append("i(X) = ").append(iPoly.toPrettyStringFixedLength(k)).append("\n");
            sb.append("c(X) = g(X) · i(X)\n");
            sb.append("c(X) = ").append(cPoly.toPrettyString()).append("\n");

            String noisyTrim = noisyArea.getText().trim();
            List<Gf5Pow7Element> rList;
            if (noisyTrim.isEmpty()) {
                rList = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    rList.add(cPoly.get(i));
                }
                noisyArea.setText(formatWord(rList));
            } else {
                rList = parseMessageWord(noisyTrim);
                if (rList.size() != n) {
                    throw new IllegalArgumentException(
                            "В правом окне должно быть ровно n = " + n + " строк (как длина c(X)), сейчас: "
                                    + rList.size());
                }
            }
            RsPoly rPoly = new RsPoly(field, new ArrayList<>(rList), false);
            int errWeight = countErrorPositions(field, cPoly, rList);
            boolean tooManyErrors = errWeight > t;
            if (tooManyErrors) {
                JOptionPane.showMessageDialog(
                        this,
                        "Помех больше чем может исправить декодер.\n"
                                + "Символьных ошибок: " + errWeight + ", исправляет не более t = " + t + ".\n"
                                + "Вычисления продолжены, результат декодирования может быть неверным.",
                        "Предупреждение",
                        JOptionPane.WARNING_MESSAGE);
            }
            sb.append("\n--- c(X) с помехами: принятое слово v(X) = c(X) + e(X) ---\n");
            sb.append("Вес ошибки (число ненулевых символов e(X)): ").append(errWeight);
            if (tooManyErrors) {
                sb.append(" > t = ").append(t).append(" (помех больше чем может исправить декодер).\n");
            } else {
                sb.append(" ≤ t = ").append(t).append("\n");
            }
            sb.append("v(X) = ").append(rPoly.toPrettyString()).append("\n");

            DecodeResult dec = RsEuclideanDecoder.decode(field, alpha, j0, t, gx, rPoly, n, qm1);

            sb.append("\n\n========== Декодирование RS (алгоритм Евклида) ==========\n");
            // sb.append("Как в учебном примере: s(X)=X^{2t}, t(X)=S_син(X); на шаге Q=⌊s/t⌋, ");
            // sb.append("(s,t)←(t, s−Q·t); A умножается на [[0,1],[1,−Q]]; стоп при deg(остатка)<t ");
            // sb.append("(≥1 шаг при ненулевых синдромах); ");
            // sb.append("Λ(X) — Берлекэмп–Мэсси (таблица Евклида — иллюстрация).\n\n");

            sb.append("--- Синдромы S_m = v(α^{j0+m}), m = 0 … 2t−1 ---\n");
            for (int m = 0; m < 2 * t; m++) {
                sb.append("  S_").append(m).append(" = v(α^").append(j0 + m).append(") = ")
                        .append(dec.syndromes.get(m).toCoeffString()).append("\n");
            }
            sb.append("\n--- Синдромный многочлен S_син(X) = S_0 + S_1·X + … ---\n");
            sb.append("S_син(X) = ").append(dec.syndromePoly.toPrettyString()).append("\n");
            sb.append("s(X) = X^{2t} = ").append(new RsPoly(field, Gf5Pow7Element.one()).shift(2 * t).toPrettyString())
                    .append("\n");

            sb.append("\n--- Таблица Евклида: r | Q(X) | s(X) | t(X) | A(X) ---\n");
            sb.append("r\tQ(X)\ts(X)\tt(X)\tA(X)\n");
            RsPoly x2t = new RsPoly(field, Gf5Pow7Element.one()).shift(2 * t);
            sb.append("0\t—\t").append(x2t.toPrettyString()).append('\t')
                    .append(dec.syndromePoly.toPrettyString()).append("\t")
                    .append(BezoutMatrix.identity(field).format()).append('\n');
            for (EuStep st : dec.steps) {
                sb.append(st.r).append('\t').append(st.q.toPrettyString()).append('\t')
                        .append(st.sAfter.toPrettyString()).append('\t')
                        .append(st.tAfter.toPrettyString()).append('\t')
                        .append(st.aAfter.format()).append('\n');
                sb.append("  s: (").append(st.sBefore.toPrettyString()).append(") = (")
                        .append(st.q.toPrettyString()).append(")·(")
                        .append(st.tBefore.toPrettyString()).append(") + (")
                        .append(st.tAfter.toPrettyString()).append(")\n\n");
            }

            sb.append("--- Многочлен локаторов ошибок ---\n");
            sb.append("Λ(X) = ").append(dec.lambda.toPrettyString()).append("\n");
            // sb.append("ω(X) = S_обр(X)·Λ(X) mod X^{2t} = ").append(dec.omega.toPrettyString()).append("\n");
            // sb.append("(для сравнения, A_{22} после Евклида: ")
            //         .append(dec.finalA.a11.toPrettyString()).append(")\n");
            sb.append("e(X) = ").append(dec.errorPoly.toPrettyString()).append("\n");
            sb.append("c'(X) = v(X) − e(X) = ").append(dec.corrected.toPrettyString()).append("\n");
            if (dec.recoveredMessage != null) {
                sb.append("i'(X) = c'(X) / g(X) = ").append(dec.recoveredMessage.toPrettyString()).append("\n");
            } else {
                sb.append("i'(X): деление c'(X)/g(X) не удалось.\n");
            }
            if (!dec.verificationNote.isEmpty()) {
                sb.append("\nЗамечания:\n").append(dec.verificationNote);
            }

            outArea.setText(sb.toString());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Ввод: 8 чисел 0..4 — коэффициенты c0..c7, c7 должно быть 1. */
    private static PolyGf5 parseModulus(String text) {
        Scanner sc = new Scanner(text.replace(',', ' '));
        List<Integer> list = new ArrayList<>();
        while (sc.hasNextInt()) {
            list.add(sc.nextInt());
        }
        if (list.size() != 8) {
            throw new IllegalArgumentException("Нужно ровно 8 коэффициентов c0..c7 через пробел.");
        }
        int[] c = new int[8];
        for (int i = 0; i < 8; i++) {
            int v = list.get(i);
            if (v < 0 || v > 4) {
                throw new IllegalArgumentException("Коэффициенты должны быть в {0,1,2,3,4}");
            }
            c[i] = v;
        }
        if (c[7] != 1) {
            throw new IllegalArgumentException("Многочлен должен быть моническим: c7 = 1.");
        }
        return new PolyGf5(c);
    }

    /**
     * Разбор i(X): непустые строки без ведущего # — по 7 чисел в GF(5).
     */
    private static List<Gf5Pow7Element> parseMessageWord(String text) {
        List<Gf5Pow7Element> out = new ArrayList<>();
        String[] lines = text.split("\\R");
        for (String line : lines) {
            String s = line.trim();
            if (s.isEmpty() || s.startsWith("#")) {
                continue;
            }
            Scanner sc = new Scanner(s.replace(',', ' '));
            int[] v = new int[7];
            for (int i = 0; i < 7; i++) {
                if (!sc.hasNextInt()) {
                    throw new IllegalArgumentException(
                            "В строке символа должно быть 7 целых чисел 0..4: \"" + line + "\"");
                }
                v[i] = sc.nextInt();
                if (v[i] < 0 || v[i] > 4) {
                    throw new IllegalArgumentException("Коэффициент вне 0..4 в строке: \"" + line + "\"");
                }
            }
            if (sc.hasNext()) {
                throw new IllegalArgumentException("Лишние числа в строке символа: \"" + line + "\"");
            }
            out.add(new Gf5Pow7Element(v));
        }
        if (out.isEmpty()) {
            throw new IllegalArgumentException("Добавьте хотя бы одну строку i(X) (7 чисел через пробел).");
        }
        return out;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new RsSwingApp().setVisible(true);
        });
    }
}
