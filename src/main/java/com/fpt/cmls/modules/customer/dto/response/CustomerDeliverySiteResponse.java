package com.fpt.cmls.modules.customer.dto.response;

import com.fpt.cmls.modules.customer.model.entity.CustomerDeliverySite;
import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDeliverySiteResponse {

    private Long id;
    private String siteName;
    private String address;
    private String ward;
    private String district;
    private String province;
    private String contactName;
    private String contactPhone;
    private RoadAccessType roadAccessType;
    private Boolean isDefault;
    private Boolean isActive;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;

    public static CustomerDeliverySiteResponse from(CustomerDeliverySite site) {
        return CustomerDeliverySiteResponse.builder()
                .id(site.getId())
                .siteName(site.getSiteName())
                .address(site.getAddress())
                .ward(site.getWard())
                .district(site.getDistrict())
                .province(site.getProvince())
                .contactName(site.getContactName())
                .contactPhone(site.getContactPhone())
                .roadAccessType(site.getRoadAccessType())
                .isDefault(site.getIsDefault())
                .isActive(site.getIsActive())
                .notes(site.getNotes())
                .createdAt(site.getCreatedAt())
                .updatedAt(site.getUpdatedAt())
                .build();
    }
}
