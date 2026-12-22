package com.coelhotechne.inventory_management_ctp.modules.globalClass.health;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.concurrent.*;

//Banco no readiness com resposta em ate 2 s: com o banco fora, o pool esperaria o connection-timeout inteiro e o
//balanceador veria tempo esgotado em vez de DOWN. Uma checagem por vez; as seguintes aguardam a mesma
@Component("database")
public class DatabaseHealthIndicator implements HealthIndicator {
    private static final long TIMEOUT_MILLIS = 2000;

    private final DataSource dataSource;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "database-health");
        t.setDaemon(true);
        return t;
    });
    private volatile Future<Boolean> running;

    public DatabaseHealthIndicator(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Health health() {
        Future<Boolean> check;
        synchronized (this) {
            if (running == null || running.isDone()) {
                running = executor.submit(this::valid);
            }
            check = running;
        }
        try {
            return Boolean.TRUE.equals(check.get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) ? Health.up().build() : Health.down().build();
        } catch (TimeoutException e) {
            return Health.down().withDetail("reason", "timeout").build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Health.down().build();
        } catch (ExecutionException e) {
            return Health.down().build();
        }
    }

    private boolean valid() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(1);
        }
    }
}
