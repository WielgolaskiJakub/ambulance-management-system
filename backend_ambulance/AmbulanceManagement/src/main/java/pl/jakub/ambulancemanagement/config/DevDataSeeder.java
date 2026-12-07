package pl.jakub.ambulancemanagement.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.jakub.ambulancemanagement.ambulances.model.Ambulance;
import pl.jakub.ambulancemanagement.ambulances.model.AmbulanceStatus;
import pl.jakub.ambulancemanagement.ambulances.repository.AmbulanceRepository;
import pl.jakub.ambulancemanagement.refuelings.model.Refueling;
import pl.jakub.ambulancemanagement.refuelings.model.RefuelingStatus;
import pl.jakub.ambulancemanagement.refuelings.repository.RefuelingRepository;
import pl.jakub.ambulancemanagement.route_members.model.RouteMember;
import pl.jakub.ambulancemanagement.route_members.model.RouteMemberRole;
import pl.jakub.ambulancemanagement.route_members.model.RouteMemberSource;
import pl.jakub.ambulancemanagement.route_members.repository.RouteMemberRepository;
import pl.jakub.ambulancemanagement.route_orders.model.RouteOrder;
import pl.jakub.ambulancemanagement.route_orders.model.RouteOrderStatus;
import pl.jakub.ambulancemanagement.route_orders.repository.RouteOrderRepository;
import pl.jakub.ambulancemanagement.routes.model.Route;
import pl.jakub.ambulancemanagement.routes.model.RouteStatus;
import pl.jakub.ambulancemanagement.routes.repository.RouteRepository;
import pl.jakub.ambulancemanagement.shift_default_members.model.ShiftDefaultMember;
import pl.jakub.ambulancemanagement.shift_default_members.repository.ShiftDefaultMemberRepository;
import pl.jakub.ambulancemanagement.shifts.model.Shift;
import pl.jakub.ambulancemanagement.shifts.model.ShiftStatus;
import pl.jakub.ambulancemanagement.shifts.model.ShiftType;
import pl.jakub.ambulancemanagement.shifts.repository.ShiftRepository;
import pl.jakub.ambulancemanagement.transport_order_patient_data.model.TransportOrderPatientData;
import pl.jakub.ambulancemanagement.transport_order_patient_data.repository.TransportOrderPatientDataRepository;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportCancelReason;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportOrder;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportOrderType;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportPriority;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportSource;
import pl.jakub.ambulancemanagement.transport_orders.model.TransportStatus;
import pl.jakub.ambulancemanagement.transport_orders.repository.TransportOrderRepository;
import pl.jakub.ambulancemanagement.transport_orders.service.TransportOrderNumberService;
import pl.jakub.ambulancemanagement.users.model.User;
import pl.jakub.ambulancemanagement.users.model.UserRole;
import pl.jakub.ambulancemanagement.users.repository.UserRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Component
@Profile({"dev", "test & test-data"})
@RequiredArgsConstructor
@Slf4j
public class DevDataSeeder implements CommandLineRunner {

    private static final String DEMO_FLEET_MARKER = "WWL 90101";
    private static final String HOSPITAL = "Szpital Wołomin";
    private static final String CLINIC = "Poradnia testowa";
    private static final String LAB = "Pracownia testowa";

    private final UserRepository userRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final ShiftRepository shiftRepository;
    private final ShiftDefaultMemberRepository shiftDefaultMemberRepository;
    private final TransportOrderRepository transportOrderRepository;
    private final TransportOrderPatientDataRepository patientDataRepository;
    private final RouteRepository routeRepository;
    private final RouteOrderRepository routeOrderRepository;
    private final RouteMemberRepository routeMemberRepository;
    private final RefuelingRepository refuelingRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransportOrderNumberService transportOrderNumberService;

