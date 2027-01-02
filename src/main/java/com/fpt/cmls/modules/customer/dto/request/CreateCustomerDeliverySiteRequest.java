package com.fpt.cmls.modules.customer.dto.request;

import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class CreateCustomerDeliverySiteRequest {

    @Schema(description = "Delivery site / construction project name", example = "Nam Hoa Xuan Urban Project")
    @NotBlank(message = "Tên địa điểm giao hàng không được để trống")
    @Size(max = 160, message = "Tên địa điểm giao hàng tối đa 160 ký tự")
    private String siteName;

    @Schema(description = "Detailed street or alley address", example = "Lot B2-15 Minh Mang Street")
    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    private String address;

    @Schema(description = "Ward / Commune", example = "Hoa Quy")
    @Size(max = 100, message = "Phường/Xã tối đa 100 ký tự")
    private String ward;

    @Schema(description = "District", example = "Ngu Hanh Son")
    @Size(max = 100, message = "Quận/Huyện tối đa 100 ký tự")
    private String district;

    @Schema(description = "Province / City", example = "Da Nang")
    @Size(max = 100, message = "Tỉnh/Thành phố tối đa 100 ký tự")
    private String province;

    @Schema(description = "On-site receiver / contact person name", example = "Mr. Son")
    @Size(max = 120, message = "Tên người nhận hàng tối đa 120 ký tự")
    private String contactName;

    @Schema(description = "On-site contact phone number", example = "0935111222")
    @Size(max = 20, message = "Số điện thoại liên hệ tối đa 20 ký tự")
    @Pattern(regexp = "^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại liên hệ không hợp lệ")
    private String contactPhone;

    @Schema(description = "Road access tag: LARGE_TRUCK | SMALL_TRUCK_ALLEY", example = "LARGE_TRUCK")
    @NotNull(message = "Loại đường tiếp cận không được để trống")
    private RoadAccessType roadAccessType;

    @Schema(description = "Set as the customer's default delivery site (default false)", example = "false")
    private Boolean isDefault;

    @Schema(description = "Delivery notes (truck restriction hours, unloading location, etc.)", example = "Unload near Gate B before 17:00")
    private String notes;
}
