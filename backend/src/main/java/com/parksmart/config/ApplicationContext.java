package com.parksmart.config;

import com.parksmart.ai.AssistantService;
import com.parksmart.ai.GeminiClient;
import com.parksmart.repository.ParkingRepository;
import com.parksmart.repository.ParkingSpotRepository;
import com.parksmart.repository.ReservationRepository;
import com.parksmart.repository.TicketRepository;
import com.parksmart.repository.TransactionManager;
import com.parksmart.repository.UserRepository;
import com.parksmart.security.TokenService;
import com.parksmart.service.AuthService;
import com.parksmart.service.ParkingService;
import com.parksmart.service.PricingService;
import com.parksmart.service.QrCodeService;
import com.parksmart.service.ReservationService;
import com.parksmart.service.SpotService;
import com.parksmart.service.StatisticsService;
import com.parksmart.service.TicketService;
import com.parksmart.service.UserService;
import com.parksmart.soap.ParkingSoapServiceImpl;
import com.parksmart.xml.XPathReservationService;
import com.parksmart.xml.XmlExportService;
import com.parksmart.xml.XmlValidationService;
import jakarta.persistence.EntityManagerFactory;

import java.nio.file.Path;

/**
 * Assemblage de l'application (injection de dépendances « manuelle »).
 * Une seule instance de chaque service est créée et PARTAGÉE par les couches REST et SOAP :
 * les règles métier ne sont écrites qu'une seule fois.
 */
public class ApplicationContext implements AutoCloseable {

    public final EntityManagerFactory emf;
    public final TransactionManager tm;

    public final UserRepository userRepository;
    public final ParkingRepository parkingRepository;
    public final ParkingSpotRepository spotRepository;
    public final ReservationRepository reservationRepository;
    public final TicketRepository ticketRepository;

    public final TokenService tokenService;
    public final PricingService pricingService;
    public final QrCodeService qrCodeService;
    public final TicketService ticketService;
    public final AuthService authService;
    public final UserService userService;
    public final ParkingService parkingService;
    public final SpotService spotService;
    public final ReservationService reservationService;
    public final StatisticsService statisticsService;
    public final AssistantService assistantService;

    public final XmlValidationService xmlValidationService;
    public final XmlExportService xmlExportService;
    public final Path xmlDirectory;

    public ApplicationContext(EntityManagerFactory emf, GeminiClient gemini, Path xmlDirectory) {
        this.emf = emf;
        this.tm = new TransactionManager(emf);
        this.xmlDirectory = xmlDirectory;

        userRepository = new UserRepository(tm);
        parkingRepository = new ParkingRepository(tm);
        spotRepository = new ParkingSpotRepository(tm);
        reservationRepository = new ReservationRepository(tm);
        ticketRepository = new TicketRepository(tm);

        tokenService = new TokenService(AppConfig.tokenTtlMinutes());
        pricingService = new PricingService();
        qrCodeService = new QrCodeService();
        ticketService = new TicketService(tm, ticketRepository, reservationRepository, qrCodeService);
        authService = new AuthService(tm, userRepository, reservationRepository, tokenService);
        userService = new UserService(tm, userRepository, reservationRepository, tokenService);
        parkingService = new ParkingService(tm, parkingRepository, reservationRepository, pricingService);
        spotService = new SpotService(tm, spotRepository, parkingRepository, reservationRepository);
        reservationService = new ReservationService(tm, reservationRepository, spotRepository, userRepository,
                pricingService, ticketService);
        statisticsService = new StatisticsService(tm, parkingRepository, spotRepository, reservationRepository,
                userRepository);
        assistantService = new AssistantService(parkingService, gemini);

        xmlValidationService = new XmlValidationService(xmlDirectory.resolve("reservation.xsd"));
        xmlExportService = new XmlExportService(tm, reservationRepository, xmlValidationService);
    }

    /** Le fichier XML est relu à chaque requête : une modification du fichier est prise en compte immédiatement. */
    public XPathReservationService xpathService() {
        return new XPathReservationService(xmlDirectory.resolve("reservations.xml"));
    }

    public ParkingSoapServiceImpl soapImplementation() {
        return new ParkingSoapServiceImpl(reservationService, parkingService, ticketService);
    }

    @Override
    public void close() {
        if (emf.isOpen()) emf.close();
    }
}