    @Override
    @Transactional
    public void run(String... args) {
        // The old seed used the admin account as a marker. Keep it and other existing rows intact.
        // Our fleet and all linked fixtures commit together, so this also works on an older local seed.
        if (ambulanceRepository.existsByRegistrationPlates(DEMO_FLEET_MARKER)) {
            return;
        }

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        LocalDate today = now.toLocalDate();
        user("Admin", "Systemowy", "admin", UserRole.ADMIN);
        User manager = user("Kierownik", "Transportu", "manager", UserRole.MANAGER);
        User driver = user("Jan", "Kierowca", "driver", UserRole.DRIVER);
        user("Adam", "Sanitariusz", "sanitary", UserRole.SANITARY);
        User activeDriver = user("Olek", "Testowy", "demo-driver", UserRole.DRIVER);
        User waitingDriver = user("Tomasz", "Testowy", "demo-return", UserRole.DRIVER);
        User standbyDriver = user("Marek", "Testowy", "demo-standby", UserRole.DRIVER);
        User helper = user("Piotr", "Testowy", "demo-sanitary", UserRole.SANITARY);
        User waitingHelper = user("Michał", "Testowy", "demo-sanitary2", UserRole.SANITARY);
        User doctor = user("Iga", "Testowa", "demo-doctor", UserRole.DOCTOR);

        Ambulance running = ambulance(DEMO_FLEET_MARKER, "Mercedes", "Sprinter", 201300, "12.50", "14.00", 75, "48.20", AmbulanceStatus.IN_USE, true, now);
        Ambulance waiting = ambulance("WWL 90102", "Volkswagen", "Crafter", 182640, "11.80", "13.20", 75, "23.50", AmbulanceStatus.IN_USE, true, now);
        Ambulance standby = ambulance("WWL 90103", "Renault", "Master", 146020, "11.40", "12.80", 80, "62.00", AmbulanceStatus.IN_USE, true, now);
        Ambulance reserve = ambulance("WWL 90104", "Ford", "Transit", 123124, "10.80", "12.10", 70, "40.00", AmbulanceStatus.AVAILABLE, true, now);
        ambulance("WWL 90105", "Fiat", "Ducato", 97500, "11.20", "12.60", 75, null, AmbulanceStatus.AVAILABLE, true, now);
        ambulance("WWL 90106", "Peugeot", "Boxer", 233600, "12.00", "13.40", 80, "11.00", AmbulanceStatus.OUT_OF_SERVICE, true, now);
        ambulance("WWL 90107", "Mercedes", "Sprinter", 305100, "13.00", "14.50", 75, null, AmbulanceStatus.OUT_OF_SERVICE, false, now);

        LocalDateTime activeStart = now.minusHours(3);
        Shift runningShift = shift(activeDriver, running, activeStart, ShiftType.FULL_24H, 24, ShiftStatus.ACTIVE);
        Shift waitingShift = shift(waitingDriver, waiting, activeStart, ShiftType.FULL_24H, 24, ShiftStatus.ACTIVE);
        User availableDriver = shiftRepository.existsByDriver_IdAndStatus(driver.getId(), ShiftStatus.ACTIVE)
                ? standbyDriver : driver;
        Shift standbyShift = shift(availableDriver, standby, activeStart, ShiftType.FULL_24H, 24, ShiftStatus.ACTIVE);
        addDefaultSanitary(runningShift, helper);
        addDefaultSanitary(waitingShift, waitingHelper);

        Shift historicalNight = shift(driver, reserve, today.minusDays(2).atTime(19, 0), ShiftType.NIGHT_12H, 12, ShiftStatus.FINISHED);
        Shift historicalDay = shift(driver, reserve, today.minusDays(1).atTime(7, 0), ShiftType.DAY_12H, 12, ShiftStatus.FINISHED);
        seedQueue(today, manager, availableDriver, doctor);
        seedActiveRoutes(now, manager, runningShift, waitingShift, helper, waitingHelper);
        seedHistory(manager, historicalNight, historicalDay);

        refuel(runningShift, manager, now.minusHours(2), 28, RefuelingStatus.REPORTED, "DEMO/FV/01");
        refuel(historicalNight, manager, historicalNight.getStartTime().plusHours(1), 35, RefuelingStatus.VERIFIED, "DEMO/FV/02");
        refuel(standbyShift, manager, now.minusHours(1), 20, RefuelingStatus.REJECTED, "DEMO/FV/03");
        log.info("Seeded local ambulance demo fleet, queues, shifts, routes and refuelings.");
    }

