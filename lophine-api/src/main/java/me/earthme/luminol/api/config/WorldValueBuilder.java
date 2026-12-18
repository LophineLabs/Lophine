package me.earthme.luminol.api.config;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * Builds a {@link WorldValue}.
 *
 * @param <T> the value type
 */
@NullMarked
public interface WorldValueBuilder<T extends @Nullable Object> {
    /**
     * Sets the global default copied into each world's snapshot.
     *
     * @param value the default value
     * @return this builder
     */
    WorldValueBuilder<T> global(@Nullable T value);

    /**
     * Builds the world-config value.
     *
     * @return a new {@link WorldValue}
     */
    WorldValue<T> build();
}
