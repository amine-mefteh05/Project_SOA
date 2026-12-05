# ParkSmart AI — Annexes : extraits de code

Extraits RÉELS utilisés dans le compte rendu (numéros de ligne du dépôt). « ⋮ » sépare deux passages d'un même fichier.

## `frontend/src/main/java/com/parksmart/ui/util/UiConfig.java` (lignes 12–13, 17–18)

```java
12  public static String restBaseUrl() {
13      String v = get("PARKSMART_API_URL", "http://localhost:8080/api");
    ⋮
17  public static String soapUrl() {
18      return get("PARKSMART_SOAP_URL", "http://localhost:8081/ws/parking");
```

## `backend/src/main/java/com/parksmart/config/ApplicationContext.java` (lignes 73, 78, 80–81, 95–97)

```java
73      pricingService = new PricingService();
    ⋮
78      parkingService = new ParkingService(tm, parkingRepository, reservationRepository, pricingSe…
    ⋮
80      reservationService = new ReservationService(tm, reservationRepository, spotRepository, user…
81              pricingService, ticketService);
    ⋮
95  public ParkingSoapServiceImpl soapImplementation() {
96      return new ParkingSoapServiceImpl(reservationService, parkingService, ticketService);
97  }
```

## `backend/src/main/java/com/parksmart/rest/ParkingResource.java` (lignes 33–35, 42–43, 81–86, 89–92, 96–101)

```java
 33  @Path("parkings")
 34  @Produces(MediaType.APPLICATION_JSON)
 35  @Consumes(MediaType.APPLICATION_JSON)
    ⋮
 42      @GET
 43      public List<ParkingDto> list(@QueryParam("city") String city, @QueryParam("zone") String zo…
    ⋮
 81      @POST
 82      @Secured(Role.ADMIN)
 83      public Response create(ParkingRequest request, @Context UriInfo uri) {
 84          ParkingDto created = parkingService.create(request);
 85          return Response.created(uri.getAbsolutePathBuilder().path(String.valueOf(created.id())).
 86                  .entity(created).build();
    ⋮
 89      @PUT
 90      @Path("{id}")
 91      @Secured(Role.ADMIN)
 92      public ParkingDto update(@PathParam("id") Long id, ParkingRequest request) {
    ⋮
 96      @DELETE
 97      @Path("{id}")
 98      @Secured(Role.ADMIN)
 99      public Response delete(@PathParam("id") Long id) {
100          parkingService.delete(id);
101          return Response.noContent().build();
```

## `backend/src/main/java/com/parksmart/soap/ParkingSoapService.java` (lignes 21–23, 29–32, 35–40, 43–46)

```java
21  @WebService(name = "ParkingSoapService", targetNamespace = SoapNamespaces.NS)
22  @SOAPBinding(style = SOAPBinding.Style.DOCUMENT, use = SOAPBinding.Use.LITERAL)
23  public interface ParkingSoapService {
    ⋮
29       @WebResult Définit le résultat XML
30       */
31      @WebMethod(operationName = "validateReservation")
32      @WebResult(name = "validationResult")
    ⋮
35  
36      /** Calcule le prix d'une réservation selon le parking, la durée et le type de place. */
37      @WebMethod(operationName = "calculatePrice")
38      @WebResult(name = "priceQuote")
39      PriceQuote calculatePrice(
40              @WebParam(name = "parkingId") long parkingId,
    ⋮
43  
44      /** Génère (ou renvoie s'il existe déjà) le ticket d'une réservation confirmée, avec son QR…
45      @WebMethod(operationName = "generateTicket")
46      @WebResult(name = "ticket")
```

## `backend/src/main/java/com/parksmart/soap/ParkingSoapServiceImpl.java` (lignes 70–72, 117–121)

```java
 70  public PriceQuote calculatePrice(long parkingId, int durationHours, String spotType) throws Res…
 71      LOG.info(() -> "[SOAP] calculatePrice parkingId=" + parkingId + " duration=" + durationHours
 72      PriceCalculation c = call(() -> parkingService.quote(parkingId, spotType, durationHours));
    ⋮
117  private <T> T call(Supplier<T> action) throws ReservationFault {
118      try {
119          return action.get();
120      } catch (ParkSmartException e) {
121          throw new ReservationFault(e.getMessage(), new ReservationFaultInfo(e.getCode(), e.getM…
```

