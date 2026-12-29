package ru.konoplevdy.transfer.outbox;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import ru.konoplevdy.transfer.event.TransferCreated;
import java.util.UUID;

/** Событие для публикации через Debezium Outbox Event Router. */
@Entity
@Table(name = "outbox_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "aggregatetype")
    private String aggregateType;

    @Column(name = "aggregateid")
    private String aggregateId;

    private String type;

    @Column(nullable = false)
    private String topic;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private TransferCreated payload;

    OutboxEvent(TransferCreated payload) {
        this.aggregateType = "transfer";
        this.aggregateId = payload.transferId().toString();
        this.topic = "transfer-created";
        this.type = "TransferCreated";
        this.payload = payload;
    }
}
