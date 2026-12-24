package com.fpt.cmls.common.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class DocumentSequenceId implements Serializable {

    @Column(name = "prefix", nullable = false, length = 16)
    private String prefix;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "period_ym", nullable = false, length = 6, columnDefinition = "CHAR(6)")
    private String periodYm;
}
