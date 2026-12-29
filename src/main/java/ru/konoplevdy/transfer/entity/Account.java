package ru.konoplevdy.transfer.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/** Счёт списания с балансом в одной валюте. */
@Entity
@Table(name = "accounts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Account {
    @Id
    private UUID id;

    @Column(precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(length = 3)
    private String currency;
}