## `backend/src/main/java/com/parksmart/soap/SoapServer.java` (lignes 28–31)

```java
28  endpoint = Endpoint.create(implementor);
29  executor = Executors.newFixedThreadPool(8);
30  endpoint.setExecutor(executor); // traitement concurrent des requêtes SOAP
31  endpoint.publish(address);
```

## `backend/src/main/java/com/parksmart/model/Reservation.java` (lignes 27–29, 39–45, 74, 79–80)

```java
27  @Entity
28  @Table(name = "reservation")
29  public class Reservation {
    ⋮
39      @ManyToOne(fetch = FetchType.LAZY, optional = false)
40      @JoinColumn(name = "user_id", nullable = false)
41      private User user;
42  
43      @ManyToOne(fetch = FetchType.LAZY, optional = false)
44      @JoinColumn(name = "spot_id", nullable = false)
45      private ParkingSpot spot;
    ⋮
74      @Version
    ⋮
79      @OneToOne(mappedBy = "reservation", fetch = FetchType.LAZY)
80      private Ticket ticket;
```

## `backend/src/main/java/com/parksmart/repository/GenericRepository.java` (lignes 37–45)

```java
37  /** Create : rend l'entité managée et lui attribue son identifiant. */
38  public T save(T entity) {
39      em().persist(entity);
40      return entity;
41  }
42  
43  /** Update : les entités managées sont synchronisées automatiquement au commit (dirty checking)…
44  public T update(T entity) {
45      return em().merge(entity);
```

## `backend/src/main/java/com/parksmart/service/ReservationService.java` (lignes 71–73, 76–80)

```java
71  // Verrou pessimiste : les réservations concurrentes de cette place attendent ici.
72  ParkingSpot spot = spots.findByIdForUpdate(req.spotId())
73          .orElseThrow(() -> new ResourceNotFoundException("Place", req.spotId()));
    ⋮
76  LocalDateTime start = req.startTime().withSecond(0).withNano(0);
77  LocalDateTime end = start.plusHours(req.durationHours());
78  if (!reservations.findOverlapping(spot.getId(), start, end, null).isEmpty()) {
79      throw ConflictException.reservationOverlap(spot.getCode());
80  }
```

## `xml/reservations.xml` (lignes 8–18)

```xml
 8  <reservations source="ParkSmart AI" generatedAt="2026-12-01T08:00:00">
 9      <reservation id="RES001">
10          <clientId>CL001</clientId>
11          <parkingId>PARK001</parkingId>
12          <placeId>PL015</placeId>
13          <vehicule>215 TU 4521</vehicule>
14          <dateDebut>2026-12-03T10:00:00</dateDebut>
15          <duree>2</duree>
16          <prix devise="TND">5.00</prix>
17          <statut>CONFIRMEE</statut>
18      </reservation>
```

## `xml/reservation.xsd` (lignes 12–14, 27–32, 42–46, 75–79, 106–111)

```xml
 12      <xs:unique name="uniqueReservationId">
 13          <xs:selector xpath="reservation"/>
 14          <xs:field xpath="@id"/>
    ⋮
 27  <xs:complexType name="ReservationType">
 28      <xs:sequence>
 29          <xs:element name="clientId" type="ClientIdType"/>
 30          <xs:element name="parkingId" type="ParkingIdType"/>
 31          <xs:element name="placeId" type="PlaceIdType"/>
 32          <xs:element name="vehicule" type="ImmatriculationType" minOccurs="0"/>
    ⋮
 42  <xs:simpleType name="ReservationIdType">
 43      <xs:restriction base="xs:ID">
 44          <xs:pattern value="RES[0-9]{3,6}"/>
 45      </xs:restriction>
 46  </xs:simpleType>
    ⋮
 75  <xs:simpleType name="DureeType">
 76      <xs:restriction base="xs:positiveInteger">
 77          <xs:maxInclusive value="72"/>
 78      </xs:restriction>
 79  </xs:simpleType>
    ⋮
106  <xs:simpleType name="StatutType">
107      <xs:restriction base="xs:string">
108          <xs:enumeration value="EN_ATTENTE"/>
109          <xs:enumeration value="CONFIRMEE"/>
110          <xs:enumeration value="ANNULEE"/>
111          <xs:enumeration value="TERMINEE"/>
```

