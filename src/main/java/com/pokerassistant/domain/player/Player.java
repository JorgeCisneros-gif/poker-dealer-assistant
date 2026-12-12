
package com.pokerassistant.domain.player;

import java.util.Objects;
import java.util.UUID;

public class Player {

    private final UUID id;
    private String name;

    public Player(String name) {
        this(UUID.randomUUID(), name);
    }

    public Player(UUID id, String name) {
        this.id = Objects.requireNonNull(id, "Player ID cannot be null");
        setName(name);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void rename(String name) {
        setName(name);
    }

    private void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Player name cannot be null or blank"
            );
        }

        this.name = name.trim();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }

        if (!(object instanceof Player player)) {
            return false;
        }

        return id.equals(player.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
