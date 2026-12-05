package com.parksmart.ui.util;

import javafx.application.Platform;
import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Exécute les appels réseau en arrière-plan (jamais sur le thread JavaFX, l'interface reste fluide),
 * puis rappelle les callbacks sur le thread JavaFX.
 */
public final class Async {

    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "parksmart-io");
        t.setDaemon(true);
        return t;
    });

    private Async() {
    }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> {
            if (onSuccess != null) onSuccess.accept(task.getValue());
        });
        task.setOnFailed(e -> {
            if (onError != null) onError.accept(task.getException());
        });
        POOL.submit(task);
    }

    public static void later(Runnable r) {
        Platform.runLater(r);
    }
}
