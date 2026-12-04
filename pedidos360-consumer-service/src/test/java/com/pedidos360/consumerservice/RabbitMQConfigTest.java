package com.pedidos360.consumerservice;

import static org.assertj.core.api.Assertions.assertThat;

import com.pedidos360.consumerservice.config.RabbitMQConfig;
import com.pedidos360.consumerservice.config.RabbitMQProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;

/**
 * Topología RabbitMQ: todas las colas son quorum (replicadas en el clúster) y las
 * de negocio conservan su desvío a la DLQ a través del DLX.
 */
class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig(new RabbitMQProperties(
            "pedidos360.topic", "pedidos360.direct", "pedidos360.dlx",
            "pedidos360.notificaciones.queue", "pedidos360.tickets.queue", "pedidos360.documentos.queue",
            "pedidos360.notificaciones.dlq", "pedidos360.tickets.dlq", "pedidos360.documentos.dlq",
            "pedidos360.dlq.archivo",
            "pedido.creado", "pedido.#", "pedido.estado.entregado"));

    @Test
    void todasLasColasSonQuorumYDurables() {
        List<Queue> colas = List.of(
                config.notificacionesQueue(), config.ticketsQueue(), config.documentosQueue(),
                config.notificacionesDlq(), config.ticketsDlq(), config.documentosDlq(),
                config.dlqArchivoQueue());

        assertThat(colas).allSatisfy(cola -> {
            assertThat(cola.isDurable()).isTrue();
            assertThat(cola.getArguments()).containsEntry("x-queue-type", "quorum");
        });
    }

    @Test
    void lasColasDeNegocioConservanSuDeadLetter() {
        Queue notificaciones = config.notificacionesQueue();

        assertThat(notificaciones.getArguments())
                .containsEntry("x-dead-letter-exchange", "pedidos360.dlx")
                .containsEntry("x-dead-letter-routing-key", "pedidos360.notificaciones.dlq");
    }
}
