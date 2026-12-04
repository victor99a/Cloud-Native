package com.pedidos360.consumerservice.deadletter;

import com.pedidos360.consumerservice.config.RabbitMQProperties;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

/**
 * Monitor de las Dead Letter Queues de RabbitMQ (notificaciones, tickets y documentos).
 *
 * <p>Por cada mensaje que llega a una DLQ:
 * <ol>
 *   <li>Lo <b>registra en el log</b> ({@code [dlq-monitor] MENSAJE EN DLQ}) con el contexto
 *       que agrega RabbitMQ en el encabezado {@code x-death}: cola de origen, motivo
 *       ({@code rejected}, {@code expired}, {@code maxlen}…), número de intentos, exchange y
 *       routing keys originales, más el {@code correlationId} y el payload.</li>
 *   <li>Lo <b>archiva</b> en {@code pedidos360.dlq.archivo} (patrón <i>parking lot</i>) con
 *       encabezados {@code x-dlq-*} legibles, donde queda visible en la consola para su
 *       revisión, y confirma (ACK) la entrega.</li>
 * </ol>
 * Si no se puede archivar (p. ej. el broker no está disponible), el mensaje se devuelve a su
 * DLQ (NACK con requeue) para no perderlo.
 */
@Slf4j
@Component
public class DeadLetterQueueMonitor {

    static final String HEADER_DLQ = "x-dlq-origen";
    static final String HEADER_COLA_ORIGINAL = "x-dlq-cola-original";
    static final String HEADER_MOTIVO = "x-dlq-motivo";
    static final String HEADER_INTENTOS = "x-dlq-intentos";

    private final RabbitTemplate rabbitTemplate;
    private final RabbitMQProperties props;

    public DeadLetterQueueMonitor(RabbitTemplate rabbitTemplate, RabbitMQProperties props) {
        this.rabbitTemplate = rabbitTemplate;
        this.props = props;
    }

    @RabbitListener(queues = {
            "${pedidos360.rabbitmq.queue-notificaciones-dlq}",
            "${pedidos360.rabbitmq.queue-tickets-dlq}",
            "${pedidos360.rabbitmq.queue-documentos-dlq}"})
    public void onDeadLetter(
            Message message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {

        MessageProperties properties = message.getMessageProperties();
        String dlq = properties.getConsumerQueue();
        Map<String, ?> death = ultimaMuerte(properties);
        String colaOriginal = valor(death, "queue");
        String motivo = valor(death, "reason");
        String intentos = valor(death, "count");

        log.error("[dlq-monitor] MENSAJE EN DLQ dlq={} colaOriginal={} motivo={} intentos={} "
                        + "exchange={} routingKeys={} correlationId={} payload={}",
                dlq, colaOriginal, motivo, intentos,
                valor(death, "exchange"), valor(death, "routing-keys"),
                properties.getCorrelationId(),
                new String(message.getBody(), StandardCharsets.UTF_8));

        try {
            rabbitTemplate.send("", props.queueDlqArchivo(),
                    paraArchivo(message, dlq, colaOriginal, motivo, intentos));
            channel.basicAck(deliveryTag, false);
            log.info("[dlq-monitor] ARCHIVADO dlq={} -> {} deliveryTag={}",
                    dlq, props.queueDlqArchivo(), deliveryTag);
        } catch (AmqpException ex) {
            log.error("[dlq-monitor] No se pudo archivar; el mensaje vuelve a {} deliveryTag={} error={}",
                    dlq, deliveryTag, ex.getMessage(), ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }

    /**
     * Copia el mensaje como persistente, sin el {@code x-death} original (lo gestiona el
     * broker) y con su contenido aplanado en encabezados {@code x-dlq-*} legibles.
     */
    private static Message paraArchivo(Message message, String dlq, String colaOriginal,
                                       String motivo, String intentos) {
        MessageProperties origen = message.getMessageProperties();
        MessageBuilder builder = MessageBuilder.withBody(message.getBody());
        origen.getHeaders().forEach((clave, valor) -> {
            if (!"x-death".equals(clave)) {
                builder.setHeader(clave, valor);
            }
        });
        return builder
                .setContentType(origen.getContentType())
                .setCorrelationId(origen.getCorrelationId())
                .setMessageId(origen.getMessageId())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setHeader(HEADER_DLQ, dlq)
                .setHeader(HEADER_COLA_ORIGINAL, colaOriginal)
                .setHeader(HEADER_MOTIVO, motivo)
                .setHeader(HEADER_INTENTOS, intentos)
                .build();
    }

    /** RabbitMQ agrega al inicio de {@code x-death} la muerte más reciente. */
    private static Map<String, ?> ultimaMuerte(MessageProperties properties) {
        List<Map<String, ?>> deaths = properties.getXDeathHeader();
        return deaths == null || deaths.isEmpty() ? Map.of() : deaths.get(0);
    }

    private static String valor(Map<String, ?> death, String clave) {
        Object valor = death.get(clave);
        return valor != null ? String.valueOf(valor) : "-";
    }
}
