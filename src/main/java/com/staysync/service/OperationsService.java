package com.staysync.service;

import com.staysync.domain.entity.AuditLog;
import com.staysync.domain.entity.HotelSetting;
import com.staysync.domain.entity.HousekeepingTask;
import com.staysync.domain.entity.MaintenanceTicket;
import com.staysync.domain.entity.Notification;
import com.staysync.domain.entity.Room;
import com.staysync.domain.entity.StaffShift;
import com.staysync.domain.entity.User;
import com.staysync.exception.ResourceNotFoundException;
import com.staysync.repository.AuditLogRepository;
import com.staysync.repository.HotelSettingRepository;
import com.staysync.repository.HousekeepingTaskRepository;
import com.staysync.repository.MaintenanceTicketRepository;
import com.staysync.repository.NotificationRepository;
import com.staysync.repository.StaffShiftRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class OperationsService {

    private final HousekeepingTaskRepository housekeepingTaskRepository;
    private final MaintenanceTicketRepository maintenanceTicketRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationRepository notificationRepository;
    private final StaffShiftRepository staffShiftRepository;
    private final HotelSettingRepository hotelSettingRepository;
    private final RoomService roomService;

    public OperationsService(
            HousekeepingTaskRepository housekeepingTaskRepository,
            MaintenanceTicketRepository maintenanceTicketRepository,
            AuditLogRepository auditLogRepository,
            NotificationRepository notificationRepository,
            StaffShiftRepository staffShiftRepository,
            HotelSettingRepository hotelSettingRepository,
            RoomService roomService
    ) {
        this.housekeepingTaskRepository = housekeepingTaskRepository;
        this.maintenanceTicketRepository = maintenanceTicketRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationRepository = notificationRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.hotelSettingRepository = hotelSettingRepository;
        this.roomService = roomService;
    }

    @Transactional
    public HousekeepingTask createHousekeepingTask(Long roomId, User assignee, String notes) {
        Room room = roomService.findById(roomId);
        HousekeepingTask task = new HousekeepingTask();
        task.setRoom(room);
        task.setAssignedTo(assignee);
        task.setNotes(notes);
        task.setStatus("PENDING");
        return housekeepingTaskRepository.save(task);
    }

    @Transactional
    public MaintenanceTicket createMaintenanceTicket(Long roomId, String title, String description, String priority) {
        Room room = roomService.findById(roomId);
        MaintenanceTicket ticket = new MaintenanceTicket();
        ticket.setRoom(room);
        ticket.setTitle(title);
        ticket.setDescription(description);
        ticket.setPriority(priority != null ? priority : "MEDIUM");
        ticket.setStatus("OPEN");
        return maintenanceTicketRepository.save(ticket);
    }

    @Transactional
    public MaintenanceTicket resolveMaintenanceTicket(Long ticketId) {
        MaintenanceTicket ticket = maintenanceTicketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Bakım kaydı bulunamadı: " + ticketId));
        ticket.setStatus("RESOLVED");
        ticket.setResolvedAt(LocalDateTime.now());
        return maintenanceTicketRepository.save(ticket);
    }

    @Transactional
    public AuditLog recordAudit(String actor, String action, String entityType, String entityId, String details) {
        return auditLogRepository.save(new AuditLog(actor, action, entityType, entityId, details));
    }

    @Transactional
    public Notification sendNotification(User recipient, String title, String message) {
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setTitle(title);
        notification.setMessage(message);
        return notificationRepository.save(notification);
    }

    @Transactional
    public StaffShift scheduleShift(User staffMember, LocalDate date, LocalTime start, LocalTime end, String department) {
        StaffShift shift = new StaffShift();
        shift.setStaffMember(staffMember);
        shift.setShiftDate(date);
        shift.setStartTime(start);
        shift.setEndTime(end);
        shift.setDepartment(department);
        return staffShiftRepository.save(shift);
    }

    @Transactional
    public HotelSetting saveSetting(String key, String value, String description) {
        HotelSetting setting = hotelSettingRepository.findBySettingKey(key)
                .orElseGet(() -> new HotelSetting(key, value, description));
        setting.setSettingValue(value);
        if (description != null) {
            setting.setDescription(description);
        }
        return hotelSettingRepository.save(setting);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> recentAuditLogs() {
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc();
    }
}
