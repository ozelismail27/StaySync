package com.staysync.service;

import com.staysync.domain.entity.Guest;
import com.staysync.dto.GuestDtos;
import com.staysync.exception.BusinessRuleException;
import com.staysync.exception.ResourceNotFoundException;
import com.staysync.repository.GuestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class GuestService {

    private final GuestRepository guestRepository;

    public GuestService(GuestRepository guestRepository) {
        this.guestRepository = guestRepository;
    }

    @Transactional(readOnly = true)
    public List<Guest> findAll() {
        return guestRepository.findAllByOrderByFullNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Guest> search(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        return guestRepository.searchGuests(query.trim());
    }

    @Transactional(readOnly = true)
    public Guest findById(Long id) {
        return guestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Misafir bulunamadı: " + id));
    }

    @Transactional
    public Guest createGuest(GuestDtos.GuestRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (guestRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("Bu e-posta adresi ile kayıtlı misafir zaten var: " + normalizedEmail);
        }
        Guest guest = new Guest(
                request.fullName().trim(),
                normalizedEmail,
                request.phone() != null ? request.phone().trim() : null,
                request.identityNumber() != null ? request.identityNumber().trim() : null,
                request.notes()
        );
        return guestRepository.save(guest);
    }

    @Transactional
    public Guest updateGuest(Long id, GuestDtos.GuestRequest request) {
        Guest guest = findById(id);
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        guestRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BusinessRuleException("Bu e-posta adresi başka bir misafirde kullanılıyor: " + normalizedEmail);
            }
        });
        guest.setFullName(request.fullName().trim());
        guest.setEmail(normalizedEmail);
        guest.setPhone(request.phone() != null ? request.phone().trim() : null);
        guest.setIdentityNumber(request.identityNumber() != null ? request.identityNumber().trim() : null);
        guest.setNotes(request.notes());
        return guestRepository.save(guest);
    }

    @Transactional
    public Guest findOrCreateByEmail(String fullName, String email, String phone) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return guestRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> guestRepository.save(new Guest(
                        fullName.trim(),
                        normalizedEmail,
                        phone != null ? phone.trim() : null,
                        null,
                        null
                )));
    }
}
