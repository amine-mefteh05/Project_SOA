package com.parksmart.soap;

import jakarta.xml.ws.Endpoint;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * Publication du service SOAP avec {@link Endpoint#publish(String)} (serveur HTTP léger intégré à JAX-WS).
 * Le WSDL est généré automatiquement et consultable à l'adresse {@code <adresse>?wsdl}.
 */
public class SoapServer {

    private static final Logger LOG = Logger.getLogger(SoapServer.class.getName());

    private final String address;
    private final Object implementor;
    private Endpoint endpoint;
    private ExecutorService executor;

    public SoapServer(String address, Object implementor) {
        this.address = address;
        this.implementor = implementor;
    }

    public void start() {
        endpoint = Endpoint.create(implementor);
        executor = Executors.newFixedThreadPool(8);
        endpoint.setExecutor(executor); // traitement concurrent des requêtes SOAP
        endpoint.publish(address);
        LOG.info("Service SOAP publié : " + address + "  (WSDL : " + address + "?wsdl)");
    }

    public void stop() {
        if (endpoint != null) endpoint.stop();
        if (executor != null) executor.shutdownNow();
    }

    public String getAddress() {
        return address;
    }
}
