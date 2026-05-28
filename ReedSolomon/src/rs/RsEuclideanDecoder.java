package rs;

import gf.Gf5Pow7Element;
import gf.Gf5Pow7Field;

import java.util.ArrayList;
import java.util.List;

/**
 * Декодирование RS: синдромы, таблица Евклида (для отчёта), локатор Λ(X) — Берлекэмп–Мэсси,
 * ω(X)=S·Λ mod X^{2t}, величины ошибок — Форни, c′/g.
 */
public final class RsEuclideanDecoder {

    private RsEuclideanDecoder() {
    }

    public static final class BezoutMatrix {
        public final RsPoly a00;
        public final RsPoly a01;
        public final RsPoly a10;
        public final RsPoly a11;

        public BezoutMatrix(RsPoly a00, RsPoly a01, RsPoly a10, RsPoly a11) {
            this.a00 = a00;
            this.a01 = a01;
            this.a10 = a10;
            this.a11 = a11;
        }

        public static BezoutMatrix identity(Gf5Pow7Field field) {
            return new BezoutMatrix(
                    new RsPoly(field, Gf5Pow7Element.one()),
                    new RsPoly(field, Gf5Pow7Element.zero()),
                    new RsPoly(field, Gf5Pow7Element.zero()),
                    new RsPoly(field, Gf5Pow7Element.one()));
        }

        public BezoutMatrix stepLeft(RsPoly q) {
            return new BezoutMatrix(
                    a10,
                    a11,
                    a00.sub(q.mul(a10)),
                    a01.sub(q.mul(a11)));
        }

        public String format() {
            return "[[ " + a00.toPrettyString() + " , " + a01.toPrettyString()
                    + " ], [ " + a10.toPrettyString() + " , " + a11.toPrettyString() + " ]]";
        }
    }

    public static final class EuStep {
        public final int r;
        public final RsPoly q;
        public final RsPoly sBefore;
        public final RsPoly tBefore;
        public final RsPoly sAfter;
        public final RsPoly tAfter;
        public final BezoutMatrix aAfter;

        public EuStep(int r, RsPoly q, RsPoly sBefore, RsPoly tBefore, RsPoly sAfter, RsPoly tAfter,
                BezoutMatrix aAfter) {
            this.r = r;
            this.q = q;
            this.sBefore = sBefore;
            this.tBefore = tBefore;
            this.sAfter = sAfter;
            this.tAfter = tAfter;
            this.aAfter = aAfter;
        }
    }

    public static final class DecodeResult {
        public final List<Gf5Pow7Element> syndromes;
        public final RsPoly syndromePoly;
        public final RsPoly lambda;
        public final RsPoly omega;
        public final RsPoly errorPoly;
        public final RsPoly corrected;
        public final RsPoly recoveredMessage;
        public final List<EuStep> steps;
        public final BezoutMatrix finalA;
        public final Gf5Pow7Element delta;
        public final String verificationNote;

        public DecodeResult(
                List<Gf5Pow7Element> syndromes,
                RsPoly syndromePoly,
                RsPoly lambda,
                RsPoly omega,
                RsPoly errorPoly,
                RsPoly corrected,
                RsPoly recoveredMessage,
                List<EuStep> steps,
                BezoutMatrix finalA,
                Gf5Pow7Element delta,
                String verificationNote) {
            this.syndromes = syndromes;
            this.syndromePoly = syndromePoly;
            this.lambda = lambda;
            this.omega = omega;
            this.errorPoly = errorPoly;
            this.corrected = corrected;
            this.recoveredMessage = recoveredMessage;
            this.steps = steps;
            this.finalA = finalA;
            this.delta = delta;
            this.verificationNote = verificationNote;
        }
    }

    /** Только таблица Евклида (учебный вид), без влияния на Λ. */
    private static EeaTrace runEuclideanTrace(Gf5Pow7Field field, int t, RsPoly sSyn) {
        int twoT = 2 * t;
        RsPoly sPoly = new RsPoly(field, Gf5Pow7Element.one()).shift(twoT);
        RsPoly tPoly = sSyn;
        BezoutMatrix aMat = BezoutMatrix.identity(field);
        List<EuStep> steps = new ArrayList<>();

        int step = 0;
        while (!tPoly.isZeroPoly() && (steps.isEmpty() || tPoly.degree() >= t)) {
            if (sPoly.degree() < tPoly.degree()) {
                break;
            }
            RsPoly[] qr = sPoly.divMod(tPoly);
            RsPoly q = qr[0];
            RsPoly rem = qr[1];
            RsPoly sNext = tPoly;
            RsPoly tNext = rem;
            aMat = aMat.stepLeft(q);
            step++;
            steps.add(new EuStep(step, q, sPoly, tPoly, sNext, tNext, aMat));
            sPoly = sNext;
            tPoly = tNext;
        }
        return new EeaTrace(steps, aMat, tPoly);
    }

    private static final class EeaTrace {
        final List<EuStep> steps;
        final BezoutMatrix finalA;
        final RsPoly finalRemainder;

        EeaTrace(List<EuStep> steps, BezoutMatrix finalA, RsPoly finalRemainder) {
            this.steps = steps;
            this.finalA = finalA;
            this.finalRemainder = finalRemainder;
        }
    }

    private static RsPoly normalizeMonicAtZero(Gf5Pow7Field field, RsPoly p) {
        int d = p.degree();
        if (d < 0) {
            return new RsPoly(field, Gf5Pow7Element.one());
        }
        Gf5Pow7Element scale = p.get(0);
        if (field.isZero(scale)) {
            scale = p.get(d);
            if (field.isZero(scale)) {
                return p;
            }
        }
        return p.scalarMul(field.inv(scale));
    }

