package com.pedidos360.consumerservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.pedidos360.consumerservice.config.RabbitMQProperties;
import com.pedidos360.consumerservice.deadletter.DeadLetterQueueMonitor;
import com.rabbitmq.client.Channel;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/**
 * Monitor de DLQ: registra el mensaje muerto, lo archiva con su contexto
 * (x-death aplanado) y confirma; si no puede archivar, lo devuelve a la DLQ.
 */
class DeadLetterQueueMonitorTest {

    private static final String ARCHIVO = "pedidos360.dlq.archivo";

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final Channel channel = mock(Channel.class);
    private final DeadLetterQueueMonitor monitor = new DeadLetterQueueMonitor(rabbitTemplate, props());

    @Test
    void archivaElMensajeConSuContextoYConfirma() throws Exception {
        monitor.onDeadLetter(mensajeMuerto(), channel, 5L);

        ArgumentCaptor<Message> archivado = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(""), eq(ARCHIVO), archivado.capture());
        verify(channel).basicAck(5L, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());

        MessageProperties p = archivado.getValue().getMessageProperties();
        assertThat(new String(archivado.getValue().getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"pedidoId\":9}");
        assertThat(p.<String>getHeader("x-dlq-origen")).isEqualTo("pedidos360.notificaciones.dlq");
        assertThat(p.<String>getHeader("x-dlq-cola-original")).isEqualTo("pedidos360.notificaciones.queue");
        assertThat(p.<String>getHeader("x-dlq-motivo")).isEqualTo("rejected");
        assertThat(p.<String>getHeader("x-dlq-intentos")).isEqualTo("1");
        assertThat(p.getHeaders()).doesNotContainKey("x-death");
        assertThat(p.getCorrelationId()).isEqualTo("corr-123");
        assertThat(p.getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
    }

    @Test
    void sinArchivoDisponibleDevuelveElMensajeASuDlq() throws Exception {
        doThrow(new AmqpConnectException(new RuntimeException("broker caído")))
                .when(rabbitTemplate).send(any(String.class), any(String.class), any(Message.class));

        monitor.onDeadLetter(mensajeMuerto(), channel, 6L);

        verify(channel).basicNack(6L, false, true);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test
    void toleraMensajesSinEncabezadoXDeath() throws Exception {
        MessageProperties properties = new MessageProperties();
        properties.setConsumerQueue("pedidos360.tickets.dlq");

        monitor.onDeadLetter(new Message(new byte[0], properties), channel, 7L);

        ArgumentCaptor<Message> archivado = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(""), eq(ARCHIVO), archivado.capture());
        assertThat(archivado.getValue().getMessageProperties().<String>getHeader("x-dlq-motivo")).isEqualTo("-");
        verify(channel).basicAck(7L, false);
    }

    private static Message mensajeMuerto() {
        MessageProperties properties = new MessageProperties();
        properties.setConsumerQueue("pedidos360.notificaciones.dlq");
        properties.setCorrelationId("corr-123");
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setHeader("x-death", List.of(Map.of(
                "queue", "pedidos360.notificaciones.queue",
                "reason", "rejected",
                "count", 1L,
                "exchange", "pedidos360.topic",
                "routing-keys", List.of("pedido.creado"))));
        return new Message("{\"pedidoId\":9}".getBytes(StandardCharsets.UTF_8), properties);
    }

    private static RabbitMQProperties props() {
        return new RabbitMQProperties(
                "pedidos360.topic", "pedidos360.direct", "pedidos360.dlx",
                "pedidos360.notificaciones.queue", "pedidos360.tickets.queue", "pedidos360.documentos.queue",
                "pedidos360.notificaciones.dlq", "pedidos360.tickets.dlq", "pedidos360.documentos.dlq",
                ARCHIVO,
                "pedido.creado", "pedido.#", "pedido.estado.entregado");
    }
}