    private void seedQueue(LocalDate today, User manager, User driver, User doctor) {
        TransportOrder consultation = order(manager, today, LocalTime.of(9, 0), TransportOrderType.CONSULTATION,
                TransportSource.WARD, TransportPriority.HIGH, HOSPITAL, CLINIC, "DEMO: konsultacja dwóch pacjentów");
        patient(consultation, "Testowy", "Pacjent A", "Fikcyjne dane, sala testowa 1");
        patient(consultation, "Testowa", "Pacjentka B", "Fikcyjne dane, sala testowa 2");
        order(manager, today, LocalTime.of(11, 30), TransportOrderType.HOSPITAL_TRANSFER,
                TransportSource.HOSPITAL_EMERGENCY_DEPARTMENT, TransportPriority.URGENT, HOSPITAL, LAB, "DEMO: pilny transport z SOR");
        order(manager, today, LocalTime.of(12, 45), TransportOrderType.DIAGNOSTIC_TEST,
                TransportSource.WARD, TransportPriority.MEDIUM, HOSPITAL, LAB, "DEMO: badanie diagnostyczne");
        order(driver, today, null, TransportOrderType.OTHER,
                TransportSource.NIGHT_MEDICAL_ASSISTANCE, TransportPriority.MEDIUM, "Punkt NPL testowy", HOSPITAL, "DEMO: zlecenie doraźne bez godziny");
        order(doctor, today, null, TransportOrderType.DOCTOR_TRANSPORT,
                TransportSource.PRIMARY_HEALTH_CARE, TransportPriority.HIGH, HOSPITAL, "Punkt POZ testowy", "DEMO: wyjazd zespołu POZ");
        order(manager, today, LocalTime.of(15, 15), TransportOrderType.MEDICAL_DOCUMENTATION,
                TransportSource.MANAGEMENT, TransportPriority.LOW, HOSPITAL, CLINIC, "DEMO: dokumentacja");
        order(manager, today.plusDays(1), LocalTime.of(10, 15), TransportOrderType.PHARMACY_SUPPLY,
                TransportSource.MANAGEMENT, TransportPriority.LOW, "Apteka testowa", HOSPITAL, "DEMO: transport na jutro");
        order(manager, today.plusDays(2), LocalTime.of(13, 30), TransportOrderType.DISCHARGE_HOME,
                TransportSource.SPECIALIST_CLINIC, TransportPriority.MEDIUM, CLINIC, "Punkt odbioru testowy", "DEMO: transport za dwa dni");
        order(manager, today, null, TransportOrderType.TECHNICAL_TRANSPORT,
                TransportSource.MANAGEMENT, TransportPriority.LOW, HOSPITAL, LAB, "DEMO: sprzęt testowy");
        TransportOrder cancelled = order(manager, today, LocalTime.of(16, 0), TransportOrderType.HOSPITAL_TRANSFER,
                TransportSource.WARD, TransportPriority.LOW, HOSPITAL, LAB, "DEMO: anulowane przez oddział");
        cancelled.setStatus(TransportStatus.CANCELLED);
        cancelled.setCancelReason(TransportCancelReason.CANCELLED_BY_WARD);
        cancelled.setCancelledBy(manager);
        cancelled.setCancelledAt(LocalDateTime.now());
    }

    private void seedActiveRoutes(LocalDateTime now, User manager, Shift running, Shift waiting, User helper, User sanitary) {
        LocalDate date = now.toLocalDate();
        Route inProgress = route(running, RouteStatus.IN_PROGRESS, now.minusMinutes(40), running.getAmbulance().getMileage(), LAB, "DEMO recovery: w trakcie, dwa zlecenia");
        addMember(inProgress, helper, RouteMemberRole.SANITARY_WORKER, RouteMemberSource.SHIFT_TEAM);
        addMember(inProgress, null, RouteMemberRole.DOCTOR, RouteMemberSource.POZ);
        TransportOrder first = order(manager, date, now.toLocalTime(), TransportOrderType.DIAGNOSTIC_TEST,
                TransportSource.WARD, TransportPriority.HIGH, HOSPITAL, LAB, "DEMO: pierwsze zlecenie na trasie łączonej");
        addPending(inProgress, first, 1, TransportStatus.NEW);
        TransportOrder second = order(manager, date, now.toLocalTime(), TransportOrderType.RETURN_TRANSPORT,
                TransportSource.SPECIALIST_CLINIC, TransportPriority.MEDIUM, LAB, HOSPITAL, "DEMO: drugie zlecenie na trasie łączonej");
        addPending(inProgress, second, 2, TransportStatus.WAITING_FOR_PICKUP);

        Route paused = route(waiting, RouteStatus.WAITING, now.minusMinutes(65), waiting.getAmbulance().getMileage(), CLINIC, "DEMO recovery: trasa w oczekiwaniu");
        addMember(paused, sanitary, RouteMemberRole.SANITARY_WORKER, RouteMemberSource.SHIFT_TEAM);
        TransportOrder pausedOrder = order(manager, date, null, TransportOrderType.CONSULTATION,
                TransportSource.WARD, TransportPriority.MEDIUM, HOSPITAL, CLINIC, "DEMO: zlecenie na trasie WAITING");
        addPending(paused, pausedOrder, 1, TransportStatus.NEW);
    }

