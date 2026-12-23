package com.cricauction.modules.rainanddls.service;

import org.springframework.stereotype.Component;

@Component
public class DlsCalculator {

    public double getResourcePercentage(double oversRemaining, int wicketsLost) {
        if (oversRemaining <= 0 || wicketsLost >= 10) {
            return 0.0;
        }
        int w = Math.min(9, Math.max(0, wicketsLost));
        double u = Math.min(50.0, Math.max(0.0, oversRemaining));

        double[] r0 = { 100.0, 93.4, 85.1, 74.9, 62.7, 49.0, 34.9, 22.0, 11.9, 4.7 };
        double[] b  = { 0.035, 0.034, 0.033, 0.031, 0.029, 0.027, 0.025, 0.022, 0.018, 0.014 };

        double pct = r0[w] * (1.0 - Math.exp(-b[w] * u));
        return Math.round(pct * 10.0) / 10.0;
    }

    public int calculateTarget(int team1Runs, double team1ResourceUsedPct, double team2ResourceAvailablePct) {
        if (team1ResourceUsedPct <= 0) return team1Runs + 1;
        if (team2ResourceAvailablePct >= team1ResourceUsedPct) {
            int extraRuns = (int) Math.floor((team2ResourceAvailablePct - team1ResourceUsedPct) * 1.6);
            return team1Runs + extraRuns + 1;
        } else {
            double ratio = team2ResourceAvailablePct / team1ResourceUsedPct;
            return (int) Math.floor(team1Runs * ratio) + 1;
        }
    }

    public int calculateParScore(int team1Runs, double team1ResourceUsedPct, double team2ResourceConsumedPct) {
        if (team1ResourceUsedPct <= 0) return 0;
        double ratio = team2ResourceConsumedPct / team1ResourceUsedPct;
        return (int) Math.floor(team1Runs * ratio);
    }
}
