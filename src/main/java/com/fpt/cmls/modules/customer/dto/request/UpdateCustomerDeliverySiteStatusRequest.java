package com.fpt.cmls.modules.customer.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateCustomerDeliverySiteStatusRequest {

    @Schema(description = "New active status of the delivery site (false when construction is completed)", example = "false")
    @NotNull(message = "Trạng thái hoạt động không được để trống")
    private Boolean isActive;

    @Schema(description = "Reason for deactivating or reactivating the delivery site (optional)", example = "Construction completed")
    @Size(max = 500, message = "Lý do tối đa 500 ký tự")
    private String reason;
}