    private void seedHistory(User manager, Shift night, Shift day) {
        LocalDateTime beforeMidnight = night.getStartTime().toLocalDate().atTime(23, 30);
        LocalDateTime afterMidnight = beforeMidnight.plusHours(1);
        completed(night, manager, beforeMidnight, 60, 123070, 12, true);
        completed(night, manager, afterMidnight, 60, 123082, 18, false);
        completed(day, manager, day.getStartTime().plusHours(2), 45, 123100, 24, false);
    }

    private void completed(Shift shift, User manager, LocalDateTime start, int minutes, int odometer, int km, boolean leftAtClinic) {
        Route route = route(shift, RouteStatus.COMPLETED, start, odometer, CLINIC,
                leftAtClinic ? "DEMO raport: przejazd przez północ" : "DEMO raport: wyjazd zakończony");
        LocalDateTime end = start.plusMinutes(minutes);
        route.setFinishedAt(end);
        route.setFinishOdometerKm(odometer + km);
        route.setDistanceKm(km);
        int month = start.getMonthValue();
        Ambulance ambulance = shift.getAmbulance();
        BigDecimal norm = month >= 10 || month <= 3
                ? ambulance.getWinterFuelConsumptionNorm() : ambulance.getSummerFuelConsumptionNorm();
        route.setFuelConsumptionNormUsed(norm);
        route.setEstimatedFuelConsumedLiters(norm.multiply(BigDecimal.valueOf(km)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));

        TransportOrder order = order(manager, leftAtClinic ? LocalDate.now() : start.toLocalDate(), leftAtClinic ? null : start.toLocalTime(),
                TransportOrderType.CONSULTATION, TransportSource.WARD, TransportPriority.MEDIUM, HOSPITAL, CLINIC,
                leftAtClinic ? "DEMO: oczekuje na odbiór po konsultacji" : "DEMO: konsultacja zakończona");
        if (leftAtClinic) {
            order.setStatus(TransportStatus.WAITING_FOR_PICKUP);
        } else {
            order.setStatus(TransportStatus.COMPLETED);
            order.setCompletedAt(end);
            order.setPaperOrderNumber("AW-DEMO-" + (odometer == 123082 ? "01" : "02"));
        }
        link(route, order, 1, TransportStatus.NEW, RouteOrderStatus.COMPLETED, end);
    }

    private User user(String firstName, String lastName, String username, UserRole role) {
        return userRepository.findByUsername(username).orElseGet(() -> {
            User user = new User();
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setUsername(username);
            user.setEmail(username + "@test.pl");
            user.setPasswordHash(passwordEncoder.encode("Password123"));
            user.setUserRole(role);
            user.setActive(true);
            user.setMustChangePassword(false);
            user.setCanWorkAsSanitary(role == UserRole.SANITARY);
            return userRepository.save(user);
        });
    }

    private Ambulance ambulance(String plates, String brand, String model, int mileage, String summer,
                                String winter, int tank, String estimatedFuel, AmbulanceStatus status,
                                boolean active, LocalDateTime now) {
        Ambulance ambulance = new Ambulance();
        ambulance.setRegistrationPlates(plates);
        ambulance.setCarBrand(brand);
        ambulance.setModel(model);
        ambulance.setMileage(mileage);
        ambulance.setSummerFuelConsumptionNorm(new BigDecimal(summer));
        ambulance.setWinterFuelConsumptionNorm(new BigDecimal(winter));
        ambulance.setTankCapacityLiters(BigDecimal.valueOf(tank));
        if (estimatedFuel != null) {
            ambulance.setEstimatedFuelLiters(new BigDecimal(estimatedFuel));
            ambulance.setFuelEstimateUpdatedAt(now);
        }
        ambulance.setStatus(status);
        ambulance.setActive(active);
        return ambulanceRepository.save(ambulance);
    }

    private Shift shift(User driver, Ambulance ambulance, LocalDateTime start, ShiftType type,
                        int hours, ShiftStatus status) {
        Shift shift = new Shift();
        shift.setDriver(driver);
        shift.setCreatedBy(driver);
        shift.setAmbulance(ambulance);
        shift.setShiftType(type);
        shift.setStartTime(start);
        shift.setEndTime(start.plusHours(hours));
        shift.setStatus(status);
        return shiftRepository.save(shift);
    }

