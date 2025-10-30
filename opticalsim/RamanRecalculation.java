package opticalsim;

public class RamanRecalculation {

    public static String recalculate(double chosenPch_dBm, int Nspan, double eta_dB, double spanLoss, int Nch,
                                     String platform, String amplifier,
                                     Double aEDFA, Double bEDFA, Double cEDFA, Double dEDFA,
                                     Double aRaman, Double bRaman, Double cRaman, Double dRaman,
                                     double ramanInsertionLoss, double totalPower_dBm, Double nfUser) {

        // --- Linear Pch for OSNR calculations (+4 dBm) ---
        double Pch_lin_dBm = chosenPch_dBm + 4.0;

        // --- Check total power limit ---
        double totalPower = (totalPower_dBm > 0) ? totalPower_dBm : 33.0;
        double perChannelPower = Pch_lin_dBm + 10 * Math.log10(Nch);
        if (perChannelPower > totalPower) {
            double excess = perChannelPower - totalPower;
            Pch_lin_dBm -= excess;
        }

        // --- Raman gain ---
        double ramanGain = Math.min(spanLoss - 6.0, 28.0);

        // --- NF calculation ---
        NoiseFigureDatabase.NFResult nfRamanRes = NoiseFigureDatabase.getRaman_NF(ramanGain, aRaman, bRaman, cRaman, dRaman);
        double nfRaman = nfRamanRes.NF_dB;

        double edfaInput = -((Pch_lin_dBm - spanLoss) + ramanGain - ramanInsertionLoss);
        NoiseFigureDatabase.NFResult nfEDFARes = NoiseFigureDatabase.getEDFA_NF(edfaInput, platform, amplifier, aEDFA, bEDFA, cEDFA, dEDFA);
        double nfEDFA = nfEDFARes.NF_dB;

        // --- Raman ASE OSNR ---
        double ramanOSNR_dB = 58 + (Pch_lin_dBm - spanLoss) - nfRaman;

        // --- EDFA ASE OSNR ---
        double edfaOSNR_dB = 58 + (Pch_lin_dBm - spanLoss + ramanGain - ramanInsertionLoss) - nfEDFA;

        // --- Resultant ASE OSNR ---
        double ramanLin = Math.pow(10, -ramanOSNR_dB / 10.0);
        double edfaLin = Math.pow(10, -edfaOSNR_dB / 10.0);
        double aseResultant_dB = -10 * Math.log10(ramanLin + edfaLin);

        // --- Nonlinear OSNR (match method signature with OpticalSimulationLogic) ---
        //double nfForOSNR = (nfUser != null) ? nfUser : -4.0; // default NF if user not provided
        double[] nliResults = OpticalSimulationLogic.calculateOSNR(chosenPch_dBm, Nspan, eta_dB, spanLoss);
        double nliOSNR_dB = nliResults[1];

        // --- Final G-OSNR ---
        double gOSNR_dB = -10 * Math.log10(ramanLin + edfaLin + Math.pow(10, -nliOSNR_dB / 10.0));

        // --- Build output string ---
        StringBuilder sb = new StringBuilder();
        sb.append("Raman Gain (dB): ").append(String.format("%.2f", ramanGain)).append("\n");
        sb.append("NF Raman (dB): ").append(String.format("%.2f", nfRaman)).append("\n");
        sb.append("NF EDFA (dB): ").append(String.format("%.2f", nfEDFA)).append("\n");
        sb.append("Raman OSNR (dB): ").append(String.format("%.2f", ramanOSNR_dB)).append("\n");
        sb.append("EDFA OSNR (dB): ").append(String.format("%.2f", edfaOSNR_dB)).append("\n");
        sb.append("Resultant ASE OSNR (dB): ").append(String.format("%.2f", aseResultant_dB)).append("\n");
        sb.append("NLI OSNR (dB): ").append(String.format("%.2f", nliOSNR_dB)).append("\n");
        sb.append("Final G-OSNR (dB): ").append(String.format("%.2f", gOSNR_dB)).append("\n");
        sb.append(String.format("Chosen Pch (for nonlinear OSNR): %.2f dBm\n", chosenPch_dBm));
        sb.append(String.format("Pch considered for Linear OSNR: %.2f dBm\n", Pch_lin_dBm));

        return sb.toString();
    }
}
