package org.yassine.commercialservice.entities;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.yassine.commercialservice.enums.PaymentTermStatus;
import org.yassine.commercialservice.enums.PaymentTrigger;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payment_terms")
@Getter
@Setter
@NoArgsConstructor
public class PaymentTerm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quote_id", nullable = false)
    private Quote quote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentTrigger trigger;

    @Column(nullable = false, length = 200)
    private String description;

    // Pourcentage facultatif : les conditions de maintenance peuvent être un montant fixe
    @Column(precision = 5, scale = 2)
    private BigDecimal percentage;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentTermStatus status = PaymentTermStatus.PENDING;


}
