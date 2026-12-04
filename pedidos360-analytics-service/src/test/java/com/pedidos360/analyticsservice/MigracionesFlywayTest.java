package com.pedidos360.analyticsservice;

import static org.assertj.core.api.Assertions.assertThat;

import com.pedidos360.analyticsservice.entity.MetricaPedido;
import com.pedidos360.analyticsservice.entity.PedidoEstadoActual;
import com.pedidos360.analyticsservice.repository.MetricaPedidoRepository;
import com.pedidos360.analyticsservice.repository.PedidoEstadoActualRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifica que las migraciones Flyway de analytics-service creen un esquema que
 * calza con las entidades JPA: el contexto solo levanta si Hibernate valida
 * ({@code ddl-auto: validate}) las tablas creadas por {@code db/migration}.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class MigracionesFlywayTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MetricaPedidoRepository metricaRepository;

    @Autowired
    private PedidoEstadoActualRepository estadoActualRepository;

    @Test
    void flywayAplicaLaMigracionYRegistraSuHistorial() {
        Integer aplicadas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history_analytics WHERE success = TRUE AND version = '1'",
                Integer.class);
        assertThat(aplicadas).isEqualTo(1);
    }

    @Test
    void lasEntidadesSePersistenSobreElEsquemaMigrado() {
        LocalDateTime ahora = LocalDateTime.now();
        metricaRepository.save(MetricaPedido.builder()
                .estado("PENDIENTE")
                .totalPedidos(2)
                .totalVendido(new BigDecimal("150000.00"))
                .ultimaActualizacion(ahora)
                .build());
        estadoActualRepository.save(PedidoEstadoActual.builder()
                .pedidoId(1L)
                .numero("PED-000001")
                .estado("PENDIENTE")
                .total(new BigDecimal("75000.00"))
                .ultimoEventId("evt-1")
                .actualizadoEn(ahora)
                .build());

        assertThat(metricaRepository.findByEstado("PENDIENTE"))
                .get()
                .extracting(MetricaPedido::getTotalPedidos)
                .isEqualTo(2L);
        assertThat(estadoActualRepository.findById(1L)).isPresent();
    }
}
