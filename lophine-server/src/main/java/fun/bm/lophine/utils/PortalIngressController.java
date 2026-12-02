package fun.bm.lophine.utils;

import me.earthme.luminol.config.modules.function.PortalRateLimiterConfig;
import net.minecraft.server.level.ServerLevel;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * Destination-region token bucket for cross-region portal transfers.
 *
 * <p>Tokens are replenished by the destination region's tick. A source region
 * therefore cannot continue feeding entities at 20 TPS when the destination
 * region has fallen behind.</p>
 */
public final class PortalIngressController {
    private final BooleanSupplier enabledSupplier;
    private final IntSupplier tokensPerTickSupplier;
    private final IntSupplier burstCapacitySupplier;
    private final AtomicInteger availableTokens;
    private final LongAdder admittedEntities = new LongAdder();
    private final LongAdder deferredEntities = new LongAdder();

    public PortalIngressController() {
        this((ServerLevel) null);
    }

    public PortalIngressController(final @Nullable ServerLevel destinationWorld) {
        this(
                () -> PortalRateLimiterConfig.destinationBackpressureEnabled.get(bukkitWorld(destinationWorld)),
                () -> PortalRateLimiterConfig.portalIngressTokensPerTick.get(bukkitWorld(destinationWorld)),
                () -> PortalRateLimiterConfig.portalIngressBurstCapacity.get(bukkitWorld(destinationWorld))
        );
    }

    PortalIngressController(
            final @NotNull BooleanSupplier enabledSupplier,
            final @NotNull IntSupplier tokensPerTickSupplier,
            final @NotNull IntSupplier burstCapacitySupplier
    ) {
        this.enabledSupplier = Objects.requireNonNull(enabledSupplier, "enabledSupplier");
        this.tokensPerTickSupplier = Objects.requireNonNull(tokensPerTickSupplier, "tokensPerTickSupplier");
        this.burstCapacitySupplier = Objects.requireNonNull(burstCapacitySupplier, "burstCapacitySupplier");
        this.availableTokens = new AtomicInteger(this.capacity());
    }

    private static @Nullable World bukkitWorld(final @Nullable ServerLevel world) {
        return world == null ? null : world.getWorld();
    }

    private int tokensPerTick() {
        return Math.max(1, this.tokensPerTickSupplier.getAsInt());
    }

    private int capacity() {
        return Math.max(this.tokensPerTick(), this.burstCapacitySupplier.getAsInt());
    }

    public void refillForDestinationTick() {
        if (!this.enabledSupplier.getAsBoolean()) {
            return;
        }

        final int refill = this.tokensPerTick();
        final int capacity = Math.max(refill, this.burstCapacitySupplier.getAsInt());
        this.availableTokens.getAndUpdate(current -> (int) Math.min((long) capacity, (long) current + refill));
    }

    public boolean tryAcquire(final int entityCount) {
        return this.tryAcquireTokens(entityCount) >= 0;
    }

    /**
     * Attempts to admit a portal transfer of {@code entityCount} entities.
     *
     * @return {@code 0} if backpressure is disabled, the deducted token count ({@code > 0})
     * if admitted, or {@code -1} if deferred due to insufficient tokens.
     */
    public int tryAcquireTokens(final int entityCount) {
        if (!this.enabledSupplier.getAsBoolean()) {
            return 0;
        }

        final int entityTotal = Math.max(1, entityCount);
        final int required = Math.min(entityTotal, this.capacity());
        for (; ; ) {
            final int current = this.availableTokens.get();
            if (current < required) {
                this.deferredEntities.add(entityTotal);
                return -1;
            }
            if (this.availableTokens.compareAndSet(current, current - required)) {
                this.admittedEntities.add(entityTotal);
                return required;
            }
        }
    }

    public void refund(final int tokens) {
        this.refund(tokens, 0);
    }

    public void refund(final int tokens, final int entityCount) {
        if (tokens <= 0 || !this.enabledSupplier.getAsBoolean()) {
            return;
        }

        final int capacity = this.capacity();
        this.availableTokens.getAndUpdate(current -> (int) Math.min((long) capacity, (long) current + tokens));
        if (entityCount > 0) {
            this.admittedEntities.add(-entityCount);
        }
    }

    public void splitInto(final @NotNull Collection<PortalIngressController> targets) {
        if (targets.isEmpty()) {
            return;
        }

        final int currentTokens = Math.max(0, this.availableTokens.get());
        final int targetCount = targets.size();
        final int baseShare = currentTokens / targetCount;
        int remainder = currentTokens % targetCount;
        boolean transferredCounters = false;
        for (final PortalIngressController target : targets) {
            final int share = Math.min(target.capacity(), baseShare + (remainder > 0 ? 1 : 0));
            if (remainder > 0) {
                --remainder;
            }
            target.availableTokens.set(share);
            if (!transferredCounters) {
                target.admittedEntities.add(this.admittedEntities.sum());
                target.deferredEntities.add(this.deferredEntities.sum());
                transferredCounters = true;
            }
        }
    }

    public void mergeInto(final @NotNull PortalIngressController target) {
        Objects.requireNonNull(target, "target");
        final int fromTokens = Math.max(0, this.availableTokens.get());
        final int targetCapacity = target.capacity();
        target.availableTokens.getAndUpdate(current -> Math.min(targetCapacity, Math.min(Math.max(0, current), fromTokens)));
        target.admittedEntities.add(this.admittedEntities.sum());
        target.deferredEntities.add(this.deferredEntities.sum());
    }

    public int availableTokens() {
        return this.availableTokens.get();
    }

    public long admittedEntities() {
        return this.admittedEntities.sum();
    }

    public long deferredEntities() {
        return this.deferredEntities.sum();
    }
}
