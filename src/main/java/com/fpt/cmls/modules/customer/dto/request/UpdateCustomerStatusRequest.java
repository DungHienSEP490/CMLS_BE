package com.fpt.cmls.modules.customer.dto.request;

import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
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
public class UpdateCustomerStatusRequest {

    @Schema(description = "Trạng thái mới của khách hàng: ACTIVE | INACTIVE", example = "INACTIVE")
    @NotNull(message = "Trạng thái khách hàng không được để trống")
    private CustomerStatus status;

    @Schema(description = "Lý do ngừng giao dịch hoặc kích hoạt lại (tùy chọn)", example = "Tạm ngừng giao dịch theo yêu cầu khách hàng")
    @Size(max = 500, message = "Lý do tối đa 500 ký tự")
    private String reason;
}