    private void addDefaultSanitary(Shift shift, User user) {
        ShiftDefaultMember member = new ShiftDefaultMember();
        member.setShift(shift);
        member.setUser(user);
        member.setStartTime(shift.getStartTime());
        member.setRole(RouteMemberRole.SANITARY_WORKER);
        shiftDefaultMemberRepository.save(member);
    }

    private TransportOrder order(User author, LocalDate date, LocalTime time, TransportOrderType type,
                                 TransportSource source, TransportPriority priority, String from, String to, String note) {
        TransportOrder order = new TransportOrder();
        order.setOrderNumber(transportOrderNumberService.generateOrderNumber());
        order.setCreatedBy(author);
        order.setPlannedDate(date);
        order.setPlannedDepartureTime(time);
        order.setOrderType(type);
        order.setSource(source);
        order.setPriority(priority);
        order.setPickupAddress(from);
        order.setDestinationAddress(to);
        order.setDescription(note);
        order.setStatus(TransportStatus.NEW);
        return transportOrderRepository.save(order);
    }

    private void patient(TransportOrder order, String firstName, String lastName, String pickupDetails) {
        TransportOrderPatientData patient = new TransportOrderPatientData();
        patient.setTransportOrder(order);
        patient.setPatientFirstName(firstName);
        patient.setPatientLastName(lastName);
        patient.setPickupDetails(pickupDetails);
        patientDataRepository.save(patient);
    }

    private Route route(Shift shift, RouteStatus status, LocalDateTime started, int odometer,
                        String destination, String notes) {
        Route route = new Route();
        route.setShift(shift);
        route.setStatus(status);
        route.setStartedAt(started);
        route.setStartOdometerKm(odometer);
        route.setStartAddress(HOSPITAL);
        route.setActualDestinationAddress(destination);
        route.setNotes(notes);
        routeRepository.save(route);
        addMember(route, shift.getDriver(), RouteMemberRole.DRIVER, RouteMemberSource.SHIFT_TEAM);
        return route;
    }

    private void addMember(Route route, User user, RouteMemberRole role, RouteMemberSource source) {
        RouteMember member = new RouteMember();
        member.setRoute(route);
        member.setUser(user);
        member.setRole(role);
        member.setSource(source);
        if (source == RouteMemberSource.SHIFT_TEAM) {
            member.setOriginShift(route.getShift());
        }
        routeMemberRepository.save(member);
    }

    private void addPending(Route route, TransportOrder order, int position, TransportStatus before) {
        order.setStatus(TransportStatus.IN_PROGRESS);
        link(route, order, position, before, RouteOrderStatus.PENDING, null);
    }

    private void link(Route route, TransportOrder order, int position, TransportStatus before,
                      RouteOrderStatus status, LocalDateTime resolvedAt) {
        RouteOrder routeOrder = new RouteOrder();
        routeOrder.setRoute(route);
        routeOrder.setTransportOrder(order);
        routeOrder.setPosition(position);
        routeOrder.setTransportStatusBeforeAssignment(before);
        routeOrder.setStatus(status);
        routeOrder.setResolvedAt(resolvedAt);
        routeOrderRepository.save(routeOrder);
    }

    private void refuel(Shift shift, User manager, LocalDateTime at, int liters,
                        RefuelingStatus status, String invoice) {
        Refueling refueling = new Refueling();
        refueling.setShift(shift);
        refueling.setAmbulance(shift.getAmbulance());
        refueling.setDriver(shift.getDriver());
        refueling.setRefuelingAt(at);
        refueling.setLiters(liters);
        refueling.setFullTank(status == RefuelingStatus.VERIFIED);
        refueling.setMileageAtRefueling(status == RefuelingStatus.VERIFIED ? 123070 : shift.getAmbulance().getMileage());
        refueling.setStatus(status);
        refueling.setInvoiceNumber(invoice);
        refueling.setTotalCost(BigDecimal.valueOf(liters).multiply(new BigDecimal("6.25")));
        if (status != RefuelingStatus.REPORTED) {
            refueling.setVerifiedBy(manager);
            refueling.setVerifiedAt(at.plusMinutes(15));
        }
        if (status == RefuelingStatus.REJECTED) {
            refueling.setNotes("DEMO: faktura do wyjaśnienia");
        }
        refuelingRepository.save(refueling);
    }
}
