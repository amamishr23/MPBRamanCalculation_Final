package opticalsim;

public class NoiseFigureDatabase {

    public static class NFResult {
        public final double NF_dB;
        public NFResult(double NF_dB) { this.NF_dB = NF_dB; }
    }

    // Cubic polynomial coefficients for each amplifier
    private static final double[] SMR9_1  = {-0.0003, 0.045, -1.8, 28.5};
    private static final double[] SMR9_2  = {-0.00025, 0.043, -1.75, 29.0};

    private static final double[] SMR20_1 = {-0.0005, 0.05, -2.0, 30.0};
    private static final double[] SMR20_2 = {-0.00045, 0.048, -1.95, 30.5};

    private static final double[] EDFA35_1 = {-0.000207423, 0.0425578, -1.80946, 28.2573};
    private static final double[] EDFA35_2 = {-0.000722512, 0.0756382, -2.65379, 36.7881};

    private static final double[] OLT_1 = {-0.0002, 0.04, -1.7, 27.0};
    private static final double[] OLT_2 = {-0.00018, 0.038, -1.65, 27.5};

    private static final double[] ILA_1 = {-0.00025, 0.042, -1.75, 27.5};
    private static final double[] ILA_2 = {-0.00022, 0.041, -1.7, 28.0};

    // Raman NF default coefficients
    private static final double[] RAMAN = {0.000180170522, -0.0049434691, -0.114277878, -1.94396819};

    // === Get EDFA NF ===
    public static NFResult getEDFA_NF(double effectiveLoss, String platform, String amplifier,
                                      Double a, Double b, Double c, Double d) {
        double nf;

        if (a != null && b != null && c != null && d != null) {
            nf = a*Math.pow(effectiveLoss,3) + b*Math.pow(effectiveLoss,2) + c*effectiveLoss + d;
        } else {
            double[] coeffs1 = null;
            double[] coeffs2 = null;
            double threshold = 17.0;

            switch (amplifier.toUpperCase()) {
                case "SMR9":  coeffs1 = SMR9_1; coeffs2 = SMR9_2; threshold = 17.0; break;
                case "SMR20": coeffs1 = SMR20_1; coeffs2 = SMR20_2; threshold = 20.0; break;
                case "EDFA-35": coeffs1 = EDFA35_1; coeffs2 = EDFA35_2; threshold = 17.0; break;
                case "OLT": coeffs1 = OLT_1; coeffs2 = OLT_2; threshold = 16.0; break;
                case "ILA": coeffs1 = ILA_1; coeffs2 = ILA_2; threshold = 18.0; break;
                default: coeffs1 = EDFA35_1; coeffs2 = EDFA35_2; threshold = 17.0; break;
            }

            if (effectiveLoss < threshold)
                nf = coeffs1[0]*Math.pow(effectiveLoss,3) + coeffs1[1]*Math.pow(effectiveLoss,2)
                        + coeffs1[2]*effectiveLoss + coeffs1[3];
            else
                nf = coeffs2[0]*Math.pow(effectiveLoss,3) + coeffs2[1]*Math.pow(effectiveLoss,2)
                        + coeffs2[2]*effectiveLoss + coeffs2[3];
        }

        return new NFResult(nf);
    }

    // === Get Raman NF ===
    public static NFResult getRaman_NF(double ramanGain, Double a, Double b, Double c, Double d) {
        double nf;
        if (a != null && b != null && c != null && d != null) {
            nf = a*Math.pow(ramanGain,3) + b*Math.pow(ramanGain,2) + c*ramanGain + d;
        } else {
            nf = RAMAN[0]*Math.pow(ramanGain,3) + RAMAN[1]*Math.pow(ramanGain,2)
                    + RAMAN[2]*ramanGain + RAMAN[3];
        }
        return new NFResult(nf);
    }

    // === Helper methods for GUI ===

    public static double[] getEDFACoefficients(String platform, String amplifier) {
        switch (amplifier.toUpperCase()) {
            case "SMR9": return SMR9_1;
            case "SMR20": return SMR20_1;
            case "EDFA-35": return EDFA35_1;
            case "OLT": return OLT_1;
            case "ILA": return ILA_1;
            default: return EDFA35_1;
        }
    }

    public static double[] getRamanCoefficients(String platform, String amplifier) {
        // Raman NF is mostly platform-independent
        return RAMAN;
    }
}
