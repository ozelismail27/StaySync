package com.staysync.dto;

import com.staysync.domain.entity.Guest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public final class GuestDtos {

    private GuestDtos() {
    }

    public record GuestRequest(
            @NotBlank(message = "Ad soyad zorunludur")
            String fullName,

            @NotBlank(message = "E-posta zorunludur")
            @Email(message = "Geçerli bir e-posta adresi giriniz")
            String email,

            String phone,
            String identityNumber,
            String notes
    ) {
    }

    public record GuestResponse(
            Long id,
            String fullName,
            String email,
            String phone,
            String identityNumber,
            String notes
    ) {
        public static GuestResponse from(Guest guest) {
            return new GuestResponse(
                    guest.getId(),
                    guest.getFullName(),
                    guest.getEmail(),
                    guest.getPhone(),
                    guest.getIdentityNumber(),
                    guest.getNotes()
            );
        }
    }
}
