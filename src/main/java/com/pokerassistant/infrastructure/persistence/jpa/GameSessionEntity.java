package com.pokerassistant.infrastructure.persistence.jpa;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "game_session")
public class GameSessionEntity {
    @Id private UUID id;
    @Column(name = "table_id", nullable = false, unique = true) private UUID tableId;
    @Column(nullable = false, length = 20) private String status;
    @Column(name = "table_capacity", nullable = false) private int tableCapacity;
    @Column(name = "dealer_button_seat_number") private Integer dealerButtonSeatNumber;
    @Column(name = "current_hand_number", nullable = false) private long currentHandNumber;
    @Column(name = "current_hand_id") private UUID currentHandId;
    @Column(name = "small_blind", nullable = false) private long smallBlind;
    @Column(name = "big_blind", nullable = false) private long bigBlind;
    @Column(nullable = false) private long ante;
    @Column(name = "betting_structure", nullable = false, length = 20) private String bettingStructure;
    @Column(name = "minimum_bet", nullable = false) private long minimumBet;
    @Version @Column(nullable = false) private Long version;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("seatNumber ASC")
    private List<GameSessionPlayerEntity> players = new ArrayList<>();

    protected GameSessionEntity() {}

    public GameSessionEntity(UUID id, UUID tableId, String status, int tableCapacity,
            Integer dealerButtonSeatNumber, long currentHandNumber, UUID currentHandId,
            long smallBlind, long bigBlind, long ante, String bettingStructure, long minimumBet) {
        this.id = Objects.requireNonNull(id);
        this.tableId = Objects.requireNonNull(tableId);
        this.status = Objects.requireNonNull(status);
        this.tableCapacity = tableCapacity;
        this.dealerButtonSeatNumber = dealerButtonSeatNumber;
        this.currentHandNumber = currentHandNumber;
        this.currentHandId = currentHandId;
        this.smallBlind = smallBlind;
        this.bigBlind = bigBlind;
        this.ante = ante;
        this.bettingStructure = Objects.requireNonNull(bettingStructure);
        this.minimumBet = minimumBet;
    }

    public void addPlayer(GameSessionPlayerEntity player) {
        Objects.requireNonNull(player);
        player.setSession(this);
        players.add(player);
    }

    /**
     * Synchronizes the managed child collection by stable player identity.
     * Existing rows are updated in place, avoiding delete/insert ordering
     * conflicts with the (session_id, seat_number) unique constraint.
     */
    public void replaceStateFrom(GameSessionEntity source) {
        this.tableId = source.tableId;
        this.status = source.status;
        this.tableCapacity = source.tableCapacity;
        this.dealerButtonSeatNumber = source.dealerButtonSeatNumber;
        this.currentHandNumber = source.currentHandNumber;
        this.currentHandId = source.currentHandId;
        this.smallBlind = source.smallBlind;
        this.bigBlind = source.bigBlind;
        this.ante = source.ante;
        this.bettingStructure = source.bettingStructure;
        this.minimumBet = source.minimumBet;

        Map<UUID, GameSessionPlayerEntity> sourceByPlayerId = new HashMap<>();
        source.players.forEach(player -> sourceByPlayerId.put(player.getPlayerId(), player));

        Iterator<GameSessionPlayerEntity> iterator = players.iterator();
        while (iterator.hasNext()) {
            GameSessionPlayerEntity existing = iterator.next();
            GameSessionPlayerEntity replacement = sourceByPlayerId.remove(existing.getPlayerId());
            if (replacement == null) {
                iterator.remove();
            } else {
                existing.updateFrom(replacement);
            }
        }

        sourceByPlayerId.values().forEach(player -> addPlayer(
                new GameSessionPlayerEntity(player.getPlayerId(), player.getPlayerName(),
                        player.getSeatNumber(), player.getStack())));
    }

    public UUID getId() { return id; }
    public UUID getTableId() { return tableId; }
    public String getStatus() { return status; }
    public int getTableCapacity() { return tableCapacity; }
    public Integer getDealerButtonSeatNumber() { return dealerButtonSeatNumber; }
    public long getCurrentHandNumber() { return currentHandNumber; }
    public UUID getCurrentHandId() { return currentHandId; }
    public long getSmallBlind() { return smallBlind; }
    public long getBigBlind() { return bigBlind; }
    public long getAnte() { return ante; }
    public String getBettingStructure() { return bettingStructure; }
    public long getMinimumBet() { return minimumBet; }
    public Long getVersion() { return version; }
    public List<GameSessionPlayerEntity> getPlayers() { return List.copyOf(players); }
}
