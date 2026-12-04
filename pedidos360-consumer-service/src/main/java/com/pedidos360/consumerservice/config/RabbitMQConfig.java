package com.pedidos360.consumerservice.config;

import org.springframework.amqp.core.AcknowledgeMode;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.autoconfigure.amqp.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de la infraestructura de mensajería (topología RabbitMQ).
 *
 * <p>Declara beans explícitos de {@link Queue}, {@link org.springframework.amqp.core.Exchange}
 * y {@link Binding} para cada caso de uso (notificaciones, tickets, documentos) y sus
 * respectivas Dead Letter Queues. La lógica de negocio NO se mezcla con esta configuración:
 * los servicios solo consumen interfaces/componentes ya configurados.
 *
 * <p>Todas las colas son <b>quorum</b> ({@code x-queue-type=quorum}): RabbitMQ las replica
 * con Raft en los 3 nodos del clúster y siguen aceptando y entregando mensajes mientras haya
 * mayoría (2 de 3). Una cola clásica, en cambio, vive en un solo nodo y deja de estar
 * disponible si ese nodo cae.
 */
@Configuration
@EnableConfigurationProperties(RabbitMQProperties.class)
public class RabbitMQConfig {

    private final RabbitMQProperties props;

    public RabbitMQConfig(RabbitMQProperties props) {
        this.props = props;
    }

    // ===== Exchanges =====

    @Bean
    public TopicExchange pedidosTopicExchange() {
        return new TopicExchange(props.exchangeTopic(), true, false);
    }

    @Bean
    public DirectExchange pedidosDirectExchange() {
        return new DirectExchange(props.exchangeDirect(), true, false);
    }

    @Bean
    public DirectExchange pedidosDlxExchange() {
        return new DirectExchange(props.exchangeDlx(), true, false);
    }

    // ===== Colas de negocio (con Dead Letter configurado) =====

    @Bean
    public Queue notificacionesQueue() {
        return QueueBuilder.durable(props.queueNotificaciones()).quorum()
                .deadLetterExchange(props.exchangeDlx())
                .deadLetterRoutingKey(props.queueNotificacionesDlq())
                .build();
    }

    @Bean
    public Queue ticketsQueue() {
        return QueueBuilder.durable(props.queueTickets()).quorum()
                .deadLetterExchange(props.exchangeDlx())
                .deadLetterRoutingKey(props.queueTicketsDlq())
                .build();
    }

    @Bean
    public Queue documentosQueue() {
        return QueueBuilder.durable(props.queueDocumentos()).quorum()
                .deadLetterExchange(props.exchangeDlx())
                .deadLetterRoutingKey(props.queueDocumentosDlq())
                .build();
    }

    // ===== Dead Letter Queues =====

    @Bean
    public Queue notificacionesDlq() {
        return QueueBuilder.durable(props.queueNotificacionesDlq()).quorum().build();
    }

    @Bean
    public Queue ticketsDlq() {
        return QueueBuilder.durable(props.queueTicketsDlq()).quorum().build();
    }

    @Bean
    public Queue documentosDlq() {
        return QueueBuilder.durable(props.queueDocumentosDlq()).quorum().build();
    }

    /**
     * Archivo de revisión de mensajes muertos ("parking lot"). El monitor de DLQ
     * registra cada mensaje y lo mueve aquí, donde queda visible en la consola para
     * su análisis. Retención de 7 días y tope de 10.000 mensajes para no crecer sin límite.
     */
    @Bean
    public Queue dlqArchivoQueue() {
        return QueueBuilder.durable(props.queueDlqArchivo()).quorum()
                .ttl(7 * 24 * 60 * 60 * 1000)
                .maxLength(10_000)
                .build();
    }

    // ===== Bindings: exchange topic =====

    @Bean
    public Binding notificacionesBinding() {
        return BindingBuilder.bind(notificacionesQueue())
                .to(pedidosTopicExchange())
                .with(props.routingPedidoTodos());
    }

    @Bean
    public Binding documentosBinding() {
        return BindingBuilder.bind(documentosQueue())
                .to(pedidosTopicExchange())
                .with(props.routingPedidoEntregado());
    }

    // ===== Bindings: exchange direct =====

    @Bean
    public Binding ticketsBinding() {
        return BindingBuilder.bind(ticketsQueue())
                .to(pedidosDirectExchange())
                .with(props.routingPedidoCreado());
    }

    // ===== Bindings: DLQ -> DLX =====

    @Bean
    public Binding notificacionesDlqBinding() {
        return BindingBuilder.bind(notificacionesDlq())
                .to(pedidosDlxExchange())
                .with(props.queueNotificacionesDlq());
    }

    @Bean
    public Binding ticketsDlqBinding() {
        return BindingBuilder.bind(ticketsDlq())
                .to(pedidosDlxExchange())
                .with(props.queueTicketsDlq());
    }

    @Bean
    public Binding documentosDlqBinding() {
        return BindingBuilder.bind(documentosDlq())
                .to(pedidosDlxExchange())
                .with(props.queueDocumentosDlq());
    }

    // ===== Listener container factory resiliente =====

    /**
     * Factory explícita del contenedor de escucha: ACK manual y, ante una excepción
     * no controlada (p. ej. canal cerrado), NACK sin requeue para que el mensaje se
     * desvíe a la DLQ en lugar de entrar en redelivery infinito.
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}
