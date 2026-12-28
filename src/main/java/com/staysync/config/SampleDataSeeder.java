package com.staysync.config;

import com.staysync.domain.entity.Amenity;
import com.staysync.domain.entity.Guest;
import com.staysync.domain.entity.PricingRule;
import com.staysync.domain.entity.Reservation;
import com.staysync.domain.entity.Room;
import com.staysync.domain.entity.RoomAmenity;
import com.staysync.domain.enums.AdjustmentType;
import com.staysync.domain.enums.PricingRuleType;
import com.staysync.domain.enums.ReservationStatus;
import com.staysync.domain.enums.RoomStatus;
import com.staysync.domain.enums.RoomType;
import com.staysync.repository.AmenityRepository;
import com.staysync.repository.GuestRepository;
import com.staysync.repository.PricingRuleRepository;
import com.staysync.repository.ReservationRepository;
import com.staysync.repository.RoomAmenityRepository;
import com.staysync.repository.RoomRepository;
import com.staysync.service.InvoicePaymentService;
import com.staysync.service.OperationsService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Order(2)
@ConditionalOnProperty(name = "staysync.seed-sample-data", havingValue = "true")
public class SampleDataSeeder implements ApplicationRunner {

    private final RoomRepository roomRepository;
    private final GuestRepository guestRepository;
    private final PricingRuleRepository pricingRuleRepository;
    private final ReservationRepository reservationRepository;
    private final AmenityRepository amenityRepository;
    private final RoomAmenityRepository roomAmenityRepository;
    private final InvoicePaymentService invoicePaymentService;
    private final OperationsService operationsService;

    public SampleDataSeeder(
            RoomRepository roomRepository,
            GuestRepository guestRepository,
            PricingRuleRepository pricingRuleRepository,
            ReservationRepository reservationRepository,
            AmenityRepository amenityRepository,
            RoomAmenityRepository roomAmenityRepository,
            InvoicePaymentService invoicePaymentService,
            OperationsService operationsService
    ) {
        this.roomRepository = roomRepository;
        this.guestRepository = guestRepository;
        this.pricingRuleRepository = pricingRuleRepository;
        this.reservationRepository = reservationRepository;
        this.amenityRepository = amenityRepository;
        this.roomAmenityRepository = roomAmenityRepository;
        this.invoicePaymentService = invoicePaymentService;
        this.operationsService = operationsService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (roomRepository.count() > 0) {
            return;
        }

        Room r101 = roomRepository.save(new Room("101", RoomType.STANDARD, new BigDecimal("1500.00"), 2, RoomStatus.AVAILABLE, 1, "Bahçe manzaralı standart oda"));
        Room r102 = roomRepository.save(new Room("102", RoomType.STANDARD, new BigDecimal("1500.00"), 2, RoomStatus.OCCUPIED, 1, "Şehir manzaralı standart oda"));
        Room r201 = roomRepository.save(new Room("201", RoomType.DELUXE, new BigDecimal("2400.00"), 3, RoomStatus.AVAILABLE, 2, "Balkonlu deluxe oda"));
        Room r202 = roomRepository.save(new Room("202", RoomType.DELUXE, new BigDecimal("2400.00"), 3, RoomStatus.OUT_OF_CHECKOUT, 2, "Deniz manzaralı deluxe oda"));
        Room r301 = roomRepository.save(new Room("301", RoomType.SUITE, new BigDecimal("4200.00"), 4, RoomStatus.AVAILABLE, 3, "Jakuzili kral süit"));
        Room r302 = roomRepository.save(new Room("302", RoomType.SUITE, new BigDecimal("4000.00"), 4, RoomStatus.MAINTENANCE, 3, "Panoramik teraslı süit"));

        Amenity wifi = ensureAmenity("Wi-Fi", "Yüksek hızlı kablosuz internet");
        Amenity ac = ensureAmenity("Klima", "Merkezi iklimlendirme sistemi");
        Amenity balcony = ensureAmenity("Deniz Manzaralı Balkon", "Geniş özel balkon");
        Amenity jacuzzi = ensureAmenity("Jakuzi", "Spa küveti");
        Amenity minibar = ensureAmenity("Minibar", "Günlük yenilenen içecekler");

        roomAmenityRepository.saveAll(List.of(
                new RoomAmenity(r101, wifi), new RoomAmenity(r101, ac),
                new RoomAmenity(r102, wifi), new RoomAmenity(r102, ac),
                new RoomAmenity(r201, wifi), new RoomAmenity(r201, balcony), new RoomAmenity(r201, minibar),
                new RoomAmenity(r301, wifi), new RoomAmenity(r301, jacuzzi), new RoomAmenity(r301, balcony)
        ));

        Guest g1 = guestRepository.save(new Guest("Ahmet Yılmaz", "ahmet.yilmaz@example.com", "05321112233", "11122233344", "Sessiz oda tercihi"));
        Guest g2 = guestRepository.save(new Guest("Zeynep Kaya", "zeynep.kaya@example.com", "05334445566", "22233344455", "VIP misafir"));
        Guest g3 = guestRepository.save(new Guest("Mehmet Demir", "mehmet.demir@example.com", "05447778899", "33344455566", "Geç check-in"));
        Guest g4 = guestRepository.save(new Guest("Elif Şahin", "elif.sahin@example.com", "05552223344", "44455566677", null));
        guestRepository.save(new Guest("Caner Aydın", "caner.aydin@example.com", "05056667788", "55566677788", "Havaalanı transferi"));

        seedPricingRules();

        LocalDate today = LocalDate.now();
        Reservation checkedInRes = createSampleReservation("SS-DEMO-1001", r102, g1, 2, today.minusDays(1), today.plusDays(2), new BigDecimal("4500.00"), ReservationStatus.CHECKED_IN);
        checkedInRes.setCheckedInAt(LocalDateTime.now().minusDays(1));
        reservationRepository.save(checkedInRes);

        createSampleReservation("SS-DEMO-1002", r201, g2, 2, today, today.plusDays(3), new BigDecimal("7200.00"), ReservationStatus.CONFIRMED);
        createSampleReservation("SS-DEMO-1003", r101, g3, 2, today.plusDays(3), today.plusDays(6), new BigDecimal("4500.00"), ReservationStatus.PENDING);
        Reservation checkedOutRes = createSampleReservation("SS-DEMO-1004", r301, g4, 3, today.minusDays(4), today.minusDays(1), new BigDecimal("12600.00"), ReservationStatus.CHECKED_OUT);
        checkedOutRes.setCheckedInAt(LocalDateTime.now().minusDays(4));
        checkedOutRes.setCheckedOutAt(LocalDateTime.now().minusDays(1));
        reservationRepository.save(checkedOutRes);

        var paidInvoice = invoicePaymentService.issueInvoice(checkedOutRes.getId());
        invoicePaymentService.recordPayment(paidInvoice.getId(), paidInvoice.getTotalAmount(), "CREDIT_CARD", "POS-DEMO-901");
        invoicePaymentService.issueInvoice(checkedInRes.getId());

        operationsService.createHousekeepingTask(r202.getId(), null, "Check-out sonrası genel temizlik");
        operationsService.createMaintenanceTicket(r302.getId(), "Klima Bakımı", "Yıllık filtre ve gaz kontrolü", "HIGH");
        operationsService.recordAudit("admin", "SEED_DEMO_DATA", "System", "INIT", "Örnek otel verileri yüklendi");
    }

