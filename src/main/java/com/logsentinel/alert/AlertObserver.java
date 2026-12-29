package com.logsentinel.alert;

import com.logsentinel.model.Alert;

public interface AlertObserver {
    void onAlert(Alert alert);
}
