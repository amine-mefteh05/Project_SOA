package com.parksmart.ui.navigation;

/** Implémenté par les contrôleurs qui reçoivent un paramètre de navigation (ex. id du parking). */
public interface ViewController {
    void onShow(Object parameter);
}
