package io.cribest7890.easyclient.api.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class EventBus {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/EventBus");

    private final Map<Class<?>, CopyOnWriteArrayList<Subscription<?>>> listeners = new ConcurrentHashMap<>();

    public <T> Subscription subscribe(Class<T> type, Consumer<T> consumer) {
        return subscribe(null, type, consumer);
    }

    public <T> Subscription subscribe(Object owner, Class<T> type, Consumer<T> consumer) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(consumer, "consumer");

        Subscription<T> subscription = new Subscription<>(this, owner, type, consumer);
        listeners.computeIfAbsent(type, ignored -> new CopyOnWriteArrayList<>()).add(subscription);
        return subscription;
    }

    @SuppressWarnings("unchecked")
    public <T> void post(T event) {
        if (event == null) {
            return;
        }

        CopyOnWriteArrayList<Subscription<?>> subscriptions = listeners.get(event.getClass());
        if (subscriptions == null) {
            return;
        }

        for (Subscription<?> subscription : subscriptions) {
            if (subscription.closed.get()) {
                continue;
            }

            try {
                ((Consumer<T>) subscription.consumer).accept(event);
            } catch (Throwable throwable) {
                LOGGER.error("Event listener for {} failed", event.getClass().getName(), throwable);
            }
        }
    }

    public void unsubscribeAll(Object owner) {
        for (CopyOnWriteArrayList<Subscription<?>> subscriptions : listeners.values()) {
            subscriptions.removeIf(subscription -> subscription.owner == owner);
        }
    }

    public void clear() {
        listeners.clear();
    }

    private void remove(Subscription<?> subscription) {
        CopyOnWriteArrayList<Subscription<?>> subscriptions = listeners.get(subscription.type);
        if (subscriptions == null) {
            return;
        }

        subscriptions.remove(subscription);
        if (subscriptions.isEmpty()) {
            listeners.remove(subscription.type, subscriptions);
        }
    }

    public static final class Subscription<T> implements AutoCloseable {
        private final EventBus bus;
        private final Object owner;
        private final Class<T> type;
        private final Consumer<T> consumer;
        private final AtomicBoolean closed = new AtomicBoolean();

        private Subscription(EventBus bus, Object owner, Class<T> type, Consumer<T> consumer) {
            this.bus = bus;
            this.owner = owner;
            this.type = type;
            this.consumer = consumer;
        }

        @Override
        public void close() {
            if (closed.compareAndSet(false, true)) {
                bus.remove(this);
            }
        }
    }
}
