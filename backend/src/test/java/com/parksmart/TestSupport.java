package com.parksmart;

import com.parksmart.ai.GeminiClient;
import com.parksmart.config.AppConfig;
import com.parksmart.config.ApplicationContext;
import com.parksmart.config.PersistenceConfig;
import com.parksmart.model.Parking;
import com.parksmart.model.ParkingSpot;
import com.parksmart.model.Role;
import com.parksmart.model.SpotType;
import com.parksmart.model.User;
import com.parksmart.security.PasswordHasher;
import com.parksmart.security.UserPrincipal;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Contexte de test : base H2 en mémoire (mode MySQL) créée à partir des entités JPA,
 * mêmes services que l'application réelle, Gemini désactivé (mode secours).
 */
public final class TestSupport {

    public static final String ADMIN_EMAIL = "admin@test.tn";
    public static final String DRIVER_EMAIL = "driver@test.tn";
    public static final String DRIVER2_EMAIL = "driver2@test.tn";
    public static final String PASSWORD = "Secret123";

    public final ApplicationContext ctx;
    public Long adminId, driverId, driver2Id, centreId, medinaId;
    public Long centreSpot1, centreSpot2, centreEvSpot, medinaSpot1;

    private TestSupport() {
        String db = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000";
        ctx = new ApplicationContext(PersistenceConfig.create(Map.of(
                "jakarta.persistence.jdbc.url", db,
                "jakarta.persistence.jdbc.user", "sa",
                "jakarta.persistence.jdbc.password", "",
                "hibernate.hbm2ddl.auto", "create-drop")),
                new GeminiClient(Optional.empty(), "test"), AppConfig.xmlDirectory());
    }

    /** Crée un contexte isolé (nouvelle base) avec un jeu de données minimal. */
    public static TestSupport withData() {
        TestSupport t = new TestSupport();
        t.ctx.tm.run(() -> {
            User admin = new User("Admin Test", ADMIN_EMAIL, PasswordHasher.hash(PASSWORD), null, Role.ADMIN);
            User driver = new User("Driver Test", DRIVER_EMAIL, PasswordHasher.hash(PASSWORD), "+216 22 000 000", Role.DRIVER);
            User driver2 = new User("Driver Deux", DRIVER2_EMAIL, PasswordHasher.hash(PASSWORD), null, Role.DRIVER);
            t.ctx.userRepository.save(admin);
            t.ctx.userRepository.save(driver);
            t.ctx.userRepository.save(driver2);

            Parking centre = parking("PARK001", "Parking Centre Test", "Centre-ville", "2.50", "18.00", true, true);
            centre.addSpot(new ParkingSpot("A-01", 0, SpotType.STANDARD));
            centre.addSpot(new ParkingSpot("A-02", 0, SpotType.STANDARD));
            centre.addSpot(new ParkingSpot("A-03", 0, SpotType.ELECTRIQUE));
            Parking medina = parking("PARK002", "Parking Medina Test", "Médina", "1.50", "10.00", false, false);
            medina.addSpot(new ParkingSpot("M-01", 0, SpotType.STANDARD));
            t.ctx.parkingRepository.save(centre);
            t.ctx.parkingRepository.save(medina);
            t.ctx.parkingRepository.flush();

            t.adminId = admin.getId();
            t.driverId = driver.getId();
            t.driver2Id = driver2.getId();
            t.centreId = centre.getId();
            t.medinaId = medina.getId();
            t.centreSpot1 = centre.getSpots().get(0).getId();
            t.centreSpot2 = centre.getSpots().get(1).getId();
            t.centreEvSpot = centre.getSpots().get(2).getId();
            t.medinaSpot1 = medina.getSpots().get(0).getId();
        });
        return t;
    }

    public UserPrincipal driver() {
        return new UserPrincipal(driverId, DRIVER_EMAIL, "Driver Test", Role.DRIVER);
    }

    public UserPrincipal driver2() {
        return new UserPrincipal(driver2Id, DRIVER2_EMAIL, "Driver Deux", Role.DRIVER);
    }

    public UserPrincipal admin() {
        return new UserPrincipal(adminId, ADMIN_EMAIL, "Admin Test", Role.ADMIN);
    }

    public static int freePort() {
        try (ServerSocket s = new ServerSocket(0)) {
            return s.getLocalPort();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Parking parking(String code, String name, String zone, String hourly, String daily,
                                   boolean covered, boolean ev) {
        Parking p = new Parking();
        p.setCode(code);
        p.setName(name);
        p.setAddress("Adresse " + name);
        p.setCity("Sfax");
        p.setZone(zone);
        p.setHourlyRate(new BigDecimal(hourly));
        p.setDailyRate(new BigDecimal(daily));
        p.setCovered(covered);
        p.setEvCharging(ev);
        return p;
    }
}
