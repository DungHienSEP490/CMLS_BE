package com.fpt.cmls.common.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.common.model.enums.DocumentPrefix;
import com.fpt.cmls.common.repository.DocumentSequenceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentSequenceServiceTest {

    @Mock
    private DocumentSequenceRepository documentSequenceRepository;

    @InjectMocks
    private DocumentSequenceService documentSequenceService;

    @Test
    void nextCode_withEnumPrefixAndDate_delegatesToPostgresFunction() {
        LocalDate date = LocalDate.of(2026, 12, 24);
        when(documentSequenceRepository.nextDocumentCode("DH", date)).thenReturn("DH-202612-0001");

        String code = documentSequenceService.nextCode(DocumentPrefix.DH, date);

        assertThat(code).isEqualTo("DH-202612-0001");
        verify(documentSequenceRepository).nextDocumentCode("DH", date);
    }

    @Test
    void nextCode_withBlankPrefix_throwsInvalidRequest() {
        assertThatThrownBy(() -> documentSequenceService.nextCode("   ", LocalDate.of(2026, 12, 24)))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }
}
