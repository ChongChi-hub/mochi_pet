package com.petcare.user.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.petcare.user.domain.Address;

/**
 * Saved shipping/contact address representation.
 */
public record AddressResponse(
        Long id,
        String receiverName,
        String phone,
        String province,
        String district,
        String ward,
        String street,
        @JsonProperty("isDefault") boolean isDefault,
        Double latitude,
        Double longitude
) {
    public AddressResponse(
            Long id,
            String receiverName,
            String phone,
            String province,
            String district,
            String ward,
            String street,
            boolean isDefault
    ) {
        this(id, receiverName, phone, province, district, ward, street, isDefault, null, null);
    }

    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getReceiverName(),
                address.getPhone(),
                address.getProvince(),
                address.getDistrict(),
                address.getWard(),
                address.getStreet(),
                address.isDefault(),
                address.getLatitude(),
                address.getLongitude()
        );
    }
}
