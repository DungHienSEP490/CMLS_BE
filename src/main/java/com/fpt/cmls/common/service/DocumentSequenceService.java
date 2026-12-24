package com.fpt.cmls.common.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.common.model.enums.DocumentPrefix;
import com.fpt.cmls.common.repository.DocumentSequenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class DocumentSequenceService {

    public static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final DocumentSequenceRepository documentSequenceRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public String nextCode(DocumentPrefix prefix) {
        return nextCode(prefix, LocalDate.now(VIETNAM_ZONE));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public String nextCode(DocumentPrefix prefix, LocalDate referenceDate) {
        if (prefix == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Tiền tố mã chứng từ không được để trống");
        }
        return nextCode(prefix.name(), referenceDate);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public String nextCode(String rawPrefix, LocalDate referenceDate) {
        if (rawPrefix == null || rawPrefix.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Tiền tố mã chứng từ không được để trống");
        }
        String normalizedPrefix = rawPrefix.trim().toUpperCase(Locale.ROOT);
        if (normalizedPrefix.length() > 16) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST, "Tiền tố mã chứng từ không được vượt quá 16 ký tự");
        }
        LocalDate effectiveDate = referenceDate != null ? referenceDate : LocalDate.now(VIETNAM_ZONE);
        return documentSequenceRepository.nextDocumentCode(normalizedPrefix, effectiveDate);
    }
}
