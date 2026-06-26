package com.webhookos.endpoint.consumer;

import com.webhookos.core.config.RabbitMQMailConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class MailNotificationConsumer {

    @RabbitListener(queues = RabbitMQMailConfig.MAIL_QUEUE)
    public void handleMailNotification(Map<String, Object> payload) {
        System.out.println("=========================================================");
        System.out.println("📨 [WORKER DE E-MAIL] Nova mensagem capturada na fila!");
        System.out.println("Thread de Execução: " + Thread.currentThread().getName());

        String accountId = (String) payload.get("accountId");
        String accountName = (String) payload.get("accountName");
        String action = (String) payload.get("action");
        String maskedKey = (String) payload.get("maskedKey");

        // 📝 Simulação do corpo do e-mail de segurança
        System.out.println("\nEnviando e-mail de alerta de segurança...");
        System.out.println("Para: admin@" + accountName.toLowerCase().replaceAll("\\s+", "") + ".com");
        System.out.println("Assunto: [WebhookOS] Alerta de Segurança: API Key Rotacionada");
        System.out.println("---------------------------------------------------------");
        System.out.println("Olá, " + accountName + "!");
        System.out.println("Informamos que uma nova chave de API foi gerada para sua conta.");
        System.out.println("ID da Conta afetada: " + accountId);
        System.out.println("Ação realizada: " + action);
        System.out.println("Identificador da Chave: " + maskedKey);
        System.out.println("Se você não reconhece esta ação, revogue a credencial imediatamente.");
        System.out.println("---------------------------------------------------------");
        System.out.println("📨 E-mail transmitido com sucesso para o gateway de disparo.");
        System.out.println("=========================================================");
    }
}