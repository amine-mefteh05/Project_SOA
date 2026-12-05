package com.parksmart.ui.component;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.ByteArrayInputStream;
import java.util.Base64;

/** Affichage d'un QR Code reçu en Base64 (PNG généré par ZXing côté serveur). */
public final class QrImage {

    private QrImage() {
    }

    public static ImageView of(String base64Png, double size) {
        ImageView v = new ImageView();
        if (base64Png != null) {
            v.setImage(new Image(new ByteArrayInputStream(Base64.getDecoder().decode(base64Png))));
        }
        v.setFitWidth(size);
        v.setFitHeight(size);
        v.setPreserveRatio(true);
        v.setSmooth(false);
        return v;
    }
}
