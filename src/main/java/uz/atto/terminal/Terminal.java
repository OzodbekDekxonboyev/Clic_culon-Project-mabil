package uz.atto.terminal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "terminals")
public class Terminal {
    @Id
    private UUID id;

    @Column(name = "terminal_code", nullable = false, unique = true, length = 40)
    private String terminalCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "transport_type", nullable = false, length = 20)
    private TransportType transportType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TerminalStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TerminalMode mode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Terminal() {
    }

    public Terminal(String terminalCode, String name, TransportType transportType, TerminalStatus status, TerminalMode mode) {
        this.id = UUID.randomUUID();
        this.terminalCode = terminalCode;
        this.name = name;
        this.transportType = transportType;
        this.status = status;
        this.mode = mode;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getTerminalCode() {
        return terminalCode;
    }

    public String getName() {
        return name;
    }

    public TransportType getTransportType() {
        return transportType;
    }

    public TerminalStatus getStatus() {
        return status;
    }

    public TerminalMode getMode() {
        return mode;
    }
}