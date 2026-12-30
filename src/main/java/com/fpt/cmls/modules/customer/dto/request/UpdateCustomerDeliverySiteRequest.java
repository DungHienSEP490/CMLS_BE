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
public class UpdateCustomerDeliverySiteRequest {

    @Schema(description = "Delivery site / construction project name", example = "Hoa Khanh Narrow Alley Site")
    @NotBlank(message = "Tên địa điểm giao hàng không được để trống")
    @Size(max = 160, message = "Tên địa điểm giao hàng tối đa 160 ký tự")
    private String siteName;

    @Schema(description = "Detailed street or alley address", example = "K124/18 Au Co Alley")
    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    private String address;

    @Schema(description = "Ward / Commune", example = "Hoa Khanh Bac")
    @Size(max = 100, message = "Phường/Xã tối đa 100 ký tự")
    private String ward;

    @Schema(description = "District", example = "Lien Chieu")
    @Size(max = 100, message = "Quận/Huyện tối đa 100 ký tự")
    private String district;

    @Schema(description = "Province / City", example = "Da Nang")
    @Size(max = 100, message = "Tỉnh/Thành phố tối đa 100 ký tự")
    private String province;

    @Schema(description = "On-site receiver / contact person name", example = "Mr. Tuan")
    @Size(max = 120, message = "Tên người nhận hàng tối đa 120 ký tự")
    private String contactName;

    @Schema(description = "On-site contact phone number", example = "0905888999")
    @Size(max = 20, message = "Số điện thoại liên hệ tối đa 20 ký tự")
    @Pattern(regexp = "^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại liên hệ không hợp lệ")
    private String contactPhone;

    @Schema(description = "Road access tag: LARGE_TRUCK | SMALL_TRUCK_ALLEY", example = "SMALL_TRUCK_ALLEY")
    @NotNull(message = "Loại đường tiếp cận không được để trống")
    private RoadAccessType roadAccessType;

    @Schema(description = "Whether this site is default (optional; leave null to preserve current value)", example = "true")
    private Boolean isDefault;

    @Schema(description = "Delivery notes (truck restriction hours, unloading location, etc.)", example = "Narrow 3.5m alley, small dump truck only")
    private String notes;
}
