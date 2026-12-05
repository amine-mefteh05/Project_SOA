package com.parksmart.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.client.j2se.MatrixToImageConfig;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

/** Génération (et lecture, pour les tests) de QR Codes avec la bibliothèque ZXing. */
public class QrCodeService {

    public static final int DEFAULT_SIZE = 280;

    public byte[] generatePng(String content, int size) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 1,
                            EncodeHintType.CHARACTER_SET, "UTF-8"));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            // Modules bleu foncé sur fond blanc (identité visuelle ParkSmart)
            MatrixToImageWriter.writeToStream(matrix, "PNG", out, new MatrixToImageConfig(0xFF0F2A5F, 0xFFFFFFFF));
            return out.toByteArray();
        } catch (WriterException e) {
            throw new IllegalStateException("Impossible de générer le QR Code", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Décode une image PNG de QR Code (sert aux tests automatiques et au contrôle d'un ticket scanné). */
    public String decode(byte[] png) {
        try {
            var image = ImageIO.read(new ByteArrayInputStream(png));
            var bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
            return new MultiFormatReader().decode(bitmap).getText();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NotFoundException e) {
            throw new IllegalArgumentException("Aucun QR Code détecté dans l'image", e);
        }
    }
}
