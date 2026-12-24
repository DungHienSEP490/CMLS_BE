package com.fpt.cmls.common.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum DocumentPrefix {

    BG("Báo giá"),
    DH("Đơn hàng"),
    CH("Chuyến giao hàng"),
    PT("Phiếu thu"),
    NT("Biên bản bàn giao tiền mặt COD"),
    BBDC("Biên bản đối chiếu công nợ");

    private final String description;
}