    public static DecodeResult decode(
            Gf5Pow7Field field,
            Gf5Pow7Element alpha,
            int j0,
            int t,
            RsPoly g,
            RsPoly received,
            int n,
            long groupOrder) {
        int twoT = 2 * t;
        List<Gf5Pow7Element> syndromes = new ArrayList<>();
        for (int m = 0; m < twoT; m++) {
            Gf5Pow7Element pt = field.powSigned(alpha, (long) j0 + m, groupOrder);
            syndromes.add(received.eval(pt));
        }
        RsPoly sSyn = new RsPoly(field, new ArrayList<>(syndromes), false);

        EeaTrace eea = runEuclideanTrace(field, t, sSyn);

        if (sSyn.isZeroPoly()) {
            RsPoly zeroE = new RsPoly(field, Gf5Pow7Element.zero());
            RsPoly recovered = received.exactDivBy(g);
            return new DecodeResult(
                    syndromes,
                    sSyn,
                    new RsPoly(field, Gf5Pow7Element.one()),
                    zeroE,
                    zeroE,
                    received,
                    recovered,
                    eea.steps,
                    eea.finalA,
                    Gf5Pow7Element.one(),
                    recovered == null ? "c(X) не делится на g(X).\n" : "");
        }

        List<Gf5Pow7Element> revSyn = new ArrayList<>();
        for (int i = syndromes.size() - 1; i >= 0; i--) {
            revSyn.add(syndromes.get(i));
        }
        RsPoly lambdaRaw = RsBerlekampMassey.findLocator(field, revSyn);
        RsPoly lambda = normalizeMonicAtZero(field, lambdaRaw);
        Gf5Pow7Element delta = lambda.get(0);

        RsPoly sRev = new RsPoly(field, revSyn, false);
        RsPoly x2t = new RsPoly(field, Gf5Pow7Element.one()).shift(twoT);
        RsPoly omega = sRev.mul(lambda).mod(x2t);

        RsPoly ePoly = new RsPoly(field, Gf5Pow7Element.zero());
        StringBuilder note = new StringBuilder();
        // note.append("Λ(X) — Берлекэмп–Мэсси по S_{2t−1}…S_0; ω = S_обр·Λ mod X^{2t}; величины — из S_m.\n");

        List<Integer> errPos = new ArrayList<>();
        for (int pos = 0; pos < n; pos++) {
            Gf5Pow7Element xLoc = field.powSigned(alpha, (long) pos, groupOrder);
            if (field.isZero(lambda.eval(xLoc))) {
                errPos.add(pos);
            }
        }

        int degL = lambda.degree();
        if (errPos.size() != degL) {
            note.append("Число корней Λ (").append(errPos.size())
                    .append(") ≠ deg Λ = ").append(degL).append(".\n");
        }

        List<Gf5Pow7Element> errVals = solveErrorMagnitudes(field, alpha, j0, errPos, syndromes, groupOrder);
        if (errVals == null) {
            note.append("Не удалось решить систему для величин ошибок.\n");
        } else {
            for (int i = 0; i < errPos.size(); i++) {
                ePoly = ePoly.add(new RsPoly(field, errVals.get(i)).shift(errPos.get(i)));
            }
        }

        RsPoly corrected = received.sub(ePoly);
        RsPoly recovered = corrected.exactDivBy(g);
        if (recovered == null) {
            note.append("c'(X) = v(X)−e(X) не делится на g(X) нацело.\n");
        }
        return new DecodeResult(
                syndromes,
                sSyn,
                lambda,
                omega,
                ePoly,
                corrected,
                recovered,
                eea.steps,
                eea.finalA,
                delta,
                note.toString());
    }

    /**
     * S_m = Σ_k e_{j_k}·α^{j_k·(j0+m)}; неизвестные — e_{j_k} в найденных позициях j_k.
     */
    private static List<Gf5Pow7Element> solveErrorMagnitudes(
            Gf5Pow7Field field,
            Gf5Pow7Element alpha,
            int j0,
            List<Integer> positions,
            List<Gf5Pow7Element> syndromes,
            long groupOrder) {
        int v = positions.size();
        if (v == 0) {
            return List.of();
        }
        Gf5Pow7Element[][] aug = new Gf5Pow7Element[v][v + 1];
        for (int m = 0; m < v; m++) {
            for (int k = 0; k < v; k++) {
                int pos = positions.get(k);
                aug[m][k] = field.powSigned(alpha, (long) pos * (j0 + m), groupOrder);
            }
            aug[m][v] = syndromes.get(m);
        }
        for (int col = 0; col < v; col++) {
            int pivot = -1;
            for (int r = col; r < v; r++) {
                if (!field.isZero(aug[r][col])) {
                    pivot = r;
                    break;
                }
            }
            if (pivot < 0) {
                return null;
            }
            if (pivot != col) {
                Gf5Pow7Element[] tmp = aug[col];
                aug[col] = aug[pivot];
                aug[pivot] = tmp;
            }
            Gf5Pow7Element invPivot = field.inv(aug[col][col]);
            for (int c = col; c <= v; c++) {
                aug[col][c] = field.mul(aug[col][c], invPivot);
            }
            for (int r = 0; r < v; r++) {
                if (r == col || field.isZero(aug[r][col])) {
                    continue;
                }
                Gf5Pow7Element factor = aug[r][col];
                for (int c = col; c <= v; c++) {
                    aug[r][c] = field.sub(aug[r][c], field.mul(factor, aug[col][c]));
                }
            }
        }
        List<Gf5Pow7Element> sol = new ArrayList<>(v);
        for (int i = 0; i < v; i++) {
            sol.add(aug[i][v]);
        }
        return sol;
    }
}
