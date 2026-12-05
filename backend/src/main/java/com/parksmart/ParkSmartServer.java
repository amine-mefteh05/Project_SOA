package com.parksmart;

import com.parksmart.ai.GeminiClient;
import com.parksmart.config.AppConfig;
import com.parksmart.config.ApplicationContext;
import com.parksmart.config.PersistenceConfig;
import com.parksmart.rest.RestApplication;
import com.parksmart.soap.SoapServer;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import java.net.URI;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Point d'entrée du backend ParkSmart AI. Démarre :
 * <ul>
 *   <li>la connexion JPA/Hibernate à MySQL ;</li>
 *   <li>l'API REST Jersey sur Grizzly (par défaut http://localhost:8080/api) ;</li>
 *   <li>le service SOAP JAX-WS (par défaut http://localhost:8081/ws/parking?wsdl) ;</li>
 *   <li>un planificateur qui passe les réservations échues en TERMINEE.</li>
 * </ul>
 */
public final class ParkSmartServer {

    private static final Logger LOG = Logger.getLogger(ParkSmartServer.class.getName());

    private final ApplicationContext ctx;
    private HttpServer restServer;
    private SoapServer soapServer;
    private ScheduledExecutorService scheduler;

    public ParkSmartServer(ApplicationContext ctx) {
        this.ctx = ctx;
    }

    public void start(String restUri, String soapAddress) {
        restServer = GrizzlyHttpServerFactory.createHttpServer(URI.create(restUri), new RestApplication(ctx));
        soapServer = new SoapServer(soapAddress, ctx.soapImplementation());
        soapServer.start();
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reservation-status-scheduler");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            try {
                int n = ctx.reservationService.completeExpiredReservations();
                if (n > 0) LOG.info(n + " réservation(s) passée(s) au statut TERMINEE");
            } catch (RuntimeException e) {
                LOG.warning("Planificateur : " + e.getMessage());
            }
        }, 0, 1, TimeUnit.MINUTES);
    }

    public void stop() {
        if (scheduler != null) scheduler.shutdownNow();
        if (soapServer != null) soapServer.stop();
        if (restServer != null) restServer.shutdownNow();
        ctx.close();
    }

    public static void main(String[] args) throws InterruptedException {
        if ("true".equalsIgnoreCase(AppConfig.get("SOAP_DUMP", "false"))) {
            // Affiche les enveloppes SOAP reçues / envoyées dans la console (démonstration)
            System.setProperty("com.sun.xml.ws.transport.http.HttpAdapter.dump", "true");
            System.setProperty("com.sun.xml.ws.transport.http.HttpAdapter.dumpTreshold", "100000");
        }
        System.out.println("ParkSmart AI - démarrage du backend...");
        System.out.println("  Base de données : " + AppConfig.dbUrl().replaceAll("password=[^&]*", "password=***"));
        ApplicationContext ctx;
        try {
            ctx = new ApplicationContext(PersistenceConfig.createMySqlEntityManagerFactory(),
                    new GeminiClient(AppConfig.geminiApiKey(), AppConfig.geminiModel()), AppConfig.xmlDirectory());
        } catch (RuntimeException e) {
            System.err.println("\nImpossible de démarrer : " + rootCause(e));
            System.err.println("Vérifiez que MySQL est démarré et que database/schema.sql + seed.sql ont été exécutés "
                    + "(voir database/README.md), ainsi que DB_URL / DB_USER / DB_PASSWORD.");
            System.exit(1);
            return;
        }
        ParkSmartServer server = new ParkSmartServer(ctx);
        server.start(AppConfig.restBaseUri(), AppConfig.soapAddress());
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop, "shutdown"));

        String rest = AppConfig.restBaseUri();
        System.out.println();
        System.out.println("=================================================================");
        System.out.println("  ParkSmart AI backend démarré");
        System.out.println("  REST  : " + rest + "parkings   (santé : " + rest + "health)");
        System.out.println("  SOAP  : " + AppConfig.soapAddress());
        System.out.println("  WSDL  : " + AppConfig.soapAddress() + "?wsdl");
        System.out.println("  IA    : " + ctx.assistantService.status().get("message"));
        System.out.println("  XML   : " + ctx.xmlDirectory);
        System.out.println("  Ctrl+C pour arrêter");
        System.out.println("=================================================================");
        Thread.currentThread().join();
    }

    private static String rootCause(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) t = t.getCause();
        return t.getClass().getSimpleName() + " : " + t.getMessage();
    }
}