    private Amenity ensureAmenity(String name, String description) {
        return amenityRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> amenityRepository.save(new Amenity(name, description)));
    }

    private void seedPricingRules() {
        PricingRule weekend = new PricingRule();
        weekend.setName("Hafta Sonu +15%");
        weekend.setRuleType(PricingRuleType.WEEKEND);
        weekend.setAdjustmentType(AdjustmentType.PERCENTAGE);
        weekend.setAdjustmentValue(new BigDecimal("15.00"));
        weekend.setPriority(10);
        weekend.setActive(true);
        weekend.setDescription("Cuma ve Cumartesi geceleri %15 artış");

        PricingRule summer = new PricingRule();
        summer.setName("Yaz Sezonu 1.25x");
        summer.setRuleType(PricingRuleType.SEASONAL);
        summer.setAdjustmentType(AdjustmentType.MULTIPLIER);
        summer.setAdjustmentValue(new BigDecimal("1.25"));
        summer.setStartDate(LocalDate.now().plusMonths(1));
        summer.setEndDate(LocalDate.now().plusMonths(4));
        summer.setPriority(20);
        summer.setActive(true);
        summer.setDescription("Yüksek sezon çarpanı");

        PricingRule longStay = new PricingRule();
        longStay.setName("5+ Gece -10%");
        longStay.setRuleType(PricingRuleType.LONG_STAY);
        longStay.setAdjustmentType(AdjustmentType.PERCENTAGE);
        longStay.setAdjustmentValue(new BigDecimal("-10.00"));
        longStay.setMinNights(5);
        longStay.setPriority(30);
        longStay.setActive(true);
        longStay.setDescription("Uzun konaklama indirimi");

        pricingRuleRepository.saveAll(List.of(weekend, summer, longStay));
    }

    private Reservation createSampleReservation(
            String code,
            Room room,
            Guest guest,
            int guestCount,
            LocalDate checkIn,
            LocalDate checkOut,
            BigDecimal total,
            ReservationStatus status
    ) {
        Reservation res = new Reservation();
        res.setReservationCode(code);
        res.setRoom(room);
        res.setGuest(guest);
        res.setGuestName(guest.getFullName());
        res.setGuestEmail(guest.getEmail());
        res.setGuestPhone(guest.getPhone());
        res.setGuestCount(guestCount);
        res.setCheckInDate(checkIn);
        res.setCheckOutDate(checkOut);
        res.setTotalAmount(total);
        res.setPriceSummary("Demo rezervasyon (" + total + " TL)");
        res.setStatus(status);
        return reservationRepository.save(res);
    }
}
