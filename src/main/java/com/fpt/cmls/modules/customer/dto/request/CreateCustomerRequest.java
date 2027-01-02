package com.fpt.cmls.modules.customer.dto.request;

import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateCustomerRequest {

    @Schema(description = "Mã khách hàng duy nhất (tự động viết hoa)", example = "KH-NT02")
    @NotBlank(message = "Mã khách hàng không được để trống")
    @Size(max = 32, message = "Mã khách hàng tối đa 32 ký tự")
    private String customerCode;

    @Schema(description = "Tên khách hàng / nhà thầu / đại lý", example = "Nhà thầu Xây dựng Hải Vân")
    @NotBlank(message = "Tên khách hàng không được để trống")
    @Size(max = 180, message = "Tên khách hàng tối đa 180 ký tự")
    private String name;

    @Schema(description = "Tên pháp nhân công ty (nếu có)", example = "Công ty CP Đầu tư & XD Hải Vân")
    @Size(max = 200, message = "Tên công ty tối đa 200 ký tự")
    private String companyName;

    @Schema(description = "Mã số thuế", example = "0402104589")
    @Size(max = 32, message = "Mã số thuế tối đa 32 ký tự")
    private String taxCode;

    @Schema(description = "Phân hạng khách hàng: RETAIL | CONTRACTOR | AGENT", example = "CONTRACTOR")
    @NotNull(message = "Phân hạng khách hàng không được để trống")
    private CustomerTier tier;

    @Schema(description = "Số điện thoại liên hệ chính", example = "0905123456")
    @NotBlank(message = "Số điện thoại không được để trống")
    @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
    @Pattern(regexp = "^[0-9+\\-\\s().]{8,20}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @Schema(description = "Email nhận báo giá / đối chiếu", example = "muahang@haivancons.vn")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 150, message = "Email tối đa 150 ký tự")
    private String email;

    @Schema(description = "Người liên hệ trực tiếp", example = "Lê Quốc Bảo")
    @Size(max = 120, message = "Tên người liên hệ tối đa 120 ký tự")
    private String contactPerson;

    @Schema(description = "Địa chỉ xuất chứng từ / trụ sở", example = "212 Điện Biên Phủ, Thanh Khê, Đà Nẵng")
    private String billingAddress;

    @Schema(description = "Hạn mức công nợ tối đa (VND, mặc định 0)", example = "300000000")
    @DecimalMin(value = "0", message = "Hạn mức công nợ phải lớn hơn hoặc bằng 0")
    @Digits(integer = 18, fraction = 0, message = "Hạn mức công nợ phải là số nguyên VND")
    private BigDecimal creditLimit;

    @Schema(description = "Kỳ hạn thanh toán (ngày; mặc định 0 cho RETAIL, 30 cho CONTRACTOR/AGENT)", example = "30")
    @Min(value = 0, message = "Kỳ hạn thanh toán phải lớn hơn hoặc bằng 0")
    private Integer paymentTermDays;

    @Schema(description = "Ghi chú đặc thù giao dịch")
    private String notes;
}
