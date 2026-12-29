package com.logsentinel.alert;

import com.logsentinel.model.Alert;

public class ConsoleAlertObserver implements AlertObserver {
    @Override
    public void onAlert(Alert alert) {
        System.err.printf("[ALERT] %s triggered %d errors: %s%n",
                alert.serviceName(), alert.errorCount(), alert.alertMessage());
    }
}