## `backend/src/main/java/com/parksmart/xml/XmlValidationService.java` (lignes 34, 38, 66, 73, 82)

```java
34  Elle permet de traiter, parser et valider des documents XML.*/
    ⋮
38     private final Path xsdPath;
    ⋮
66         return validate(new StreamSource(xmlFile.toFile()), xmlFile.getFileName().toString());
    ⋮
73     private XmlValidationResult validate(Source source, String name) {
    ⋮
82         validator.setErrorHandler(new ErrorHandler() {
```

## `backend/src/main/java/com/parksmart/xml/XPathReservationService.java` (lignes 33, 55, 68, 73, 84, 89)

```java
33  private final XPath xpath = XPathFactory.newInstance().newXPath();
    ⋮
55      return query("//reservation[@id='" + id + "']").stream().findFirst();
    ⋮
68      return query("//reservation[statut='" + status + "']");
    ⋮
73      return query("//reservation[duree > " + hours + "]");
    ⋮
84      return ((Double) evaluate("count(//reservation)", XPathConstants.NUMBER)).intValue();
    ⋮
89      Double sum = (Double) evaluate("sum(//reservation[statut='CONFIRMEE']/prix)", XPathConstants
```

## `backend/src/main/java/com/parksmart/soap/types/ReservationRequest.java` (lignes 14–15, 19–24)

```java
14  @XmlAccessorType(XmlAccessType.FIELD)
15  @XmlType(name = "reservationRequest", propOrder = {"userId", "spotId", "startTime", "durationHo…
    ⋮
19      @XmlElement(required = true)
20      private Long spotId;
21      @XmlElement(required = true)
22      @XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
23      @XmlSchemaType(name = "dateTime")
24      private LocalDateTime startTime;
```

## `frontend/src/main/wsdl/ParkingService_schema1.xsd` (lignes 23–28)

```xml
23  <xs:complexType name="reservationRequest">
24  <xs:sequence>
25  <xs:element name="userId" type="xs:long" minOccurs="0"/>
26  <xs:element name="spotId" type="xs:long"/>
27  <xs:element name="startTime" type="xs:dateTime"/>
28  <xs:element name="durationHours" type="xs:int"/>
```

## `backend/src/main/java/com/parksmart/xml/XmlExportService.java` (lignes 49–54)

```java
49  Marshaller m = context.createMarshaller();
50  m.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, true);
51  m.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");
52  m.setSchema(validation.getSchema()); // validation XSD pendant la génération
53  StringWriter out = new StringWriter();
54  m.marshal(data, out);
```

## `frontend/src/main/wsdl/ParkingService.wsdl` (lignes 28–29, 45–46, 84–86)

```xml
28  <portType name="ParkingSoapService">
29  <operation name="generateTicket">
    ⋮
45  <binding name="ParkingServicePortBinding" type="tns:ParkingSoapService">
46  <soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/>
    ⋮
84  <service name="ParkingService">
85  <port name="ParkingServicePort" binding="tns:ParkingServicePortBinding">
86  <soap:address location="http://localhost:8081/ws/parking"/>
```

## `frontend/src/main/java/com/parksmart/ui/service/SoapReservationClient.java` (lignes 41–44, 56, 59–60)

```java
41          ParkingService service = new ParkingService(new URL(UiConfig.soapUrl() + "?wsdl"));
42          port = service.getParkingServicePort();
43          ((BindingProvider) port).getRequestContext()
44                  .put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, UiConfig.soapUrl());
    ⋮
56      var q = port().calculatePrice(parkingId, durationHours, spotType);
    ⋮
59  } catch (ReservationFault f) {
60      throw fault(f);
```
