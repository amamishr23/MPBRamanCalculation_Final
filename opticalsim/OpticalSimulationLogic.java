package opticalsim;

import static java.lang.Math.*;

/**
 * OpticalSimulationLogic class
 * - Calculates eta (nonlinear efficiency)
 * - Calculates ASE OSNR, NLI OSNR (dB)
 * - Computes G-OSNR and chooses operating Pch
 * - Stores sweep arrays for plotting
 */
public class OpticalSimulationLogic {

    // Physical constants
    public static final double H_PLANCK = 6.63E-34;
    public static final double C_LIGHT = 299792458;
    private static final double BN_NOISE = 12.5e9;
    private static final double PI_CONSTANT = 3.1416;
    private static final double LAMBDA_REF_NM = 1545;

    // Chosen Pch and eta for GUI tracking
    private static double chosenPch = 0.0;
    private static double eta_dB = 0.0;

    // Sweep arrays for plotting
    private static double[] pchSweepArray;
    private static double[] aseSweepArray;
    private static double[] nliSweepArray;
    private static double[] gosnrSweepArray;

    // VBA-style Int truncation
    private static int vbaInt(double value) {
        return (int) value;
    }

    // Inverse hyperbolic sine
    private static double asinh(double x) {
        return log(x + sqrt(x * x + 1));
    }

    /**
     * Full eta calculation using original formula
     */
    public static double calculateEta(
            double gamma, double d, double lossPerKm, double bchGHz, double deltaGHz, int nchCount,
            double LspanKm
    ) {
        double Bch_Hz = bchGHz * 1_000_000_000.0;
        double Delta_Hz = deltaGHz * 1_000_000_000.0;
        int Nch_adjusted = 2 * vbaInt(nchCount / 2.0) + 1;

        double lambda = LAMBDA_REF_NM * 1E-09;
        double alpha = lossPerKm * log(10) / 20.0;
        double beta2 = 0.001 * d * lambda * lambda / (2 * PI_CONSTANT * C_LIGHT);

        double Leff = (1 - exp(-2 * alpha * LspanKm)) / (2 * alpha);
        Leff = Leff * 1000.0;
        double Leffa = (1 / (2 * alpha)) * 1000.0;

        double a_init = (pow(PI_CONSTANT, 2) / 2.0) * beta2 * Leffa * pow(Bch_Hz, 2) * 0.001;
        double sumw = asinh(a_init);

        int start_i = -(Nch_adjusted - 1) / 2;
        int end_i = (Nch_adjusted + 1) / 2;

        for (int i_loop = start_i; i_loop <= end_i; i_loop++) {
            double a_loop = 0.001 * (pow(PI_CONSTANT, 2) * beta2 * Leffa *
                    (i_loop * Delta_Hz + Bch_Hz / 2.0) * Bch_Hz / 1.4);
            double b_loop = 0.001 * (pow(PI_CONSTANT, 2) * beta2 * Leffa *
                    (i_loop * Delta_Hz - Bch_Hz / 2.0) * Bch_Hz / 1.4);
            if (i_loop != 0) {
                sumw += (asinh(a_loop) - asinh(b_loop));
            }
        }

        double GNLI1 = pow(gamma, 2) * pow(Leff, 2) * sumw / (PI_CONSTANT * beta2 * Leffa);
        GNLI1 = pow(2.0 / 3.0, 3) * GNLI1 * 1E-27;

        double pNLI1 = GNLI1 * (BN_NOISE / pow(10.0, 12));
        double eta_result = pNLI1 / pow(Bch_Hz * 1E-12, 3);
        eta_result = eta_result * 1E-06;

        eta_dB = 10 * log10(abs(eta_result));
        return eta_dB < 0 ? -eta_dB : eta_dB; // force positive
    }

    /**
     * Calculate ASE and NLI OSNR in dB
     */
    public static double[] calculateOSNR(double Pch_dBm, int Nspan, double eta_dB, double spanLoss_dB) {
        double NF_dB = -4; // Hardcoded

        double ASE_dB = 58 + (Pch_dBm - spanLoss_dB) - NF_dB;
        double NLI_dB = eta_dB - 2 * (Pch_dBm) + 10 * log10(Nspan);

        double G_OSNR_dB = 10 * log10(1.0 / (pow(10, -ASE_dB / 10.0) + pow(10, -NLI_dB / 10.0)));

        return new double[]{ASE_dB, NLI_dB, G_OSNR_dB};
    }

    /**
     * Sweep Pch to select chosen operating point and store arrays
     */
    public static String calculateOptimalPch(
            double gamma, double d, double lossPerKm, double bchGHz, double deltaGHz,
            int nchCount, double LspanKm, double totalPower_dBm, int Nspan, double spanLoss_dB,
            double osnrThreshold, double penalty
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== OSNR Sweep ===\n");

        eta_dB = calculateEta(gamma, d, lossPerKm, bchGHz, deltaGHz, nchCount, LspanKm);
        sb.append(String.format("Eta (dB) = %.3f\n\n", eta_dB));

        double perChannelPowerMax = (totalPower_dBm - 3) - 10 * log10(nchCount);
        if (perChannelPowerMax > 15) perChannelPowerMax = 15;

        int nPoints = (int) ((perChannelPowerMax - 5) / 0.5 + 1);
        pchSweepArray = new double[nPoints];
        aseSweepArray = new double[nPoints];
        nliSweepArray = new double[nPoints];
        gosnrSweepArray = new double[nPoints];

        boolean anyAboveThreshold = false;
        double chosenGOSNR = 0.0;
        int idx = 0;

        for (double Pch = 5.0; Pch <= perChannelPowerMax; Pch += 0.5) {
            double[] osnr = calculateOSNR(Pch, Nspan, eta_dB, spanLoss_dB);
            double ASE_dB = osnr[0];
            double NLI_dB = osnr[1];
            double G_OSNR_dB = osnr[2];

            // Store values in arrays for plotting
            pchSweepArray[idx] = Pch;
            aseSweepArray[idx] = ASE_dB;
            nliSweepArray[idx] = NLI_dB;
            gosnrSweepArray[idx] = G_OSNR_dB;
            idx++;

            sb.append(String.format("Pch=%.2f dBm | ASE=%.2f dB | NLI=%.2f dB | G-OSNR=%.2f dB\n",
                    Pch, ASE_dB, NLI_dB, G_OSNR_dB));

            if (!anyAboveThreshold && G_OSNR_dB > (osnrThreshold + penalty)) {
                chosenPch = Pch;
                chosenGOSNR = G_OSNR_dB;
                anyAboveThreshold = true;
            }
        }

        if (!anyAboveThreshold) {
            chosenPch = perChannelPowerMax;
            double[] osnr = calculateOSNR(chosenPch, Nspan, eta_dB, spanLoss_dB);
            chosenGOSNR = osnr[2];
        }

        sb.append("\n=== Chosen Operating Point ===\n");
        sb.append(String.format("Chosen Pch = %.2f dBm | G-OSNR = %.2f dB\n", chosenPch, chosenGOSNR));

        return sb.toString();
    }

    // --- Getters for GUI plotting ---
    public static double[] getPchSweepArray() { return pchSweepArray; }
    public static double[] getAseSweepArray() { return aseSweepArray; }
    public static double[] getNliSweepArray() { return nliSweepArray; }
    public static double[] getGosnrSweepArray() { return gosnrSweepArray; }

    public static double getChosenPch() { return chosenPch; }
    public static double getEta() { return eta_dB; }
}
